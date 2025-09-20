package com.sign.sign.repository;

import com.sign.sign.entity.DocumentSign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DocumentSignRepository extends JpaRepository<DocumentSign, Long> {

    // Rechercher un DocumentSign par ID
    Optional<DocumentSign> findById(Long id);

    // Rechercher un DocumentSign par le document ID (optionnel)
    Optional<DocumentSign> findByDocumentId(Long documentId);
}
