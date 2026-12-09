package com.mancave.barberhub.appointments.utils.exceptions;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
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

import java.io.IOException;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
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
    }
}
