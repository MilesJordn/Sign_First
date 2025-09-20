// src/main/java/com/sign/sign/web/GlobalExceptionHandler.java
package com.sign.sign.exception;

import com.sign.sign.exception.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({
            JwtExpiredException.class,
            JwtUnsupportedException.class,
            JwtMalformedException.class,
            JwtInvalidSignatureException.class,
            JwtIllegalArgumentException.class
    })
    public ResponseEntity<String> handleJwtErrors(RuntimeException ex) {
        // 401 pour erreurs d'authent
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ex.getMessage());
    }

    @ExceptionHandler(SignatureNotFoundException.class)
    public ResponseEntity<String> handleSignatureNotFound(SignatureNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<String> handleIllegalState(IllegalStateException ex) {
        // Jeton manquant / email absent -> 401
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ex.getMessage());
    }
}
