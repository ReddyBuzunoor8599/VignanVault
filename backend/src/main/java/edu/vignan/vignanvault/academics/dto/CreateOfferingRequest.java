package edu.vignan.vignanvault.academics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateOfferingRequest(
        @NotNull(message = "Subject ID is required")
        UUID subjectId,

        @NotNull(message = "Branch ID is required")
        UUID branchId,

        @NotNull(message = "Academic year ID is required")
        UUID academicYearId,

        @NotNull(message = "Semester ID is required")
        UUID semesterId,

        @NotBlank(message = "Section is required")
        @Size(max = 32)
        String section
) {}
