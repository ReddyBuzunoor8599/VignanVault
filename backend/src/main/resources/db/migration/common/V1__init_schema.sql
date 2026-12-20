-- ==============================================================================
-- VignanVault - Initial Relational Schema (PostgreSQL / Supabase)
-- ==============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. Roles
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(32) NOT NULL UNIQUE
);

-- 2. Users
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    role_id UUID NOT NULL REFERENCES roles(id),
    name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(32),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_role_id ON users(role_id);

-- 3. Refresh Tokens (for HttpOnly cookie rotation)
CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);

-- 4. Academic Hierarchy
CREATE TABLE branches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL
);

CREATE TABLE academic_years (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    year_number INT NOT NULL UNIQUE CHECK (year_number BETWEEN 1 AND 6),
    label VARCHAR(64) NOT NULL,
    short_label VARCHAR(32) NOT NULL
);

CREATE TABLE semesters (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    year_id UUID NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    code VARCHAR(16) NOT NULL UNIQUE,
    label VARCHAR(64) NOT NULL,
    CONSTRAINT uq_semesters_year_id UNIQUE (year_id, id)
);

-- 5. Student & Faculty Profiles
CREATE TABLE student_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    roll_number VARCHAR(32) NOT NULL UNIQUE,
    admission_batch VARCHAR(32) NOT NULL,
    branch_id UUID NOT NULL REFERENCES branches(id),
    current_year_id UUID NOT NULL REFERENCES academic_years(id),
    current_semester_id UUID NOT NULL REFERENCES semesters(id),
    section VARCHAR(32) NOT NULL,
    verification_status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
        CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    verified_by UUID REFERENCES users(id),
    verified_at TIMESTAMPTZ,
    CONSTRAINT fk_student_year_semester
        FOREIGN KEY (current_year_id, current_semester_id)
        REFERENCES semesters(year_id, id)
);

CREATE INDEX idx_student_eligibility
    ON student_profiles(branch_id, current_year_id, current_semester_id, section);

CREATE TABLE faculty_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    employee_id VARCHAR(32) NOT NULL UNIQUE,
    designation VARCHAR(100) NOT NULL,
    department VARCHAR(150) NOT NULL,
    office VARCHAR(100),
    storage_quota_bytes BIGINT NOT NULL DEFAULT 5368709120 CHECK (storage_quota_bytes > 0)
);

-- 6. Subjects & Subject Offerings
CREATE TABLE subjects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    short_name VARCHAR(50) NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('THEORY', 'LAB')),
    credits INT NOT NULL CHECK (credits > 0),
    icon VARCHAR(64),
    description TEXT
);

CREATE TABLE subject_offerings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE RESTRICT,
    branch_id UUID NOT NULL REFERENCES branches(id) ON DELETE RESTRICT,
    academic_year_id UUID NOT NULL REFERENCES academic_years(id) ON DELETE RESTRICT,
    semester_id UUID NOT NULL REFERENCES semesters(id) ON DELETE RESTRICT,
    section VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_subject_offering
        UNIQUE (subject_id, branch_id, academic_year_id, semester_id, section),
    CONSTRAINT fk_offering_year_semester
        FOREIGN KEY (academic_year_id, semester_id)
        REFERENCES semesters(year_id, id)
);

CREATE INDEX idx_offerings_cohort
    ON subject_offerings(branch_id, academic_year_id, semester_id, section);

CREATE TABLE faculty_subject_offerings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    faculty_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    offering_id UUID NOT NULL REFERENCES subject_offerings(id) ON DELETE CASCADE,
    assigned_by UUID NOT NULL REFERENCES users(id),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_faculty_offering UNIQUE (faculty_id, offering_id)
);

CREATE INDEX idx_faculty_offerings_offering ON faculty_subject_offerings(offering_id);

-- 7. Folders (same-offering parent integrity + partial unique indexes + cycle prevention)
CREATE TABLE folders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    offering_id UUID NOT NULL REFERENCES subject_offerings(id) ON DELETE CASCADE,
    parent_id UUID,
    name VARCHAR(255) NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_folders_offering_id UNIQUE (offering_id, id),
    CONSTRAINT fk_folders_parent_same_offering
        FOREIGN KEY (offering_id, parent_id)
        REFERENCES folders(offering_id, id),
    CONSTRAINT chk_folders_not_self_parent
        CHECK (parent_id IS NULL OR parent_id <> id)
);

