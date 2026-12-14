
-- ============================================================
-- Calibo AI Academy Attendance and Leave Tracking System
-- Reusable Database Smoke Tests
-- PostgreSQL 17 | Flyway Schema V7
-- ============================================================
-- Run only against a local development or testing database.
-- All temporary application records are rolled back.
-- Identity sequences may advance even after rollback.
-- ============================================================

\set ON_ERROR_STOP on

\echo '=============================================='
\echo 'Starting database smoke tests'
\echo '=============================================='

BEGIN;

-- Safety checks

DO $$
BEGIN
    IF current_database() <> 'attendance_db' THEN
        RAISE EXCEPTION 'Unexpected database name';
    END IF;

    IF EXISTS (SELECT 1 FROM users) THEN
        RAISE EXCEPTION
            'Safety check failed: users table is not empty';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM flyway_schema_history
        WHERE version = '7'
          AND success = TRUE
    ) THEN
        RAISE EXCEPTION 'Required migration V7 not found';
    END IF;
END;
$$;

-- Temporary baseline for rollback verification

CREATE TEMP TABLE smoke_baseline AS
SELECT 'users' AS table_name, COUNT(*) AS total FROM users
UNION ALL SELECT 'learners', COUNT(*) FROM learners
UNION ALL SELECT 'trainers', COUNT(*) FROM trainers
UNION ALL SELECT 'batches', COUNT(*) FROM batches
UNION ALL SELECT 'learner_batches', COUNT(*) FROM learner_batches
UNION ALL SELECT 'trainer_batches', COUNT(*) FROM trainer_batches
UNION ALL SELECT 'attendance', COUNT(*) FROM attendance
UNION ALL SELECT 'attendance_audit_logs', COUNT(*) FROM attendance_audit_logs
UNION ALL SELECT 'leave_applications', COUNT(*) FROM leave_applications
UNION ALL SELECT 'leave_approvals', COUNT(*) FROM leave_approvals
UNION ALL SELECT 'holidays', COUNT(*) FROM holidays
UNION ALL SELECT 'notifications', COUNT(*) FROM notifications
UNION ALL SELECT 'password_reset_tokens', COUNT(*) FROM password_reset_tokens
UNION ALL SELECT 'refresh_tokens', COUNT(*) FROM refresh_tokens;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM smoke_baseline WHERE total <> 0
    ) THEN
        RAISE EXCEPTION
            'Safety check failed: application tables must be empty';
    END IF;

    IF (SELECT COUNT(*) FROM system_settings) <> 7 THEN
        RAISE EXCEPTION 'Unexpected system settings count';
    END IF;
END;
$$;

-- Main test execution

DO $test$
DECLARE
    admin_id BIGINT;
    trainer_user_id BIGINT;
    learner1_user_id BIGINT;
    learner2_user_id BIGINT;

    trainer_id_value BIGINT;
    learner1_id BIGINT;
    learner2_id BIGINT;

    batch1_id BIGINT;
    batch2_id BIGINT;

    attendance1_id BIGINT;
    attendance2_id BIGINT;

    leave1_id BIGINT;
    leave2_id BIGINT;

    constraint_name_value TEXT;
    updated_timestamp TIMESTAMPTZ;

