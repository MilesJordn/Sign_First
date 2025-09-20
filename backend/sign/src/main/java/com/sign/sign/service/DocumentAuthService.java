package com.sign.sign.service;

import com.sign.sign.entity.Document;
import com.sign.sign.entity.DocumentAudit;
import com.sign.sign.repository.DocumentRepository;
import com.sign.sign.repository.DocumentAuditRepository;
import com.sign.sign.exception.*;
import com.sign.sign.dto.DocumentAuthResponse;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.MessageDigest;
import java.time.LocalDateTime;

@Service
public class DocumentAuthService {

    private final DocumentRepository documentRepository;
    private final DocumentAuditRepository auditRepository;
    private static final Logger logger = LoggerFactory.getLogger(DocumentAuthService.class);

    public DocumentAuthService(DocumentRepository documentRepository,
                               DocumentAuditRepository auditRepository) {
        this.documentRepository = documentRepository;
        this.auditRepository = auditRepository;
    }

    public DocumentAuthResponse authenticateDocument(String fileName, byte[] uploadedFile,
                                                     String uploadedSignatureHash,
                                                     String uploadedMetadata,
                                                     String usernameOrIp) {

        DocumentAuthResponse response;

        try {
            logger.info("Authenticating document: {} for {}", fileName, usernameOrIp);

            Document dbDocument = documentRepository.findByFileName(fileName)
                    .orElseThrow(() -> new DocumentNotFoundException("Document not found in database"));

            if (!dbDocument.getSignatureHash().equals(uploadedSignatureHash)) {
                throw new SignatureMismatchException("Signature mismatch");
            }

            if (!dbDocument.getMetadata().equals(uploadedMetadata)) {
                throw new MetadataMismatchException("Metadata mismatch");
            }

            String uploadedFileHash = hashBytes(uploadedFile);
            String dbFileHash = hashBytes(dbDocument.getFileContent());
            if (!uploadedFileHash.equals(dbFileHash)) {
                throw new FileContentMismatchException("Document content mismatch");
            }

            response = new DocumentAuthResponse(true, "Document authenticated successfully");
            logger.info("Authentication SUCCESS for document: {} user/ip: {}", fileName, usernameOrIp);

        } catch (DocumentNotFoundException | SignatureMismatchException |
                 MetadataMismatchException | FileContentMismatchException e) {

            response = new DocumentAuthResponse(false, e.getMessage());
            logger.warn("Authentication FAILED for document: {} user/ip: {} message: {}",
                    fileName, usernameOrIp, e.getMessage());

        } catch (Exception e) {
            response = new DocumentAuthResponse(false, "Unknown error: " + e.getMessage());
            logger.error("Authentication ERROR for document: {} user/ip: {} message: {}",
                    fileName, usernameOrIp, e.getMessage(), e);
        }

        // Audit log
        try {
            DocumentAudit audit = new DocumentAudit();
            audit.setFileName(fileName);
            audit.setUsernameOrIp(usernameOrIp);
            audit.setTimestamp(LocalDateTime.now());
            audit.setSuccess(response.isAuthenticated());
            audit.setMessage(response.getMessage());
            auditRepository.save(audit);
        } catch (Exception e) {
            logger.error("Failed to save audit log for document: {} user/ip: {} error: {}",
                    fileName, usernameOrIp, e.getMessage(), e);
        }

        return response;
    }

    private String hashBytes(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(data);
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            hexString.append(String.format("%02x", b));
        }
        return hexString.toString();
    }
}
