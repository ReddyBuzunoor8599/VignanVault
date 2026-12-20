-- ==============================================================================
-- VignanVault - Phase 4: File Integrity & Outbox Indexes
-- ==============================================================================
-- Enforces that files.current_version_id can only reference a file_versions row
-- belonging to the exact same file (id, current_version_id) -> (file_id, id).

ALTER TABLE file_versions
    ADD CONSTRAINT uq_file_versions_file_id_id UNIQUE (file_id, id);

ALTER TABLE files
    DROP CONSTRAINT IF EXISTS fk_files_current_version;

ALTER TABLE files
    ADD CONSTRAINT fk_files_current_version_same_file
    FOREIGN KEY (id, current_version_id)
    REFERENCES file_versions(file_id, id);

CREATE INDEX IF NOT EXISTS idx_files_offering_deleted
    ON files(offering_id, is_deleted, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_file_versions_file_version_desc
    ON file_versions(file_id, version_number DESC);

CREATE INDEX IF NOT EXISTS idx_download_history_file
    ON download_history(file_id, downloaded_at DESC);

CREATE INDEX IF NOT EXISTS idx_storage_outbox_bucket_path
    ON storage_deletion_outbox(bucket_name, storage_path);
