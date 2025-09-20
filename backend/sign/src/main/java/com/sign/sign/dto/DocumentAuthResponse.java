package com.sign.sign.dto;

public class DocumentAuthResponse {

    private boolean authenticated;
    private String message;

    public DocumentAuthResponse() {}

    public DocumentAuthResponse(boolean authenticated, String message) {
        this.authenticated = authenticated;
        this.message = message;
    }

    public boolean isAuthenticated() { return authenticated; }
    public void setAuthenticated(boolean authenticated) { this.authenticated = authenticated; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
