package com.sign.sign.repository;

import com.sign.sign.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    // Trouver un utilisateur par son nom d'utilisateur
    Optional<User> findByUsername(String username);

    // Trouver tous les utilisateurs
    List<User> findAll();


}
