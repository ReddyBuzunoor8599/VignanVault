-- ==============================================================================
-- VignanVault - Phase 4 Final Remediation: Outbox Lease Ownership Token
-- ==============================================================================

ALTER TABLE storage_deletion_outbox
    ADD COLUMN IF NOT EXISTS lease_token UUID;
