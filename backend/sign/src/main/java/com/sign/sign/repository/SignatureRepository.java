package com.sign.sign.repository;

import com.sign.sign.entity.Signature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SignatureRepository extends JpaRepository<Signature, Long> {

    List<Signature> findByEmail(String email);

    Optional<Signature> findByName(String name);

    Optional<Signature> findByNameAndEmail(String name, String email);
    List<Signature> findByUserId(Long userId);
}
