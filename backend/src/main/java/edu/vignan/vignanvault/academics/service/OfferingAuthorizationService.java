package edu.vignan.vignanvault.academics.service;

import edu.vignan.vignanvault.academics.entity.SubjectOffering;
import edu.vignan.vignanvault.academics.repository.FacultySubjectOfferingRepository;
import edu.vignan.vignanvault.academics.repository.SubjectOfferingRepository;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.StudentProfile;
import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import edu.vignan.vignanvault.common.exception.ApiException;
import edu.vignan.vignanvault.security.UserPrincipal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Centralizes offering-level read and write authorization checks.
 * Never trusts client-supplied user IDs or roles.
 */
@Service
public class OfferingAuthorizationService {

    private final SubjectOfferingRepository offeringRepository;
    private final FacultySubjectOfferingRepository facultyOfferingRepository;
    private final StudentProfileRepository studentProfileRepository;

    public OfferingAuthorizationService(
            SubjectOfferingRepository offeringRepository,
            FacultySubjectOfferingRepository facultyOfferingRepository,
            StudentProfileRepository studentProfileRepository
    ) {
        this.offeringRepository = offeringRepository;
        this.facultyOfferingRepository = facultyOfferingRepository;
        this.studentProfileRepository = studentProfileRepository;
    }

    @Transactional(readOnly = true)
    public SubjectOffering requireReadAccess(UUID offeringId, UserPrincipal principal) {
        SubjectOffering offering = offeringRepository.findById(offeringId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject offering not found."));

        if (principal.getRole() == RoleName.ADMIN) {
            return offering;
        }

        if (principal.getRole() == RoleName.FACULTY) {
            if (!facultyOfferingRepository.existsByFacultyIdAndOfferingId(principal.getId(), offeringId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You are not assigned to this subject offering.");
            }
            return offering;
        }

        if (principal.getRole() == RoleName.STUDENT) {
            StudentProfile sp = studentProfileRepository.findById(principal.getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Student profile not found."));
            if (sp.getVerificationStatus() != VerificationStatus.VERIFIED) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Your student account is not verified.");
            }
            boolean eligible = sp.getBranch().getId().equals(offering.getBranch().getId())
                    && sp.getCurrentYear().getId().equals(offering.getAcademicYear().getId())
                    && sp.getCurrentSemester().getId().equals(offering.getSemester().getId())
                    && sp.getSection().equalsIgnoreCase(offering.getSection());
            if (!eligible) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You do not have access to this subject offering.");
            }
            return offering;
        }

        throw new ApiException(HttpStatus.FORBIDDEN, "Access denied.");
    }

    @Transactional(readOnly = true)
    public SubjectOffering requireWriteAccess(UUID offeringId, UserPrincipal principal) {
        SubjectOffering offering = offeringRepository.findById(offeringId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject offering not found."));

        if (principal.getRole() == RoleName.ADMIN) {
            return offering;
        }

        if (principal.getRole() == RoleName.FACULTY) {
            if (!facultyOfferingRepository.existsByFacultyIdAndOfferingId(principal.getId(), offeringId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You are not assigned to this subject offering.");
            }
            return offering;
        }

        throw new ApiException(HttpStatus.FORBIDDEN, "Only assigned faculty or administrators can modify resources.");
    }
}
