package com.sign.sign.controller;

import com.sign.sign.dto.SignatureAIResult;
import com.sign.sign.dto.SignatureDTO;
import com.sign.sign.dto.SignatureVerificationResult;
import com.sign.sign.entity.Document;
import com.sign.sign.entity.Signature;
import com.sign.sign.entity.User;
import com.sign.sign.exception.SignatureNotFoundException;
import com.sign.sign.repository.DocumentRepository;
import com.sign.sign.repository.SignatureRepository;
import com.sign.sign.repository.UserRepository;
import com.sign.sign.service.SignatureService;
import com.sign.sign.service.ai.SignatureAIService;
import com.sign.sign.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/signatures")
@RequiredArgsConstructor
public class SignatureController {

    private final SignatureService signatureService;
    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final SignatureRepository signatureRepository;
    private final SignatureAIService signatureAIService;

    // -----------------------------
    // Helpers
    // -----------------------------
    private String getEmailFromRequest(HttpServletRequest request) {
        Object fromFilter = request.getAttribute("jwtEmail");
        if (fromFilter instanceof String s && StringUtils.hasText(s)) {
            return s;
        }
        String token = jwtUtils.getTokenFromRequest(request);
        if (!StringUtils.hasText(token)) {
            throw new IllegalStateException("Jeton d'authentification manquant");
        }
        jwtUtils.validateJwtToken(token);
        String email = jwtUtils.getEmailFromJwtToken(token);
        if (!StringUtils.hasText(email)) {
            throw new IllegalStateException("Email introuvable dans le token");
        }
        return email;
    }

    private User getUserOrThrow(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Utilisateur introuvable pour l'email: " + email));
    }

    private String saveBase64PngToUploads(String dataUrl) throws Exception {
        String[] parts = dataUrl.split(",", 2);
        if (parts.length != 2) throw new IllegalArgumentException("Base64 invalide");

        byte[] imageBytes = Base64.getDecoder().decode(parts[1]);
        String fileName = "signature_" + System.currentTimeMillis() + ".png";

        Path uploadDir = Paths.get("uploads/signatures");
        Files.createDirectories(uploadDir);

        Path filePath = uploadDir.resolve(fileName);
        Files.write(filePath, imageBytes);

        return "/uploads/signatures/" + fileName;
    }

    // -----------------------------
    // Endpoints
    // -----------------------------

    /** Créer une signature (upload ou dessin en Base64) */
    @PostMapping
    public ResponseEntity<?> createSignature(@RequestBody SignatureDTO signatureDTO, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            User user = getUserOrThrow(email);

            if (!StringUtils.hasText(signatureDTO.getName())) {
                return ResponseEntity.badRequest().body("Le nom de la signature est obligatoire");
            }
            String imageUrl = signatureDTO.getImageUrl();
            if (!StringUtils.hasText(imageUrl)) {
                return ResponseEntity.badRequest().body("L'image de la signature est obligatoire");
            }

            if (imageUrl.startsWith("data:image")) {
                try {
                    imageUrl = saveBase64PngToUploads(imageUrl);
                } catch (Exception e) {
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body("Erreur lors de l'enregistrement de l'image (base64)");
                }
            }

            Signature signature = new Signature(signatureDTO.getName().trim(), imageUrl.trim(), email, user);
            Signature saved = signatureService.createSignature(signature);

            SignatureDTO response = new SignatureDTO(saved.getId(), saved.getName(), saved.getImageUrl());
            return ResponseEntity.created(URI.create("/api/signatures/" + saved.getId())).body(response);

        } catch (IllegalStateException ise) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ise.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur interne lors de la création de la signature : " + e.getMessage());
        }
    }

    /** Demande de signatures sur un document et imposition du message */
    @PostMapping("/request")
    public ResponseEntity<?> requestSignatures(
            @RequestParam Long documentId,
            @RequestParam List<Long> signatureIds,
            @RequestParam(defaultValue = "false") boolean sequential,
            HttpServletRequest request
    ) {
        try {
            String email = getEmailFromRequest(request);
            User requester = getUserOrThrow(email);

            Document document = documentRepository.findById(documentId)
                    .orElseThrow(() -> new IllegalStateException("Document introuvable : " + documentId));

            List<Signature> signatures = signatureIds.stream()
                    .map(signatureService::getSignatureById)
                    .collect(Collectors.toList());

            signatureService.requestSignatures(document, signatures, requester, sequential);

            return ResponseEntity.ok("Demandes de signature envoyées et message imposé sur le document");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur lors de la demande de signatures : " + e.getMessage());
        }
    }

    /** Vérifier une signature avec l'IA */
   @PostMapping("/verify")
