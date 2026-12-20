package edu.vignan.vignanvault.academics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "subjects")
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "short_name", nullable = false, length = 50)
    private String shortName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubjectType type;

    @Column(nullable = false)
    private int credits;

    @Column(length = 64)
    private String icon;

    @Column(columnDefinition = "TEXT")
    private String description;

    protected Subject() {}

    public Subject(
            String code,
            String name,
            String shortName,
            SubjectType type,
            int credits,
            String icon,
            String description
    ) {
        this.code = code.toUpperCase();
        this.name = name;
        this.shortName = shortName;
        this.type = type;
        this.credits = credits;
        this.icon = icon;
        this.description = description;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getShortName() { return shortName; }
    public SubjectType getType() { return type; }
    public int getCredits() { return credits; }
    public String getIcon() { return icon; }
    public String getDescription() { return description; }
}
