package edu.vignan.vignanvault.academics.repository;

import edu.vignan.vignanvault.academics.entity.FacultySubjectOffering;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultySubjectOfferingRepository extends JpaRepository<FacultySubjectOffering, UUID> {

    boolean existsByFacultyIdAndOfferingId(UUID facultyId, UUID offeringId);

    List<FacultySubjectOffering> findByFacultyId(UUID facultyId);

    List<FacultySubjectOffering> findByOfferingId(UUID offeringId);
}
