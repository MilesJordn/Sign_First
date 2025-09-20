package com.sign.sign.service;

import com.sign.sign.entity.Document;
import com.sign.sign.repository.DocumentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.*;

@Service
public class DocumentService {

    private static final HexFormat HEX = HexFormat.of();

    @Value("${document.max-size-bytes:20971520}") // 20 Mo max
    private long maxSize;

    @Value("${document.cert.secret:change-me}") // Clé secrète HMAC pour certificat simplifié
    private String certSecret;

    private final DocumentRepository documentRepository;
    private final PrivateKey privateKey; // Clé privée pour signature RSA
    private final PublicKey publicKey;   // Clé publique pour vérification du certificat PKI

    // Constructeur avec injection des clés
    public DocumentService(DocumentRepository documentRepository, PrivateKey privateKey, PublicKey publicKey) {
        this.documentRepository = documentRepository;
        this.privateKey = privateKey;
        this.publicKey = publicKey;
    }

    public long getMaxSize() {
        return maxSize;
    }

    // ==================== SAVE AVEC CERTIFICAT ====================
    @Transactional
    public Document saveWithCertificate(Document doc) {
        validateDocument(doc);

        // Tronquer le nom si trop long
        doc.setFileName(truncate(doc.getFileName(), 255));

        // Déterminer le contentType si absent
        if (!StringUtils.hasText(doc.getContentType())) {
            doc.setContentType(guessContentTypeFromName(doc.getFileName()));
        } else {
            doc.setContentType(doc.getContentType().trim().toLowerCase(Locale.ROOT));
        }

        // Vérifier extension et MIME
        if (!isAllowedExtension(doc.getFileName()) && !isAllowedMime(doc.getContentType())) {
            throw new IllegalArgumentException("Type de fichier non supporté (pdf, png, jpg/jpeg, docx, doc)");
        }

        // Hash SHA-256
        if (!StringUtils.hasText(doc.getSignatureHash())) {
            doc.setSignatureHash(sha256(doc.getFileContent()));
        }

        // Metadata (même valeur que le hash ici)
        if (!StringUtils.hasText(doc.getMetadata())) {
            doc.setMetadata(sha256(doc.getFileContent()));
        }

        // Jeton d’embed
        if (!StringUtils.hasText(doc.getEmbedToken())) {
            doc.setEmbedToken(randomToken(16));
        }

        // Sauvegarde initiale pour générer l'ID
        Document saved = documentRepository.save(doc);

        // Génération et incrustation du certificat RSA
        byte[] certBytes = generateRSACertificate(saved);
        saved.setSystemCertificate(certBytes);

        // Sauvegarde finale
        return documentRepository.save(saved);
    }

    // ==================== GENERATION CERTIFICAT ====================
    private byte[] generateRSACertificate(Document doc) {
        try {
            if (privateKey == null) {
                throw new IllegalStateException("La clé privée n'est pas disponible pour la signature.");
            }

            String issuedAt = OffsetDateTime.now(ZoneOffset.UTC).toString();

            // Payload canonique
            String payload = String.join("\n",
                    "doc_id=" + doc.getId(),
                    "file_name=" + doc.getFileName(),
                    "content_type=" + doc.getContentType(),
                    "hash_sha256=" + doc.getSignatureHash(),
                    "embed_token=" + doc.getEmbedToken(),
                    "user_id=" + (doc.getUser() != null ? doc.getUser().getId() : -1),
                    "user_name=" + (doc.getUser() != null ? doc.getUser().getUsername() : "unknown"),
                    "issued_at_utc=" + issuedAt
            );

            // Signature RSA avec la clé privée
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKey);
            signature.update(payload.getBytes(StandardCharsets.UTF_8));
            byte[] sigBytes = signature.sign();

            String sigB64 = Base64.getEncoder().encodeToString(sigBytes);

            // Générer le certificat
            String certText = """
                -----BEGIN PKI CERT-----
                version: 1
                alg: RSA-SHA256
                payload: %s
                signature: %s
                -----END PKI CERT-----
                """.formatted(payload, sigB64);

            // Retourner le certificat sous forme de tableau de bytes
            return certText.getBytes(StandardCharsets.UTF_8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("L'algorithme de signature spécifié n'est pas disponible", e);
        } catch (InvalidKeyException e) {
            throw new IllegalStateException("La clé privée est invalide pour la signature", e);
        } catch (Exception e) {
            // Catch général pour toutes les autres erreurs
            throw new IllegalStateException("Impossible de générer le certificat PKI", e);
        }
    }

