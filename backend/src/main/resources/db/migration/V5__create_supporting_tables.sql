-- =====================================================
-- Migration: V5
-- Description: Create supporting application tables
-- Project: Calibo AI Academy Attendance and Leave System
-- =====================================================


-- 1. HOLIDAYS TABLE

CREATE TABLE holidays (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    holiday_name VARCHAR(150) NOT NULL,
    holiday_date DATE NOT NULL,

    batch_id BIGINT,

    description TEXT,

    created_by BIGINT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_holidays_batch
        FOREIGN KEY (batch_id)
        REFERENCES batches(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_holidays_created_by
        FOREIGN KEY (created_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_holidays_name
        CHECK (LENGTH(TRIM(holiday_name)) > 0),

    CONSTRAINT uq_holidays_date_batch
        UNIQUE NULLS NOT DISTINCT (holiday_date, batch_id)
);


-- 2. NOTIFICATIONS TABLE

CREATE TABLE notifications (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,

    type VARCHAR(30) NOT NULL,

    is_read BOOLEAN NOT NULL DEFAULT FALSE,

    read_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_notifications_type
        CHECK (
            type IN (
                'ATTENDANCE',
                'LEAVE',
                'BATCH',
                'ACCOUNT',
                'SYSTEM'
            )
        ),

    CONSTRAINT chk_notifications_title
        CHECK (LENGTH(TRIM(title)) > 0),

    CONSTRAINT chk_notifications_message
        CHECK (LENGTH(TRIM(message)) > 0),

    CONSTRAINT chk_notifications_read_status
        CHECK (
            (is_read = FALSE AND read_at IS NULL)
            OR
            (is_read = TRUE AND read_at IS NOT NULL)
        )
);


-- 3. SYSTEM SETTINGS TABLE

CREATE TABLE system_settings (
    setting_key VARCHAR(100) PRIMARY KEY,

    setting_value JSONB NOT NULL,

    description TEXT,

    updated_by BIGINT,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_system_settings_updated_by
        FOREIGN KEY (updated_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_system_settings_key
        CHECK (LENGTH(TRIM(setting_key)) > 0),

    CONSTRAINT chk_system_settings_value
        CHECK (setting_value <> 'null'::JSONB)
);


-- 4. PASSWORD RESET TOKENS TABLE

CREATE TABLE password_reset_tokens (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    token_hash VARCHAR(255) NOT NULL,

    expires_at TIMESTAMPTZ NOT NULL,

    used_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_password_reset_tokens_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_password_reset_token_hash
        UNIQUE (token_hash),

    CONSTRAINT chk_password_reset_token_hash
        CHECK (LENGTH(TRIM(token_hash)) > 0),

    CONSTRAINT chk_password_reset_token_expiry
        CHECK (expires_at > created_at),

    CONSTRAINT chk_password_reset_token_usage
        CHECK (
            used_at IS NULL
            OR (
                used_at >= created_at
                AND used_at <= expires_at
            )
        )
);


-- 5. REFRESH TOKENS TABLE

CREATE TABLE refresh_tokens (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    token_hash VARCHAR(255) NOT NULL,

    expires_at TIMESTAMPTZ NOT NULL,

    revoked_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_refresh_tokens_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_refresh_token_hash
        UNIQUE (token_hash),

    CONSTRAINT chk_refresh_token_hash
        CHECK (LENGTH(TRIM(token_hash)) > 0),

    CONSTRAINT chk_refresh_token_expiry
        CHECK (expires_at > created_at),

    CONSTRAINT chk_refresh_token_revocation
        CHECK (
            revoked_at IS NULL
            OR revoked_at >= created_at
        )
);