-- =============================================================================
-- Suvadhari: relational core (PostgreSQL)
--
-- Users, credentials, roles, role profiles, hospitals and Sri Lankan reference
-- data. Document-shaped data (patient observations, pharmacy profiles, family
-- networks) lives in MongoDB.
--
-- Every table carries the same four audit columns:
--   created_at / updated_at  when the row was written (UTC)
--   created_by / updated_by  user_id of whoever wrote it; NULL = the system
-- The audit user columns are deliberately not foreign keys, so audit history
-- never blocks deleting an account.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Reference data: Sri Lanka's provinces and districts
-- Ids are the official Department of Census and Statistics codes.
-- -----------------------------------------------------------------------------
CREATE TABLE provinces (
    province_id   SMALLINT     PRIMARY KEY,
    province_name VARCHAR(50)  NOT NULL UNIQUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by    UUID,
    updated_by    UUID
);

CREATE TABLE districts (
    district_id   SMALLINT     PRIMARY KEY,
    district_name VARCHAR(50)  NOT NULL UNIQUE,
    province_id   SMALLINT     NOT NULL REFERENCES provinces (province_id),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by    UUID,
    updated_by    UUID,
    -- target of the composite foreign keys below: a district must be in the chosen province
    CONSTRAINT uq_districts_district_province UNIQUE (district_id, province_id)
);
CREATE INDEX ix_districts_province ON districts (province_id);

-- -----------------------------------------------------------------------------
-- Roles
-- -----------------------------------------------------------------------------
CREATE TABLE roles (
    role_id    UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    role_name  VARCHAR(20) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    CONSTRAINT ck_roles_name CHECK (role_name IN ('PATIENT', 'DOCTOR', 'ADMIN', 'PHARMACY'))
);

-- -----------------------------------------------------------------------------
-- Users: the person behind an account (any role)
-- -----------------------------------------------------------------------------
CREATE TABLE users (
    user_id               UUID         PRIMARY KEY,
    first_name            VARCHAR(100) NOT NULL,
    last_name             VARCHAR(100) NOT NULL,
    legal_full_name       VARCHAR(200) NOT NULL,
    email                 VARCHAR(254) NOT NULL,
    phone_number          VARCHAR(30)  NOT NULL,
    gender                VARCHAR(10)  NOT NULL,
    date_of_birth         DATE         NOT NULL,
    residential_address   TEXT         NOT NULL,
    province_id           SMALLINT     NOT NULL REFERENCES provinces (province_id),
    district_id           SMALLINT     NOT NULL,
    -- AES-256-GCM ciphertext ("v1:" + base64(iv || ciphertext || tag)); never the plain NIC
    national_id_encrypted TEXT         NOT NULL,
    user_status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by            UUID,
    updated_by            UUID,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT ck_users_gender CHECK (gender IN ('MALE', 'FEMALE', 'OTHER')),
    CONSTRAINT ck_users_status CHECK (user_status IN ('ACTIVE', 'SUSPENDED', 'DEACTIVATED')),
    CONSTRAINT fk_users_district_in_province FOREIGN KEY (district_id, province_id)
        REFERENCES districts (district_id, province_id)
);

-- -----------------------------------------------------------------------------
-- Credentials and the current session (one refresh token per account)
-- -----------------------------------------------------------------------------
CREATE TABLE user_auth (
    user_auth_id              UUID         PRIMARY KEY,
    user_id                   UUID         NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    user_name                 VARCHAR(30)  NOT NULL,
    -- BCrypt hash (one-way, salted); the password itself is never stored
    password_hash             VARCHAR(100) NOT NULL,
    -- SHA-256 (hex) of the refresh token; the token itself only lives in the browser cookie
    refresh_token_hash        CHAR(64),
    refresh_token_issued_at   TIMESTAMPTZ,
    refresh_token_expires_at  TIMESTAMPTZ,
    refresh_token_remember_me BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at             TIMESTAMPTZ,
    password_changed_at       TIMESTAMPTZ,
    version                   BIGINT       NOT NULL DEFAULT 0,
    created_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by                UUID,
    updated_by                UUID,
    CONSTRAINT uq_user_auth_user UNIQUE (user_id),
    CONSTRAINT uq_user_auth_user_name UNIQUE (user_name),
    CONSTRAINT uq_user_auth_refresh_token UNIQUE (refresh_token_hash),
    CONSTRAINT ck_user_auth_user_name_format
        CHECK (user_name = lower(user_name) AND user_name ~ '^[a-z0-9][a-z0-9._]{1,28}[a-z0-9]$'),
    CONSTRAINT ck_user_auth_refresh_token_pair
        CHECK ((refresh_token_hash IS NULL) = (refresh_token_expires_at IS NULL))
);
CREATE INDEX ix_user_auth_refresh_expiry ON user_auth (refresh_token_expires_at)
    WHERE refresh_token_expires_at IS NOT NULL;

