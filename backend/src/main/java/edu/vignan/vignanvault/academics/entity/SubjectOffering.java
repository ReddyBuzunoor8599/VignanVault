package edu.vignan.vignanvault.academics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subject_offerings")
public class SubjectOffering {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @Column(nullable = false, length = 32)
    private String section;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SubjectOffering() {}

    public SubjectOffering(
            Subject subject,
            Branch branch,
            AcademicYear academicYear,
            Semester semester,
            String section
    ) {
        this.subject = subject;
        this.branch = branch;
        this.academicYear = academicYear;
        this.semester = semester;
        this.section = section;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Subject getSubject() { return subject; }
    public Branch getBranch() { return branch; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public Semester getSemester() { return semester; }
    public String getSection() { return section; }
    public Instant getCreatedAt() { return createdAt; }
}
