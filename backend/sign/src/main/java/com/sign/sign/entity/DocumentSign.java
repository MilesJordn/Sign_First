package com.sign.sign.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "document_signs")
public class DocumentSign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;  // Le document à signer

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "document_signers",
            joinColumns = @JoinColumn(name = "document_sign_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private Set<User> signers = new HashSet<>();  // Utilisateurs qui doivent signer le document

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "document_signed_users",
            joinColumns = @JoinColumn(name = "document_sign_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private Set<User> signedBy = new HashSet<>();  // Utilisateurs ayant signé le document

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentSignStatus status = DocumentSignStatus.PENDING; // Statut du processus de signature (PENDING, SIGNED, COMPLETED)

    @Column
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    // Date de la dernière signature (optionnelle)
    @Column
    private LocalDateTime signedAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
    }

    // ---------- Getters & Setters ----------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Document getDocument() {
        return document;
    }

    public void setDocument(Document document) {
        this.document = document;
    }

    public Set<User> getSigners() {
        return signers;
    }

    public void setSigners(Set<User> signers) {
        this.signers = signers;
    }

    public Set<User> getSignedBy() {
        return signedBy;
    }

    public void setSignedBy(Set<User> signedBy) {
        this.signedBy = signedBy;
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

    // Enum pour les statuts de signature
    public enum DocumentSignStatus {
        PENDING, SIGNED, COMPLETED
    }
}
