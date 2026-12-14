-- =====================================================
-- Migration: V6
-- Description: Advanced constraints and performance indexes
-- Project: Calibo AI Academy Attendance and Leave System
-- =====================================================


-- 1. ENABLE POSTGRESQL EXTENSION

CREATE EXTENSION IF NOT EXISTS btree_gist;


-- 2. PREVENT OVERLAPPING LEARNER ASSIGNMENTS

ALTER TABLE learner_batches
    ADD CONSTRAINT ex_learner_batch_overlap
    EXCLUDE USING GIST (
        learner_id WITH =,
        daterange(
            assigned_from,
            assigned_to,
            '[]'
        ) WITH &&
    );


-- 3. PREVENT OVERLAPPING TRAINER-BATCH ASSIGNMENTS

ALTER TABLE trainer_batches
    ADD CONSTRAINT ex_trainer_batch_overlap
    EXCLUDE USING GIST (
        trainer_id WITH =,
        batch_id WITH =,
        daterange(
            assigned_from,
            assigned_to,
            '[]'
        ) WITH &&
    );


-- 4. PREVENT OVERLAPPING APPROVED LEAVE

ALTER TABLE leave_applications
    ADD CONSTRAINT ex_approved_leave_overlap
    EXCLUDE USING GIST (
        learner_id WITH =,
        daterange(
            from_date,
            to_date,
            '[]'
        ) WITH &&
    )
    WHERE (status = 'APPROVED');


-- 5. PREVENT MULTIPLE FINAL LEAVE DECISIONS

ALTER TABLE leave_approvals
    ADD CONSTRAINT uq_leave_final_decision
    UNIQUE (leave_application_id);


-- 6. VALIDATE USER PROFILE ROLES

ALTER TABLE users
    ADD CONSTRAINT uq_users_id_role
    UNIQUE (id, role);


ALTER TABLE learners
    ADD COLUMN user_role VARCHAR(20)
        GENERATED ALWAYS AS ('LEARNER'::VARCHAR(20)) STORED;

ALTER TABLE learners
    ADD CONSTRAINT fk_learners_user_role
    FOREIGN KEY (user_id, user_role)
    REFERENCES users(id, role)
    ON DELETE RESTRICT;


ALTER TABLE trainers
    ADD COLUMN user_role VARCHAR(20)
        GENERATED ALWAYS AS ('TRAINER'::VARCHAR(20)) STORED;

ALTER TABLE trainers
    ADD CONSTRAINT fk_trainers_user_role
    FOREIGN KEY (user_id, user_role)
    REFERENCES users(id, role)
    ON DELETE RESTRICT;


-- 7. VALIDATE ATTENDANCE LEAVE OWNERSHIP

ALTER TABLE leave_applications
    ADD CONSTRAINT uq_leave_application_learner
    UNIQUE (id, learner_id);

ALTER TABLE attendance
    ADD CONSTRAINT fk_attendance_leave_learner
    FOREIGN KEY (leave_application_id, learner_id)
    REFERENCES leave_applications(id, learner_id)
    ON DELETE RESTRICT;


-- 8. PREVENT AMBIGUOUS LOGIN IDENTIFIERS

ALTER TABLE users
    ADD CONSTRAINT chk_users_username_format
    CHECK (
        username = TRIM(username)
        AND username ~ '^[A-Za-z0-9_.-]+$'
    );

ALTER TABLE users
    ADD CONSTRAINT chk_users_email_format
    CHECK (
        email = TRIM(email)
        AND email ~ '^[^@[:space:]]+@[^@[:space:]]+$'
    );


-- 9. PREVENT DUPLICATE WORKING DAYS

CREATE FUNCTION has_unique_working_days(days SMALLINT[])
RETURNS BOOLEAN
LANGUAGE SQL
IMMUTABLE
STRICT
AS $$
    SELECT cardinality(days) = (
        SELECT COUNT(DISTINCT day_number)
        FROM unnest(days) AS d(day_number)
    );
$$;

