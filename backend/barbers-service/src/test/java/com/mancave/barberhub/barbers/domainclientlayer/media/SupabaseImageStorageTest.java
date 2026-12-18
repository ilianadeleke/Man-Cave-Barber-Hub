package com.mancave.barberhub.barbers.domainclientlayer.media;

import com.mancave.barberhub.barbers.utils.exceptions.EmployeeIntegrationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class SupabaseImageStorageTest {
    private static final String PROJECT = "https://example.supabase.co";
    private static final String BUCKET = "shop-images";
    private static final String SECRET = "sb_secret_test-only";
    private final UUID id = UUID.randomUUID();
    private final ValidatedImage image = new ValidatedImage(new byte[]{1, 2}, "image/png", "png");

    private MockRestServiceServer server;
    private SupabaseImageStorage storage;

    @BeforeEach
    void setup() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        storage = new SupabaseImageStorage(builder.build(), PROJECT, SECRET, BUCKET, "demo");
    }

    @Test
    void uploadsBytesUsingServerCredentialAndReturnsPublicUrl() {
        String key = storage.newKey("barbers", id, image);
        assertThat(key).startsWith("demo/barbers/" + id + "/").endsWith(".png");
        assertThat(storage.newKey("barbers", id, image)).isNotEqualTo(key);
        server.expect(requestTo(PROJECT + "/storage/v1/object/" + BUCKET + "/" + key))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("apikey", SECRET))
                .andExpect(header("x-upsert", "false"))
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(image.bytes()))
                .andRespond(withSuccess());
        storage.upload(key, image);
        assertThat(storage.publicUrl(key)).isEqualTo(PROJECT + "/storage/v1/object/public/" + BUCKET + "/" + key);
        server.verify();
    }

    @Test
    void identifiesOnlyObjectsOwnedByTheRecordAndDeploymentAndDeletesThem() {
        String key = storage.newKey("barbers", id, image);
        String link = storage.publicUrl(key);
        assertThat(storage.ownedKey(link, "barbers", id)).contains(key);
        assertThat(storage.ownedKey(null, "barbers", id)).isEmpty();
        assertThat(storage.ownedKey(link, "services", id)).isEmpty();
        assertThat(storage.ownedKey(link, "barbers", UUID.randomUUID())).isEmpty();
        assertThat(storage.ownedKey(link.replace("/demo/", "/preview/"), "barbers", id)).isEmpty();
        assertThat(storage.ownedKey(link + "?x=1", "barbers", id)).isEmpty();
        assertThat(storage.ownedKey("https://somewhere.example/photo.png", "barbers", id)).isEmpty();
        server.expect(requestTo(PROJECT + "/storage/v1/object/" + BUCKET + "/" + key))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header("apikey", SECRET))
                .andRespond(withSuccess());
        storage.delete(key);
        server.verify();
    }

    @Test
    void reportsUnavailableStorageWithoutExposingTheSecret() {
        String key = storage.newKey("barbers", id, image);
        server.expect(requestTo(PROJECT + "/storage/v1/object/" + BUCKET + "/" + key))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertThatThrownBy(() -> storage.upload(key, image))
                .isInstanceOf(EmployeeIntegrationException.class).hasMessage("error.image.unavailable");
        server.verify();
    }

    @Test
    void leavesMissingConfigurationDisabled() {
        var unconfigured = new SupabaseImageStorage(RestClient.create(), "", "", BUCKET, "local");
        assertThatThrownBy(() -> unconfigured.newKey("barbers", id, image))
                .isInstanceOf(EmployeeIntegrationException.class).hasMessage("error.image.unavailable");
    }
}
