package edu.vignan.vignanvault.auth.dto;

import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import java.util.UUID;

public record UserResponse(
        UUID id,
        RoleName role,
        String name,
        String email,
        String phone,
        boolean active,
        StudentDetails studentProfile,
        FacultyDetails facultyProfile
) {
    public record StudentDetails(
            String rollNumber,
            String admissionBatch,
            UUID branchId,
            String branchCode,
            UUID currentYearId,
            String yearLabel,
            UUID currentSemesterId,
            String semesterCode,
            String section,
            VerificationStatus verificationStatus
    ) {}

    public record FacultyDetails(
            String employeeId,
            String designation,
            String department,
            String office,
            long storageQuotaBytes
    ) {}
}