ALTER TABLE batches
    ADD CONSTRAINT chk_batches_unique_working_days
    CHECK (has_unique_working_days(working_days));


-- 10. AUTOMATIC UPDATED_AT TIMESTAMP

CREATE FUNCTION set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$;


CREATE TRIGGER trg_users_updated_at
BEFORE UPDATE ON users
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


CREATE TRIGGER trg_learners_updated_at
BEFORE UPDATE ON learners
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


CREATE TRIGGER trg_trainers_updated_at
BEFORE UPDATE ON trainers
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


CREATE TRIGGER trg_batches_updated_at
BEFORE UPDATE ON batches
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


CREATE TRIGGER trg_attendance_updated_at
BEFORE UPDATE ON attendance
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


CREATE TRIGGER trg_leave_applications_updated_at
BEFORE UPDATE ON leave_applications
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


CREATE TRIGGER trg_system_settings_updated_at
BEFORE UPDATE ON system_settings
FOR EACH ROW
EXECUTE FUNCTION set_updated_at();


-- =====================================================
-- PERFORMANCE INDEXES
-- =====================================================


-- 11. USER MANAGEMENT INDEXES

CREATE INDEX idx_users_role_active
    ON users (role, is_active);

CREATE INDEX idx_batches_status
    ON batches (status);


-- 12. ASSIGNMENT INDEXES

CREATE INDEX idx_learner_batches_batch_dates
    ON learner_batches (
        batch_id,
        assigned_from,
        assigned_to
    );

CREATE INDEX idx_learner_batches_learner_dates
    ON learner_batches (
        learner_id,
        assigned_from,
        assigned_to
    );

CREATE INDEX idx_trainer_batches_trainer_dates
    ON trainer_batches (
        trainer_id,
        assigned_from,
        assigned_to
    );

CREATE INDEX idx_trainer_batches_batch_dates
    ON trainer_batches (
        batch_id,
        assigned_from,
        assigned_to
    );


-- 13. ATTENDANCE INDEXES

CREATE INDEX idx_attendance_batch_date
    ON attendance (batch_id, attendance_date);

CREATE INDEX idx_attendance_learner_date
    ON attendance (learner_id, attendance_date);

CREATE INDEX idx_attendance_date_status
    ON attendance (attendance_date, status);

CREATE INDEX idx_attendance_leave_application
    ON attendance (leave_application_id)
    WHERE leave_application_id IS NOT NULL;


-- 14. ATTENDANCE AUDIT INDEXES

CREATE INDEX idx_attendance_audit_record_date
    ON attendance_audit_logs (
        attendance_id,
        changed_at DESC
    );

CREATE INDEX idx_attendance_audit_changed_by
    ON attendance_audit_logs (changed_by);


-- 15. LEAVE MANAGEMENT INDEXES

CREATE INDEX idx_leave_learner_status
    ON leave_applications (learner_id, status);

CREATE INDEX idx_leave_status_submitted
    ON leave_applications (status, submitted_at DESC);

CREATE INDEX idx_leave_approvals_reviewer
    ON leave_approvals (reviewed_by);


-- 16. HOLIDAY INDEXES

CREATE INDEX idx_holidays_batch_date
    ON holidays (batch_id, holiday_date);


-- 17. NOTIFICATION INDEXES

CREATE INDEX idx_notifications_user_created
    ON notifications (user_id, created_at DESC);

CREATE INDEX idx_notifications_unread
    ON notifications (user_id, created_at DESC)
    WHERE is_read = FALSE;


-- 18. PASSWORD RESET TOKEN INDEXES

CREATE INDEX idx_password_reset_user
    ON password_reset_tokens (user_id);

CREATE INDEX idx_password_reset_expiry
    ON password_reset_tokens (expires_at);


-- 19. REFRESH TOKEN INDEXES

CREATE INDEX idx_refresh_tokens_user
    ON refresh_tokens (user_id);

CREATE INDEX idx_refresh_tokens_expiry
    ON refresh_tokens (expires_at);