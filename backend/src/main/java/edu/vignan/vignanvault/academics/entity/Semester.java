package edu.vignan.vignanvault.academics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "semesters")
public class Semester {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "year_id", nullable = false)
    private AcademicYear year;

    @Column(nullable = false, unique = true, length = 16)
    private String code;

    @Column(nullable = false, length = 64)
    private String label;

    protected Semester() {}

    public Semester(AcademicYear year, String code, String label) {
        this.year = year;
        this.code = code;
        this.label = label;
    }

    public UUID getId() { return id; }
    public AcademicYear getYear() { return year; }
    public String getCode() { return code; }
    public String getLabel() { return label; }
}
