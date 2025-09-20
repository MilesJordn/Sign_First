package com.sign.sign.controller;

import com.sign.sign.entity.Document;
import com.sign.sign.service.NotificationService;
import com.sign.sign.service.DocumentSignService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final DocumentSignService documentSignService;

    @Autowired
    public NotificationController(NotificationService notificationService, DocumentSignService documentSignService) {
        this.notificationService = notificationService;
        this.documentSignService = documentSignService;
    }

    /**
     * Endpoint to send notification to signers when a document is uploaded and ready to be signed.
     * @param documentId The document ID to trigger the notification.
     * @return ResponseEntity
     */
    @PostMapping("/document-uploaded/{documentId}")
    public ResponseEntity<?> sendDocumentUploadedNotification(@PathVariable Long documentId) {
        try {
            Document document = documentSignService.getSignedDocument(documentId);
            notificationService.sendDocumentUploadedNotification(document);  // Send notification
            return ResponseEntity.ok("Notification sent successfully to signers.");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error sending notification: " + e.getMessage());
        }
    }

    /**
     * Endpoint to send notification to signers when a document is signed.
     * @param documentId The document ID to trigger the notification.
     * @return ResponseEntity
     */
    @PostMapping("/document-signed/{documentId}")
    public ResponseEntity<?> sendDocumentSignedNotification(@PathVariable Long documentId) {
        try {
            Document document = documentSignService.getSignedDocument(documentId);
            notificationService.sendDocumentSignedNotification(document);  // Send notification
            return ResponseEntity.ok("Notification sent successfully to signers.");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error sending notification: " + e.getMessage());
        }
    }

    /**
     * Endpoint to send a custom notification to a specific signer.
     * @param documentId The document ID to trigger the notification.
     * @param signerEmail The email of the signer to notify.
     * @return ResponseEntity
     */
    @PostMapping("/notify-signer/{documentId}")
    public ResponseEntity<?> sendNotificationToSigner(@PathVariable Long documentId, @RequestParam String signerEmail) {
        try {
            Document document = documentSignService.getSignedDocument(documentId);
            notificationService.sendNotificationToSigner(document, signerEmail);  // Send notification to specific signer
            return ResponseEntity.ok("Notification sent successfully to signer.");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error sending notification: " + e.getMessage());
        }
    }
}
