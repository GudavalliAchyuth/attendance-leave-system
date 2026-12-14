-- =====================================================
-- Migration: V2
-- Description: Create batch and assignment tables
-- Project: Calibo AI Academy Attendance and Leave System
-- =====================================================


-- 1. BATCHES TABLE

CREATE TABLE batches (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    batch_code VARCHAR(50) NOT NULL,
    batch_name VARCHAR(150) NOT NULL,
    course_name VARCHAR(150) NOT NULL,

    start_date DATE NOT NULL,
    end_date DATE NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    working_days SMALLINT[] NOT NULL
        DEFAULT ARRAY[1, 2, 3, 4, 5]::SMALLINT[],

    created_by BIGINT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_batches_code
        UNIQUE (batch_code),

    CONSTRAINT fk_batches_created_by
        FOREIGN KEY (created_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_batches_status
        CHECK (status IN ('ACTIVE', 'COMPLETED', 'INACTIVE')),

    CONSTRAINT chk_batches_dates
        CHECK (end_date >= start_date),

    CONSTRAINT chk_batches_code
        CHECK (LENGTH(TRIM(batch_code)) > 0),

    CONSTRAINT chk_batches_name
        CHECK (LENGTH(TRIM(batch_name)) > 0),

    CONSTRAINT chk_batches_course
        CHECK (LENGTH(TRIM(course_name)) > 0),

    CONSTRAINT chk_batches_working_days
        CHECK (
            array_ndims(working_days) = 1
            AND cardinality(working_days) BETWEEN 1 AND 7
            AND array_position(working_days, NULL::SMALLINT) IS NULL
            AND working_days <@
                ARRAY[1, 2, 3, 4, 5, 6, 7]::SMALLINT[]
        )
);


-- 2. LEARNER BATCH ASSIGNMENTS

CREATE TABLE learner_batches (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    learner_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,

    assigned_from DATE NOT NULL,
    assigned_to DATE,

    assigned_by BIGINT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_learner_batches_learner
        FOREIGN KEY (learner_id)
        REFERENCES learners(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_learner_batches_batch
        FOREIGN KEY (batch_id)
        REFERENCES batches(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_learner_batches_assigned_by
        FOREIGN KEY (assigned_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_learner_batches_dates
        CHECK (
            assigned_to IS NULL
            OR assigned_to >= assigned_from
        ),

    CONSTRAINT uq_learner_batches_assignment
        UNIQUE (learner_id, batch_id, assigned_from)
);


-- Prevent multiple open-ended assignments for a learner

CREATE UNIQUE INDEX uq_learner_open_assignment
    ON learner_batches (learner_id)
    WHERE assigned_to IS NULL;


-- 3. TRAINER BATCH ASSIGNMENTS

CREATE TABLE trainer_batches (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    trainer_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,

    assigned_from DATE NOT NULL,
    assigned_to DATE,

    assigned_by BIGINT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_trainer_batches_trainer
        FOREIGN KEY (trainer_id)
        REFERENCES trainers(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_trainer_batches_batch
        FOREIGN KEY (batch_id)
        REFERENCES batches(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_trainer_batches_assigned_by
        FOREIGN KEY (assigned_by)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_trainer_batches_dates
        CHECK (
            assigned_to IS NULL
            OR assigned_to >= assigned_from
        ),

    CONSTRAINT uq_trainer_batches_assignment
        UNIQUE (trainer_id, batch_id, assigned_from)
);


-- Prevent duplicate open-ended trainer-batch assignments

CREATE UNIQUE INDEX uq_trainer_open_batch_assignment
    ON trainer_batches (trainer_id, batch_id)
    WHERE assigned_to IS NULL;