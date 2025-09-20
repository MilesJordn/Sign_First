package com.sign.sign.service;

import com.sign.sign.dto.DocumentVerificationResult;
import com.sign.sign.entity.Document;
import com.sign.sign.entity.DocumentVerificationLog;
import com.sign.sign.entity.User;
import com.sign.sign.repository.DocumentRepository;
import com.sign.sign.repository.DocumentVerificationLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Service
public class DocumentVerificationService {

    private static final long MAX_SIZE = 20 * 1024 * 1024; // 20 Mo
    private static final String[] ALLOWED = {
            "application/pdf", "image/png", "image/jpeg", "image/jpg",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" // .docx
    };
    private static final HexFormat HEX = HexFormat.of();

    private final DocumentRepository documentRepository;
    private final DocumentVerificationLogRepository logRepository;
    private final PublicKey publicKey; // Clé publique pour vérification PKI

    public DocumentVerificationService(DocumentRepository documentRepository,
                                       DocumentVerificationLogRepository logRepository,
                                       PublicKey publicKey) {
        this.documentRepository = documentRepository;
        this.logRepository = logRepository;
        this.publicKey = publicKey;
    }

    /**
     * Vérifie un document selon son fichier ou son hash SHA-256
     * @param fileOrNull fichier à vérifier (optionnel)
     * @param hashOrNull hash SHA-256 à vérifier (optionnel)
     * @param requesterOrNull utilisateur effectuant la vérification (optionnel)
     * @param restrictToOwner restreindre la recherche au propriétaire
     * @param checkPKICert activer la vérification du certificat PKI
     * @return DocumentVerificationResult avec messages en français
     */
    public DocumentVerificationResult verify(MultipartFile fileOrNull,
                                             String hashOrNull,
                                             User requesterOrNull,
                                             boolean restrictToOwner,
                                             boolean checkPKICert) {
        String normalizedHash = null;
        String fileName = null;
        Long fileSize = null;

        try {
            // 1️⃣ Validation des inputs
            if ((fileOrNull == null || fileOrNull.isEmpty()) && !StringUtils.hasText(hashOrNull)) {
                return logAndBuild(false, "Aucun fichier ni hash fourni", null, null, null, null, requesterOrNull);
            }

            if (fileOrNull != null && !fileOrNull.isEmpty()) {
                fileSize = fileOrNull.getSize();
                fileName = safeName(fileOrNull.getOriginalFilename());

                if (fileSize > MAX_SIZE) {
                    return logAndBuild(false, "Le fichier est trop volumineux (max 20 Mo)", null, null, fileName, fileSize, requesterOrNull);
                }

                String ctype = safeCType(fileOrNull.getContentType());
                if (ctype != null && !isAllowed(ctype)) {
                    return logAndBuild(false, "Type de fichier non supporté", null, null, fileName, fileSize, requesterOrNull);
                }
            }

            // 2️⃣ Calcul du hash si fichier fourni
            if (fileOrNull != null && !fileOrNull.isEmpty()) {
                byte[] bytes = fileOrNull.getBytes();
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                normalizedHash = HEX.formatHex(md.digest(bytes)).toLowerCase(Locale.ROOT);
            } else {
                normalizedHash = normalizeHash(hashOrNull);
                if (normalizedHash == null) {
                    return logAndBuild(false, "Format de hash invalide (doit être SHA-256 hex 64 caractères)", null, null, null, null, requesterOrNull);
                }
            }

            // 3️⃣ Recherche du document en base
            Optional<Document> docOpt = (restrictToOwner && requesterOrNull != null)
                    ? documentRepository.findBySignatureHashAndUserId(normalizedHash, requesterOrNull.getId())
                    : documentRepository.findBySignatureHash(normalizedHash);

            if (docOpt.isEmpty()) {
                return logAndBuild(false, "Aucun document correspondant trouvé", null, normalizedHash, fileName, fileSize, requesterOrNull);
            }

            Document matched = docOpt.get();

            // 4️⃣ Vérification du certificat PKI si activé
            if (checkPKICert) {
                boolean pkiValid = verifyPKICertificate(matched);
                if (!pkiValid) {
                    return logAndBuild(false, "Le certificat PKI du document est invalide ou manquant", matched.getId(), normalizedHash, fileName, fileSize, requesterOrNull);
                }
            }

            // 5️⃣ Succès
            return logAndBuild(true, "Le document est authentique et le certificat est valide", matched.getId(), normalizedHash, fileName, fileSize, requesterOrNull);

        } catch (Exception ex) {
            DocumentVerificationLog log = new DocumentVerificationLog(
                    requesterOrNull != null ? requesterOrNull.getEmail() : null,
                    normalizedHash,
                    false,
                    "ERREUR",
                    null
            );
            logRepository.save(log);

            return new DocumentVerificationResult(
                    false,
                    "Une erreur est survenue lors de la vérification",
                    null,
                    normalizedHash,
                    fileName,
                    fileSize,
                    Instant.now()
            );
        }
    }

    // ================== PKI Helper ==================
    private boolean verifyPKICertificate(Document doc) throws Exception {
        byte[] certBytes = doc.getSystemCertificate();
        if (certBytes == null || certBytes.length == 0) return false;

        String certText = new String(certBytes, StandardCharsets.UTF_8);
        String[] lines = certText.split("\\r?\\n");
        String payloadB64 = null, signatureB64 = null;
        for (String line : lines) {
            if (line.startsWith("payload-base64:")) payloadB64 = line.substring(15).trim();
            if (line.startsWith("signature-base64:")) signatureB64 = line.substring(17).trim();
        }
        if (payloadB64 == null || signatureB64 == null) return false;

        byte[] payloadBytes = Base64.getDecoder().decode(payloadB64);
        byte[] signatureBytes = Base64.getDecoder().decode(signatureB64);

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initVerify(publicKey);
        sig.update(payloadBytes);
        return sig.verify(signatureBytes);
    }

    // ----------------- Helpers -----------------
    private static boolean isAllowed(String contentType) {
        if (!StringUtils.hasText(contentType)) return false;
        for (String a : ALLOWED) if (a.equalsIgnoreCase(contentType)) return true;
        return false;
    }

    private static String normalizeHash(String hash) {
        if (!StringUtils.hasText(hash)) return null;
        String h = hash.trim().toLowerCase(Locale.ROOT);
        return h.matches("^[0-9a-f]{64}$") ? h : null;
    }

    private static String safeName(String name) { return name == null ? null : name.trim(); }

    private static String safeCType(String ct) { return ct == null ? null : ct.trim().toLowerCase(Locale.ROOT); }

    private DocumentVerificationResult logAndBuild(boolean success,
                                                   String reason,
                                                   Long matchedId,
                                                   String hash,
                                                   String fileName,
                                                   Long fileSize,
                                                   User requester) {
        DocumentVerificationLog log = new DocumentVerificationLog(
                requester != null ? requester.getEmail() : null,
                hash,
                success,
                reason,
                matchedId
        );
        logRepository.save(log);

        return new DocumentVerificationResult(
                success,
                reason,
                matchedId,
                hash,
                fileName,
                fileSize,
                Instant.now()
        );
    }
}
