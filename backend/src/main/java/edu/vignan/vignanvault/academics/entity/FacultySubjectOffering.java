package edu.vignan.vignanvault.academics.entity;

import edu.vignan.vignanvault.auth.entity.User;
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
@Table(name = "faculty_subject_offerings")
public class FacultySubjectOffering {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private User faculty;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "offering_id", nullable = false)
    private SubjectOffering offering;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by", nullable = false)
    private User assignedBy;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    protected FacultySubjectOffering() {}

    public FacultySubjectOffering(User faculty, SubjectOffering offering, User assignedBy) {
        this.faculty = faculty;
        this.offering = offering;
        this.assignedBy = assignedBy;
    }

    @PrePersist
    void onCreate() {
        this.assignedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public User getFaculty() { return faculty; }
    public SubjectOffering getOffering() { return offering; }
    public User getAssignedBy() { return assignedBy; }
    public Instant getAssignedAt() { return assignedAt; }
}
