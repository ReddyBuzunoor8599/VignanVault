package edu.vignan.vignanvault.academics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "academic_years")
public class AcademicYear {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "year_number", nullable = false, unique = true)
    private int yearNumber;

    @Column(nullable = false, length = 64)
    private String label;

    @Column(name = "short_label", nullable = false, length = 32)
    private String shortLabel;

    protected AcademicYear() {}

    public AcademicYear(int yearNumber, String label, String shortLabel) {
        this.yearNumber = yearNumber;
        this.label = label;
        this.shortLabel = shortLabel;
    }

    public UUID getId() { return id; }
    public int getYearNumber() { return yearNumber; }
    public String getLabel() { return label; }
    public String getShortLabel() { return shortLabel; }
}
