// src/main/java/com/sign/sign/entity/DocumentVerificationLog.java
package com.sign.sign.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "document_verification_logs")
public class DocumentVerificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String requesterEmail;  // email du demandeur (si connecté)
    private String hashChecked;     // hash vérifié
    private boolean success;        // success/fail
    private String reason;          // même valeurs que DTO
    private Long matchedDocumentId; // null si NO_MATCH

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public DocumentVerificationLog() {}

    public DocumentVerificationLog(String requesterEmail, String hashChecked, boolean success, String reason, Long matchedDocumentId) {
        this.requesterEmail = requesterEmail;
        this.hashChecked = hashChecked;
        this.success = success;
        this.reason = reason;
        this.matchedDocumentId = matchedDocumentId;
        this.createdAt = Instant.now();
    }

    // Getters/Setters omis pour concision
}
