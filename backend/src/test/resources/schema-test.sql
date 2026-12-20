-- H2 (PostgreSQL mode) test schema matching V1__init_schema.sql for JPA ddl-auto=validate
CREATE TABLE IF NOT EXISTS roles (
    id UUID PRIMARY KEY,
    name VARCHAR(32) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    role_id UUID NOT NULL REFERENCES roles(id),
    name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(32),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS branches (
    id UUID PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL
);

CREATE TABLE IF NOT EXISTS academic_years (
    id UUID PRIMARY KEY,
    year_number INT NOT NULL UNIQUE,
    label VARCHAR(64) NOT NULL,
    short_label VARCHAR(32) NOT NULL
);

CREATE TABLE IF NOT EXISTS semesters (
    id UUID PRIMARY KEY,
    year_id UUID NOT NULL REFERENCES academic_years(id),
    code VARCHAR(16) NOT NULL UNIQUE,
    label VARCHAR(64) NOT NULL
);

CREATE TABLE IF NOT EXISTS student_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    roll_number VARCHAR(32) NOT NULL UNIQUE,
    admission_batch VARCHAR(32) NOT NULL,
    branch_id UUID NOT NULL REFERENCES branches(id),
    current_year_id UUID NOT NULL REFERENCES academic_years(id),
    current_semester_id UUID NOT NULL REFERENCES semesters(id),
    section VARCHAR(32) NOT NULL,
    verification_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    verified_by UUID REFERENCES users(id),
    verified_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS faculty_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    employee_id VARCHAR(32) NOT NULL UNIQUE,
    designation VARCHAR(100) NOT NULL,
    department VARCHAR(150) NOT NULL,
    office VARCHAR(100),
    storage_quota_bytes BIGINT NOT NULL DEFAULT 5368709120
);

CREATE TABLE IF NOT EXISTS subjects (
    id UUID PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    short_name VARCHAR(50) NOT NULL,
    type VARCHAR(20) NOT NULL,
    credits INT NOT NULL,
    icon VARCHAR(64),
    description TEXT
);

CREATE TABLE IF NOT EXISTS subject_offerings (
    id UUID PRIMARY KEY,
    subject_id UUID NOT NULL REFERENCES subjects(id),
    branch_id UUID NOT NULL REFERENCES branches(id),
    academic_year_id UUID NOT NULL REFERENCES academic_years(id),
    semester_id UUID NOT NULL REFERENCES semesters(id),
    section VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_subject_offering UNIQUE (subject_id, branch_id, academic_year_id, semester_id, section)
);

CREATE TABLE IF NOT EXISTS faculty_subject_offerings (
    id UUID PRIMARY KEY,
    faculty_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    offering_id UUID NOT NULL REFERENCES subject_offerings(id) ON DELETE CASCADE,
    assigned_by UUID NOT NULL REFERENCES users(id),
    assigned_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_faculty_offering UNIQUE (faculty_id, offering_id)
);

CREATE TABLE IF NOT EXISTS folders (
    id UUID PRIMARY KEY,
    offering_id UUID NOT NULL REFERENCES subject_offerings(id) ON DELETE CASCADE,
    parent_id UUID REFERENCES folders(id),
    name VARCHAR(255) NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMP WITH TIME ZONE,
    deleted_by UUID REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_folders_offering_id UNIQUE (offering_id, id)
);

CREATE TABLE IF NOT EXISTS files (
    id UUID PRIMARY KEY,
    offering_id UUID NOT NULL REFERENCES subject_offerings(id) ON DELETE CASCADE,
    folder_id UUID,
    current_version_id UUID,
    title VARCHAR(255) NOT NULL,
    topic VARCHAR(255),
    description TEXT,
    download_count BIGINT NOT NULL DEFAULT 0 CHECK (download_count >= 0),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMP WITH TIME ZONE,
    deleted_by UUID REFERENCES users(id),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_files_folder_same_offering
        FOREIGN KEY (offering_id, folder_id)
        REFERENCES folders(offering_id, id)
);

CREATE TABLE IF NOT EXISTS file_versions (
    id UUID PRIMARY KEY,
    file_id UUID NOT NULL REFERENCES files(id) ON DELETE CASCADE,
    version_number INT NOT NULL CHECK (version_number > 0),
    original_filename VARCHAR(255) NOT NULL,
    mime_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes > 0),
    storage_path VARCHAR(512) NOT NULL UNIQUE,
    checksum_sha256 VARCHAR(64) NOT NULL,
    uploaded_by UUID NOT NULL REFERENCES users(id),
    uploaded_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_file_version_number UNIQUE (file_id, version_number),
    CONSTRAINT uq_file_versions_file_id_id UNIQUE (file_id, id)
);

ALTER TABLE files
    ADD CONSTRAINT IF NOT EXISTS fk_files_current_version_same_file
    FOREIGN KEY (id, current_version_id)
    REFERENCES file_versions(file_id, id);

CREATE TABLE IF NOT EXISTS download_history (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    file_id UUID NOT NULL REFERENCES files(id) ON DELETE CASCADE,
    version_id UUID NOT NULL REFERENCES file_versions(id) ON DELETE CASCADE,
    downloaded_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS storage_deletion_outbox (
    id UUID PRIMARY KEY,
    bucket_name VARCHAR(128) NOT NULL,
    storage_path VARCHAR(512) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED')),
    retry_count INT NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    last_error TEXT,
    next_retry_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lease_expires_at TIMESTAMP WITH TIME ZONE,
    lease_token UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP WITH TIME ZONE
);
