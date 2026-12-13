package com.mancave.barberhub.analytics.utils.exceptions;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.io.EOFException;
import java.io.IOException;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(OutputCaptureExtension.class)
class GlobalControllerExceptionHandlerTest {

    private static final String REQUEST_ID = "3f2b8c1e-0000-4000-8000-000000000001";

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
            .setControllerAdvice(new GlobalControllerExceptionHandler(messageSource()))
            .addFilters(new RequestIdLoggingFilter())
            .build();

    private static ResourceBundleMessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        return messageSource;
    }

    @Test
    void notFound_returns404WithRequestId() throws Exception {
        mockMvc.perform(get("/test/not-found").header("X-Request-Id", REQUEST_ID))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Request-Id", REQUEST_ID))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/test/not-found"))
                .andExpect(jsonPath("$.requestId").value(REQUEST_ID));
    }

    @Test
    void unknownPath_returns404InsteadOf500() throws Exception {
        mockMvc.perform(get("/test/no-resource").header("Accept-Language", "en"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This page or resource does not exist."));
    }

    @Test
    void messages_followAcceptLanguage() throws Exception {
        mockMvc.perform(get("/test/boom").header("Accept-Language", "fr"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Une erreur est survenue. Veuillez réessayer."));
    }

    @Test
    void validation_returnsFieldErrors() throws Exception {
        mockMvc.perform(post("/test/validate").header("Accept-Language", "en")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Some fields are invalid."))
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void malformedJson_returns422() throws Exception {
        mockMvc.perform(post("/test/validate").header("Accept-Language", "en")
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("The request is invalid."));
    }

    @Test
    void conflictOnAField_returns409WithTheFieldError() throws Exception {
        mockMvc.perform(get("/test/conflict").header("Accept-Language", "en"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This record already exists."))
                .andExpect(jsonPath("$.fieldErrors.name").value("This record already exists."));
    }

    @Test
    void dataIntegrityViolation_returns409WithoutSqlDetails() throws Exception {
        mockMvc.perform(get("/test/integrity").header("Accept-Language", "en"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This record already exists."))
                .andExpect(content().string(not(containsString("duplicate key"))));
    }

    @Test
    void dataIntegrityViolation_isLoggedOnceWithTheConstraintOnly(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/integrity"));

        assertThat(output.getOut().split("409 on GET /test/integrity", -1)).hasSize(2);
        assertThat(output.getOut()).doesNotContain("duplicate key");
    }

    @Test
    void otherConstraintErrors_are500AndKeepPersonalDataOutOfTheResponseAndLog(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/not-null").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again."))
                .andExpect(content().string(not(containsString("alex@mail.com"))));

        assertThat(output.getOut()).contains("SQLState: 23502").doesNotContain("alex@mail.com");
    }

    @Test
    void wrongContentType_returns415InsteadOf500() throws Exception {
        mockMvc.perform(post("/test/validate").header("Accept-Language", "en")
                        .contentType(MediaType.TEXT_PLAIN).content("name"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("The request is invalid."));
    }

    @Test
    void missingParameter_returns400InsteadOf500() throws Exception {
        mockMvc.perform(get("/test/param").header("Accept-Language", "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The request is invalid."));
    }

    @Test
    void responseStatusException_keepsItsStatus() throws Exception {
        mockMvc.perform(get("/test/status").header("Accept-Language", "en"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("This page or resource does not exist."));
    }

    @Test
    void concurrentEdit_returns409() throws Exception {
        mockMvc.perform(get("/test/concurrent").header("Accept-Language", "en"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "This was changed by someone else in the meantime. Refresh the page and try again."));
    }

    @Test
    void lockTimeout_isA500NotSomeoneElsesChange() throws Exception {
        mockMvc.perform(get("/test/lock-timeout").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again."));
    }

    @Test
    void clientDisconnect_isNotLoggedAsAnError(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/client-gone"));

        assertThat(output.getOut()).doesNotContain("Unexpected error on GET /test/client-gone");
    }

    @Test
    void unexpected_returns500WithoutDetails() throws Exception {
        mockMvc.perform(get("/test/boom").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again."))
                .andExpect(content().string(not(containsString("secret detail"))));
    }

    @Test
    void missingRequestId_isGeneratedAndReturned() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f-]{36}")))
                .andExpect(jsonPath("$.requestId").value(matchesPattern("[0-9a-f-]{36}")));
    }

    @Test
    void unsafeRequestId_isReplaced() throws Exception {
        mockMvc.perform(get("/test/not-found").header("X-Request-Id", "abc\nFAKE LOG LINE"))
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f-]{36}")));
    }

    @Test
    void invalidInput_returns422WithTheTranslatedMessage() throws Exception {
        mockMvc.perform(get("/test/invalid-input").header("Accept-Language", "en"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("The request is invalid."));
    }

    @Test
    void wrongHttpMethod_returns405() throws Exception {
        mockMvc.perform(post("/test/not-found").header("Accept-Language", "en"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("This action is not allowed here."));
    }

    @Test
    void wrongParameterType_returns422() throws Exception {
        mockMvc.perform(get("/test/number").param("n", "abc").header("Accept-Language", "en"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("The request is invalid."));
    }

    @Test
    void conflictWithoutAField_returns409WithNoFieldErrors() throws Exception {
        mockMvc.perform(get("/test/conflict-no-field").header("Accept-Language", "en"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This record already exists."))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void duplicate_logsTheConstraintName(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/named-constraint"))
                .andExpect(status().isConflict());

        assertThat(output.getOut()).contains("constraint: uk_backup_runs_file_name");
    }

    @Test
    void integrityErrorWithoutSqlState_is500AndLogsWhereItCameFrom(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/integrity-app-frame").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again."));

        assertThat(output.getOut())
                .contains("SQLState: null")
                .contains("at com.mancave.barberhub.analytics.businesslayer.backup.BackupService.runBackup(BackupService.java:42)");
    }

    @Test
    void responseStatus405_usesTheMethodNotAllowedMessage() throws Exception {
        mockMvc.perform(get("/test/status-405").header("Accept-Language", "en"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("This action is not allowed here."));
    }

    @Test
    void serverErrorStatus_keepsItsStatusWithTheGeneralMessage() throws Exception {
        mockMvc.perform(get("/test/status-503").header("Accept-Language", "en"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again."));
    }

    @Test
    void nonStandardStatus_becomes500() throws Exception {
        mockMvc.perform(get("/test/status-499").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again."));
    }

    @Test
    void exceptionWithoutAMessage_returns500() throws Exception {
        mockMvc.perform(get("/test/no-message").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Something went wrong. Please try again."));
    }

    @Test
    void notFoundWithoutAMessage_returns404WithANullMessage() throws Exception {
        mockMvc.perform(get("/test/not-found-null"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(nullValue()));
    }

    @Test
    void otherClientDisconnects_areNotLoggedAsErrors(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/client-eof"));
        mockMvc.perform(get("/test/client-abort"));
        mockMvc.perform(get("/test/client-reset"));

        assertThat(output.getOut()).doesNotContain("Unexpected error on GET");
    }

    @Test
    void userHeader_isPutInTheLogContext_andClearedAfterTheRequest() throws Exception {
        mockMvc.perform(get("/test/whoami").header("X-User-Sub", "auth0|abc123"))
                .andExpect(content().string("auth0|abc123"));

        assertNull(MDC.get(RequestIdLoggingFilter.USER_ID_KEY));
        assertNull(MDC.get(RequestIdLoggingFilter.REQUEST_ID_KEY));
    }

    @Test
    void missingOrUnsafeUserHeader_isLoggedAsAnonymous() throws Exception {
        mockMvc.perform(get("/test/whoami"))
                .andExpect(content().string("anonymous"));
        mockMvc.perform(get("/test/whoami").header("X-User-Sub", "bad user\nFAKE"))
                .andExpect(content().string("anonymous"));
    }

    @RestController
    static class ThrowingController {

        record NameRequest(@NotBlank String name) {
        }

        @GetMapping("/test/not-found")
        void notFound() {
            throw new NotFoundException("Service 42 not found");
        }

        @GetMapping("/test/no-resource")
        void noResource() throws NoResourceFoundException {
            throw new NoResourceFoundException(HttpMethod.GET, "test/no-resource");
        }

        @PostMapping("/test/validate")
        void validate(@Valid @RequestBody NameRequest request) {
        }

        @GetMapping("/test/conflict")
        void conflict() {
            throw new ConflictException("error.conflict.duplicate", "name");
        }

        @GetMapping("/test/integrity")
        void integrity() {
            throw new DataIntegrityViolationException("could not execute statement",
                    new SQLException("ERROR: duplicate key value violates unique constraint", "23505"));
        }

        @GetMapping("/test/not-null")
        void notNull() {
            throw new DataIntegrityViolationException("could not execute statement",
                    new SQLException("ERROR: null value in column \"phone\". Failing row contains (alex@mail.com)", "23502"));
        }

        @GetMapping("/test/param")
        void param(@RequestParam String q) {
        }

        @GetMapping("/test/status")
        void responseStatus() {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        @GetMapping("/test/concurrent")
        void concurrent() {
            throw new OptimisticLockingFailureException("Row was updated by another transaction");
        }

        @GetMapping("/test/lock-timeout")
        void lockTimeout() {
            throw new CannotAcquireLockException("lock timeout");
        }

        @GetMapping("/test/client-gone")
        void clientGone() throws IOException {
            throw new IOException("Broken pipe");
        }

        @GetMapping("/test/boom")
        void boom() {
            throw new IllegalStateException("secret detail");
        }

        @GetMapping("/test/invalid-input")
        void invalidInput() {
            throw new InvalidInputException("error.request.invalidBody");
        }

        @GetMapping("/test/number")
        void number(@RequestParam int n) {
        }

        @GetMapping("/test/conflict-no-field")
        void conflictNoField() {
            throw new ConflictException("error.conflict.duplicate");
        }

        @GetMapping("/test/named-constraint")
        void namedConstraint() {
            SQLException sql = new SQLException("ERROR: duplicate key value", "23505");
            throw new DataIntegrityViolationException("could not execute statement",
                    new org.hibernate.exception.ConstraintViolationException("duplicate", sql, "uk_backup_runs_file_name"));
        }

        @GetMapping("/test/integrity-app-frame")
        void integrityAppFrame() {
            DataIntegrityViolationException ex = new DataIntegrityViolationException("value too long");
            ex.setStackTrace(new StackTraceElement[]{
                    new StackTraceElement("org.hibernate.Session", "flush", "Session.java", 1),
                    new StackTraceElement("com.mancave.barberhub.analytics.utils.exceptions.Helper", "wrap", "Helper.java", 2),
                    new StackTraceElement("com.mancave.barberhub.analytics.businesslayer.backup.BackupService", "runBackup",
                            "BackupService.java", 42)});
            throw ex;
        }

        @GetMapping("/test/status-405")
        void status405() {
            throw new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED);
        }

        @GetMapping("/test/status-503")
        void status503() {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }

        @GetMapping("/test/status-499")
        void status499() {
            throw new ResponseStatusException(HttpStatusCode.valueOf(499));
        }

        @GetMapping("/test/no-message")
        void noMessage() {
            throw new IllegalStateException();
        }

        @GetMapping("/test/not-found-null")
        void notFoundNull() {
            throw new NotFoundException(null);
        }

        @GetMapping("/test/client-eof")
        void clientEof() throws IOException {
            throw new EOFException();
        }

        @GetMapping("/test/client-abort")
        void clientAbort() throws IOException {
            throw new ClientAbortException();
        }

        @GetMapping("/test/client-reset")
        void clientReset() {
            throw new IllegalStateException("write failed", new IOException("Connection reset by peer"));
        }

        @GetMapping("/test/whoami")
        String whoami() {
            return MDC.get(RequestIdLoggingFilter.USER_ID_KEY);
        }
    }

    /** Same simple name as Tomcat's exception, which the handler matches by name. */
    static class ClientAbortException extends IOException {
    }
}