CREATE TABLE user_roles (
    user_role_id UUID        PRIMARY KEY,
    user_id      UUID        NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    role_id      UUID        NOT NULL REFERENCES roles (role_id),
    assigned_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by   UUID,
    updated_by   UUID,
    CONSTRAINT uq_user_roles_user_role UNIQUE (user_id, role_id),
    CONSTRAINT ck_user_roles_status CHECK (status IN ('ACTIVE', 'REVOKED'))
);
CREATE INDEX ix_user_roles_role ON user_roles (role_id);

-- -----------------------------------------------------------------------------
-- Patients
-- patient_id: initials (2) + birth year (4) + days(registration - birth) % 1000 (3)
--             + sequence within that prefix (3) + 'P', e.g. AP1995519001P
-- -----------------------------------------------------------------------------
CREATE TABLE patient_profiles (
    patient_id VARCHAR(13) PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    CONSTRAINT uq_patient_profiles_user UNIQUE (user_id),
    CONSTRAINT ck_patient_profiles_id_format CHECK (patient_id ~ '^[A-Z]{2}[0-9]{10}P$')
);

-- -----------------------------------------------------------------------------
-- Hospitals, departments and hospital roles
-- -----------------------------------------------------------------------------
CREATE TABLE hospitals (
    hospital_id   UUID          PRIMARY KEY,
    hospital_name VARCHAR(200)  NOT NULL,
    address       TEXT          NOT NULL,
    province_id   SMALLINT      NOT NULL REFERENCES provinces (province_id),
    district_id   SMALLINT      NOT NULL,
    phone_number  VARCHAR(30)   NOT NULL,
    email         VARCHAR(254)  NOT NULL,
    latitude      NUMERIC(9, 6) NOT NULL,
    longitude     NUMERIC(9, 6) NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by    UUID,
    updated_by    UUID,
    CONSTRAINT uq_hospitals_name UNIQUE (hospital_name),
    CONSTRAINT uq_hospitals_email UNIQUE (email),
    CONSTRAINT ck_hospitals_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT ck_hospitals_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_hospitals_longitude CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT fk_hospitals_district_in_province FOREIGN KEY (district_id, province_id)
        REFERENCES districts (district_id, province_id)
);
CREATE INDEX ix_hospitals_district ON hospitals (district_id);

CREATE TABLE departments (
    department_id   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    department_name VARCHAR(100) NOT NULL UNIQUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by      UUID,
    updated_by      UUID
);

CREATE TABLE hospital_roles (
    hospital_role_id UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    role_name        VARCHAR(100) NOT NULL UNIQUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by       UUID,
    updated_by       UUID
);

-- -----------------------------------------------------------------------------
-- Doctors
-- -----------------------------------------------------------------------------
CREATE TABLE specialities (
    speciality_id   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    speciality_name VARCHAR(100) NOT NULL UNIQUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by      UUID,
    updated_by      UUID
);

CREATE TABLE doctor_profiles (
    doctor_id           UUID         PRIMARY KEY,
    user_id             UUID         NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    medical_license_id  VARCHAR(50)  NOT NULL,
    speciality_id       UUID         NOT NULL REFERENCES specialities (speciality_id),
    current_position    VARCHAR(100) NOT NULL,
    verification_status VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by          UUID,
    updated_by          UUID,
    CONSTRAINT uq_doctor_profiles_user UNIQUE (user_id),
    CONSTRAINT uq_doctor_profiles_license UNIQUE (medical_license_id),
    CONSTRAINT ck_doctor_profiles_verification
        CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED'))
);
CREATE INDEX ix_doctor_profiles_speciality ON doctor_profiles (speciality_id);

