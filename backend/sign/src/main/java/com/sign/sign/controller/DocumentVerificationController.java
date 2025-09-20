package com.sign.sign.controller;

import com.sign.sign.dto.DocumentVerificationResult;
import com.sign.sign.entity.User;
import com.sign.sign.repository.UserRepository;
import com.sign.sign.service.DocumentVerificationService;
import com.sign.sign.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentVerificationController {

    private static final Logger log = LoggerFactory.getLogger(DocumentVerificationController.class);

    private final DocumentVerificationService verificationService;
    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;

    public DocumentVerificationController(DocumentVerificationService verificationService,
                                          JwtUtils jwtUtils,
                                          UserRepository userRepository) {
        this.verificationService = verificationService;
        this.jwtUtils = jwtUtils;
        this.userRepository = userRepository;
    }

    // ---------------- Helper pour récupérer l'utilisateur courant ----------------
    private User currentUserOrNull(HttpServletRequest request) {
        String token = jwtUtils.getTokenFromRequest(request);
        if (!StringUtils.hasText(token)) return null;
        try {
            String email = jwtUtils.getEmailFromJwtToken(token);
            return userRepository.findByEmail(email).orElse(null);
        } catch (Exception e) {
            log.debug("Token invalide / parse KO: {}", e.getMessage());
            return null;
        }
    }

    /**
     * POST /api/documents/verify
     * Vérifie un document via fichier ou hash, et valide le certificat PKI (obligatoire).
     * Paramètres:
     * - file (multipart/form-data, optionnel)
     * - hash (optionnel, SHA-256 hex 64 caractères)
     * - restrictToOwner=true|false (défaut: true)
     * - checkPKICert=true|false (défaut: true maintenant obligatoire)
     */
    @PostMapping(
            value = "/verify",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<DocumentVerificationResult> verify(
            @RequestPart(name = "file", required = false) MultipartFile file,
            @RequestParam(name = "hash", required = false) String hash,
            @RequestParam(name = "restrictToOwner", defaultValue = "true") boolean restrictToOwner,
            @RequestParam(name = "checkPKICert", defaultValue = "true") boolean checkPKICert, // obligatoire
            HttpServletRequest request
    ) {

        User requester = currentUserOrNull(request);

        // 1️⃣ Validation des paramètres d'entrée
        if (file == null && !StringUtils.hasText(hash)) {
            return ResponseEntity.badRequest().body(
                    new DocumentVerificationResult(false,
                            "Aucun fichier ni hash fourni",
                            null, null, null, null, null)
            );
        }

        // 2️⃣ Vérification principale (hash / existence / type / taille / certificat PKI)
        // PKI est obligatoire ici
        DocumentVerificationResult result =
                verificationService.verify(file, hash, requester, restrictToOwner, checkPKICert);

        // 3️⃣ La PKI est obligatoire, si invalide => document non authentique
        if (Boolean.FALSE.equals(result.getPkiValid())) {
            result.setSuccess(false);
            result.setReason("INVALID_PKI_CERT");
            result.setMessage("Le certificat PKI est invalide. Le document n’est pas authentique.");
        }

        // 4️⃣ Détermination du status HTTP
        HttpStatus status = result.isSuccess() ? HttpStatus.OK
                : switch (result.getReason()) {
            case "Aucun fichier ni hash fourni",
                 "Format de hash invalide (doit être SHA-256 hex 64 caractères)",
                 "Le fichier est trop volumineux (max 20 Mo)",
                 "Type de fichier non supporté",
                 "INVALID_PKI_CERT" -> HttpStatus.BAD_REQUEST;
            case "Aucun document correspondant trouvé" -> HttpStatus.NOT_FOUND;
            case "NON_AUTORISE" -> HttpStatus.UNAUTHORIZED;
            case "ERREUR" -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.OK;
        };

        return ResponseEntity.status(status).body(result);
    }
}
