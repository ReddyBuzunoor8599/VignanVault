package edu.vignan.vignanvault.files.entity;

import edu.vignan.vignanvault.academics.entity.SubjectOffering;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.folders.entity.Folder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "files")
public class FileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offering_id", nullable = false)
    private SubjectOffering offering;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id")
    private Folder folder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_version_id")
    private FileVersion currentVersion;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 255)
    private String topic;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "download_count", nullable = false)
    private long downloadCount = 0L;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted = false;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by")
    private UUID deletedBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FileEntity() {}

    public FileEntity(
            SubjectOffering offering,
            Folder folder,
            String title,
            String topic,
            String description,
            User createdBy
    ) {
        this.offering = offering;
        this.folder = folder;
        this.title = title;
        this.topic = topic;
        this.description = description;
        this.createdBy = createdBy;
        this.deleted = false;
        this.downloadCount = 0L;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public SubjectOffering getOffering() { return offering; }
    public Folder getFolder() { return folder; }
    public FileVersion getCurrentVersion() { return currentVersion; }
    public String getTitle() { return title; }
    public String getTopic() { return topic; }
    public String getDescription() { return description; }
    public long getDownloadCount() { return downloadCount; }
    public boolean isDeleted() { return deleted; }
    public Instant getDeletedAt() { return deletedAt; }
    public UUID getDeletedBy() { return deletedBy; }
    public User getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setCurrentVersion(FileVersion currentVersion) { this.currentVersion = currentVersion; }
    public void setTitle(String title) { this.title = title; }
    public void setTopic(String topic) { this.topic = topic; }
    public void setDescription(String description) { this.description = description; }
    public void incrementDownloadCount() { this.downloadCount += 1; }

    public void markDeleted(UUID deletedByUserId) {
        this.deleted = true;
        this.deletedAt = Instant.now();
        this.deletedBy = deletedByUserId;
    }
}
