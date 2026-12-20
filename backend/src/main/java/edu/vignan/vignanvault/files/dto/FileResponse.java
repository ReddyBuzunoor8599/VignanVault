package edu.vignan.vignanvault.files.dto;

import java.time.Instant;
import java.util.UUID;

public record FileResponse(
        UUID id,
        UUID offeringId,
        UUID folderId,
        String folderName,
        String title,
        String topic,
        String description,
        long downloadCount,
        UUID currentVersionId,
        int currentVersionNumber,
        String originalFilename,
        String mimeType,
        long sizeBytes,
        String checksumSha256,
        String uploadedByName,
        Instant createdAt,
        Instant updatedAt
) {}
