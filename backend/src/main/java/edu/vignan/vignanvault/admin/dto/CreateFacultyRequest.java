package edu.vignan.vignanvault.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateFacultyRequest(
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

        @Size(max = 32)
        String phone,

        @NotBlank(message = "Employee ID is required")
        @Size(max = 32)
        String employeeId,

        @NotBlank(message = "Designation is required")
        @Size(max = 100)
        String designation,

        @NotBlank(message = "Department is required")
        @Size(max = 150)
        String department,

        @Size(max = 100)
        String office,

        @Positive(message = "Storage quota must be positive")
        Long storageQuotaBytes
) {}
