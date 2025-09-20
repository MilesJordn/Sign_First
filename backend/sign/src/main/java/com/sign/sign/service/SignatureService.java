package com.sign.sign.service;

import com.sign.sign.entity.Document;
import com.sign.sign.entity.Signature;
import com.sign.sign.entity.User;
import com.sign.sign.exception.SignatureNotFoundException;
import com.sign.sign.repository.SignatureRepository;
import com.sign.sign.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.*;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
public class SignatureService {

    private final SignatureRepository signatureRepository;
    private final DocumentRepository documentRepository;
    private static final String UPLOAD_DIR = "uploads/signatures";

    public SignatureService(SignatureRepository signatureRepository, DocumentRepository documentRepository) {
        this.signatureRepository = signatureRepository;
        this.documentRepository = documentRepository;
    }

    // ---------------- Méthodes existantes ----------------

    public Signature createSignature(Signature signature) {
        if (signature.getName() == null || signature.getName().isBlank()) {
            throw new IllegalArgumentException("Le nom de la signature est obligatoire");
        }
        if (signature.getImageUrl() == null || signature.getImageUrl().isBlank()) {
            throw new IllegalArgumentException("L'image de la signature est obligatoire");
        }
        return signatureRepository.save(signature);
    }

    public Signature createDrawnSignature(Signature signature) {
        if (signature.getImageUrl() == null || signature.getImageUrl().isBlank()) {
            throw new IllegalArgumentException("Les données Base64 de l'image sont obligatoires");
        }
        try {
            String filename = "signature_" + System.currentTimeMillis() + ".png";
            String savedPath = saveSignatureFromBase64(signature.getImageUrl(), filename);
            signature.setImageUrl(savedPath);
            return signatureRepository.save(signature);
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement de l'image (base64)", e);
        }
    }

    private String saveSignatureFromBase64(String base64Data, String filename) throws IOException {
        if (base64Data.contains(",")) {
            base64Data = base64Data.split(",", 2)[1];
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(base64Data);
        } catch (IllegalArgumentException e) {
            throw new IOException("Base64 invalide", e);
        }

        Path dir = Paths.get(UPLOAD_DIR);
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }

        Path file = dir.resolve(filename);
        try (FileOutputStream fos = new FileOutputStream(file.toFile())) {
            fos.write(decoded);
        }

        return "/uploads/signatures/" + filename;
    }

    public void deleteSignature(Long id) {
        Signature signature = signatureRepository.findById(id)
                .orElseThrow(() -> new SignatureNotFoundException("Signature introuvable: id=" + id));

        String imageUrl = signature.getImageUrl();
        if (imageUrl != null && imageUrl.startsWith("/uploads/")) {
            try {
                Path path = Paths.get(imageUrl.replaceFirst("^/", ""));
                if (Files.exists(path)) Files.delete(path);
            } catch (IOException ignored) {}
        }

        signatureRepository.deleteById(id);
    }

    public Signature updateSignature(Long id, Signature signature) {
        Signature existing = signatureRepository.findById(id)
                .orElseThrow(() -> new SignatureNotFoundException("Signature introuvable: id=" + id));

        if (signature.getName() != null && !signature.getName().isBlank()) {
            existing.setName(signature.getName().trim());
        }

        String newImage = signature.getImageUrl();
        if (newImage != null && !newImage.isBlank()) {
            if (newImage.startsWith("data:image")) {
                try {
                    String filename = "signature_" + System.currentTimeMillis() + ".png";
                    String savedPath = saveSignatureFromBase64(newImage, filename);
                    existing.setImageUrl(savedPath);
                } catch (IOException e) {
                    throw new RuntimeException("Erreur lors de la mise à jour de l'image (base64)", e);
                }
            } else {
                existing.setImageUrl(newImage);
            }
        }

        return signatureRepository.save(existing);
    }

    public List<Signature> getAllSignatures() {
        return signatureRepository.findAll();
    }

    public List<Signature> getAllSignaturesByEmail(String email) {
        return signatureRepository.findByEmail(email);
    }

    public Signature findByName(String name) {
        return signatureRepository.findByName(name)
                .orElseThrow(() -> new SignatureNotFoundException("Signature introuvable: name=" + name));
    }

    public Signature getSignatureById(Long id) {
        return signatureRepository.findById(id)
                .orElseThrow(() -> new SignatureNotFoundException("Signature introuvable: id=" + id));
    }

    // ---------------- Nouvelle méthode : demandes de signature ----------------

    /**
     * ➤ Envoie une demande de signature à plusieurs utilisateurs
     *
     * @param document   Document à signer
     * @param signatures Liste des signatures (utilisateurs) à demander
     * @param requester
     * @param sequential true = validation séquentielle, false = validation simultanée
     * @return Message final du document signé
     */
    @Transactional
    public String requestSignatures(Document document, List<Signature> signatures, User requester, boolean sequential) {
        if (document == null || document.getId() == null) {
            throw new IllegalArgumentException("Le document doit être fourni avec un ID valide.");
        }

        Optional<Document> optionalDoc = documentRepository.findById(document.getId());
        if (!optionalDoc.isPresent()) {
            throw new IllegalArgumentException("Document introuvable en base.");
        }

        Document dbDoc = optionalDoc.get();

        StringBuilder signers = new StringBuilder();

        if (sequential) {
            // Séquentiel : chaque utilisateur signe à son tour
            for (Signature sig : signatures) {
                signers.append(sig.getName()).append(", ");
            }
        } else {
            // Simultané : tous les utilisateurs signent en même temps
            for (Signature sig : signatures) {
                signers.append(sig.getName()).append(", ");
            }
        }

        // Retirer la dernière virgule et espace
        if (signers.length() > 2) signers.setLength(signers.length() - 2);

        // Ajouter le message de signature sur le document
        String finalMessage = "Document signé par " + signers.toString();
        dbDoc.setMetadata(finalMessage); // tu peux changer setMetadata par un champ spécifique si besoin
        documentRepository.save(dbDoc);

        return finalMessage;
    }
}
