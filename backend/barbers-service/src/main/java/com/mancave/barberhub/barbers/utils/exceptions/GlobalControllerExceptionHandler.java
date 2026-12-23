package com.mancave.barberhub.barbers.utils.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.MDC;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.io.EOFException;
import java.sql.SQLException;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalControllerExceptionHandler {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final String APP_PACKAGE = "com.mancave.barberhub";
    private static final Set<String> CLIENT_GONE = Set.of("ClientAbortException", "AsyncRequestNotUsableException",
            "AbortedException", "EofException");

    private final MessageSource messageSource;
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<HttpErrorInfo> handleUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE, request, "error.image.size", null);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<HttpErrorInfo> handleMissingPart(MissingServletRequestPartException ex, HttpServletRequest request) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, request, "error.image.invalid", null);
    }

    @ExceptionHandler(EmployeeIntegrationException.class)
    public ResponseEntity<HttpErrorInfo> handleEmployeeIntegration(EmployeeIntegrationException ex, HttpServletRequest request) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, request, ex.getMessage(), null);
    }

    @ExceptionHandler(ShopHoursUnavailableException.class)
    public ResponseEntity<HttpErrorInfo> handleShopHoursUnavailable(ShopHoursUnavailableException ex,
                                                                    HttpServletRequest request) {
        return build(HttpStatus.SERVICE_UNAVAILABLE, request, ex.getMessage(), null);
    }

    @ExceptionHandler(AvailabilityValidationException.class)
    public ResponseEntity<HttpErrorInfo> handleAvailabilityValidation(AvailabilityValidationException ex,
                                                                      HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, request, ex.getMessage(), null, ex.getArguments());
    }

    @ExceptionHandler(DuplicateBarberException.class)
    public ResponseEntity<HttpErrorInfo> handleDuplicateBarber(
            DuplicateBarberException ex,
            HttpServletRequest request) {
        return build(
                HttpStatus.CONFLICT,
                request,
                ex.getMessage(),
                null
        );
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<HttpErrorInfo> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, request, ex.getMessage(), null);
    }


    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<HttpErrorInfo> handleForbidden(ForbiddenException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, request, ex.getMessage(), null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<HttpErrorInfo> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        log.debug("404 on {} {}: no such endpoint", request.getMethod(), request.getRequestURI());
        return respond(HttpStatus.NOT_FOUND, request, "error.request.notFound", null);
    }

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<HttpErrorInfo> handleInvalidInput(InvalidInputException ex, HttpServletRequest request) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, request, ex.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<HttpErrorInfo> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> fieldErrors.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return build(HttpStatus.UNPROCESSABLE_ENTITY, request, "error.validation.invalidFields", fieldErrors);
    }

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

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<HttpErrorInfo> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        String sqlState = sqlState(ex);
        if (!UNIQUE_VIOLATION.equals(sqlState)) {
            log.error("500 on {} {}: data integrity violation (SQLState: {}, constraint: {}) at {}", request.getMethod(),
                    request.getRequestURI(), sqlState, constraintName(ex), firstAppFrame(ex));
            return respond(HttpStatus.INTERNAL_SERVER_ERROR, request, "error.unexpected", null);
        }
        log.warn("409 on {} {}: error.conflict.duplicate (constraint: {})", request.getMethod(), request.getRequestURI(),
                constraintName(ex));
        return respond(HttpStatus.CONFLICT, request, "error.conflict.duplicate", null);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<HttpErrorInfo> handleConcurrency(OptimisticLockingFailureException ex, HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, request, "error.conflict.changed", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<HttpErrorInfo> handleUnexpected(Exception ex, HttpServletRequest request) {
        if (clientDisconnected(ex)) {
            log.debug("Client disconnected during {} {}", request.getMethod(), request.getRequestURI());
            return null;
        }
        HttpStatus status = ex instanceof ErrorResponse errorResponse
                ? Objects.requireNonNullElse(HttpStatus.resolve(errorResponse.getStatusCode().value()),
                        HttpStatus.INTERNAL_SERVER_ERROR)
                : HttpStatus.INTERNAL_SERVER_ERROR;
        if (status.is4xxClientError()) {
            return build(status, request, clientErrorKey(status), null);
        }
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(status, request, "error.unexpected", null);
    }

    private ResponseEntity<HttpErrorInfo> build(HttpStatus status, HttpServletRequest request,
                                                String messageKey, Map<String, String> fieldErrors,
                                                Object... arguments) {
        if (status.is4xxClientError()) {
            log.warn("{} on {} {}: {}", status.value(), request.getMethod(), request.getRequestURI(), messageKey);
        }
        return respond(status, request, messageKey, fieldErrors, arguments);
    }

    private ResponseEntity<HttpErrorInfo> respond(HttpStatus status, HttpServletRequest request,
                                                  String messageKey, Map<String, String> fieldErrors,
                                                  Object... arguments) {
        HttpErrorInfo body = new HttpErrorInfo(ZonedDateTime.now(), status.value(), request.getRequestURI(),
                translate(messageKey, arguments), fieldErrors == null ? Map.of() : fieldErrors,
                MDC.get(RequestIdLoggingFilter.REQUEST_ID_KEY));
        return ResponseEntity.status(status).body(body);
    }

    private String translate(String keyOrText, Object... arguments) {
        if (keyOrText == null) {
            return null;
        }
        return messageSource.getMessage(keyOrText, arguments, keyOrText, LocaleContextHolder.getLocale());
    }

    private static String clientErrorKey(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "error.request.notFound";
            case METHOD_NOT_ALLOWED -> "error.request.methodNotAllowed";
            default -> "error.request.invalidBody";
        };
    }

    private static boolean clientDisconnected(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof EOFException || CLIENT_GONE.contains(cause.getClass().getSimpleName())) {
                return true;
            }
            String message = cause.getMessage() == null ? "" : cause.getMessage().toLowerCase(Locale.ROOT);
            if (message.contains("broken pipe") || message.contains("connection reset by peer")) {
                return true;
            }
        }
        return false;
    }

    private static String sqlState(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException && sqlException.getSQLState() != null) {
                return sqlException.getSQLState();
            }
        }
        return null;
    }

    private static String firstAppFrame(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            for (StackTraceElement frame : cause.getStackTrace()) {
                if (frame.getClassName().startsWith(APP_PACKAGE) && !frame.getClassName().contains(".utils.exceptions.")) {
                    return frame.toString();
                }
            }
        }
        return "unknown";
    }

    private static String constraintName(DataIntegrityViolationException ex) {
        if (ex.getCause() instanceof ConstraintViolationException violation && violation.getConstraintName() != null) {
            return violation.getConstraintName();
        }
        return "unknown";
    }
}
