package com.sign.sign.dto;

import java.time.Instant;

public class DocumentVerificationResult {
    private boolean success;               // true si authentification OK
    private String reason;                 // "MATCH_FOUND", "NO_MATCH", "INVALID_INPUT", "INVALID_HASH_FORMAT", "FILE_TOO_LARGE", "UNSUPPORTED_TYPE", "INVALID_PKI_CERT", "ERROR", "NON_AUTORISE"
    private Long matchedDocumentId;        // id du document si trouvé
    private String hash;                   // hash vérifié
    private String fileName;               // nom du fichier fourni (si multipart)
    private Long fileSize;                 // taille fichier (octets)
    private Instant verifiedAt;            // horodatage
    private Boolean pkiValid;              // true si le certificat PKI est valide
    private String message;                // message descriptif en français

    public DocumentVerificationResult() {}

    public DocumentVerificationResult(boolean success, String reason, Long matchedDocumentId, String hash,
                                      String fileName, Long fileSize, Instant verifiedAt) {
        this.success = success;
        this.reason = reason;
        this.matchedDocumentId = matchedDocumentId;
        this.hash = hash;
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.verifiedAt = verifiedAt;
        this.pkiValid = null;   // par défaut inconnu
        this.message = null;    // par défaut vide
    }

    // ---------- Getters & Setters ----------

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Long getMatchedDocumentId() { return matchedDocumentId; }
    public void setMatchedDocumentId(Long matchedDocumentId) { this.matchedDocumentId = matchedDocumentId; }

    public String getHash() { return hash; }
    public void setHash(String hash) { this.hash = hash; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public Instant getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }

    public Boolean getPkiValid() { return pkiValid; }
    public void setPkiValid(Boolean pkiValid) { this.pkiValid = pkiValid; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
