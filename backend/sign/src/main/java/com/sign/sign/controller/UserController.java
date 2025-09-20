package com.sign.sign.controller;

import com.sign.sign.dto.UserDTO;
import com.sign.sign.entity.User;
import com.sign.sign.exception.InvalidCredentialsException;
import com.sign.sign.service.UserService;
import com.sign.sign.util.JwtUtils;
import jakarta.validation.Valid;
import org.antlr.v4.runtime.tree.pattern.ParseTreePattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
// @CrossOrigin(origins = "*") // décommente si besoin pour tests front
public class UserController {

    private final UserService userService;
    private final JwtUtils jwtUtils;

    public UserController(UserService userService, JwtUtils jwtUtils) {
        this.userService = userService;
        this.jwtUtils = jwtUtils;
    }

    // -------------------------
    // Signup
    // -------------------------
    @PostMapping("/signup")
    public ResponseEntity<?> registerUser(@RequestBody @Valid UserDTO userDTO) {
        try {
            if (!StringUtils.hasText(userDTO.getEmail()) || !StringUtils.hasText(userDTO.getPassword())) {
                return ResponseEntity.badRequest().body(Map.of("error", "Email et mot de passe sont requis"));
            }

            // Rôle par défaut si non fourni
            String role = normalizeRole(StringUtils.hasText(userDTO.getRole()) ? userDTO.getRole() : "USER");

            // Construire l’entité User avec poste
            User user = new User(
                    userDTO.getUsername(),
                    userDTO.getEmail(),
                    userDTO.getPassword(),
                    role,
                    userDTO.getPoste()
            );

            if (StringUtils.hasText(userDTO.getPoste())) {
                user.setPoste(userDTO.getPoste());
            }

            userService.registerUser(user);

            return ResponseEntity.status(HttpStatus.CREATED).body(
                    Map.of(
                            "message", "User registered successfully",
                            "email", user.getEmail(),
                            "username", user.getUsername() == null ? "" : user.getUsername(),
                            "role", user.getRole(),
                            "poste", user.getPoste() == null ? "" : user.getPoste()
                    )
            );
        } catch (IllegalArgumentException iae) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", iae.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Error registering user: " + e.getMessage()));
        }
    }

    // -------------------------
    // Signin
    // -------------------------
    @PostMapping("/signin")
    public ResponseEntity<?> authenticateUser(@RequestBody @Valid UserDTO userDTO) {
        try {
            if (!StringUtils.hasText(userDTO.getEmail()) || !StringUtils.hasText(userDTO.getPassword())) {
                return ResponseEntity.badRequest().body(Map.of("error", "Email et mot de passe sont requis"));
            }

            String accessToken = userService.authenticateUser(userDTO.getEmail(), userDTO.getPassword());

            // (facultatif) récupérer l’utilisateur pour renvoyer des infos utiles au front
            // Si tu as besoin de ça, expose un UserService.findByEmail
            // Ici on évite d’ajouter le repo dans le controller, garde la couche service propre.
            // Ex :
            // User u = userService.findByEmail(userDTO.getEmail());

            return ResponseEntity.ok(
                    Map.of(
                            "token", accessToken,              // token BRUT — le front doit préfixer "Bearer "
                            "email", userDTO.getEmail()
                            // "username", u.getUsername(),
                            // "role", u.getRole(),
                            // "poste", u.getPoste()
                    )
            );
        } catch (InvalidCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid email or password"));
        }
    }

    // -------------------------
    // Refresh (optionnel si tu émets des refresh tokens)
    // -------------------------
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body == null ? null : body.get("refreshToken");
        if (!StringUtils.hasText(refreshToken)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Refresh token manquant"));
        }
        try {
            String access = jwtUtils.refreshJwtToken(refreshToken);
            return ResponseEntity.ok(Map.of("token", access));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", ex.getMessage()));
        }
    }

    // -------------------------
    // Utils
    // -------------------------
    /** Normalise le rôle : accepte "ADMIN", "ROLE_ADMIN", "user", etc. et renvoie "ADMIN"/"USER". */
    private String normalizeRole(String input) {
        if (!StringUtils.hasText(input)) return "USER";
        String r = input.trim().toUpperCase();
        if (r.startsWith("ROLE_")) r = r.substring(5);
        return r;
    }

    // Endpoint pour récupérer tous les utilisateurs
    @GetMapping
    public List<User> getAllUsers() {
        return userService.findAll(); // Retourne la liste des utilisateurs
    }
}