public ResponseEntity<?> verifySignature(
 @RequestParam("userId") Long userId,    
 @RequestParam("file") MultipartFile file,
                                         HttpServletRequest request) {
    try {
        String email = getEmailFromRequest(request);
        User caller = getUserOrThrow(email);

        // ✅ call with userId
        SignatureAIResult aiResult = signatureAIService.verifySignature(file, caller.getId());

        return ResponseEntity.ok(Map.of(
                "match", aiResult.isMatch(),
                "confidence", aiResult.getConfidence()
        ));

    } catch (Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Erreur lors de la vérification de signature", "detail", e.getMessage()));
    }
}


    /** Supprimer une signature */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSignature(@PathVariable Long id, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            Signature sig = signatureService.getSignatureById(id);
            if (!Objects.equals(email, sig.getEmail())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Vous ne pouvez pas supprimer une signature qui ne vous appartient pas");
            }
            signatureService.deleteSignature(id);
            return ResponseEntity.ok("Signature supprimée avec succès");
        } catch (SignatureNotFoundException snfe) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(snfe.getMessage());
        } catch (IllegalStateException ise) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ise.getMessage());
        }
    }

    /** Mettre à jour une signature */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateSignature(@PathVariable Long id,
                                             @RequestBody SignatureDTO signatureDTO,
                                             HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            Signature existing = signatureService.getSignatureById(id);
            if (!Objects.equals(email, existing.getEmail())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Vous ne pouvez pas modifier une signature qui ne vous appartient pas");
            }

            if (StringUtils.hasText(signatureDTO.getName())) {
                existing.setName(signatureDTO.getName().trim());
            }
            if (StringUtils.hasText(signatureDTO.getImageUrl())) {
                String imageUrl = signatureDTO.getImageUrl().trim();
                if (imageUrl.startsWith("data:image")) {
                    try {
                        imageUrl = saveBase64PngToUploads(imageUrl);
                    } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body("Erreur lors de l'enregistrement de la nouvelle image (base64)");
                    }
                }
                existing.setImageUrl(imageUrl);
            }

            Signature updated = signatureService.updateSignature(id, existing);
            return ResponseEntity.ok(new SignatureDTO(updated.getId(), updated.getName(), updated.getImageUrl()));

        } catch (SignatureNotFoundException snfe) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(snfe.getMessage());
        } catch (IllegalStateException ise) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ise.getMessage());
        }
    }

    /** Obtenir toutes les signatures de l'utilisateur connecté */
    @GetMapping
    public ResponseEntity<?> getAllSignatures(HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            List<SignatureDTO> signatures = signatureService.getAllSignaturesByEmail(email).stream()
                    .map(sig -> new SignatureDTO(sig.getId(), sig.getName(), sig.getImageUrl()))
                    .collect(Collectors.toList());
            return ResponseEntity.ok(signatures);
        } catch (IllegalStateException ise) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ise.getMessage());
        }
    }

    /** Obtenir une signature par ID */
    @GetMapping("/{id}")
    public ResponseEntity<?> getSignature(@PathVariable Long id, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            Signature sig = signatureService.getSignatureById(id);
            if (!Objects.equals(email, sig.getEmail())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Accès refusé à cette signature");
            }
            return ResponseEntity.ok(new SignatureDTO(sig.getId(), sig.getName(), sig.getImageUrl()));
        } catch (SignatureNotFoundException snfe) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(snfe.getMessage());
        } catch (IllegalStateException ise) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ise.getMessage());
        }
    }

    /** Obtenir une signature par nom */
    @GetMapping("/name/{name}")
    public ResponseEntity<?> getSignatureByName(@PathVariable String name, HttpServletRequest request) {
        try {
            String email = getEmailFromRequest(request);
            Signature sig = signatureService.findByName(name);
            if (!Objects.equals(email, sig.getEmail())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Accès refusé à cette signature");
            }
            return ResponseEntity.ok(new SignatureDTO(sig.getId(), sig.getName(), sig.getImageUrl()));
        } catch (SignatureNotFoundException snfe) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(snfe.getMessage());
        } catch (IllegalStateException ise) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ise.getMessage());
        }
    }
}