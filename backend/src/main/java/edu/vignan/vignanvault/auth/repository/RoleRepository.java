package edu.vignan.vignanvault.auth.repository;

import edu.vignan.vignanvault.auth.entity.Role;
import edu.vignan.vignanvault.auth.entity.RoleName;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByName(RoleName name);
}
