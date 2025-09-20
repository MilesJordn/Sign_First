package com.sign.sign.exception;

public class JwtUnsupportedException extends RuntimeException {
    public JwtUnsupportedException(String message) {
        super(message);
    }
}
