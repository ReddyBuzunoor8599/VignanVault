package edu.vignan.vignanvault.files.entity;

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
@Table(name = "download_history")
public class DownloadHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", nullable = false)
    private FileEntity file;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private FileVersion version;

    @Column(name = "downloaded_at", nullable = false, updatable = false)
    private Instant downloadedAt;

    protected DownloadHistory() {}

    public DownloadHistory(User user, FileEntity file, FileVersion version) {
        this.user = user;
        this.file = file;
        this.version = version;
    }

    @PrePersist
    void onCreate() {
        this.downloadedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public FileEntity getFile() { return file; }
    public FileVersion getVersion() { return version; }
    public Instant getDownloadedAt() { return downloadedAt; }
}
