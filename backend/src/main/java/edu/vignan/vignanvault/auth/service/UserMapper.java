package edu.vignan.vignanvault.auth.service;

import edu.vignan.vignanvault.auth.dto.UserResponse;
import edu.vignan.vignanvault.auth.entity.FacultyProfile;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.StudentProfile;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.repository.FacultyProfileRepository;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    private final StudentProfileRepository studentProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;

    public UserMapper(
            StudentProfileRepository studentProfileRepository,
            FacultyProfileRepository facultyProfileRepository
    ) {
        this.studentProfileRepository = studentProfileRepository;
        this.facultyProfileRepository = facultyProfileRepository;
    }

    public UserResponse toResponse(User user) {
        UserResponse.StudentDetails studentDetails = null;
        UserResponse.FacultyDetails facultyDetails = null;

        if (user.getRole().getName() == RoleName.STUDENT) {
            StudentProfile sp = studentProfileRepository.findById(user.getId()).orElse(null);
            if (sp != null) {
                studentDetails = new UserResponse.StudentDetails(
                        sp.getRollNumber(),
                        sp.getAdmissionBatch(),
                        sp.getBranch().getId(),
                        sp.getBranch().getCode(),
                        sp.getCurrentYear().getId(),
                        sp.getCurrentYear().getLabel(),
                        sp.getCurrentSemester().getId(),
                        sp.getCurrentSemester().getCode(),
                        sp.getSection(),
                        sp.getVerificationStatus()
                );
            }
        } else if (user.getRole().getName() == RoleName.FACULTY) {
            FacultyProfile fp = facultyProfileRepository.findById(user.getId()).orElse(null);
            if (fp != null) {
                facultyDetails = new UserResponse.FacultyDetails(
                        fp.getEmployeeId(),
                        fp.getDesignation(),
                        fp.getDepartment(),
                        fp.getOffice(),
                        fp.getStorageQuotaBytes()
                );
            }
        }

        return new UserResponse(
                user.getId(),
                user.getRole().getName(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.isActive(),
                studentDetails,
                facultyDetails
        );
    }
}
