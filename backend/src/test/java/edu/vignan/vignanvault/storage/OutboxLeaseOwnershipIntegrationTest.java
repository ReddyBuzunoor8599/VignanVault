package edu.vignan.vignanvault.storage;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class OutboxLeaseOwnershipIntegrationTest {

    @Autowired private StorageOutboxService outboxService;
    @Autowired private StorageDeletionOutboxRepository outboxRepository;
    @Autowired private InMemoryStorageService storageService;
    @Autowired private StorageProperties storageProperties;
    @Autowired private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        outboxRepository.deleteAll();
        storageService.clear();
    }

    @AfterEach
    void tearDown() {
        outboxRepository.deleteAll();
        storageService.clear();
    }

    @Test
    void staleWorkerCompletion_cannotOverwriteNewerWorkerState() {
        String bucket = storageProperties.getBucket();
        String key = "offerings/test/files/stale-complete";
        storageService.putDirect(bucket, key, "data".getBytes(StandardCharsets.UTF_8), "application/pdf");
        outboxService.enqueueDeletion(bucket, key, "Test stale complete");

        // Worker 1 claims job
        StorageOutboxService.ClaimedJob staleJob = outboxService.claimNextSingleJob();
        assertNotNull(staleJob);
        assertNotNull(staleJob.leaseToken());

        // Simulate lease expiry and Worker 2 reclaiming + failing permanently
        jdbcTemplate.update(
                "UPDATE storage_deletion_outbox SET lease_expires_at = DATEADD('HOUR', -24, CURRENT_TIMESTAMP) WHERE id = ?",
                staleJob.id()
        );
        StorageOutboxService.ClaimedJob newerJob = outboxService.claimNextSingleJob();
        assertNotNull(newerJob);
        assertNotEquals(staleJob.leaseToken(), newerJob.leaseToken());

        // Simulate Worker 2 exhausting retries -> FAILED
        for (int i = 0; i < storageProperties.getOutboxMaxRetries() - 1; i++) {
            assertTrue(outboxService.recordFailureIfOwned(newerJob, "err " + i));
            jdbcTemplate.update(
                    "UPDATE storage_deletion_outbox SET next_retry_at = DATEADD('HOUR', -24, CURRENT_TIMESTAMP) WHERE id = ?",
                    newerJob.id()
            );
            newerJob = outboxService.claimNextSingleJob();
            assertNotNull(newerJob);
        }
        assertTrue(outboxService.recordFailureIfOwned(newerJob, "final failure"));
        assertEquals(StorageDeletionOutboxStatus.FAILED, outboxRepository.findById(staleJob.id()).orElseThrow().getStatus());

        // Stale Worker 1 finally wakes up and tries to mark COMPLETED with its old lease token -> rejected (false)
        assertFalse(outboxService.markCompletedIfOwned(staleJob.id(), staleJob.leaseToken()));
        assertEquals(StorageDeletionOutboxStatus.FAILED, outboxRepository.findById(staleJob.id()).orElseThrow().getStatus());
    }

    @Test
    void staleWorkerFailure_cannotOverwriteNewerWorkerCompletedState() {
        String bucket = storageProperties.getBucket();
        String key = "offerings/test/files/stale-fail";
        storageService.putDirect(bucket, key, "data".getBytes(StandardCharsets.UTF_8), "application/pdf");
        outboxService.enqueueDeletion(bucket, key, "Test stale fail");

        // Worker 1 claims job
        StorageOutboxService.ClaimedJob staleJob = outboxService.claimNextSingleJob();
        assertNotNull(staleJob);

        // Simulate lease expiry and Worker 2 reclaiming + completing
        jdbcTemplate.update(
                "UPDATE storage_deletion_outbox SET lease_expires_at = DATEADD('HOUR', -24, CURRENT_TIMESTAMP) WHERE id = ?",
                staleJob.id()
        );
        StorageOutboxService.ClaimedJob newerJob = outboxService.claimNextSingleJob();
        assertNotNull(newerJob);
        assertNotEquals(staleJob.leaseToken(), newerJob.leaseToken());

        outboxService.processClaimedJob(newerJob);
        assertEquals(StorageDeletionOutboxStatus.COMPLETED, outboxRepository.findById(staleJob.id()).orElseThrow().getStatus());

        // Stale Worker 1 hits timeout and tries to recordFailure with old lease token -> rejected (false)
        assertFalse(outboxService.recordFailureIfOwned(staleJob, "stale timeout"));
        assertEquals(StorageDeletionOutboxStatus.COMPLETED, outboxRepository.findById(staleJob.id()).orElseThrow().getStatus());
    }
}
