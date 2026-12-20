package edu.vignan.vignanvault.files.dto;

import java.time.Instant;
import java.util.UUID;

public record DownloadUrlResponse(
        UUID fileId,
        UUID versionId,
        int versionNumber,
        String filename,
        String mimeType,
        long sizeBytes,
        String signedUrl,
        int expiresInSeconds,
        Instant expiresAt,
        String trackingMode
) {}
