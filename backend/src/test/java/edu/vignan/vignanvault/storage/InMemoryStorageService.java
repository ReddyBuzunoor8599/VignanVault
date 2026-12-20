package edu.vignan.vignanvault.storage;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * In-memory StorageService test adapter for @Profile("test").
 * Supports deterministic failure injection and delete-call counting without requiring live Supabase credentials.
 */
@Service
@Profile("test")
public class InMemoryStorageService implements StorageService {

    public record StoredObject(String contentType, byte[] content) {}

    private final Map<String, StoredObject> store = new ConcurrentHashMap<>();
    private final AtomicBoolean failNextUpload = new AtomicBoolean(false);
    private final AtomicBoolean failNextDelete = new AtomicBoolean(false);
    private final AtomicBoolean failNextDownload = new AtomicBoolean(false);
    private final AtomicBoolean failNextSign = new AtomicBoolean(false);
    private final AtomicInteger deleteCallCount = new AtomicInteger(0);

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public void upload(String bucket, String objectKey, Path contentPath, long contentLength, String contentType) {
        if (failNextUpload.compareAndSet(true, false)) {
            throw new StorageException("Simulated upload failure");
        }
        try {
            byte[] bytes = Files.readAllBytes(contentPath);
            store.put(compositeKey(bucket, objectKey), new StoredObject(contentType, bytes));
        } catch (IOException ex) {
            throw new StorageException("Failed to read staged file", ex);
        }
    }

    public void putDirect(String bucket, String objectKey, byte[] content, String contentType) {
        store.put(compositeKey(bucket, objectKey), new StoredObject(contentType, content.clone()));
    }

    @Override
    public void downloadToFile(String bucket, String objectKey, Path destinationPath) {
        if (failNextDownload.compareAndSet(true, false)) {
            throw new StorageException("Simulated download failure");
        }
        StoredObject obj = store.get(compositeKey(bucket, objectKey));
        if (obj == null) {
            throw new StorageException("Object not found: " + objectKey);
        }
        try {
            Files.write(destinationPath, obj.content());
        } catch (IOException ex) {
            throw new StorageException("Failed to write downloaded file", ex);
        }
    }

    @Override
    public String createSignedDownloadUrl(
            String bucket,
            String objectKey,
            String downloadFilename,
            int expiresInSeconds
    ) {
        if (failNextSign.compareAndSet(true, false)) {
            throw new StorageException("Simulated signed URL failure");
        }
        if (!store.containsKey(compositeKey(bucket, objectKey))) {
            throw new StorageException("Object not found: " + objectKey);
        }
        String encodedFilename = URLEncoder.encode(downloadFilename, StandardCharsets.UTF_8)
                .replace("+", "%20");
        return "https://mock-supabase.local/storage/v1/object/sign/"
                + bucket + "/" + objectKey
                + "?token=mock-token&expiresIn=" + expiresInSeconds
                + "&download=" + encodedFilename;
    }

    @Override
    public void delete(String bucket, String objectKey) {
        deleteCallCount.incrementAndGet();
        if (failNextDelete.compareAndSet(true, false)) {
            throw new StorageException("Simulated delete failure");
        }
        store.remove(compositeKey(bucket, objectKey));
    }

    public boolean exists(String bucket, String objectKey) {
        return store.containsKey(compositeKey(bucket, objectKey));
    }

    public int count() {
        return store.size();
    }

    public int getDeleteCallCount() {
        return deleteCallCount.get();
    }

    public void resetDeleteCallCount() {
        deleteCallCount.set(0);
    }

    public void clear() {
        store.clear();
        failNextUpload.set(false);
        failNextDelete.set(false);
        failNextDownload.set(false);
        failNextSign.set(false);
        deleteCallCount.set(0);
    }

    public void setFailNextUpload(boolean fail) { failNextUpload.set(fail); }
    public void setFailNextDelete(boolean fail) { failNextDelete.set(fail); }
    public void setFailNextDownload(boolean fail) { failNextDownload.set(fail); }
    public void setFailNextSign(boolean fail) { failNextSign.set(fail); }

    private String compositeKey(String bucket, String objectKey) {
        return bucket + "::" + objectKey;
    }
}
