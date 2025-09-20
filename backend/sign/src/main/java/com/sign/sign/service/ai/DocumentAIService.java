package com.sign.sign.service.ai;

import com.sign.sign.dto.DocumentAIResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class DocumentAIService {

    private final RestTemplate restTemplate;

    @Value("${ai.document.url:http://localhost:5002/api/ai/document/analyze}")
    private String documentAIUrl;

    public DocumentAIResult analyzeDocument(MultipartFile file) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        // Wrap file
        ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename();
            }
        };

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource); // ⚠️ check param name expected by AI API

        HttpEntity<MultiValueMap<String, Object>> requestEntity =
                new HttpEntity<>(body, headers);

        ResponseEntity<DocumentAIResult> response =
                restTemplate.postForEntity(documentAIUrl, requestEntity, DocumentAIResult.class);

        return response.getBody() != null ? response.getBody() : new DocumentAIResult();
    }
}
