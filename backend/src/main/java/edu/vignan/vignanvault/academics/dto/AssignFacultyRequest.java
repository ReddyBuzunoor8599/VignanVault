package edu.vignan.vignanvault.academics.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignFacultyRequest(
        @NotNull(message = "Faculty user ID is required")
        UUID facultyId
) {}
