package com.mancave.barberhub.barbers.domainclientlayer.media;

import com.mancave.barberhub.barbers.utils.exceptions.EmployeeIntegrationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/** Server-only Storage REST client. Object keys are isolated by deployment and resource ID. */
@Component
public class SupabaseImageStorage {
    private static final Pattern PROJECT_URL = Pattern.compile("https://[a-z0-9-]+\\.supabase\\.co");
    private static final Pattern SEGMENT = Pattern.compile("[a-zA-Z0-9_-]{1,63}");
    private static final Pattern FILENAME = Pattern.compile("[0-9a-f-]{36}\\.(jpg|png|webp)");

    private final RestClient client;
    private final String url;
    private final String secret;
    private final String bucket;
    private final String namespace;

    @Autowired
    public SupabaseImageStorage(@Value("${SUPABASE_URL:}") String url,
            @Value("${SUPABASE_STORAGE_SECRET_KEY:}") String secret,
            @Value("${SUPABASE_STORAGE_BUCKET:shop-images}") String bucket,
            @Value("${SUPABASE_STORAGE_NAMESPACE:local}") String namespace) {
        this(createClient(), url, secret, bucket, namespace);
    }

    SupabaseImageStorage(RestClient client, String url, String secret, String bucket, String namespace) {
        this.client = client;
        this.url = url.replaceAll("/+$", "");
        this.secret = secret;
        this.bucket = bucket;
        this.namespace = namespace;
    }

    private static RestClient createClient() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        return RestClient.builder().requestFactory(factory).build();
    }

    public String newKey(String resource, UUID id, ValidatedImage image) {
        requireConfigured();
        if (!SEGMENT.matcher(resource).matches()) throw new IllegalArgumentException("Invalid resource");
        return namespace + "/" + resource + "/" + id + "/" + UUID.randomUUID() + "." + image.extension();
    }

    public String publicUrl(String key) {
        return url + "/storage/v1/object/public/" + bucket + "/" + key;
    }

    public void upload(String key, ValidatedImage image) {
        requireConfigured();
        try {
            client.post().uri(url + "/storage/v1/object/" + bucket + "/" + key)
                    .header("apikey", secret)
                    .header("x-upsert", "false")
                    .contentType(MediaType.parseMediaType(image.contentType()))
                    .body(image.bytes())
                    .retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            // Do not log a remote response or credentials.
            throw new EmployeeIntegrationException("error.image.unavailable");
        }
    }

    public void delete(String key) {
        requireConfigured();
        try {
            client.delete().uri(url + "/storage/v1/object/" + bucket + "/" + key)
                    .header("apikey", secret)
                    .retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            throw new EmployeeIntegrationException("error.image.unavailable");
        }
    }

    /** Never delete arbitrary legacy URLs or objects belonging to other records/environments. */
    public Optional<String> ownedKey(String link, String resource, UUID id) {
        if (link == null) return Optional.empty();
        String prefix = namespace + "/" + resource + "/" + id + "/";
        String publicPrefix = publicUrl(prefix);
        if (!link.startsWith(publicPrefix)) return Optional.empty();
        String filename = link.substring(publicPrefix.length());
        return FILENAME.matcher(filename).matches() ? Optional.of(prefix + filename) : Optional.empty();
    }

    private void requireConfigured() {
        if (!PROJECT_URL.matcher(url).matches() || !secret.startsWith("sb_secret_")
                || !SEGMENT.matcher(bucket).matches() || !SEGMENT.matcher(namespace).matches()) {
            throw new EmployeeIntegrationException("error.image.unavailable");
        }
    }
}
