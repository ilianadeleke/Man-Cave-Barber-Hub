package com.mancave.barberhub.appointments.utils.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns every exception into an {@link HttpErrorInfo} and logs it. The time, request ID and user ID
 * are added to each log line by the logging pattern (see application.yml and RequestIdLoggingFilter).
 * 4xx errors are logged as WARN without a stack trace; 5xx errors as ERROR with the stack trace.
 */
@Slf4j
@RestControllerAdvice
public class GlobalControllerExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<HttpErrorInfo> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getCode(), request, ex.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<HttpErrorInfo> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ErrorCodes.NOT_FOUND, request, "No endpoint for this path");
    }

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<HttpErrorInfo> handleInvalidInput(InvalidInputException ex, HttpServletRequest request) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, ex.getCode(), request, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<HttpErrorInfo> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> fieldErrors.putIfAbsent(e.getField(), e.getDefaultMessage()));

        HttpStatus status = HttpStatus.UNPROCESSABLE_ENTITY;
        log.warn("{} {} on {} {}: invalid fields {}", status.value(), ErrorCodes.VALIDATION_FAILED,
                request.getMethod(), request.getRequestURI(), fieldErrors.keySet());
        HttpErrorInfo body = new HttpErrorInfo(ZonedDateTime.now(), status.value(), ErrorCodes.VALIDATION_FAILED,
                request.getRequestURI(), "Some fields are invalid", fieldErrors, currentRequestId());
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<HttpErrorInfo> handleConflict(ConflictException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getCode(), request, ex.getMessage());
    }

    // A database rule was broken (unique, foreign key...). The SQL details stay in the log only.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<HttpErrorInfo> handleDataIntegrity(DataIntegrityViolationException ex,
                                                             HttpServletRequest request) {
        log.warn("Data integrity violation on {} {}: {}", request.getMethod(), request.getRequestURI(),
                ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, ErrorCodes.CONFLICT, request, "The data conflicts with existing data");
    }

    // Two people saved the same record at the same time (optimistic locking, lock timeouts).
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<HttpErrorInfo> handleConcurrency(ConcurrencyFailureException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ErrorCodes.CONFLICT, request, "The data was changed by someone else");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<HttpErrorInfo> handleMalformed(Exception ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ErrorCodes.MALFORMED_REQUEST, request, "The request could not be read");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<HttpErrorInfo> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex,
                                                                HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, ErrorCodes.METHOD_NOT_ALLOWED, request, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<HttpErrorInfo> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("500 {} on {} {}", ErrorCodes.UNEXPECTED, request.getMethod(), request.getRequestURI(), ex);
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(status).body(HttpErrorInfo.of(status.value(), ErrorCodes.UNEXPECTED,
                request.getRequestURI(), "Something went wrong. Please try again.", currentRequestId()));
    }

    private ResponseEntity<HttpErrorInfo> build(HttpStatus status, String code, HttpServletRequest request,
                                                String message) {
        log.warn("{} {} on {} {}: {}", status.value(), code, request.getMethod(), request.getRequestURI(), message);
        return ResponseEntity.status(status)
                .body(HttpErrorInfo.of(status.value(), code, request.getRequestURI(), message, currentRequestId()));
    }

    private static String currentRequestId() {
        return MDC.get(RequestIdLoggingFilter.REQUEST_ID_KEY);
    }
}
