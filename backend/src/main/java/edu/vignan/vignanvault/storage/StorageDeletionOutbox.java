package edu.vignan.vignanvault.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "storage_deletion_outbox")
public class StorageDeletionOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "bucket_name", nullable = false, length = 128)
    private String bucketName;

    @Column(name = "storage_path", nullable = false, length = 512)
    private String storagePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private StorageDeletionOutboxStatus status = StorageDeletionOutboxStatus.PENDING;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "next_retry_at", nullable = false)
    private Instant nextRetryAt;

    @Column(name = "lease_expires_at")
    private Instant leaseExpiresAt;

    @Column(name = "lease_token")
    private UUID leaseToken;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    protected StorageDeletionOutbox() {}

    public StorageDeletionOutbox(String bucketName, String storagePath, String lastError) {
        this.bucketName = bucketName;
        this.storagePath = storagePath;
        this.lastError = lastError;
        this.status = StorageDeletionOutboxStatus.PENDING;
        this.retryCount = 0;
        this.nextRetryAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        if (this.nextRetryAt == null) {
            this.nextRetryAt = now;
        }
    }

    public UUID getId() { return id; }
    public String getBucketName() { return bucketName; }
    public String getStoragePath() { return storagePath; }
    public StorageDeletionOutboxStatus getStatus() { return status; }
    public int getRetryCount() { return retryCount; }
    public String getLastError() { return lastError; }
    public Instant getNextRetryAt() { return nextRetryAt; }
    public Instant getLeaseExpiresAt() { return leaseExpiresAt; }
    public UUID getLeaseToken() { return leaseToken; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getProcessedAt() { return processedAt; }

    public void markCompleted() {
        this.status = StorageDeletionOutboxStatus.COMPLETED;
        this.leaseExpiresAt = null;
        this.leaseToken = null;
        this.processedAt = Instant.now();
        this.lastError = null;
    }

    public void recordFailure(String error, int maxRetries, long baseRetrySeconds) {
        this.retryCount += 1;
        this.leaseExpiresAt = null;
        this.leaseToken = null;
        this.lastError = error != null && error.length() > 1000 ? error.substring(0, 1000) : error;
        if (this.retryCount >= maxRetries) {
            this.status = StorageDeletionOutboxStatus.FAILED;
            this.processedAt = Instant.now();
        } else {
            this.status = StorageDeletionOutboxStatus.PENDING;
            long delaySeconds = baseRetrySeconds * (1L << Math.min(this.retryCount - 1, 10));
            this.nextRetryAt = Instant.now().plusSeconds(delaySeconds);
        }
    }
}
