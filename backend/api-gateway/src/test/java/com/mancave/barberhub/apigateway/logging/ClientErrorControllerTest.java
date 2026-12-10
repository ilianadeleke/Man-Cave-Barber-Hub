package com.mancave.barberhub.apigateway.logging;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;

class ClientErrorControllerTest {

    private final WebTestClient client = WebTestClient.bindToController(new ClientErrorController()).build();

    @Test
    void acceptsAReport() {
        client.post().uri("/api/v1/client-errors")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Request-Id", "3f2b8c1e-0000-4000-8000-000000000001")
                .bodyValue("{\"message\":\"TypeError: x is undefined\",\"stack\":\"at a\\nat b\",\"url\":\"/book\"}")
                .exchange()
                .expectStatus().isAccepted();
    }

    @Test
    void clean_keepsEachReportOnOneLineAndShort() {
        assertThat(ClientErrorController.clean("line 1\nFAKE LOG LINE", 100)).doesNotContain("\n");
        assertThat(ClientErrorController.clean("x".repeat(600), 500)).hasSize(501);
        assertThat(ClientErrorController.clean(null, 10)).isEqualTo("-");
        assertThat(ClientErrorController.clean("a\u2028b\u0085c\u001b[31md", 100))
                .doesNotContain("\u2028").doesNotContain("\u0085").doesNotContain("\u001b");
    }
}
