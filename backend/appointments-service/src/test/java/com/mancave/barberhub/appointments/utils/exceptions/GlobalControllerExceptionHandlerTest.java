package com.mancave.barberhub.appointments.utils.exceptions;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalControllerExceptionHandlerTest {

    private static final String REQUEST_ID = "3f2b8c1e-0000-4000-8000-000000000001";

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
            .setControllerAdvice(new GlobalControllerExceptionHandler())
            .addFilters(new RequestIdLoggingFilter())
            .build();

    @Test
    void notFound_returns404WithCodeAndRequestId() throws Exception {
        mockMvc.perform(get("/test/not-found").header("X-Request-Id", REQUEST_ID))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Request-Id", REQUEST_ID))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/test/not-found"))
                .andExpect(jsonPath("$.requestId").value(REQUEST_ID));
    }

    @Test
    void unknownPath_returns404InsteadOf500() throws Exception {
        mockMvc.perform(get("/test/no-resource"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void invalidInput_keepsTheFeatureSpecificCode() throws Exception {
        mockMvc.perform(get("/test/invalid"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PRICE_TOO_LOW"));
    }

    @Test
    void validation_returnsFieldErrors() throws Exception {
        mockMvc.perform(post("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void conflict_returns409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLOT_TAKEN"));
    }

    @Test
    void dataIntegrityViolation_returns409WithoutSqlDetails() throws Exception {
        mockMvc.perform(get("/test/integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(content().string(not(containsString("duplicate key"))));
    }

    @Test
    void unexpected_returns500WithGenericMessage() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("UNEXPECTED"))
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

        @GetMapping("/test/invalid")
        void invalid() {
            throw new InvalidInputException("PRICE_TOO_LOW", "Price must be above 0");
        }

        @PostMapping("/test/validate")
        void validate(@Valid @RequestBody NameRequest request) {
        }

        @GetMapping("/test/conflict")
        void conflict() {
            throw new ConflictException("SLOT_TAKEN", "Slot already booked");
        }

        @GetMapping("/test/integrity")
        void integrity() {
            throw new DataIntegrityViolationException("ERROR: duplicate key value violates unique constraint");
        }

        @GetMapping("/test/boom")
        void boom() {
            throw new IllegalStateException("secret detail");
        }
    }
}
