package edu.vignan.vignanvault.storage;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StorageDeletionOutboxRepository extends JpaRepository<StorageDeletionOutbox, UUID> {

    boolean existsByBucketNameAndStoragePathAndStatusIn(
            String bucketName,
            String storagePath,
            List<StorageDeletionOutboxStatus> statuses
    );

    @Query("""
            SELECT o FROM StorageDeletionOutbox o
            WHERE (o.status = 'PENDING' AND o.nextRetryAt <= :now)
               OR (o.status = 'PROCESSING' AND o.leaseExpiresAt <= :now)
            ORDER BY o.createdAt ASC
            """)
    List<StorageDeletionOutbox> findClaimableEntries(@Param("now") Instant now, Pageable pageable);

    @Modifying
    @Query("""
            UPDATE StorageDeletionOutbox o
            SET o.status = 'PROCESSING',
                o.leaseExpiresAt = :leaseExpiresAt,
                o.leaseToken = :leaseToken
            WHERE o.id = :id
              AND ((o.status = 'PENDING' AND o.nextRetryAt <= :now)
                   OR (o.status = 'PROCESSING' AND o.leaseExpiresAt <= :now))
            """)
    int claimIfAvailable(
            @Param("id") UUID id,
            @Param("now") Instant now,
            @Param("leaseExpiresAt") Instant leaseExpiresAt,
            @Param("leaseToken") UUID leaseToken
    );

    @Modifying
    @Query("""
            UPDATE StorageDeletionOutbox o
            SET o.status = 'COMPLETED',
                o.leaseExpiresAt = NULL,
                o.leaseToken = NULL,
                o.lastError = NULL,
                o.processedAt = :processedAt
            WHERE o.id = :id
              AND o.status = 'PROCESSING'
              AND o.leaseToken = :leaseToken
            """)
    int completeIfOwned(
            @Param("id") UUID id,
            @Param("leaseToken") UUID leaseToken,
            @Param("processedAt") Instant processedAt
    );

    @Modifying
    @Query("""
            UPDATE StorageDeletionOutbox o
            SET o.status = :nextStatus,
                o.retryCount = :nextRetryCount,
                o.lastError = :lastError,
                o.nextRetryAt = :nextRetryAt,
                o.leaseExpiresAt = NULL,
                o.leaseToken = NULL,
                o.processedAt = :processedAt
            WHERE o.id = :id
              AND o.status = 'PROCESSING'
              AND o.leaseToken = :leaseToken
            """)
    int failIfOwned(
            @Param("id") UUID id,
            @Param("leaseToken") UUID leaseToken,
            @Param("nextStatus") StorageDeletionOutboxStatus nextStatus,
            @Param("nextRetryCount") int nextRetryCount,
            @Param("lastError") String lastError,
            @Param("nextRetryAt") Instant nextRetryAt,
            @Param("processedAt") Instant processedAt
    );
}