BEGIN

    -- TC01: Valid user creation

    INSERT INTO users
        (username, email, password_hash, full_name, role)
    VALUES
        ('test_admin', 'admin@example.com',
         'TEST_ONLY_NOT_A_REAL_HASH',
         'Test Administrator', 'ADMIN')
    RETURNING id INTO admin_id;

    INSERT INTO users
        (username, email, password_hash, full_name, role)
    VALUES
        ('test_trainer', 'trainer@example.com',
         'TEST_ONLY_NOT_A_REAL_HASH',
         'Test Trainer', 'TRAINER')
    RETURNING id INTO trainer_user_id;

    INSERT INTO users
        (username, email, password_hash, full_name, role)
    VALUES
        ('test_learner1', 'learner1@example.com',
         'TEST_ONLY_NOT_A_REAL_HASH',
         'Test Learner One', 'LEARNER')
    RETURNING id INTO learner1_user_id;

    INSERT INTO users
        (username, email, password_hash, full_name, role)
    VALUES
        ('test_learner2', 'learner2@example.com',
         'TEST_ONLY_NOT_A_REAL_HASH',
         'Test Learner Two', 'LEARNER')
    RETURNING id INTO learner2_user_id;

    IF (SELECT COUNT(*) FROM users) <> 4 THEN
        RAISE EXCEPTION 'TC01 FAILED';
    END IF;

    RAISE NOTICE 'TC01 PASS: Valid user creation';

    -- TC02: Duplicate username

    BEGIN
        INSERT INTO users
            (username, email, password_hash, full_name, role)
        VALUES
            ('TEST_ADMIN', 'duplicate1@example.com',
             'TEST_HASH', 'Duplicate User', 'ADMIN');

        RAISE EXCEPTION 'TC02 FAILED: Duplicate accepted';

    EXCEPTION WHEN unique_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'uq_users_username' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC02 PASS: Duplicate username rejected';

    -- TC03: Duplicate email

    BEGIN
        INSERT INTO users
            (username, email, password_hash, full_name, role)
        VALUES
            ('duplicate_email', 'ADMIN@EXAMPLE.COM',
             'TEST_HASH', 'Duplicate Email', 'ADMIN');

        RAISE EXCEPTION 'TC03 FAILED: Duplicate accepted';

    EXCEPTION WHEN unique_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'uq_users_email' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC03 PASS: Duplicate email rejected';

    -- TC04: Invalid user role

    BEGIN
        INSERT INTO users
            (username, email, password_hash, full_name, role)
        VALUES
            ('invalid_role', 'invalid@example.com',
             'TEST_HASH', 'Invalid Role', 'MANAGER');

        RAISE EXCEPTION 'TC04 FAILED: Invalid role accepted';

    EXCEPTION WHEN check_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'chk_users_role' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC04 PASS: Invalid role rejected';

    -- Create valid learner and trainer profiles

    INSERT INTO learners
        (user_id, learner_code, institution, enrollment_date)
    VALUES
        (learner1_user_id, 'TEST-L001',
         'Test Institution', CURRENT_DATE)
    RETURNING id INTO learner1_id;

    INSERT INTO learners
        (user_id, learner_code, institution, enrollment_date)
    VALUES
        (learner2_user_id, 'TEST-L002',
         'Test Institution', CURRENT_DATE)
    RETURNING id INTO learner2_id;

    INSERT INTO trainers
        (user_id, trainer_code, specialization, joining_date)
    VALUES
        (trainer_user_id, 'TEST-T001',
         'Java Full Stack Development', CURRENT_DATE)
    RETURNING id INTO trainer_id_value;

    -- TC05A: Admin cannot have learner profile

    BEGIN
        INSERT INTO learners
            (user_id, learner_code, enrollment_date)
        VALUES
            (admin_id, 'INVALID-L001', CURRENT_DATE);

        RAISE EXCEPTION 'TC05A FAILED';

    EXCEPTION WHEN foreign_key_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'fk_learners_user_role' THEN
            RAISE;
        END IF;
    END;

    -- TC05B: Learner cannot have trainer profile

    BEGIN
        INSERT INTO trainers
            (user_id, trainer_code)
        VALUES
            (learner1_user_id, 'INVALID-T001');

        RAISE EXCEPTION 'TC05B FAILED';

    EXCEPTION WHEN foreign_key_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'fk_trainers_user_role' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC05 PASS: Profile roles validated';

    -- TC06: Valid batch creation

    INSERT INTO batches
        (batch_code, batch_name, course_name,
         start_date, end_date, created_by)
    VALUES
        ('TEST-B001', 'Test Batch A',
         'Java Full Stack Development',
         CURRENT_DATE - 30, CURRENT_DATE + 60, admin_id)
    RETURNING id INTO batch1_id;

    INSERT INTO batches
        (batch_code, batch_name, course_name,
         start_date, end_date, created_by)
    VALUES
        ('TEST-B002', 'Test Batch B',
         'Python Full Stack Development',
         CURRENT_DATE - 30, CURRENT_DATE + 60, admin_id)
    RETURNING id INTO batch2_id;

    IF (SELECT COUNT(*) FROM batches) <> 2 THEN
        RAISE EXCEPTION 'TC06 FAILED';
    END IF;

    RAISE NOTICE 'TC06 PASS: Valid batches created';

    -- TC07: Invalid batch dates

    BEGIN
        INSERT INTO batches
            (batch_code, batch_name, course_name,
             start_date, end_date, created_by)
        VALUES
            ('INVALID-B001', 'Invalid Batch', 'Test Course',
             CURRENT_DATE + 10, CURRENT_DATE, admin_id);

        RAISE EXCEPTION 'TC07 FAILED';

    EXCEPTION WHEN check_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'chk_batches_dates' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC07 PASS: Invalid batch dates rejected';

    -- TC08A: Invalid working day

    BEGIN
        INSERT INTO batches
            (batch_code, batch_name, course_name,
             start_date, end_date, working_days, created_by)
        VALUES
            ('INVALID-B002', 'Invalid Schedule', 'Test Course',
             CURRENT_DATE, CURRENT_DATE + 30,
             ARRAY[1,2,8]::SMALLINT[], admin_id);

        RAISE EXCEPTION 'TC08A FAILED';

    EXCEPTION WHEN check_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'chk_batches_working_days' THEN
            RAISE;
        END IF;
    END;

    -- TC08B: Duplicate working days

    BEGIN
        INSERT INTO batches
            (batch_code, batch_name, course_name,
             start_date, end_date, working_days, created_by)
        VALUES
            ('INVALID-B003', 'Duplicate Schedule', 'Test Course',
             CURRENT_DATE, CURRENT_DATE + 30,
             ARRAY[1,2,2,3]::SMALLINT[], admin_id);

        RAISE EXCEPTION 'TC08B FAILED';

    EXCEPTION WHEN check_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'chk_batches_unique_working_days' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC08 PASS: Working days validated';

    -- Create valid batch assignments

    INSERT INTO learner_batches
        (learner_id, batch_id, assigned_from, assigned_by)
    VALUES
        (learner1_id, batch1_id, CURRENT_DATE, admin_id),
        (learner2_id, batch1_id, CURRENT_DATE, admin_id);

    INSERT INTO trainer_batches
        (trainer_id, batch_id, assigned_from, assigned_by)
    VALUES
        (trainer_id_value, batch1_id, CURRENT_DATE, admin_id),
        (trainer_id_value, batch2_id, CURRENT_DATE, admin_id);

    -- TC09: Overlapping learner assignment

    BEGIN
        INSERT INTO learner_batches
            (learner_id, batch_id, assigned_from,
             assigned_to, assigned_by)
        VALUES
            (learner1_id, batch2_id,
             CURRENT_DATE + 1, CURRENT_DATE + 10, admin_id);

        RAISE EXCEPTION 'TC09 FAILED';

    EXCEPTION WHEN exclusion_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'ex_learner_batch_overlap' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC09 PASS: Learner overlap rejected';

    -- TC10: Overlapping trainer assignment

    BEGIN
        INSERT INTO trainer_batches
            (trainer_id, batch_id, assigned_from,
             assigned_to, assigned_by)
        VALUES
            (trainer_id_value, batch1_id,
             CURRENT_DATE + 1, CURRENT_DATE + 10, admin_id);

        RAISE EXCEPTION 'TC10 FAILED';

    EXCEPTION WHEN exclusion_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'ex_trainer_batch_overlap' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC10 PASS: Trainer overlap rejected';

    -- TC11: Valid attendance creation

    INSERT INTO attendance
        (learner_id, batch_id, attendance_date,
         status, marked_by, remarks)
    VALUES
        (learner1_id, batch1_id, CURRENT_DATE,
         'PRESENT', trainer_user_id, 'Test attendance')
    RETURNING id INTO attendance1_id;

    INSERT INTO attendance
        (learner_id, batch_id, attendance_date,
         status, marked_by, remarks)
    VALUES
        (learner2_id, batch1_id, CURRENT_DATE,
         'ABSENT', trainer_user_id, 'Test attendance')
    RETURNING id INTO attendance2_id;

    IF (SELECT COUNT(*) FROM attendance) <> 2 THEN
        RAISE EXCEPTION 'TC11 FAILED';
    END IF;

    RAISE NOTICE 'TC11 PASS: Attendance created';

    -- TC12: Duplicate attendance

    BEGIN
        INSERT INTO attendance
            (learner_id, batch_id, attendance_date,
             status, marked_by)
        VALUES
            (learner1_id, batch1_id, CURRENT_DATE,
             'LATE', trainer_user_id);

        RAISE EXCEPTION 'TC12 FAILED';

    EXCEPTION WHEN unique_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'uq_attendance_learner_batch_date' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC12 PASS: Duplicate attendance rejected';

    -- TC13: Invalid attendance status

    BEGIN
        INSERT INTO attendance
            (learner_id, batch_id, attendance_date,
             status, marked_by)
        VALUES
            (learner1_id, batch1_id, CURRENT_DATE + 1,
             'UNKNOWN', trainer_user_id);

        RAISE EXCEPTION 'TC13 FAILED';

    EXCEPTION WHEN check_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'chk_attendance_status' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC13 PASS: Invalid status rejected';

    -- TC14: Valid leave applications

    INSERT INTO leave_applications
        (learner_id, leave_type, from_date, to_date, reason)
    VALUES
        (learner2_id, 'FULL_DAY',
         CURRENT_DATE, CURRENT_DATE, 'Medical appointment')
    RETURNING id INTO leave2_id;

    INSERT INTO leave_applications
        (learner_id, leave_type, from_date, to_date, reason)
    VALUES
        (learner1_id, 'HALF_DAY',
         CURRENT_DATE + 1, CURRENT_DATE + 1,
         'Personal appointment')
    RETURNING id INTO leave1_id;

    IF (
        SELECT COUNT(*)
        FROM leave_applications
        WHERE status = 'PENDING'
    ) <> 2 THEN
        RAISE EXCEPTION 'TC14 FAILED';
    END IF;

    RAISE NOTICE 'TC14 PASS: Valid leave requests created';

    -- TC15: Invalid half-day leave

    BEGIN
        INSERT INTO leave_applications
            (learner_id, leave_type, from_date, to_date, reason)
        VALUES
            (learner1_id, 'HALF_DAY',
             CURRENT_DATE + 2, CURRENT_DATE + 4,
             'Invalid half-day request');

        RAISE EXCEPTION 'TC15 FAILED';

    EXCEPTION WHEN check_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'chk_leave_applications_half_day' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC15 PASS: Invalid half-day leave rejected';

    -- Manually approve full-day leave

    UPDATE leave_applications
    SET status = 'APPROVED',
        version = version + 1
    WHERE id = leave2_id;

    INSERT INTO leave_approvals
        (leave_application_id, reviewed_by, decision, remarks)
    VALUES
        (leave2_id, admin_id, 'APPROVED',
         'Medical leave approved');

    -- TC16: Overlapping approved leave

    BEGIN
        INSERT INTO leave_applications
            (learner_id, leave_type, from_date,
             to_date, reason, status)
        VALUES
            (learner2_id, 'FULL_DAY',
             CURRENT_DATE, CURRENT_DATE + 2,
             'Overlapping leave', 'APPROVED');

        RAISE EXCEPTION 'TC16 FAILED';

    EXCEPTION WHEN exclusion_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'ex_approved_leave_overlap' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC16 PASS: Overlapping leave rejected';

    -- TC17: Duplicate final leave decision

    BEGIN
        INSERT INTO leave_approvals
            (leave_application_id, reviewed_by, decision)
        VALUES
            (leave2_id, admin_id, 'APPROVED');

        RAISE EXCEPTION 'TC17 FAILED';

    EXCEPTION WHEN unique_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'uq_leave_final_decision' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC17 PASS: Duplicate decision rejected';

    -- Manually synchronize approved leave with attendance

    UPDATE attendance
    SET status = 'ON_LEAVE',
        leave_fraction = 1.0,
        leave_application_id = leave2_id,
        marked_by = admin_id,
        remarks = 'Updated due to approved medical leave',
        version = version + 1
    WHERE id = attendance2_id;

    IF NOT EXISTS (
        SELECT 1
        FROM attendance
        WHERE id = attendance2_id
          AND status = 'ON_LEAVE'
          AND leave_fraction = 1.0
          AND leave_application_id = leave2_id
    ) THEN
        RAISE EXCEPTION 'Leave synchronization check FAILED';
    END IF;

    -- TC18: Incorrect leave ownership

    BEGIN
        UPDATE attendance
        SET status = 'ON_LEAVE',
            leave_fraction = 1.0,
            leave_application_id = leave2_id
        WHERE id = attendance1_id;

        RAISE EXCEPTION 'TC18 FAILED';

    EXCEPTION WHEN foreign_key_violation THEN
        GET STACKED DIAGNOSTICS
            constraint_name_value = CONSTRAINT_NAME;

        IF constraint_name_value IS DISTINCT FROM
            'fk_attendance_leave_learner' THEN
            RAISE;
        END IF;
    END;

    RAISE NOTICE 'TC18 PASS: Leave ownership validated';

    -- Additional check: Attendance audit storage

    INSERT INTO attendance_audit_logs
        (attendance_id, old_status, new_status,
         old_values, new_values, changed_by, change_reason)
    VALUES
        (
            attendance2_id,
            'ABSENT',
            'ON_LEAVE',
            jsonb_build_object(
                'status', 'ABSENT',
                'leave_fraction', 0.0,
                'leave_application_id', NULL
            ),
            jsonb_build_object(
                'status', 'ON_LEAVE',
                'leave_fraction', 1.0,
                'leave_application_id', leave2_id
            ),
            admin_id,
            'Attendance updated after leave approval'
        );

    IF NOT EXISTS (
        SELECT 1
        FROM attendance_audit_logs
        WHERE attendance_id = attendance2_id
          AND old_status = 'ABSENT'
          AND new_status = 'ON_LEAVE'
          AND changed_by = admin_id
    ) THEN
        RAISE EXCEPTION 'Audit storage check FAILED';
    END IF;

    RAISE NOTICE 'Additional check PASS: Audit record stored';

    -- TC19: Automatic timestamp trigger

    UPDATE users
    SET full_name = 'Test Administrator Updated',
        updated_at = CURRENT_TIMESTAMP - INTERVAL '1 day'
    WHERE id = admin_id
    RETURNING updated_at INTO updated_timestamp;

    IF updated_timestamp IS DISTINCT FROM CURRENT_TIMESTAMP THEN
        RAISE EXCEPTION 'TC19 FAILED: Timestamp trigger';
    END IF;

    RAISE NOTICE 'TC19 PASS: Timestamp trigger working';

