package com.sign.sign.controller;

import com.sign.sign.dto.DocumentAIResult;
import com.sign.sign.service.ai.DocumentAIService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents/ai")
@RequiredArgsConstructor
public class DocumentAIController {

    private final DocumentAIService documentAIService;

    @PostMapping("/analyze")
    public DocumentAIResult analyze(@RequestParam("file") MultipartFile file) throws Exception {
        return documentAIService.analyzeDocument(file);
    }
}
