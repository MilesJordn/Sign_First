package com.sign.sign.service;

import com.sign.sign.entity.Document;
import com.sign.sign.entity.DocumentSign;
import com.sign.sign.entity.User;
import com.sign.sign.repository.DocumentRepository;
import com.sign.sign.repository.DocumentSignRepository;
import com.sign.sign.repository.UserRepository;
import com.sign.sign.dto.DocumentSignDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.HashSet;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


@Service
public class DocumentSignService {

    private final DocumentRepository documentRepository;
    private final DocumentSignRepository documentSignRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public DocumentSignService(DocumentRepository documentRepository, DocumentSignRepository documentSignRepository,
                               UserRepository userRepository, NotificationService notificationService) {
        this.documentRepository = documentRepository;
        this.documentSignRepository = documentSignRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    /**
     * Upload a document and create a signing process
     * @param file: The file to upload
     * @param email: The email of the user uploading the document
     * @return The uploaded document
     * @throws IOException
     */
    @Transactional
    public Document uploadDocument(MultipartFile file, String email) throws IOException {
        // Verify the user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        // Create the document
        Document doc = new Document();
        doc.setFileName(file.getOriginalFilename());
        doc.setFileContent(file.getBytes());
        doc.setContentType(file.getContentType());
        doc.setStatus("Uploaded");  // Initial status
        doc.setUploadedAt(LocalDateTime.now());
        doc.setUser(user);

        // Save the document
        Document savedDoc = documentRepository.save(doc);

        // Create the signing process for the document
        DocumentSign documentSign = new DocumentSign();
        documentSign.setDocument(savedDoc);
        documentSign.setStatus(DocumentSign.DocumentSignStatus.PENDING);  // Initial status for signing
        documentSign.setSigners(new HashSet<>());  // Empty signers list initially

        // Save the signing process
        documentSignRepository.save(documentSign);

        // Link the document to the signing process
        savedDoc.setDocumentSign(documentSign);

        // Send notifications to signers (if needed)
        notificationService.sendNotificationToSigners(savedDoc);

        return documentRepository.save(savedDoc);  // Update the document with the signing process
    }

    /**
     * Select signers for a document
     * @param documentId: The document ID
     * @param signerIds: List of user IDs (signers)
     */
    @Transactional
    public void selectSigners(Long documentId, Set<Long> signerIds) {
        // Retrieve the document and the signing process
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException("Document not found"));

        DocumentSign documentSign = document.getDocumentSign();
        if (documentSign == null) {
            throw new IllegalStateException("Signing process not found for this document");
        }

        // Select signers (retrieve users)
        Set<User> signers = new HashSet<>(userRepository.findAllById(signerIds));

        // Associate the signers with the process
        documentSign.setSigners(signers);
        documentSign.setStatus(DocumentSign.DocumentSignStatus.PENDING);  // Ensure status is "pending"
        documentSignRepository.save(documentSign);

        // Notify the signers
        notificationService.sendNotificationToSigners(document);
    }

    /**
     * Sign a document
     * @param documentId: The document ID
     * @param email: The email of the user signing the document
     * @return The signed document
     */
    @Transactional
    public DocumentSignDTO signDocument(Long documentId, String email) {
        // Retrieve the document and the signing process
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException("Document not found"));

        DocumentSign documentSign = document.getDocumentSign();
        if (documentSign == null) {
            throw new IllegalStateException("Signing process not found for this document");
        }

        // Check if the user is a signer
        User signer = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        if (!documentSign.getSigners().contains(signer)) {
            throw new IllegalStateException("The user is not authorized to sign this document");
        }

        // Mark the document as signed
        documentSign.getSignedBy().add(signer);  // Add the user to the list of signers
        documentSign.setStatus(DocumentSign.DocumentSignStatus.SIGNED);
        documentSign.setSignedAt(LocalDateTime.now());
        documentSignRepository.save(documentSign);

        // Notify the user and other signers
        notificationService.sendNotificationToSigners(document);

        // Return a DTO of DocumentSign
        DocumentSignDTO dto = new DocumentSignDTO(documentSign);
        return dto;
    }

    /**
     * Get a signed document
     * @param documentId: The document ID
     * @return The signed document
     */
    @Transactional
    public Document getSignedDocument(Long documentId) {
        return documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException("Document not found"));
    }

    /**
     * Get the status of the signing process
     * @param documentId: The document ID
     * @return The document status and signers
     */
    @Transactional
    public Map<String, Object> getDocumentStatus(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalStateException("Document not found"));

        DocumentSign documentSign = document.getDocumentSign();
        if (documentSign == null) {
            throw new IllegalStateException("Signing process not found for this document");
        }

        // Return the status of the signing process
        return Map.of(
                "status", documentSign.getStatus(),
                "signers", documentSign.getSigners(),
                "signedBy", documentSign.getSignedBy()
        );
    }

    /**
     * Get the user's documents
     * @param email: The user's email
     * @return List of signed or pending documents for the user
     */
    @Transactional
    public List<DocumentSignDTO> getUserDocuments(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        // Retrieve the user's documents with their statuses
        List<Document> documents = documentRepository.findAllByUser(user);
        return documents.stream()
                .map(doc -> new DocumentSignDTO(doc.getDocumentSign()))
                .collect(Collectors.toList());
    }
}
