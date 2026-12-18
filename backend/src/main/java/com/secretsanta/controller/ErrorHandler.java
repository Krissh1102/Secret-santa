package com.secretsanta.controller;

import com.secretsanta.exception.ApiException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ErrorHandler {
    private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

    @ExceptionHandler(ApiException.class) ResponseEntity<Map<String, String>> api(ApiException e) {
        return ResponseEntity.status(e.status()).body(Map.of("message", e.getMessage()));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException e) {
        var f = e.getBindingResult().getFieldError();
        return ResponseEntity.badRequest().body(Map.of("message", f == null ? "Invalid request" : f.getField() + " is invalid"));
    }
    @ExceptionHandler(HttpMessageNotReadableException.class) ResponseEntity<Map<String, String>> unreadable() {
        return ResponseEntity.badRequest().body(Map.of("message", "Malformed request body"));
    }
    /** Only the exception type is logged. Messages and bodies can contain private data. */
    @ExceptionHandler(Exception.class) ResponseEntity<Map<String, String>> other(Exception e) {
        log.error("Unhandled {}", e.getClass().getName());
        return ResponseEntity.status(500).body(Map.of("message", "Something went wrong"));
    }
}
