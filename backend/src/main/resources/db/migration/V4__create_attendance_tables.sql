-- =====================================================
-- Migration: V4
-- Description: Create attendance and audit log tables
-- Project: Calibo AI Academy Attendance and Leave System
-- =====================================================


-- 1. ATTENDANCE TABLE

CREATE TABLE attendance (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    learner_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,

    attendance_date DATE NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    leave_fraction NUMERIC(2,1) NOT NULL DEFAULT 0.0,

    leave_application_id BIGINT,

    marked_by BIGINT,

    remarks TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_attendance_learner
        FOREIGN KEY (learner_id)
        REFERENCES learners(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_attendance_batch
        FOREIGN KEY (batch_id)
        REFERENCES batches(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_attendance_marked_by
        FOREIGN KEY (marked_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_attendance_leave_application
        FOREIGN KEY (leave_application_id)
        REFERENCES leave_applications(id)
        ON DELETE RESTRICT,

    CONSTRAINT uq_attendance_learner_batch_date
        UNIQUE (learner_id, batch_id, attendance_date),

    CONSTRAINT chk_attendance_status
        CHECK (
            status IN (
                'PRESENT',
                'ABSENT',
                'LATE',
                'ON_LEAVE',
                'PENDING'
            )
        ),

    CONSTRAINT chk_attendance_leave_fraction
        CHECK (leave_fraction IN (0.0, 0.5, 1.0)),

    CONSTRAINT chk_attendance_leave_reference
        CHECK (
            (leave_fraction = 0.0
                AND leave_application_id IS NULL)
            OR
            (leave_fraction > 0.0
                AND leave_application_id IS NOT NULL)
        ),

    CONSTRAINT chk_attendance_leave_status
        CHECK (
            (status = 'ON_LEAVE' AND leave_fraction = 1.0)
            OR
            (status <> 'ON_LEAVE' AND leave_fraction < 1.0)
        ),

    CONSTRAINT chk_attendance_marked_by
        CHECK (
            status = 'PENDING'
            OR marked_by IS NOT NULL
        ),

    CONSTRAINT chk_attendance_version
        CHECK (version >= 0)
);


-- 2. ATTENDANCE AUDIT LOGS TABLE

CREATE TABLE attendance_audit_logs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    attendance_id BIGINT NOT NULL,

    old_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,

    old_values JSONB,
    new_values JSONB NOT NULL,

    changed_by BIGINT NOT NULL,

    change_reason TEXT NOT NULL,

    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_attendance_audit_record
        FOREIGN KEY (attendance_id)
        REFERENCES attendance(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_attendance_audit_user
        FOREIGN KEY (changed_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_attendance_audit_old_status
        CHECK (
            old_status IS NULL
            OR old_status IN (
                'PRESENT',
                'ABSENT',
                'LATE',
                'ON_LEAVE',
                'PENDING'
            )
        ),

    CONSTRAINT chk_attendance_audit_new_status
        CHECK (
            new_status IN (
                'PRESENT',
                'ABSENT',
                'LATE',
                'ON_LEAVE',
                'PENDING'
            )
        ),

    CONSTRAINT chk_attendance_audit_reason
        CHECK (LENGTH(TRIM(change_reason)) > 0),

    CONSTRAINT chk_attendance_audit_old_values
        CHECK (
            old_values IS NULL
            OR jsonb_typeof(old_values) = 'object'
        ),

    CONSTRAINT chk_attendance_audit_new_values
        CHECK (jsonb_typeof(new_values) = 'object')
);