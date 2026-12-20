package edu.vignan.vignanvault.academics.repository;

import edu.vignan.vignanvault.academics.entity.Subject;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    boolean existsByCodeIgnoreCase(String code);
}
