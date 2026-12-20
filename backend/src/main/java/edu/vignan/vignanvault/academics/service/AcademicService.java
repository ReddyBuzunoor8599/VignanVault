package edu.vignan.vignanvault.academics.service;

import edu.vignan.vignanvault.academics.dto.AcademicMetadataResponse;
import edu.vignan.vignanvault.academics.dto.AssignFacultyRequest;
import edu.vignan.vignanvault.academics.dto.CreateOfferingRequest;
import edu.vignan.vignanvault.academics.dto.CreateSubjectRequest;
import edu.vignan.vignanvault.academics.dto.SubjectOfferingResponse;
import edu.vignan.vignanvault.academics.dto.SubjectResponse;
import edu.vignan.vignanvault.academics.entity.AcademicYear;
import edu.vignan.vignanvault.academics.entity.Branch;
import edu.vignan.vignanvault.academics.entity.FacultySubjectOffering;
import edu.vignan.vignanvault.academics.entity.Semester;
import edu.vignan.vignanvault.academics.entity.Subject;
import edu.vignan.vignanvault.academics.entity.SubjectOffering;
import edu.vignan.vignanvault.academics.repository.AcademicYearRepository;
import edu.vignan.vignanvault.academics.repository.BranchRepository;
import edu.vignan.vignanvault.academics.repository.FacultySubjectOfferingRepository;
import edu.vignan.vignanvault.academics.repository.SemesterRepository;
import edu.vignan.vignanvault.academics.repository.SubjectOfferingRepository;
import edu.vignan.vignanvault.academics.repository.SubjectRepository;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.StudentProfile;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import edu.vignan.vignanvault.common.exception.ApiException;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcademicService {

    private final BranchRepository branchRepository;
    private final AcademicYearRepository yearRepository;
    private final SemesterRepository semesterRepository;
    private final SubjectRepository subjectRepository;
    private final SubjectOfferingRepository offeringRepository;
    private final FacultySubjectOfferingRepository facultyOfferingRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;

    public AcademicService(
            BranchRepository branchRepository,
            AcademicYearRepository yearRepository,
            SemesterRepository semesterRepository,
            SubjectRepository subjectRepository,
            SubjectOfferingRepository offeringRepository,
            FacultySubjectOfferingRepository facultyOfferingRepository,
            StudentProfileRepository studentProfileRepository,
            UserRepository userRepository
    ) {
        this.branchRepository = branchRepository;
        this.yearRepository = yearRepository;
        this.semesterRepository = semesterRepository;
        this.subjectRepository = subjectRepository;
        this.offeringRepository = offeringRepository;
        this.facultyOfferingRepository = facultyOfferingRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AcademicMetadataResponse getMetadata() {
        List<AcademicMetadataResponse.BranchDto> branches = branchRepository.findAll().stream()
                .sorted(Comparator.comparing(Branch::getCode))
                .map(b -> new AcademicMetadataResponse.BranchDto(b.getId(), b.getCode(), b.getName()))
                .toList();

        List<AcademicMetadataResponse.AcademicYearDto> years = yearRepository.findAll().stream()
                .sorted(Comparator.comparingInt(AcademicYear::getYearNumber))
                .map(y -> new AcademicMetadataResponse.AcademicYearDto(
                        y.getId(), y.getYearNumber(), y.getLabel(), y.getShortLabel()))
                .toList();

        List<AcademicMetadataResponse.SemesterDto> semesters = semesterRepository.findAll().stream()
                .sorted(Comparator.comparing(Semester::getCode))
                .map(s -> new AcademicMetadataResponse.SemesterDto(
                        s.getId(), s.getYear().getId(), s.getCode(), s.getLabel()))
                .toList();

        return new AcademicMetadataResponse(branches, years, semesters);
    }

    @Transactional
    public SubjectResponse createSubject(CreateSubjectRequest request) {
        String code = request.code().trim().toUpperCase();
        if (subjectRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "A subject with code " + code + " already exists.");
        }

        Subject subject = new Subject(
                code,
                request.name().trim(),
                request.shortName().trim(),
                request.type(),
                request.credits(),
                request.icon() != null ? request.icon().trim() : null,
                request.description() != null ? request.description().trim() : null
        );
        subject = subjectRepository.save(subject);
        return toSubjectResponse(subject);
    }

    @Transactional
    public SubjectOfferingResponse createOffering(CreateOfferingRequest request) {
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid subject ID."));
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid branch ID."));
        AcademicYear year = yearRepository.findById(request.academicYearId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid academic year ID."));
        Semester semester = semesterRepository.findByIdAndYearId(request.semesterId(), year.getId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Selected semester does not belong to the selected academic year."
                ));

        String section = request.section().trim();
        if (offeringRepository.existsBySubjectIdAndBranchIdAndAcademicYearIdAndSemesterIdAndSectionIgnoreCase(
                subject.getId(), branch.getId(), year.getId(), semester.getId(), section)) {
            throw new ApiException(HttpStatus.CONFLICT, "This subject offering already exists.");
        }

        SubjectOffering offering = new SubjectOffering(subject, branch, year, semester, section);
        offering = offeringRepository.save(offering);
        return toOfferingResponse(offering);
    }

    @Transactional
    public SubjectOfferingResponse assignFaculty(UUID offeringId, AssignFacultyRequest request, UUID adminUserId) {
        SubjectOffering offering = offeringRepository.findById(offeringId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject offering not found."));

        User faculty = userRepository.findById(request.facultyId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Faculty user not found."));
        if (faculty.getRole().getName() != RoleName.FACULTY) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target user is not a faculty member.");
        }
        if (!faculty.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target faculty account is inactive.");
        }

        if (facultyOfferingRepository.existsByFacultyIdAndOfferingId(faculty.getId(), offeringId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Faculty member is already assigned to this offering.");
        }

        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Admin user not found."));

        facultyOfferingRepository.save(new FacultySubjectOffering(faculty, offering, admin));
        return toOfferingResponse(offering);
    }

    @Transactional(readOnly = true)
    public List<SubjectOfferingResponse> getOfferingsForStudent(UUID studentUserId) {
        StudentProfile sp = studentProfileRepository.findById(studentUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Student profile not found."));

        return offeringRepository.findByBranchIdAndAcademicYearIdAndSemesterIdAndSectionIgnoreCase(
                        sp.getBranch().getId(),
                        sp.getCurrentYear().getId(),
                        sp.getCurrentSemester().getId(),
                        sp.getSection()
                ).stream()
                .map(this::toOfferingResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectOfferingResponse> getOfferingsForFaculty(UUID facultyUserId) {
        return facultyOfferingRepository.findByFacultyId(facultyUserId).stream()
                .map(FacultySubjectOffering::getOffering)
                .map(this::toOfferingResponse)
                .toList();
    }

    private SubjectResponse toSubjectResponse(Subject s) {
        return new SubjectResponse(
                s.getId(),
                s.getCode(),
                s.getName(),
                s.getShortName(),
                s.getType(),
                s.getCredits(),
                s.getIcon(),
                s.getDescription()
        );
    }

    private SubjectOfferingResponse toOfferingResponse(SubjectOffering o) {
        List<String> facultyNames = facultyOfferingRepository.findByOfferingId(o.getId()).stream()
                .map(fso -> fso.getFaculty().getName())
                .sorted()
                .toList();

        return new SubjectOfferingResponse(
                o.getId(),
                o.getSubject().getId(),
                o.getSubject().getCode(),
                o.getSubject().getName(),
                o.getSubject().getShortName(),
                o.getSubject().getType(),
                o.getSubject().getCredits(),
                o.getSubject().getIcon(),
                o.getSubject().getDescription(),
                o.getBranch().getId(),
                o.getBranch().getCode(),
                o.getAcademicYear().getId(),
                o.getAcademicYear().getLabel(),
                o.getSemester().getId(),
                o.getSemester().getCode(),
                o.getSection(),
                facultyNames
        );
    }
}
