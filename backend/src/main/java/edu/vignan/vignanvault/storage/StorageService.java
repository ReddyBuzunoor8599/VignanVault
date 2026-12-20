package edu.vignan.vignanvault.storage;

import java.nio.file.Path;

public interface StorageService {

    void upload(String bucket, String objectKey, Path contentPath, long contentLength, String contentType);

    void downloadToFile(String bucket, String objectKey, Path destinationPath);

    String createSignedDownloadUrl(String bucket, String objectKey, String downloadFilename, int expiresInSeconds);

    void delete(String bucket, String objectKey);

    boolean isConfigured();
}
