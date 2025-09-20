package com.sign.sign.repository;

import com.sign.sign.entity.Document;
import com.sign.sign.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    Optional<Document> findByFileName(String fileName);

    Optional<Document> findBySignatureHash(String signatureHash);

    Optional<Document> findBySignatureHashAndUserId(String signatureHash, Long userId);

    Optional<Document> findByIdAndUserId(Long id, Long userId);

    List<Document> findAllByUserId(Long userId);

    List<Document> findAllByUser(User user);
}
