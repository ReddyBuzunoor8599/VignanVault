package edu.vignan.vignanvault.academics.repository;

import edu.vignan.vignanvault.academics.entity.SubjectOffering;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectOfferingRepository extends JpaRepository<SubjectOffering, UUID> {

    boolean existsBySubjectIdAndBranchIdAndAcademicYearIdAndSemesterIdAndSectionIgnoreCase(
            UUID subjectId,
            UUID branchId,
            UUID academicYearId,
            UUID semesterId,
            String section
    );

    List<SubjectOffering> findByBranchIdAndAcademicYearIdAndSemesterIdAndSectionIgnoreCase(
            UUID branchId,
            UUID academicYearId,
            UUID semesterId,
            String section
    );
}
