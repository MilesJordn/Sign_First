package com.sign.sign.controller;

import com.sign.sign.dto.DocumentAuthResponse;
import com.sign.sign.service.DocumentAuthService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/document")
public class DocumentAuthController {

    private final DocumentAuthService documentAuthService;

    public DocumentAuthController(DocumentAuthService documentAuthService) {
        this.documentAuthService = documentAuthService;
    }

    @PostMapping("/authenticate")
    public DocumentAuthResponse authenticate(
            @RequestParam("file") MultipartFile file,
            @RequestParam("fileName") String fileName,
            @RequestParam("signatureHash") String signatureHash,
            @RequestParam("metadata") String metadata,
            HttpServletRequest request
    ) throws Exception {

        String usernameOrIp = request.getRemoteAddr(); // ou récupérer l'utilisateur si login
        return documentAuthService.authenticateDocument(
                fileName,
                file.getBytes(),
                signatureHash,
                metadata,
                usernameOrIp
        );
    }
}
