package edu.vignan.vignanvault.academics.repository;

import edu.vignan.vignanvault.academics.entity.Branch;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    Optional<Branch> findByCodeIgnoreCase(String code);
}
