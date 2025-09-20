package com.sign.sign.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import com.sign.sign.entity.Document;
import com.sign.sign.entity.User;

@Service
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    @Autowired
    public NotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Send notification to signers when a document is uploaded and ready to be signed
     * @param document Document that was uploaded
     */
    public void sendDocumentUploadedNotification(Document document) {
        // Send notification to all signers
        document.getDocumentSign().getSigners().forEach(signer -> {
            sendNotificationToSigner(document, signer);
        });
    }

    /**
     * Send notification to a specific signer
     * @param document Document to be notified about
     * @param signer User to notify
     */
    public void sendNotificationToSigner(Document document, User signer) {
        String destination = "/topic/signers/" + signer.getEmail(); // The client subscribes to this topic
        messagingTemplate.convertAndSend(destination, document);  // Sends the document to the WebSocket
        System.out.println("Notification sent to signer: " + signer.getEmail() + " for document ID: " + document.getId());
    }

    /**
     * Send notification to signers when a document has been signed
     * @param document Document that was signed
     */
    public void sendDocumentSignedNotification(Document document) {
        // Send notification to all signers that the document has been signed
        document.getDocumentSign().getSigners().forEach(signer -> {
            sendNotificationToSigner(document, signer);
        });
    }

    /**
     * Send notification to a specific signer by their email address
     * @param document Document to be notified about
     * @param signerEmail Email of the signer to notify
     */
    public void sendNotificationToSigner(Document document, String signerEmail) {
        // Create the WebSocket destination based on the signer's email
        String destination = "/topic/signers/" + signerEmail;

        // Send the document to the specified signer via WebSocket
        messagingTemplate.convertAndSend(destination, document);

        // Log the notification being sent for debugging purposes
        System.out.println("Notification sent to signer " + signerEmail + " for document ID: " + document.getId());
    }

    public void sendNotificationToSigners(Document savedDoc) {
        // Retrieve all signers for the document
        savedDoc.getDocumentSign().getSigners().forEach(signer -> {
            // Send notification to each signer
            sendNotificationToSigner(savedDoc, signer);
        });
    }

}
