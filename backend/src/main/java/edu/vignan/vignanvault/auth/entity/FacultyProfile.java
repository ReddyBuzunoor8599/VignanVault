package edu.vignan.vignanvault.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "faculty_profiles")
public class FacultyProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "employee_id", nullable = false, unique = true, length = 32)
    private String employeeId;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(nullable = false, length = 150)
    private String department;

    @Column(length = 100)
    private String office;

    @Column(name = "storage_quota_bytes", nullable = false)
    private long storageQuotaBytes = 5368709120L;

    protected FacultyProfile() {}

    public FacultyProfile(
            User user,
            String employeeId,
            String designation,
            String department,
            String office,
            long storageQuotaBytes
    ) {
        this.user = user;
        this.employeeId = employeeId;
        this.designation = designation;
        this.department = department;
        this.office = office;
        this.storageQuotaBytes = storageQuotaBytes;
    }

    public UUID getUserId() { return userId; }
    public User getUser() { return user; }
    public String getEmployeeId() { return employeeId; }
    public String getDesignation() { return designation; }
    public String getDepartment() { return department; }
    public String getOffice() { return office; }
    public long getStorageQuotaBytes() { return storageQuotaBytes; }
}
