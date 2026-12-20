package edu.vignan.vignanvault.academics.dto;

import edu.vignan.vignanvault.academics.entity.SubjectType;
import java.util.List;
import java.util.UUID;

public record SubjectOfferingResponse(
        UUID id,
        UUID subjectId,
        String subjectCode,
        String subjectName,
        String shortName,
        SubjectType type,
        int credits,
        String icon,
        String description,
        UUID branchId,
        String branchCode,
        UUID academicYearId,
        String yearLabel,
        UUID semesterId,
        String semesterCode,
        String section,
        List<String> facultyNames
) {}
