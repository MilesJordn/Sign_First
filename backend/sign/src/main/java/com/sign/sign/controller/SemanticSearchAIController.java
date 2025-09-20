package com.sign.sign.controller;

import com.sign.sign.dto.SearchResult;
import com.sign.sign.service.ai.SemanticSearchAIService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/search/ai")
@RequiredArgsConstructor
public class SemanticSearchAIController {

    private final SemanticSearchAIService semanticSearchAIService;

    @PostMapping
    public SearchResult search(@RequestParam String query) {
        return semanticSearchAIService.semanticSearch(query);
    }
}
