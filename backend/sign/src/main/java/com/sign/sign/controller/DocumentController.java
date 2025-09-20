package com.sign.sign.controller;

import com.sign.sign.dto.DocumentAIResult;
import com.sign.sign.entity.Document;
import com.sign.sign.entity.User;
import com.sign.sign.repository.DocumentRepository;
import com.sign.sign.repository.UserRepository;
import com.sign.sign.service.DocumentService;
import com.sign.sign.service.ai.DocumentAIService;
import com.sign.sign.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final DocumentAIService documentAIService;

    // ---------------- Auth Helpers ----------------
    private String getEmailFromRequest(HttpServletRequest request) {
        String token = jwtUtils.getTokenFromRequest(request);
        if (!StringUtils.hasText(token)) throw new IllegalStateException("Token manquant");
        return jwtUtils.getEmailFromJwtToken(token);
    }

    private User getUserOrThrow(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Utilisateur introuvable: " + email));
    }

    private static boolean isOwnerOrAdmin(User caller, Document doc) {
        boolean isOwner = doc.getUser() != null && doc.getUser().getId().equals(caller.getId());
        boolean isAdmin = caller.getRole() != null && caller.getRole().toUpperCase(Locale.ROOT).contains("ADMIN");
        return isOwner || isAdmin;
    }

    // ================= UPLOAD WITH AI ANALYSIS =================
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam(value = "enableAI", defaultValue = "false") boolean enableAI,
                                    HttpServletRequest request) {
        try {
            // ------------------- Auth -------------------
            String email = getEmailFromRequest(request);
            User caller = getUserOrThrow(email);

            // ------------------- Vérifications -------------------
            if (file == null || file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Aucun fichier fourni"));
            }

            String originalName = file.getOriginalFilename();
            String safeName = StringUtils.hasText(originalName) ? originalName : "upload.bin";

            // Vérifier extension (même liste que service)
            String lower = safeName.toLowerCase(Locale.ROOT);
            if (!(lower.endsWith(".pdf") || lower.endsWith(".png") || lower.endsWith(".jpg") ||
                    lower.endsWith(".jpeg") || lower.endsWith(".docx") || lower.endsWith(".doc"))) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Extension non autorisée"));
            }

            // Vérifier taille
            if (file.getSize() > documentService.getMaxSize()) {
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                        .body(Map.of("error", "Fichier trop volumineux"));
            }

            // ------------------- Création du document -------------------
            Document doc = new Document();
            doc.setUser(caller);
            doc.setFileName(safeName);
            doc.setFileContent(file.getBytes());
            doc.setContentType(file.getContentType());

            // ------------------- AI Analysis (Optional) -------------------
            DocumentAIResult aiResult = null;
            if (enableAI) {
                try {
                    aiResult = documentAIService.analyzeDocument(file);
                    // Set AI analysis results if available
                    if (aiResult != null) {
                        if (aiResult.getText() != null) {
                            doc.setContent(aiResult.getText());
                        }
                        if (aiResult.getSummary() != null) {
                            doc.setSummary(aiResult.getSummary());
                        }
                        if (aiResult.getFraudScore() != null) {
                            doc.setFraudScore(aiResult.getFraudScore());
                        }
                    }
                } catch (Exception aiException) {
                    // Log AI error but continue with document upload
                    System.err.println("AI Analysis failed: " + aiException.getMessage());
                }
            }

            // ------------------- Sauvegarde -------------------
            Document saved = documentService.saveWithCertificate(doc);

            // ------------------- Réponse -------------------
            Map<String, Object> response = Map.of(
                    "id", saved.getId(),
                    "fileName", saved.getFileName(),
                    "status", saved.getStatus(),
                    "message", "Fichier uploadé avec succès"
            );

            // Add AI results to response if available
            if (aiResult != null) {
                response = new java.util.HashMap<>(response);
                response.put("aiAnalysis", Map.of(
                        "summary", aiResult.getSummary() != null ? aiResult.getSummary() : "",
                        "fraudScore", aiResult.getFraudScore() != null ? aiResult.getFraudScore() : 0.0,
                        "hasText", aiResult.getText() != null && !aiResult.getText().isEmpty()
                ));
            }

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Erreur interne", "detail", e.getMessage()));
        }
    }

    // ================= AI ANALYSIS FOR EXISTING DOCUMENT =================
    @PostMapping("/{id}/analyze")
    public ResponseEntity<?> analyzeExistingDocument(@PathVariable Long id, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            User caller = getUserOrThrow(email);

            Document doc = documentService.getByIdOrThrow(id);
            if (!isOwnerOrAdmin(caller, doc)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Accès refusé"));
            }

            // Create MultipartFile from existing document content
            MultipartFile fileFromDoc = new MultipartFile() {
                @Override
                public String getName() { return "file"; }
                @Override
                public String getOriginalFilename() { return doc.getFileName(); }
                @Override
                public String getContentType() { return doc.getContentType(); }
                @Override
                public boolean isEmpty() { return doc.getFileContent() == null || doc.getFileContent().length == 0; }
                @Override
                public long getSize() { return doc.getFileContent() != null ? doc.getFileContent().length : 0; }
                @Override
                public byte[] getBytes() { return doc.getFileContent(); }
                @Override
                public java.io.InputStream getInputStream() { return new java.io.ByteArrayInputStream(doc.getFileContent()); }
                @Override
                public void transferTo(java.io.File dest) throws java.io.IOException, IllegalStateException {
                    throw new UnsupportedOperationException("transferTo not supported");
                }
            };

            // Run AI analysis
            DocumentAIResult aiResult = documentAIService.analyzeDocument(fileFromDoc);
            
            // Update document with AI results
            if (aiResult.getText() != null) {
                doc.setContent(aiResult.getText());
            }
            if (aiResult.getSummary() != null) {
                doc.setSummary(aiResult.getSummary());
            }
            if (aiResult.getFraudScore() != null) {
                doc.setFraudScore(aiResult.getFraudScore());
            }
            
            documentRepository.save(doc);

            return ResponseEntity.ok(Map.of(
                    "message", "Document analyzed successfully",
                    "summary", aiResult.getSummary() != null ? aiResult.getSummary() : "",
                    "fraudScore", aiResult.getFraudScore() != null ? aiResult.getFraudScore() : 0.0,
                    "hasText", aiResult.getText() != null && !aiResult.getText().isEmpty()
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Erreur lors de l'analyse IA", "detail", e.getMessage()));
        }
    }

    // ================= DOWNLOAD =================
    @GetMapping("/download/{id}")
    public ResponseEntity<?> download(@PathVariable Long id, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            User caller = getUserOrThrow(email);

            Document doc = documentService.getByIdOrThrow(id);
            if (!isOwnerOrAdmin(caller, doc)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Accès refusé"));
            }

            String fileName = safeFileName(doc.getFileName());
            ByteArrayResource resource = new ByteArrayResource(doc.getFileContent());
            String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");

            return ResponseEntity.ok()
                    .contentType(guessMediaType(fileName))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + fileName + "\"; filename*=UTF-8''" + encoded)
                    .contentLength(doc.getFileContent().length)
                    .body(resource);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Erreur téléchargement", "detail", e.getMessage()));
        }
    }

    // ================= LIST =================
    @GetMapping
    public ResponseEntity<List<Document>> listAll() {
        List<Document> docs = documentService.findAll();
        return ResponseEntity.ok(docs);
    }

    @GetMapping("/user")
    public ResponseEntity<List<Document>> listMine(HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            User caller = getUserOrThrow(email);
            List<Document> docs = documentService.findAllByUserId(caller.getId());
            return ResponseEntity.ok(docs);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    // ================= DELETE =================
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            User caller = getUserOrThrow(email);
            Document doc = documentService.getByIdOrThrow(id);

            if (!isOwnerOrAdmin(caller, doc)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Vous n'avez pas les droits pour supprimer ce document."));
            }

            documentService.delete(doc.getId());
            return ResponseEntity.noContent().build();

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Erreur interne", "detail", e.getMessage()));
        }
    }

    // ---------------- HELPERS ----------------
    private static String safeFileName(String name) {
        if (!StringUtils.hasText(name)) return "document";
        return name.replaceAll("[\\r\\n\"]", "_");
    }

    private static MediaType guessMediaType(String fileName) {
        String n = (fileName == null ? "" : fileName).toLowerCase(Locale.ROOT);
        if (n.endsWith(".pdf")) return MediaType.APPLICATION_PDF;
        if (n.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return MediaType.IMAGE_JPEG;
        if (n.endsWith(".docx")) return MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}