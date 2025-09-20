package com.sign.sign.service;

import com.sign.sign.entity.User;
import com.sign.sign.exception.InvalidCredentialsException;
import com.sign.sign.repository.UserRepository;
import com.sign.sign.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtils jwtUtils) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    public void registerUser(User user) {
        // validations simples
        if (user == null) {
            throw new IllegalArgumentException("Utilisateur invalide");
        }
        if (!StringUtils.hasText(user.getEmail())) {
            throw new IllegalArgumentException("Email requis");
        }
        if (!StringUtils.hasText(user.getPassword())) {
            throw new IllegalArgumentException("Mot de passe requis");
        }

        // unicité de l'email
        if (userRepository.findByEmail(user.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email déjà utilisé");
        }

        // rôle par défaut si manquant
        if (!StringUtils.hasText(user.getRole())) {
            user.setRole("USER"); // ou "ROLE_USER" selon ta convention
        }

        // hash du mot de passe
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        userRepository.save(user);
    }

    /** Retourne un access token JWT si les identifiants sont valides. */
    public String authenticateUser(String email, String password) {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            throw new InvalidCredentialsException("Email ou mot de passe manquant");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("Email ou mot de passe invalide"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new InvalidCredentialsException("Email ou mot de passe invalide");
        }

        // ⚠️ corrige ici : on passe le RÔLE, pas le mot de passe
        String role = user.getRole();
        // si dans ta sécurité tu utilises hasRole('ADMIN'), garde "ADMIN"/"USER" ici
        // si tu utilises hasAuthority('ROLE_ADMIN'), stocke "ROLE_ADMIN" dans le JWT et construis l'authority en l'état

        return jwtUtils.generateJwtToken(user.getEmail(), role);
    }


    public AuthTokens authenticateAndIssueTokens(String email, String password) {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            throw new InvalidCredentialsException("Email ou mot de passe manquant");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("Email ou mot de passe invalide"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new InvalidCredentialsException("Email ou mot de passe invalide");
        }

        String role = user.getRole();
        String accessToken = jwtUtils.generateJwtToken(user.getEmail(), role);
        String refreshToken = jwtUtils.generateRefreshToken(user.getEmail(), role);

        return new AuthTokens(accessToken, refreshToken);
    }

    public static record AuthTokens(String accessToken, String refreshToken) {}

    // Récupérer tous les utilisateurs
    public List<User> findAll() {
        return userRepository.findAll();
    }
    }
