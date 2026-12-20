package edu.vignan.vignanvault.folders.dto;

import java.time.Instant;
import java.util.UUID;

public record FolderResponse(
        UUID id,
        UUID offeringId,
        UUID parentId,
        String name,
        String createdByName,
        Instant createdAt,
        Instant updatedAt
) {}
