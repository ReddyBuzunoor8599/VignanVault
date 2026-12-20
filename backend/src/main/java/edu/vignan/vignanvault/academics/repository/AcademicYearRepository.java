package edu.vignan.vignanvault.academics.repository;

import edu.vignan.vignanvault.academics.entity.AcademicYear;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, UUID> {
}
