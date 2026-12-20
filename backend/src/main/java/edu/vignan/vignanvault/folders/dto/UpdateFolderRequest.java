package edu.vignan.vignanvault.folders.dto;

import jakarta.validation.constraints.Size;
import java.util.UUID;

public record UpdateFolderRequest(
        @Size(min = 1, max = 255, message = "Folder name must be between 1 and 255 characters")
        String name,

        UUID parentId,

        Boolean moveToRoot
) {}
