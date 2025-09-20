package com.sign.sign.dto;

public class UserDTO {
    private String username;
    private String email;
    private String password;
    private String role;   // ROLE_USER, ROLE_ADMIN
    private String poste;  // Nouveau champ

    // Constructeurs
    public UserDTO() {}

    public UserDTO(String username, String email, String password, String role, String poste) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.poste = poste;
    }

    // Getters et Setters
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getPoste() {
        return poste;
    }

    public void setPoste(String poste) {
        this.poste = poste;
    }
}
