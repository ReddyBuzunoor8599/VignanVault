-- ==============================================================================
-- VignanVault - Phase 4 Remediation: Outbox Processing Status & Lease Recovery
-- ==============================================================================

ALTER TABLE storage_deletion_outbox
    DROP CONSTRAINT IF EXISTS storage_deletion_outbox_status_check;

ALTER TABLE storage_deletion_outbox
    ADD CONSTRAINT chk_storage_outbox_status
    CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED'));

ALTER TABLE storage_deletion_outbox
    ADD COLUMN IF NOT EXISTS lease_expires_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_storage_outbox_claimable
    ON storage_deletion_outbox(status, next_retry_at, lease_expires_at)
    WHERE status IN ('PENDING', 'PROCESSING');
