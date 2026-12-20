package edu.vignan.vignanvault.files.dto;

import java.time.Instant;
import java.util.UUID;

public record FileVersionResponse(
        UUID id,
        UUID fileId,
        int versionNumber,
        String originalFilename,
        String mimeType,
        long sizeBytes,
        String checksumSha256,
        String uploadedByName,
        Instant uploadedAt,
        boolean current
) {}
