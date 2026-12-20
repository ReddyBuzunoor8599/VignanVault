package edu.vignan.vignanvault.auth.repository;

import edu.vignan.vignanvault.auth.entity.StudentProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, UUID> {
    boolean existsByRollNumberIgnoreCase(String rollNumber);
}
