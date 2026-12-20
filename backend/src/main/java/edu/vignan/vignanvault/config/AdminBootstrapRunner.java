package edu.vignan.vignanvault.config;

import edu.vignan.vignanvault.auth.entity.Role;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.repository.RoleRepository;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bootstraps the initial ADMIN account strictly from environment variables
 * when no ADMIN user exists in the database.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrapRunner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${vignanvault.bootstrap.admin.name:}") String adminName,
            @Value("${vignanvault.bootstrap.admin.email:}") String adminEmail,
            @Value("${vignanvault.bootstrap.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRoleName(RoleName.ADMIN)) {
            return;
        }
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("No ADMIN user found and BOOTSTRAP_ADMIN_EMAIL/PASSWORD not set; skipping admin bootstrap.");
            return;
        }
        if (adminPassword.length() < 8) {
            throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD must be at least 8 characters.");
        }

        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role not seeded."));

        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalStateException("Cannot bootstrap admin: email already exists with a different role.");
        }

        String displayName = (adminName != null && !adminName.isBlank()) ? adminName.trim() : "System Administrator";
        User admin = new User(
                adminRole,
                displayName,
                normalizedEmail,
                passwordEncoder.encode(adminPassword),
                null
        );
        userRepository.save(admin);
        log.info("Initial ADMIN account provisioned for {}", normalizedEmail);
    }
}
