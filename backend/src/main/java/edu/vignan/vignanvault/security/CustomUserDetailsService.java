package edu.vignan.vignanvault.security;

import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.StudentProfile;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import java.util.UUID;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository
    ) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return toPrincipal(user);
    }

    @Transactional(readOnly = true)
    public UserPrincipal loadUserById(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return toPrincipal(user);
    }

    private UserPrincipal toPrincipal(User user) {
        VerificationStatus status = null;
        if (user.getRole().getName() == RoleName.STUDENT) {
            status = studentProfileRepository.findById(user.getId())
                    .map(StudentProfile::getVerificationStatus)
                    .orElse(VerificationStatus.PENDING);
        }
        return new UserPrincipal(user, status);
    }
}