-- A doctor can work at several hospitals, each in its own position and department.
CREATE TABLE doctor_hospitals (
    doctor_hospital_id UUID         PRIMARY KEY,
    doctor_id          UUID         NOT NULL REFERENCES doctor_profiles (doctor_id) ON DELETE CASCADE,
    hospital_id        UUID         NOT NULL REFERENCES hospitals (hospital_id),
    position           VARCHAR(100) NOT NULL,
    department_id      UUID         REFERENCES departments (department_id),
    employment_status  VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    start_date         DATE         NOT NULL,
    end_date           DATE,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by         UUID,
    updated_by         UUID,
    CONSTRAINT ck_doctor_hospitals_status CHECK (employment_status IN ('ACTIVE', 'ON_LEAVE', 'ENDED')),
    CONSTRAINT ck_doctor_hospitals_dates CHECK (end_date IS NULL OR end_date >= start_date)
);
-- at most one open (not ended) assignment per doctor and hospital
CREATE UNIQUE INDEX uq_doctor_hospitals_open
    ON doctor_hospitals (doctor_id, hospital_id) WHERE end_date IS NULL;
CREATE INDEX ix_doctor_hospitals_hospital ON doctor_hospitals (hospital_id);

-- -----------------------------------------------------------------------------
-- Hospital staff (the ADMIN role)
-- -----------------------------------------------------------------------------
CREATE TABLE hospital_staff_profiles (
    staff_profile_id UUID        PRIMARY KEY,
    user_id          UUID        NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    staff_id         VARCHAR(50) NOT NULL,
    hospital_id      UUID        NOT NULL REFERENCES hospitals (hospital_id),
    hospital_role_id UUID        NOT NULL REFERENCES hospital_roles (hospital_role_id),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by       UUID,
    updated_by       UUID,
    -- a staff number identifies one person within a hospital
    CONSTRAINT uq_hospital_staff_hospital_staff_id UNIQUE (hospital_id, staff_id),
    CONSTRAINT uq_hospital_staff_user_hospital UNIQUE (user_id, hospital_id)
);

-- -----------------------------------------------------------------------------
-- Categories for the allergies / medical conditions kept in MongoDB
-- -----------------------------------------------------------------------------
CREATE TABLE allergy_types (
    allergy_type_id UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    type_name       VARCHAR(100) NOT NULL UNIQUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by      UUID,
    updated_by      UUID
);

CREATE TABLE medical_condition_types (
    condition_type_id UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    type_name         VARCHAR(100) NOT NULL UNIQUE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by        UUID,
    updated_by        UUID
);

-- -----------------------------------------------------------------------------
-- Sign-up and e-mail codes
-- -----------------------------------------------------------------------------
CREATE TABLE pending_registrations (
    pending_registration_id UUID         PRIMARY KEY,
    user_name               VARCHAR(30)  NOT NULL,
    email                   VARCHAR(254) NOT NULL,
    password_hash           VARCHAR(100) NOT NULL,
    role_name               VARCHAR(20)  NOT NULL,
    -- everything else from the form; the national ID inside it is already encrypted
    profile_data            JSONB        NOT NULL,
    expires_at              TIMESTAMPTZ  NOT NULL,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by              UUID,
    updated_by              UUID,
    CONSTRAINT uq_pending_registrations_email UNIQUE (email),
    CONSTRAINT ck_pending_registrations_role CHECK (role_name IN ('PATIENT', 'DOCTOR', 'ADMIN', 'PHARMACY'))
);
CREATE INDEX ix_pending_registrations_expiry ON pending_registrations (expires_at);

CREATE TABLE verification_codes (
    verification_code_id UUID         PRIMARY KEY,
    email                VARCHAR(254) NOT NULL,
    purpose              VARCHAR(30)  NOT NULL,
    code_hash            CHAR(64)     NOT NULL,
    attempts             INTEGER      NOT NULL DEFAULT 0,
    expires_at           TIMESTAMPTZ  NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by           UUID,
    updated_by           UUID,
    CONSTRAINT uq_verification_codes_email_purpose UNIQUE (email, purpose),
    CONSTRAINT ck_verification_codes_purpose CHECK (purpose IN ('REGISTRATION', 'PASSWORD_RESET'))
);
CREATE INDEX ix_verification_codes_expiry ON verification_codes (expires_at);
