package edu.vignan.vignanvault.academics.repository;

import edu.vignan.vignanvault.academics.entity.Semester;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SemesterRepository extends JpaRepository<Semester, UUID> {
    Optional<Semester> findByIdAndYearId(UUID id, UUID yearId);
}
