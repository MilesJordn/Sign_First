package com.sign.sign.service.ai;

import com.sign.sign.dto.SignatureAIResult;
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
public class SignatureAIService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${ai.signature.url:http://localhost:5001/api/ai/signature/verify}")
    private String signatureAIUrl;

    public SignatureAIResult verifySignature(MultipartFile file, Long userId) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        // Convert file into resource
        ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename();
            }
        };

        // Prepare request body
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("signatureFile", fileResource);
        body.add("userId", userId.toString());

        HttpEntity<MultiValueMap<String, Object>> requestEntity =
                new HttpEntity<>(body, headers);

        ResponseEntity<SignatureAIResult> response =
                restTemplate.postForEntity(signatureAIUrl, requestEntity, SignatureAIResult.class);

        return response.getBody();
    }
}
