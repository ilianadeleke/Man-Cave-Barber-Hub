package com.mancave.barberhub.customers.utils.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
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


@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalControllerExceptionHandler {

    private final MessageSource messageSource;

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<HttpErrorInfo> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, request, ex.getMessage(), null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<HttpErrorInfo> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, request, "error.request.notFound", null);
    }

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<HttpErrorInfo> handleInvalidInput(InvalidInputException ex, HttpServletRequest request) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, request, ex.getMessage(), null);
    }

    @ExceptionHandler(FieldValidationException.class)
    public ResponseEntity<HttpErrorInfo> handleFieldValidation(FieldValidationException ex, HttpServletRequest request) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, request, "error.validation.invalidFields",
                Map.of(ex.getField(), translate(ex.getMessage())));
    }

    // Bean-validation messages ({validation.xxx} in the annotations) are already translated by Spring.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<HttpErrorInfo> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> fieldErrors.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return build(HttpStatus.UNPROCESSABLE_ENTITY, request, "error.validation.invalidFields", fieldErrors);
    }

    // Malformed JSON or an unknown enum value (e.g. "preferredLanguage": "DE").
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<HttpErrorInfo> handleUnreadableBody(Exception ex, HttpServletRequest request) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, request, "error.request.invalidBody", null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<HttpErrorInfo> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex,
                                                                HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, request, "error.request.methodNotAllowed", null);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<HttpErrorInfo> handleConflict(ConflictException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = ex.getField() == null ? null : Map.of(ex.getField(), translate(ex.getMessage()));
        return build(HttpStatus.CONFLICT, request, ex.getMessage(), fieldErrors);
    }

    // Two identical requests at the same time: the database unique constraints stop the second one.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<HttpErrorInfo> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("409 on {} {}: error.conflict.duplicate (constraint: {})", request.getMethod(), request.getRequestURI(),
                constraintName(ex));
        return respond(HttpStatus.CONFLICT, request, "error.conflict.duplicate", null);
    }

    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<HttpErrorInfo> handleConcurrency(ConcurrencyFailureException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, request, "error.conflict.changed", null);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<HttpErrorInfo> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, request, ex.getMessage(), null);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<HttpErrorInfo> handleForbidden(ForbiddenException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, request, ex.getMessage(), null);
    }

    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<HttpErrorInfo> handleExternalService(ExternalServiceException ex, HttpServletRequest request) {
        log.error("External service error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE, request, ex.getMessage(), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<HttpErrorInfo> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, request, "error.unexpected", null);
    }

    private ResponseEntity<HttpErrorInfo> build(HttpStatus status, HttpServletRequest request,
                                                String messageKey, Map<String, String> fieldErrors) {
        if (status.is4xxClientError()) {
            log.warn("{} on {} {}: {}", status.value(), request.getMethod(), request.getRequestURI(), messageKey);
        }
        return respond(status, request, messageKey, fieldErrors);
    }

    private ResponseEntity<HttpErrorInfo> respond(HttpStatus status, HttpServletRequest request,
                                                  String messageKey, Map<String, String> fieldErrors) {
        HttpErrorInfo body = new HttpErrorInfo(ZonedDateTime.now(), status.value(), request.getRequestURI(),
                translate(messageKey), fieldErrors == null ? Map.of() : fieldErrors,
                MDC.get(RequestIdLoggingFilter.REQUEST_ID_KEY));
        return ResponseEntity.status(status).body(body);
    }

    private String translate(String keyOrText) {
        if (keyOrText == null) {
            return null;
        }
        return messageSource.getMessage(keyOrText, null, keyOrText, LocaleContextHolder.getLocale());
    }

    private static String constraintName(DataIntegrityViolationException ex) {
        if (ex.getCause() instanceof ConstraintViolationException violation && violation.getConstraintName() != null) {
            return violation.getConstraintName();
        }
        return "unknown";
    }
}
