package com.sign.sign.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonBackReference;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    /** Type MIME stocké (ex: application/pdf) */
    @Column(length = 255)
    private String contentType;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] fileContent;

    /** Empreinte SHA-256 (64 hex) du contenu */
    @Column(nullable = false, length = 64)
    private String signatureHash;

    /** Jeton incrusté/trace (on le génère côté service) */
    @Column(nullable = false, length = 64)
    private String embedToken;

    /** Métadonnées libres */
    @Column(length = 1000)
    private String metadata;

    /** Date et heure de l'upload du document */
    @Column(nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    /** Statut du document (ex: "Uploaded", "In Process", "Signed", "Certified") */
    @Column(nullable = false, length = 40)
    private String status;
    
    @Column(columnDefinition = "LONGTEXT")
    private String content;

     @Column(length = 2000)
    private String summary;

    @Column
    private Double fraudScore;
 


    /** Certificat d’authentification généré par le système (PEM-like ou autre format binaire) */
    @Lob
    @Column(name = "system_certificate", columnDefinition = "LONGBLOB")
    private byte[] systemCertificate;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonBackReference
    private User user;

    /** Relation avec DocumentSign */
    @OneToOne(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
    private DocumentSign documentSign;

    // -------------------- Hooks JPA --------------------
    @PrePersist
    public void prePersist() {
        if (uploadedAt == null) {
            uploadedAt = LocalDateTime.now();
        }
        if (status == null) {
            status = "Uploaded";
        }
    }

    // -------------------- Méthodes pour le certificat --------------------

    /**
     * Incruste le certificat système dans le document et met à jour le statut.
     * @param certificateBytes le certificat à stocker
     */
    public void embedSystemCertificate(byte[] certificateBytes) {
        this.systemCertificate = certificateBytes;
        this.status = "Certified";
    }

    /**
     * Indique si un certificat système est présent
     */
    public boolean hasSystemCertificate() {
        return this.systemCertificate != null && this.systemCertificate.length > 0;
    }

    // -------------------- Getters & Setters --------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public byte[] getFileContent() { return fileContent; }
    public void setFileContent(byte[] fileContent) { this.fileContent = fileContent; }

    public String getSignatureHash() { return signatureHash; }
    public void setSignatureHash(String signatureHash) { this.signatureHash = signatureHash; }

    public String getEmbedToken() { return embedToken; }
    public void setEmbedToken(String embedToken) { this.embedToken = embedToken; }

    public String getMetadata() { return metadata; }
    public void setMetadata(String metadata) { this.metadata = metadata; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public byte[] getSystemCertificate() { return systemCertificate; }
    public void setSystemCertificate(byte[] systemCertificate) { this.systemCertificate = systemCertificate; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public DocumentSign getDocumentSign() { return documentSign; }
    public void setDocumentSign(DocumentSign documentSign) { this.documentSign = documentSign; }
    
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public Double getFraudScore() { return fraudScore; }
   public void setFraudScore(Double fraudScore) { this.fraudScore = fraudScore; }

}
