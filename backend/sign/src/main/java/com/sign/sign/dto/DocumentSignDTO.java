package com.sign.sign.dto;

import com.sign.sign.entity.User;
import com.sign.sign.entity.DocumentSign;
import com.sign.sign.entity.DocumentSign.DocumentSignStatus;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

public class DocumentSignDTO {

    private Long id;
    private Long documentId;  // ID du document lié à ce processus de signature
    private String documentName;  // Nom du document
    private Set<Long> signerIds;  // Liste des IDs des signataires
    private Set<Long> signedByIds;  // Liste des IDs des signataires ayant signé
    private DocumentSignStatus status;  // Statut du processus de signature
    private LocalDateTime createdAt;  // Date de création du processus
    private LocalDateTime updatedAt;  // Date de dernière mise à jour
    private LocalDateTime signedAt;  // Date de signature du document

    public DocumentSignDTO() {}

    // Constructeur basé sur l'entité DocumentSign
    public DocumentSignDTO(DocumentSign documentSign) {
        this.id = documentSign.getId();
        this.documentId = documentSign.getDocument().getId();
        this.documentName = documentSign.getDocument().getFileName();
        this.signerIds = documentSign.getSigners().stream()
                .map(User::getId)  // Convertir en IDs
                .collect(Collectors.toSet());  // Utilisation de Collectors.toSet()
        this.signedByIds = documentSign.getSignedBy().stream()
                .map(User::getId)  // Convertir en IDs
                .collect(Collectors.toSet());  // Utilisation de Collectors.toSet()
        this.status = documentSign.getStatus();
        this.createdAt = documentSign.getCreatedAt();
        this.updatedAt = documentSign.getUpdatedAt();
        this.signedAt = documentSign.getSignedAt();
    }

    // Constructeur avec Long et String (si vous devez passer une chaîne de caractère pour le statut)
    public DocumentSignDTO(Long id, String status) {
        this.id = id;
        this.status = DocumentSign.DocumentSignStatus.valueOf(status);  // Conversion de String à DocumentSignStatus
    }

    // ---------- Getters & Setters ----------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public String getDocumentName() {
        return documentName;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    public Set<Long> getSignerIds() {
        return signerIds;
    }

    public void setSignerIds(Set<Long> signerIds) {
        this.signerIds = signerIds;
    }

    public Set<Long> getSignedByIds() {
        return signedByIds;
    }

    public void setSignedByIds(Set<Long> signedByIds) {
        this.signedByIds = signedByIds;
    }

    public DocumentSignStatus getStatus() {
        return status;
    }

    public void setStatus(DocumentSignStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getSignedAt() {
        return signedAt;
    }

    public void setSignedAt(LocalDateTime signedAt) {
        this.signedAt = signedAt;
    }
}
