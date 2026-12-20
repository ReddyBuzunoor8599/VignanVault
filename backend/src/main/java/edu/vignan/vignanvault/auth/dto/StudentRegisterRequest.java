package edu.vignan.vignanvault.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record StudentRegisterRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 150)
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password,

        @NotBlank(message = "Roll number is required")
        @Size(max = 32)
        String rollNumber,

        @NotBlank(message = "Admission batch is required")
        @Size(max = 32)
        String admissionBatch,

        @NotNull(message = "Branch ID is required")
        UUID branchId,

        @NotNull(message = "Academic year ID is required")
        UUID currentYearId,

        @NotNull(message = "Semester ID is required")
        UUID currentSemesterId,

        @NotBlank(message = "Section is required")
        @Size(max = 32)
        String section,

        @Size(max = 32)
        String phone
) {}
