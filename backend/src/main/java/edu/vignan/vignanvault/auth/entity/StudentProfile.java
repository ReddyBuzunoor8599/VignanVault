package edu.vignan.vignanvault.auth.entity;

import edu.vignan.vignanvault.academics.entity.AcademicYear;
import edu.vignan.vignanvault.academics.entity.Branch;
import edu.vignan.vignanvault.academics.entity.Semester;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_profiles")
public class StudentProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "roll_number", nullable = false, unique = true, length = 32)
    private String rollNumber;

    @Column(name = "admission_batch", nullable = false, length = 32)
    private String admissionBatch;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "current_year_id", nullable = false)
    private AcademicYear currentYear;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "current_semester_id", nullable = false)
    private Semester currentSemester;

    @Column(nullable = false, length = 32)
    private String section;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 24)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "verified_by")
    private UUID verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    protected StudentProfile() {}

    public StudentProfile(
            User user,
            String rollNumber,
            String admissionBatch,
            Branch branch,
            AcademicYear currentYear,
            Semester currentSemester,
            String section
    ) {
        this.user = user;
        this.rollNumber = rollNumber.toUpperCase();
        this.admissionBatch = admissionBatch;
        this.branch = branch;
        this.currentYear = currentYear;
        this.currentSemester = currentSemester;
        this.section = section;
        this.verificationStatus = VerificationStatus.PENDING;
    }

    public UUID getUserId() { return userId; }
    public User getUser() { return user; }
    public String getRollNumber() { return rollNumber; }
    public String getAdmissionBatch() { return admissionBatch; }
    public Branch getBranch() { return branch; }
    public AcademicYear getCurrentYear() { return currentYear; }
    public Semester getCurrentSemester() { return currentSemester; }
    public String getSection() { return section; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public UUID getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }

    public void setCurrentYear(AcademicYear currentYear) { this.currentYear = currentYear; }
    public void setCurrentSemester(Semester currentSemester) { this.currentSemester = currentSemester; }
    public void setSection(String section) { this.section = section; }

    public void markVerified(VerificationStatus status, UUID adminUserId) {
        this.verificationStatus = status;
        this.verifiedBy = adminUserId;
        this.verifiedAt = Instant.now();
    }
}
