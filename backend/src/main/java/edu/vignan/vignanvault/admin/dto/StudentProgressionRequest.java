package edu.vignan.vignanvault.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record StudentProgressionRequest(
        @NotEmpty(message = "At least one student ID is required")
        List<UUID> studentIds,

        @NotNull(message = "Target year ID is required")
        UUID targetYearId,

        @NotNull(message = "Target semester ID is required")
        UUID targetSemesterId,

        @NotBlank(message = "Target section is required")
        @Size(max = 32)
        String targetSection
) {}
