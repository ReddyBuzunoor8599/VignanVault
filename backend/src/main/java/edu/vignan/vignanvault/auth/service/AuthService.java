package edu.vignan.vignanvault.auth.service;

import edu.vignan.vignanvault.academics.entity.AcademicYear;
import edu.vignan.vignanvault.academics.entity.Branch;
import edu.vignan.vignanvault.academics.entity.Semester;
import edu.vignan.vignanvault.academics.repository.AcademicYearRepository;
import edu.vignan.vignanvault.academics.repository.BranchRepository;
import edu.vignan.vignanvault.academics.repository.SemesterRepository;
import edu.vignan.vignanvault.auth.dto.AuthResponse;
import edu.vignan.vignanvault.auth.dto.LoginRequest;
import edu.vignan.vignanvault.auth.dto.StudentRegisterRequest;
import edu.vignan.vignanvault.auth.dto.UserResponse;
import edu.vignan.vignanvault.auth.entity.RefreshToken;
import edu.vignan.vignanvault.auth.entity.Role;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.StudentProfile;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import edu.vignan.vignanvault.auth.repository.RefreshTokenRepository;
import edu.vignan.vignanvault.auth.repository.RoleRepository;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import edu.vignan.vignanvault.common.exception.ApiException;
import edu.vignan.vignanvault.security.JwtService;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    public record LoginResult(AuthResponse authResponse, String rawRefreshToken) {}

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final BranchRepository branchRepository;
    private final AcademicYearRepository yearRepository;
    private final SemesterRepository semesterRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            StudentProfileRepository studentProfileRepository,
            RefreshTokenRepository refreshTokenRepository,
            BranchRepository branchRepository,
            AcademicYearRepository yearRepository,
            SemesterRepository semesterRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.branchRepository = branchRepository;
        this.yearRepository = yearRepository;
        this.semesterRepository = semesterRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        validateAccountEligibility(user);

        return issueTokensForUser(user);
    }

    @Transactional
    public UserResponse registerStudent(StudentRegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedRoll = request.rollNumber().trim().toUpperCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        if (studentProfileRepository.existsByRollNumberIgnoreCase(normalizedRoll)) {
            throw new ApiException(HttpStatus.CONFLICT, "A student with this roll number is already registered.");
        }

        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseThrow(() -> new IllegalStateException("STUDENT role not seeded."));

        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid branch ID."));

        AcademicYear year = yearRepository.findById(request.currentYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid academic year ID."));

        Semester semester = semesterRepository.findByIdAndYearId(request.currentSemesterId(), year.getId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Selected semester does not belong to the selected academic year."
                ));

        User user = new User(
                studentRole,
                request.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.phone() != null ? request.phone().trim() : null
        );
        user = userRepository.save(user);

        StudentProfile profile = new StudentProfile(
                user,
                normalizedRoll,
                request.admissionBatch().trim(),
                branch,
                year,
                semester,
                request.section().trim()
        );
        studentProfileRepository.save(profile);

        return userMapper.toResponse(user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token is missing.");
        }

        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token."));

        User user = existing.getUser();

        if (existing.isRevoked()) {
            // Reuse detected: revoke all active refresh tokens for this user to contain compromise
            log.warn("Refresh token reuse detected for userId={}; revoking all active tokens.", user.getId());
            refreshTokenRepository.revokeAllActiveByUserId(user.getId());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token reuse detected. Please log in again.");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token has expired. Please log in again.");
        }

        validateAccountEligibility(user);

        // Rotate: revoke old token and issue a fresh pair
        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        return issueTokensForUser(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        return userMapper.toResponse(user);
    }

    private void validateAccountEligibility(User user) {
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated.");
        }
        if (user.getRole().getName() == RoleName.STUDENT) {
            StudentProfile sp = studentProfileRepository.findById(user.getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Student profile not found."));
            if (sp.getVerificationStatus() == VerificationStatus.PENDING) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Your student account is pending administrator verification.");
            }
            if (sp.getVerificationStatus() == VerificationStatus.REJECTED) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Your student registration was rejected.");
            }
        }
    }

    private LoginResult issueTokensForUser(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole().getName());
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();
        String refreshHash = jwtService.hashRefreshToken(rawRefreshToken);
        Instant expiresAt = Instant.now().plusMillis(jwtService.getRefreshExpirationMs());

        refreshTokenRepository.save(new RefreshToken(user, refreshHash, expiresAt));

        AuthResponse response = new AuthResponse(
                accessToken,
                jwtService.getAccessExpirationSeconds(),
                userMapper.toResponse(user)
        );
        return new LoginResult(response, rawRefreshToken);
    }
}
