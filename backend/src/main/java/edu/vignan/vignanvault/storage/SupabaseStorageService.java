package edu.vignan.vignanvault.storage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Production Supabase Storage adapter using the official Supabase Storage REST API.
 * Streams file uploads/downloads via disk paths and never logs service-role keys or signed URLs.
 */
@Service
@Profile("!test")
public class SupabaseStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(SupabaseStorageService.class);

    private final StorageProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public SupabaseStorageService(StorageProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                .build();
    }

    @Override
    public boolean isConfigured() {
        return properties.getUrl() != null && !properties.getUrl().isBlank()
                && properties.getServiceRoleKey() != null && !properties.getServiceRoleKey().isBlank()
                && properties.getBucket() != null && !properties.getBucket().isBlank();
    }

    @Override
    public void upload(String bucket, String objectKey, Path contentPath, long contentLength, String contentType) {
        requireConfigured();
        String endpoint = baseStorageUrl() + "/object/" + encodePathSegments(bucket, objectKey);

        HttpRequest.BodyPublisher bodyPublisher;
        try {
            long actualSize = Files.size(contentPath);
            if (actualSize != contentLength) {
                throw new StorageException("Staged file size mismatch prior to upload.");
            }
            bodyPublisher = HttpRequest.BodyPublishers.ofFile(contentPath);
        } catch (IOException ex) {
            throw new StorageException("Failed to open staged file for upload.", ex);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                .header("Authorization", "Bearer " + properties.getServiceRoleKey())
                .header("apikey", properties.getServiceRoleKey())
                .header("Content-Type", contentType)
                .header("x-upsert", "false")
                .POST(bodyPublisher)
                .build();

        HttpResponse<String> response = send(request, HttpResponse.BodyHandlers.ofString(), "upload");
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("Supabase upload failed for key={} with HTTP {}", objectKey, response.statusCode());
            throw new StorageException("Failed to upload file to storage (HTTP " + response.statusCode() + ").");
        }
    }

    @Override
    public void downloadToFile(String bucket, String objectKey, Path destinationPath) {
        requireConfigured();
        String endpoint = baseStorageUrl() + "/object/" + encodePathSegments(bucket, objectKey);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                .header("Authorization", "Bearer " + properties.getServiceRoleKey())
                .header("apikey", properties.getServiceRoleKey())
                .GET()
                .build();

        HttpResponse<Path> response = send(request, HttpResponse.BodyHandlers.ofFile(destinationPath), "download");
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("Supabase download failed for key={} with HTTP {}", objectKey, response.statusCode());
            throw new StorageException("Failed to retrieve file from storage (HTTP " + response.statusCode() + ").");
        }
    }

    @Override
    public String createSignedDownloadUrl(
            String bucket,
            String objectKey,
            String downloadFilename,
            int expiresInSeconds
    ) {
        requireConfigured();
        String endpoint = baseStorageUrl() + "/object/sign/" + encodePathSegments(bucket, objectKey);

        String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(Map.of("expiresIn", expiresInSeconds));
        } catch (IOException ex) {
            throw new StorageException("Failed to serialize signed URL request.", ex);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                .header("Authorization", "Bearer " + properties.getServiceRoleKey())
                .header("apikey", properties.getServiceRoleKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request, HttpResponse.BodyHandlers.ofString(), "sign");
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("Supabase signed URL generation failed for key={} with HTTP {}", objectKey, response.statusCode());
            throw new StorageException("Failed to generate download URL (HTTP " + response.statusCode() + ").");
        }

        try {
            JsonNode root = objectMapper.readTree(response.body());
            String signedPath = root.hasNonNull("signedURL")
                    ? root.get("signedURL").asText()
                    : (root.hasNonNull("signedUrl") ? root.get("signedUrl").asText() : null);
            if (signedPath == null || signedPath.isBlank()) {
                throw new StorageException("Storage provider returned an empty signed URL.");
            }
            String fullUrl = signedPath.startsWith("http")
                    ? signedPath
                    : baseStorageUrl() + (signedPath.startsWith("/") ? signedPath : "/" + signedPath);

            String encodedFilename = URLEncoder.encode(downloadFilename, StandardCharsets.UTF_8)
                    .replace("+", "%20");
            String separator = fullUrl.contains("?") ? "&" : "?";
            return fullUrl + separator + "download=" + encodedFilename;
        } catch (IOException ex) {
            throw new StorageException("Failed to parse signed URL response.", ex);
        }
    }

    @Override
    public void delete(String bucket, String objectKey) {
        requireConfigured();
        String endpoint = baseStorageUrl() + "/object/" + urlEncode(bucket);

        String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(Map.of("prefixes", List.of(objectKey)));
        } catch (IOException ex) {
            throw new StorageException("Failed to serialize delete request.", ex);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                .header("Authorization", "Bearer " + properties.getServiceRoleKey())
                .header("apikey", properties.getServiceRoleKey())
                .header("Content-Type", "application/json")
                .method("DELETE", HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request, HttpResponse.BodyHandlers.ofString(), "delete");
        if (response.statusCode() == 404) {
            return;
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("Supabase delete failed for key={} with HTTP {}", objectKey, response.statusCode());
            throw new StorageException("Failed to delete file from storage (HTTP " + response.statusCode() + ").");
        }
    }

    private <T> HttpResponse<T> send(
            HttpRequest request,
            HttpResponse.BodyHandler<T> handler,
            String operation
    ) {
        try {
            return httpClient.send(request, handler);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new StorageException("Storage " + operation + " operation was interrupted.", ex);
        } catch (IOException ex) {
            throw new StorageException("Storage " + operation + " request failed: " + ex.getMessage(), ex);
        }
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new StorageException(
                    "Supabase Storage is not configured. Set SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, and SUPABASE_BUCKET."
            );
        }
    }

    private String baseStorageUrl() {
        String base = properties.getUrl().trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/storage/v1";
    }

    private String encodePathSegments(String bucket, String objectKey) {
        StringBuilder sb = new StringBuilder(urlEncode(bucket));
        for (String segment : objectKey.split("/")) {
            if (!segment.isEmpty()) {
                sb.append('/').append(urlEncode(segment));
            }
        }
        return sb.toString();
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
