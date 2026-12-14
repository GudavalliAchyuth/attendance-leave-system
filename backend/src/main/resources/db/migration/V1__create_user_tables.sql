-- =====================================================
-- Migration: V1
-- Description: Create user, learner and trainer tables
-- Project: Calibo AI Academy Attendance and Leave System
-- =====================================================


-- 1. USERS TABLE

CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    username VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(20),

    role VARCHAR(20) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_users_role
        CHECK (role IN ('ADMIN', 'TRAINER', 'LEARNER')),

    CONSTRAINT chk_users_username
        CHECK (LENGTH(TRIM(username)) > 0),

    CONSTRAINT chk_users_email
        CHECK (LENGTH(TRIM(email)) > 0),

    CONSTRAINT chk_users_full_name
        CHECK (LENGTH(TRIM(full_name)) > 0),

    CONSTRAINT chk_users_password
        CHECK (LENGTH(TRIM(password_hash)) > 0)
);


-- Case-insensitive unique login identifiers

CREATE UNIQUE INDEX uq_users_username
    ON users (LOWER(username));

CREATE UNIQUE INDEX uq_users_email
    ON users (LOWER(email));


-- 2. LEARNERS TABLE

CREATE TABLE learners (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,
    learner_code VARCHAR(50) NOT NULL,
    institution VARCHAR(200),
    enrollment_date DATE NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_learners_user
        UNIQUE (user_id),

    CONSTRAINT uq_learners_code
        UNIQUE (learner_code),

    CONSTRAINT fk_learners_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_learners_code
        CHECK (LENGTH(TRIM(learner_code)) > 0)
);


-- 3. TRAINERS TABLE

CREATE TABLE trainers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,
    trainer_code VARCHAR(50) NOT NULL,
    specialization VARCHAR(150),
    joining_date DATE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_trainers_user
        UNIQUE (user_id),

    CONSTRAINT uq_trainers_code
        UNIQUE (trainer_code),

    CONSTRAINT fk_trainers_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_trainers_code
        CHECK (LENGTH(TRIM(trainer_code)) > 0)
);