CREATE UNIQUE INDEX uq_active_root_folder_name
    ON folders (offering_id, LOWER(name))
    WHERE parent_id IS NULL AND is_deleted = FALSE;

CREATE UNIQUE INDEX uq_active_child_folder_name
    ON folders (offering_id, parent_id, LOWER(name))
    WHERE parent_id IS NOT NULL AND is_deleted = FALSE;

CREATE INDEX idx_folders_offering_parent ON folders(offering_id, parent_id, is_deleted);

CREATE OR REPLACE FUNCTION prevent_folder_cycle()
RETURNS TRIGGER AS $$
DECLARE
    ancestor_id UUID;
BEGIN
    IF NEW.parent_id IS NULL THEN
        RETURN NEW;
    END IF;

    ancestor_id := NEW.parent_id;
    WHILE ancestor_id IS NOT NULL LOOP
        IF ancestor_id = NEW.id THEN
            RAISE EXCEPTION 'Folder cycle detected: cannot move folder % into its own descendant', NEW.id;
        END IF;
        SELECT parent_id INTO ancestor_id FROM folders WHERE id = ancestor_id;
    END LOOP;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_folder_cycle
    BEFORE INSERT OR UPDATE OF parent_id ON folders
    FOR EACH ROW
    EXECUTE FUNCTION prevent_folder_cycle();

-- 8. Files & File Versions
CREATE TABLE files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    offering_id UUID NOT NULL REFERENCES subject_offerings(id) ON DELETE CASCADE,
    folder_id UUID,
    current_version_id UUID,
    title VARCHAR(255) NOT NULL,
    topic VARCHAR(255),
    description TEXT,
    download_count BIGINT NOT NULL DEFAULT 0 CHECK (download_count >= 0),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    deleted_by UUID REFERENCES users(id),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_files_folder_same_offering
        FOREIGN KEY (offering_id, folder_id)
        REFERENCES folders(offering_id, id)
);

CREATE INDEX idx_files_offering_folder ON files(offering_id, folder_id, is_deleted);

CREATE TABLE file_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id UUID NOT NULL REFERENCES files(id) ON DELETE CASCADE,
    version_number INT NOT NULL CHECK (version_number > 0),
    original_filename VARCHAR(255) NOT NULL,
    mime_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes > 0),
    storage_path VARCHAR(512) NOT NULL UNIQUE,
    checksum_sha256 VARCHAR(64) NOT NULL,
    uploaded_by UUID NOT NULL REFERENCES users(id),
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_file_version_number UNIQUE (file_id, version_number)
);

CREATE INDEX idx_file_versions_file_id ON file_versions(file_id);

ALTER TABLE files
    ADD CONSTRAINT fk_files_current_version
    FOREIGN KEY (current_version_id) REFERENCES file_versions(id) ON DELETE SET NULL;

-- 9. Student Engagement & Notifications
CREATE TABLE favorites (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    file_id UUID NOT NULL REFERENCES files(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, file_id)
);

CREATE TABLE download_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    file_id UUID NOT NULL REFERENCES files(id) ON DELETE CASCADE,
    version_id UUID NOT NULL REFERENCES file_versions(id) ON DELETE CASCADE,
    downloaded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_download_history_user ON download_history(user_id, downloaded_at DESC);

CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    offering_id UUID REFERENCES subject_offerings(id) ON DELETE SET NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_read ON notifications(user_id, is_read, created_at DESC);

-- 10. Retryable Storage Deletion Outbox (for permanent file deletion)
CREATE TABLE storage_deletion_outbox (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    bucket_name VARCHAR(128) NOT NULL,
    storage_path VARCHAR(512) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    retry_count INT NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    last_error TEXT,
    next_retry_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMPTZ
);

CREATE INDEX idx_storage_outbox_pending
    ON storage_deletion_outbox(status, next_retry_at)
    WHERE status IN ('PENDING', 'FAILED');
