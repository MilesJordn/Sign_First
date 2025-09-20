package com.sign.sign.dto;

import java.time.LocalDateTime;

public class DocumentDTO {

    private Long id;
    private String fileName;
    private String signatureHash;
    private String embedToken;
    private String metadata;
    private LocalDateTime uploadedAt;
    private Long userId;
    private String username;

    // Optionnel : pour transfert base64 du fichier (si besoin d'afficher/télécharger côté Angular)
    private String fileBase64;

    // ===== Nouveau =====
    // Contenu du certificat PKI encodé en Base64 ou texte
    private String systemCertificate;

    // Statut du document (ex: Uploaded, Certified, Signed)
    private String status;

    public DocumentDTO() {}

    // ---------- Getters & Setters ----------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getSignatureHash() {
        return signatureHash;
    }

    public void setSignatureHash(String signatureHash) {
        this.signatureHash = signatureHash;
    }

    public String getEmbedToken() {
        return embedToken;
    }

    public void setEmbedToken(String embedToken) {
        this.embedToken = embedToken;
    }

    public String getMetadata() {
        return metadata;
    }

    public void setMetadata(String metadata) {
        this.metadata = metadata;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFileBase64() {
        return fileBase64;
    }

    public void setFileBase64(String fileBase64) {
        this.fileBase64 = fileBase64;
    }

    public String getSystemCertificate() {
        return systemCertificate;
    }

    public void setSystemCertificate(String systemCertificate) {
        this.systemCertificate = systemCertificate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
