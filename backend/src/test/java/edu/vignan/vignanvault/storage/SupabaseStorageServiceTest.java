package edu.vignan.vignanvault.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupabaseStorageServiceTest {

    private static final String TEST_KEY = "test-service-role-key-not-real";

    private HttpServer server;
    private String baseUrl;
    private SupabaseStorageService storageService;
    private StorageProperties properties;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();

        properties = new StorageProperties();
        properties.setUrl(baseUrl);
        properties.setServiceRoleKey(TEST_KEY);
        properties.setBucket("vignanvault-resources");
        properties.setConnectTimeoutMs(2000);
        properties.setReadTimeoutMs(2000);

        storageService = new SupabaseStorageService(properties, new ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void upload_sendsExpectedUrlHeadersMethodAndStreamedBody() throws IOException {
        AtomicReference<String> methodRef = new AtomicReference<>();
        AtomicReference<String> pathRef = new AtomicReference<>();
        AtomicReference<String> authRef = new AtomicReference<>();
        AtomicReference<String> apiKeyRef = new AtomicReference<>();
        AtomicReference<String> contentTypeRef = new AtomicReference<>();
        AtomicReference<String> upsertRef = new AtomicReference<>();
        AtomicReference<byte[]> bodyRef = new AtomicReference<>();

        server.createContext("/storage/v1/object/", exchange -> {
            methodRef.set(exchange.getRequestMethod());
            pathRef.set(exchange.getRequestURI().getRawPath());
            authRef.set(exchange.getRequestHeaders().getFirst("Authorization"));
            apiKeyRef.set(exchange.getRequestHeaders().getFirst("apikey"));
            contentTypeRef.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            upsertRef.set(exchange.getRequestHeaders().getFirst("x-upsert"));
            bodyRef.set(exchange.getRequestBody().readAllBytes());
            respond(exchange, 200, "{\"Key\":\"vignanvault-resources/offerings/1/a.pdf\"}");
        });

        byte[] payload = "%PDF-1.4\nContract Test\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        Path tempFile = Files.createTempFile("contract-upload-", ".pdf");
        try {
            Files.write(tempFile, payload);
            storageService.upload("vignanvault-resources", "offerings/1/file name.pdf", tempFile, payload.length, "application/pdf");
        } finally {
            Files.deleteIfExists(tempFile);
        }

        assertEquals("POST", methodRef.get());
        assertEquals("/storage/v1/object/vignanvault-resources/offerings/1/file%20name.pdf", pathRef.get());
        assertEquals("Bearer " + TEST_KEY, authRef.get());
        assertEquals(TEST_KEY, apiKeyRef.get());
        assertEquals("application/pdf", contentTypeRef.get());
        assertEquals("false", upsertRef.get());
        assertArrayEquals(payload, bodyRef.get());
    }

    @Test
    void createSignedDownloadUrl_handlesRelativeAndAbsoluteResponses() {
        server.createContext("/storage/v1/object/sign/", exchange -> {
            String reqBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals("POST", exchange.getRequestMethod());
            assertTrue(reqBody.contains("\"expiresIn\":300"));
            if (exchange.getRequestURI().getPath().endsWith("rel.pdf")) {
                respond(exchange, 200, "{\"signedURL\":\"/object/sign/vignanvault-resources/rel.pdf?token=abc\"}");
            } else {
                respond(exchange, 200, "{\"signedUrl\":\"https://cdn.example/object/sign/abs.pdf?token=xyz\"}");
            }
        });

        String relUrl = storageService.createSignedDownloadUrl(
                "vignanvault-resources", "rel.pdf", "Lecture Notes.pdf", 300);
        assertEquals(baseUrl + "/storage/v1/object/sign/vignanvault-resources/rel.pdf?token=abc&download=Lecture%20Notes.pdf", relUrl);

        String absUrl = storageService.createSignedDownloadUrl(
                "vignanvault-resources", "abs.pdf", "Notes.pdf", 300);
        assertEquals("https://cdn.example/object/sign/abs.pdf?token=xyz&download=Notes.pdf", absUrl);
    }

    @Test
    void delete_sendsPrefixesPayloadAndHandles404Idempotently() {
        AtomicReference<String> methodRef = new AtomicReference<>();
        AtomicReference<String> bodyRef = new AtomicReference<>();

        server.createContext("/storage/v1/object/vignanvault-resources", exchange -> {
            methodRef.set(exchange.getRequestMethod());
            bodyRef.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            if (bodyRef.get().contains("missing-key")) {
                respond(exchange, 404, "{\"error\":\"not_found\"}");
            } else {
                respond(exchange, 200, "[]");
            }
        });

        storageService.delete("vignanvault-resources", "offerings/1/key1");
        assertEquals("DELETE", methodRef.get());
        assertTrue(bodyRef.get().contains("\"prefixes\":[\"offerings/1/key1\"]"));

        // 404 should be treated as idempotent success
        storageService.delete("vignanvault-resources", "missing-key");
    }

    @Test
    void errorHandling_non2xxMalformedJsonTimeoutAndMissingConfig() throws IOException {
        server.createContext("/storage/v1/object/sign/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.endsWith("err")) {
                respond(exchange, 500, "Internal error");
            } else if (path.endsWith("badjson")) {
                respond(exchange, 200, "{not-valid-json");
            } else {
                try {
                    Thread.sleep(2500);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                respond(exchange, 200, "{\"signedURL\":\"/object/sign/ok\"}");
            }
        });

        StorageException errEx = assertThrows(StorageException.class, () ->
                storageService.createSignedDownloadUrl("vignanvault-resources", "err", "a.pdf", 60));
        assertFalse(errEx.getMessage().contains(TEST_KEY));

        assertThrows(StorageException.class, () ->
                storageService.createSignedDownloadUrl("vignanvault-resources", "badjson", "a.pdf", 60));

        properties.setReadTimeoutMs(300);
        SupabaseStorageService shortTimeoutService = new SupabaseStorageService(properties, new ObjectMapper());
        assertThrows(StorageException.class, () ->
                shortTimeoutService.createSignedDownloadUrl("vignanvault-resources", "slow", "a.pdf", 60));

        StorageProperties emptyProps = new StorageProperties();
        SupabaseStorageService unconfigured = new SupabaseStorageService(emptyProps, new ObjectMapper());
        assertFalse(unconfigured.isConfigured());
        assertThrows(StorageException.class, () ->
                unconfigured.delete("vignanvault-resources", "k"));
    }

    private void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
