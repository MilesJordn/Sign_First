package com.sign.sign.service.ai;

import com.sign.sign.dto.SearchResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SemanticSearchAIService {

    private final RestTemplate restTemplate;

    @Value("${ai.search.url:http://localhost:5005/api/ai/search}")
    private String searchAIUrl;

    public SearchResult semanticSearch(String query) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> body = new HashMap<>();
        body.put("query", query);

        HttpEntity<Map<String, String>> requestEntity = new HttpEntity<>(body, headers);

        ResponseEntity<SearchResult> response =
                restTemplate.postForEntity(searchAIUrl, requestEntity, SearchResult.class);

        return response.getBody() != null ? response.getBody() : new SearchResult();
    }
}
