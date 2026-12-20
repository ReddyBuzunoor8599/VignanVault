package edu.vignan.vignanvault.admin.service;

import edu.vignan.vignanvault.academics.entity.AcademicYear;
import edu.vignan.vignanvault.academics.entity.Semester;
import edu.vignan.vignanvault.academics.repository.AcademicYearRepository;
import edu.vignan.vignanvault.academics.repository.SemesterRepository;
import edu.vignan.vignanvault.admin.dto.CreateFacultyRequest;
import edu.vignan.vignanvault.admin.dto.StudentProgressionRequest;
import edu.vignan.vignanvault.admin.dto.VerifyStudentRequest;
import edu.vignan.vignanvault.auth.dto.UserResponse;
import edu.vignan.vignanvault.auth.entity.FacultyProfile;
import edu.vignan.vignanvault.auth.entity.Role;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.StudentProfile;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import edu.vignan.vignanvault.auth.repository.FacultyProfileRepository;
import edu.vignan.vignanvault.auth.repository.RoleRepository;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import edu.vignan.vignanvault.auth.service.UserMapper;
import edu.vignan.vignanvault.common.exception.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private static final long DEFAULT_FACULTY_QUOTA_BYTES = 5_368_709_120L; // 5 GB

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AcademicYearRepository yearRepository;
    private final SemesterRepository semesterRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public AdminService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            FacultyProfileRepository facultyProfileRepository,
            StudentProfileRepository studentProfileRepository,
            AcademicYearRepository yearRepository,
            SemesterRepository semesterRepository,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.facultyProfileRepository = facultyProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.yearRepository = yearRepository;
        this.semesterRepository = semesterRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse createFaculty(CreateFacultyRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedEmpId = request.employeeId().trim().toUpperCase();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        if (facultyProfileRepository.existsByEmployeeIdIgnoreCase(normalizedEmpId)) {
            throw new ApiException(HttpStatus.CONFLICT, "A faculty member with this employee ID already exists.");
        }

        Role facultyRole = roleRepository.findByName(RoleName.FACULTY)
                .orElseThrow(() -> new IllegalStateException("FACULTY role not seeded."));

        User user = new User(
                facultyRole,
                request.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.phone() != null ? request.phone().trim() : null
        );
        user = userRepository.save(user);

        long quota = request.storageQuotaBytes() != null
                ? request.storageQuotaBytes()
                : DEFAULT_FACULTY_QUOTA_BYTES;

        FacultyProfile profile = new FacultyProfile(
                user,
                normalizedEmpId,
                request.designation().trim(),
                request.department().trim(),
                request.office() != null ? request.office().trim() : null,
                quota
        );
        facultyProfileRepository.save(profile);

        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse verifyStudent(UUID studentId, VerifyStudentRequest request, UUID adminUserId) {
        if (request.status() == VerificationStatus.PENDING) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target verification status must be VERIFIED or REJECTED.");
        }

        StudentProfile profile = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found."));

        profile.markVerified(request.status(), adminUserId);
        studentProfileRepository.save(profile);

        return userMapper.toResponse(profile.getUser());
    }

    @Transactional
    public List<UserResponse> updateStudentProgression(StudentProgressionRequest request) {
        AcademicYear targetYear = yearRepository.findById(request.targetYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid target academic year ID."));

        Semester targetSemester = semesterRepository.findByIdAndYearId(request.targetSemesterId(), targetYear.getId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Target semester does not belong to the target academic year."
                ));

        List<StudentProfile> profiles = studentProfileRepository.findAllById(request.studentIds());
        if (profiles.size() != request.studentIds().size()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "One or more student IDs were not found.");
        }

        String section = request.targetSection().trim();
        for (StudentProfile profile : profiles) {
            profile.setCurrentYear(targetYear);
            profile.setCurrentSemester(targetSemester);
            profile.setSection(section);
        }

        studentProfileRepository.saveAll(profiles);
        return profiles.stream()
                .map(sp -> userMapper.toResponse(sp.getUser()))
                .toList();
    }
}
