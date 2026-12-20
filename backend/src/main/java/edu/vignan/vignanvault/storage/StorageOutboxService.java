package edu.vignan.vignanvault.storage;

import edu.vignan.vignanvault.files.repository.FileVersionRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Manages the retryable storage deletion outbox using per-job atomic lease claims,
 * unique fencing lease tokens, and short DB transactions outside HTTP calls.
 */
@Service
public class StorageOutboxService {

    private static final Logger log = LoggerFactory.getLogger(StorageOutboxService.class);

    private final StorageDeletionOutboxRepository outboxRepository;
    private final FileVersionRepository fileVersionRepository;
    private final StorageService storageService;
    private final StorageProperties properties;
    private final TransactionTemplate transactionTemplate;

    public StorageOutboxService(
            StorageDeletionOutboxRepository outboxRepository,
            FileVersionRepository fileVersionRepository,
            StorageService storageService,
            StorageProperties properties,
            TransactionTemplate transactionTemplate
    ) {
        this.outboxRepository = outboxRepository;
        this.fileVersionRepository = fileVersionRepository;
        this.storageService = storageService;
        this.properties = properties;
        this.transactionTemplate = transactionTemplate;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enqueueDeletion(String bucket, String storagePath, String reason) {
        boolean alreadyActive = outboxRepository.existsByBucketNameAndStoragePathAndStatusIn(
                bucket,
                storagePath,
                List.of(StorageDeletionOutboxStatus.PENDING, StorageDeletionOutboxStatus.PROCESSING)
        );
        if (alreadyActive) {
            return;
        }
        outboxRepository.save(new StorageDeletionOutbox(bucket, storagePath, reason));
        log.warn("Enqueued storage object for deletion cleanup: bucket={}, key={}", bucket, storagePath);
    }

    @Scheduled(fixedDelayString = "${vignanvault.supabase.outbox-poll-ms:60000}")
    public int processPendingDeletions() {
        int processed = 0;
        int maxPerRun = properties.getOutboxBatchSize();
        for (int i = 0; i < maxPerRun; i++) {
            ClaimedJob job = claimNextSingleJob();
            if (job == null) {
                break;
            }
            processed++;
            processClaimedJob(job);
        }
        return processed;
    }

    ClaimedJob claimNextSingleJob() {
        return transactionTemplate.execute(status -> {
            Instant now = Instant.now();
            Instant leaseUntil = now.plusSeconds(properties.getOutboxLeaseSeconds());
            List<StorageDeletionOutbox> candidates = outboxRepository.findClaimableEntries(
                    now,
                    PageRequest.of(0, properties.getOutboxBatchSize())
            );
            for (StorageDeletionOutbox candidate : candidates) {
                UUID leaseToken = UUID.randomUUID();
                int updated = outboxRepository.claimIfAvailable(candidate.getId(), now, leaseUntil, leaseToken);
                if (updated == 1) {
                    return new ClaimedJob(
                            candidate.getId(),
                            candidate.getBucketName(),
                            candidate.getStoragePath(),
                            leaseToken,
                            candidate.getRetryCount(),
                            candidate.getNextRetryAt()
                    );
                }
            }
            return null;
        });
    }

    void processClaimedJob(ClaimedJob job) {
        if (Boolean.TRUE.equals(transactionTemplate.execute(
                s -> fileVersionRepository.existsByStoragePath(job.storagePath())))) {
            log.info("Skipping outbox deletion because storage key is still referenced: {}", job.storagePath());
            markCompletedIfOwned(job.id(), job.leaseToken());
            return;
        }

        try {
            // Execute remote storage delete outside any database transaction
            storageService.delete(job.bucketName(), job.storagePath());
            markCompletedIfOwned(job.id(), job.leaseToken());
        } catch (Exception ex) {
            log.warn("Outbox deletion failed for key={}: {}", job.storagePath(), ex.getMessage());
            recordFailureIfOwned(job, ex.getMessage());
        }
    }

    boolean markCompletedIfOwned(UUID id, UUID leaseToken) {
        Integer updated = transactionTemplate.execute(status ->
                outboxRepository.completeIfOwned(id, leaseToken, Instant.now())
        );
        if (updated == null || updated == 0) {
            log.warn("Lost outbox lease ownership before completion for id={}; skipping update.", id);
            return false;
        }
        return true;
    }

    boolean recordFailureIfOwned(ClaimedJob job, String errorMessage) {
        Integer updated = transactionTemplate.execute(status -> {
            int nextRetryCount = job.retryCount() + 1;
            String truncatedError = errorMessage != null && errorMessage.length() > 1000
                    ? errorMessage.substring(0, 1000)
                    : errorMessage;
            Instant now = Instant.now();
            StorageDeletionOutboxStatus nextStatus;
            Instant nextRetryAt;
            Instant processedAt;

            if (nextRetryCount >= properties.getOutboxMaxRetries()) {
                nextStatus = StorageDeletionOutboxStatus.FAILED;
                nextRetryAt = job.nextRetryAt();
                processedAt = now;
            } else {
                nextStatus = StorageDeletionOutboxStatus.PENDING;
                long delaySeconds = properties.getOutboxRetryBaseSeconds()
                        * (1L << Math.min(nextRetryCount - 1, 10));
                nextRetryAt = now.plusSeconds(delaySeconds);
                processedAt = null;
            }

            return outboxRepository.failIfOwned(
                    job.id(),
                    job.leaseToken(),
                    nextStatus,
                    nextRetryCount,
                    truncatedError,
                    nextRetryAt,
                    processedAt
            );
        });
        if (updated == null || updated == 0) {
            log.warn("Lost outbox lease ownership before failure update for id={}; skipping update.", job.id());
            return false;
        }
        return true;
    }

    record ClaimedJob(
            UUID id,
            String bucketName,
            String storagePath,
            UUID leaseToken,
            int retryCount,
            Instant nextRetryAt
    ) {}
}
