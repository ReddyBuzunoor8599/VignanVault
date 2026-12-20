package edu.vignan.vignanvault.academics.dto;

import edu.vignan.vignanvault.academics.entity.SubjectType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateSubjectRequest(
        @NotBlank(message = "Subject code is required")
        @Size(max = 32)
        String code,

        @NotBlank(message = "Subject name is required")
        @Size(max = 200)
        String name,

        @NotBlank(message = "Short name is required")
        @Size(max = 50)
        String shortName,

        @NotNull(message = "Subject type is required")
        SubjectType type,

        @Positive(message = "Credits must be positive")
        int credits,

        @Size(max = 64)
        String icon,

        String description
) {}
