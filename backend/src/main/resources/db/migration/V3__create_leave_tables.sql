-- =====================================================
-- Migration: V3
-- Description: Create leave management tables
-- Project: Calibo AI Academy Attendance and Leave System
-- =====================================================


-- 1. LEAVE APPLICATIONS TABLE

CREATE TABLE leave_applications (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    learner_id BIGINT NOT NULL,

    leave_type VARCHAR(20) NOT NULL,

    from_date DATE NOT NULL,
    to_date DATE NOT NULL,

    reason TEXT NOT NULL,

    document_key VARCHAR(500),

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_leave_applications_learner
        FOREIGN KEY (learner_id)
        REFERENCES learners(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_leave_applications_type
        CHECK (leave_type IN ('FULL_DAY', 'HALF_DAY')),

    CONSTRAINT chk_leave_applications_status
        CHECK (
            status IN (
                'PENDING',
                'APPROVED',
                'REJECTED',
                'CANCELLED'
            )
        ),

    CONSTRAINT chk_leave_applications_dates
        CHECK (to_date >= from_date),

    CONSTRAINT chk_leave_applications_half_day
        CHECK (
            leave_type <> 'HALF_DAY'
            OR from_date = to_date
        ),

    CONSTRAINT chk_leave_applications_reason
        CHECK (LENGTH(TRIM(reason)) > 0),

    CONSTRAINT chk_leave_applications_version
        CHECK (version >= 0)
);


-- 2. LEAVE APPROVAL HISTORY TABLE

CREATE TABLE leave_approvals (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    leave_application_id BIGINT NOT NULL,

    reviewed_by BIGINT NOT NULL,

    decision VARCHAR(20) NOT NULL,

    remarks TEXT,

    reviewed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_leave_approvals_application
        FOREIGN KEY (leave_application_id)
        REFERENCES leave_applications(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_leave_approvals_reviewer
        FOREIGN KEY (reviewed_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_leave_approvals_decision
        CHECK (decision IN ('APPROVED', 'REJECTED'))
);