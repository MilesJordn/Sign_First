// src/main/java/com/sign/sign/repository/DocumentVerificationLogRepository.java
package com.sign.sign.repository;

import com.sign.sign.entity.DocumentVerificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentVerificationLogRepository extends JpaRepository<DocumentVerificationLog, Long> {}
