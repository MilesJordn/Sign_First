package com.sign.sign.exception;

public class JwtIllegalArgumentException extends RuntimeException {
    public JwtIllegalArgumentException(String message) {
        super(message);
    }
}
