package com.example.urlshortener.web;

import com.example.urlshortener.application.AliasAlreadyTakenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> onValidationError(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .toList();
        return badRequest("Request body is invalid", details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> onUnreadableBody(HttpMessageNotReadableException ex) {
        return badRequest("Malformed JSON request", null);
    }

    @ExceptionHandler({IllegalArgumentException.class, AliasAlreadyTakenException.class})
    public ResponseEntity<ApiError> onBadInput(RuntimeException ex) {
        return badRequest(ex.getMessage(), null);
    }

    private ResponseEntity<ApiError> badRequest(String message, List<String> details) {
        ApiError body = ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                message,
                details);
        return ResponseEntity.badRequest().body(body);
    }
}