    // ==================== VERIFY CERTIFICATE ====================
    public boolean verifySystemCertificate(Long documentId) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document introuvable: " + documentId));

        // Vérification du certificat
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

        try {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(publicKey);
            sig.update(payloadBytes);
            return sig.verify(signatureBytes);
        } catch (Exception e) {
            throw new IllegalStateException("Erreur lors de la vérification du certificat PKI", e);
        }
    }

    // ==================== AUTHENTICATION ====================
    public String authenticateDocument(Document docToCheck, String[] messages) {
        Document docInDb = documentRepository.findBySignatureHash(docToCheck.getSignatureHash())
                .orElse(null);

        if (docInDb == null) {
            return messages[0]; // "Document introuvable en base"
        }

        // Vérification des métadonnées
        if (!docInDb.getMetadata().equals(docToCheck.getMetadata())) {
            return messages[1]; // "Erreur : métadonnées non identiques"
        }

        // Vérification du contenu du fichier
        if (!Arrays.equals(docInDb.getFileContent(), docToCheck.getFileContent())) {
            return messages[2]; // "Le contenu du document ne correspond pas"
        }

        // Authentification réussie
        return messages[3]; // "Authentification réussie"
    }

    // ==================== FINDERS & DELETE ====================
    @Transactional(readOnly = true)
    public Document getByIdOrThrow(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Document introuvable: " + id));
    }

    @Transactional(readOnly = true)
    public List<Document> findAll() {
        return documentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Document> findAllByUserId(Long userId) {
        return documentRepository.findAllByUserId(userId);
    }

    @Transactional
    public void delete(Long id) {
        documentRepository.delete(getByIdOrThrow(id));
    }

    // ==================== UTILITAIRES ====================
    private void validateDocument(Document doc) {
        if (doc.getUser() == null || doc.getUser().getId() == null)
            throw new IllegalArgumentException("Utilisateur manquant");
        if (!StringUtils.hasText(doc.getFileName()))
            throw new IllegalArgumentException("Nom de fichier manquant");
        if (doc.getFileContent() == null || doc.getFileContent().length == 0)
            throw new IllegalArgumentException("Contenu du fichier vide");
        if (doc.getFileContent().length > maxSize)
            throw new IllegalArgumentException("Fichier trop volumineux (max " + maxSize + " octets)");
    }

    private static String truncate(String s, int max) {
        return s != null && s.length() > max ? s.substring(0, max) : s;
    }

    private static String guessContentTypeFromName(String fileName) {
        String n = fileName.toLowerCase(Locale.ROOT);
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".docx"))
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (n.endsWith(".doc")) return "application/msword";
        return "application/octet-stream";
    }

    private static boolean isAllowedExtension(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        for (String ext : new String[]{".pdf", ".png", ".jpg", ".jpeg", ".docx", ".doc"}) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    private static boolean isAllowedMime(String contentType) {
        if (!StringUtils.hasText(contentType)) return false;
        String ct = contentType.trim().toLowerCase(Locale.ROOT);
        for (String allowed : new String[]{
                "application/pdf",
                "image/png",
                "image/jpeg",
                "image/jpg",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/msword"
        }) {
            if (allowed.equalsIgnoreCase(ct)) return true;
        }
        return false;
    }

    private static String sha256(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HEX.formatHex(md.digest(data)).toLowerCase(Locale.ROOT);
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de calculer SHA-256", e);
        }
    }

    private static String hmacSha256Base64(String secret, String payload) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] sig = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(sig);
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de calculer HMAC-SHA256", e);
        }
    }

    private static String randomToken(int bytes) {
        byte[] b = new byte[bytes];
        new SecureRandom().nextBytes(b);
        return HEX.formatHex(b);
    }
}
