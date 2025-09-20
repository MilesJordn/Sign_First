package com.sign.sign.controller;

import com.sign.sign.dto.DocumentSignDTO;
import com.sign.sign.entity.Document;
import com.sign.sign.service.DocumentSignService;
import com.sign.sign.util.JwtUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/document-sign")
public class DocumentSignController {

    private final DocumentSignService documentSignService;
    private final JwtUtils jwtUtils;

    public DocumentSignController(DocumentSignService documentSignService, JwtUtils jwtUtils) {
        this.documentSignService = documentSignService;
        this.jwtUtils = jwtUtils;
    }

    // Helper to get the email of the user from the JWT token in the request
    private String getEmailFromRequest(HttpServletRequest request) {
        String token = jwtUtils.getTokenFromRequest(request);
        if (token == null || token.isEmpty()) {
            throw new IllegalStateException("Token manquant");
        }
        return jwtUtils.getEmailFromJwtToken(token);
    }

    // Upload a document and create a signing process
    @PostMapping("/upload")
    public ResponseEntity<?> uploadDocument(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);  // Get the email from JWT token
            Document document = documentSignService.uploadDocument(file, email);
            return ResponseEntity.status(201).body(Map.of("documentId", document.getId()));
        } catch (IllegalStateException | IOException e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur lors de l'upload : " + e.getMessage()));
        }
    }

    // Select signers for a specific document
    @PostMapping("/{documentId}/select-signers")
    public ResponseEntity<?> selectSigners(@PathVariable Long documentId, @RequestBody Set<Long> signerIds)
    {
        try {
            documentSignService.selectSigners(documentId, signerIds);
            return ResponseEntity.ok(Map.of("message", "Signataires ajoutés avec succès"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(400).body(Map.of("error", "Erreur lors de la sélection des signataires : " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur serveur : " + e.getMessage()));
        }
    }

    // Sign a document by the user
    @PostMapping("/{documentId}/sign")
    public ResponseEntity<?> signDocument(@PathVariable Long documentId, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);  // Get the email from JWT token
            DocumentSignDTO documentSignDTO = documentSignService.signDocument(documentId, email);
            return ResponseEntity.ok(Map.of("message", "Document signé", "signedDocumentId", documentSignDTO.getId()));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.status(400).body(Map.of("error", "Erreur lors de la signature : " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur serveur : " + e.getMessage()));
        }
    }

    // Get the status of the document signing process
    @GetMapping("/{documentId}/status")
    public ResponseEntity<?> getDocumentSignStatus(@PathVariable Long documentId) {
        try {
            Map<String, Object> status = documentSignService.getDocumentStatus(documentId);
            return ResponseEntity.ok(status);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(404).body(Map.of("error", "Document non trouvé : " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur serveur lors de la récupération de l'état du document : " + e.getMessage()));
        }
    }

    // Download the signed document
    @GetMapping("/{documentId}/download")
    public ResponseEntity<?> downloadSignedDocument(@PathVariable Long documentId, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);  // Get the email from JWT token
            Document document = documentSignService.getSignedDocument(documentId);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + document.getFileName() + "\"")
                    .body(document.getFileContent());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(404).body(Map.of("error", "Document non trouvé : " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur lors du téléchargement du document : " + e.getMessage()));
        }
    }

    // Get the list of all documents that are awaiting signature by the current user
    @GetMapping("/user")
    public ResponseEntity<?> getUserDocuments(HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);  // Get the email from JWT token
            List<DocumentSignDTO> documents = documentSignService.getUserDocuments(email);
            return ResponseEntity.ok(documents);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Erreur lors de la récupération des documents de l'utilisateur : " + e.getMessage()));
        }
    }
}