END;
$test$;

-- TC20: Roll back all temporary records

ROLLBACK;

DO $$
BEGIN

    IF EXISTS (SELECT 1 FROM users)
       OR EXISTS (SELECT 1 FROM learners)
       OR EXISTS (SELECT 1 FROM trainers)
       OR EXISTS (SELECT 1 FROM batches)
       OR EXISTS (SELECT 1 FROM learner_batches)
       OR EXISTS (SELECT 1 FROM trainer_batches)
       OR EXISTS (SELECT 1 FROM attendance)
       OR EXISTS (SELECT 1 FROM attendance_audit_logs)
       OR EXISTS (SELECT 1 FROM leave_applications)
       OR EXISTS (SELECT 1 FROM leave_approvals)
       OR EXISTS (SELECT 1 FROM holidays)
       OR EXISTS (SELECT 1 FROM notifications)
       OR EXISTS (SELECT 1 FROM password_reset_tokens)
       OR EXISTS (SELECT 1 FROM refresh_tokens)
    THEN
        RAISE EXCEPTION 'TC20 FAILED: Unexpected records remain';
    END IF;

    IF (SELECT COUNT(*) FROM system_settings) <> 7 THEN
        RAISE EXCEPTION 'TC20 FAILED: Settings count changed';
    END IF;

    IF (
        SELECT COUNT(*)
        FROM flyway_schema_history
        WHERE success = TRUE
    ) <> 7 THEN
        RAISE EXCEPTION 'TC20 FAILED: Migration count changed';
    END IF;

    RAISE NOTICE 'TC20 PASS: Rollback and cleanup verified';

END;
$$;

\echo '=============================================='
\echo 'DATABASE SMOKE TEST RESULTS'
\echo 'Total planned tests: 20'
\echo 'Passed: 20'
\echo 'Failed: 0'
\echo 'Pass percentage: 100%'
\echo 'Temporary application records removed'
\echo '=============================================='
