package edu.vignan.vignanvault.admin.dto;

import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import jakarta.validation.constraints.NotNull;

public record VerifyStudentRequest(
        @NotNull(message = "Verification status is required")
        VerificationStatus status
) {}
