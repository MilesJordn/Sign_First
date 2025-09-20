package com.sign.sign.exception;

public class SignatureNotFoundException extends RuntimeException {
    public SignatureNotFoundException(String message) {
        super(message);
    }
}
