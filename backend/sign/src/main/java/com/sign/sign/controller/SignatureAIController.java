package com.sign.sign.controller;

import com.sign.sign.dto.SignatureAIResult;
import com.sign.sign.service.ai.SignatureAIService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/signatures/ai")
@RequiredArgsConstructor
public class SignatureAIController {

    private final SignatureAIService signatureAIService;

    @PostMapping("/verify/{id}")
    public ResponseEntity<?> verifySignature(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {

        try {
            SignatureAIResult result = signatureAIService.verifySignature(file, id);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error verifying signature: " + e.getMessage());
        }
    }
}
