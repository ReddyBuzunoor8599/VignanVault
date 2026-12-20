package edu.vignan.vignanvault.academics.dto;

import java.util.List;
import java.util.UUID;

public record AcademicMetadataResponse(
        List<BranchDto> branches,
        List<AcademicYearDto> academicYears,
        List<SemesterDto> semesters
) {
    public record BranchDto(UUID id, String code, String name) {}
    public record AcademicYearDto(UUID id, int yearNumber, String label, String shortLabel) {}
    public record SemesterDto(UUID id, UUID yearId, String code, String label) {}
}
