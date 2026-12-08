package com.mancave.barberhub.barbers.utils.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalControllerExceptionHandler {


    @ExceptionHandler(DuplicateBarberException.class)
    public ResponseEntity<HttpErrorInfo> handleDuplicateBarber(
            DuplicateBarberException ex,
            HttpServletRequest request
    ) {

        return build(
                HttpStatus.CONFLICT,
                request,
                ex.getMessage()
        );
    }


    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<HttpErrorInfo> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, request, ex.getMessage());
    }

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<HttpErrorInfo> handleInvalidInput(InvalidInputException ex, HttpServletRequest request) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, request, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<HttpErrorInfo> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> fieldErrors.putIfAbsent(e.getField(), e.getDefaultMessage()));

        HttpErrorInfo body = new HttpErrorInfo(ZonedDateTime.now(), HttpStatus.UNPROCESSABLE_ENTITY.value(),
                request.getRequestURI(), "Some fields are invalid", fieldErrors);
        return ResponseEntity.unprocessableEntity().body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<HttpErrorInfo> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, request, "Something went wrong. Please try again.");
    }

    private ResponseEntity<HttpErrorInfo> build(HttpStatus status, HttpServletRequest request, String message) {
        log.debug("Returning {} for {}: {}", status, request.getRequestURI(), message);
        return ResponseEntity.status(status).body(HttpErrorInfo.of(status.value(), request.getRequestURI(), message));
    }
}
