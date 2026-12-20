package edu.vignan.vignanvault.files.validation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Validated upload staged in a temporary disk file to avoid retaining full file payloads in heap.
 * Callers must close this resource (e.g. via try-with-resources) to delete the temporary file.
 */
public record ValidatedFile(
        String sanitizedFilename,
        String mimeType,
        long sizeBytes,
        String sha256Checksum,
        Path tempFile
) implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(ValidatedFile.class);

    @Override
    public void close() {
        if (tempFile != null) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ex) {
                log.warn("Failed to delete temporary staged upload file {}: {}", tempFile.getFileName(), ex.getMessage());
            }
        }
    }
}
