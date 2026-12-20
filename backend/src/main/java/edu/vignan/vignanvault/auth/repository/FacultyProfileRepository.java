package edu.vignan.vignanvault.auth.repository;

import edu.vignan.vignanvault.auth.entity.FacultyProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyProfileRepository extends JpaRepository<FacultyProfile, UUID> {
    boolean existsByEmployeeIdIgnoreCase(String employeeId);
}
