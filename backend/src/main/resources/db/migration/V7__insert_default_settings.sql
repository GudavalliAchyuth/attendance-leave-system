-- =====================================================
-- Migration: V7
-- Description: Insert default system settings
-- Project: Calibo AI Academy Attendance and Leave System
-- =====================================================

INSERT INTO system_settings (
    setting_key,
    setting_value,
    description
)
VALUES

-- 1. Attendance correction policy

(
    'attendance.correction_window_days',
    '3'::JSONB,
    'Number of calendar days allowed for trainer attendance corrections.'
),

-- 2. Trainer leave approval permission

(
    'leave.trainer_approval_enabled',
    'false'::JSONB,
    'Determines whether authorized trainers can approve or reject leave requests.'
),

-- 3. Past-date leave application policy

(
    'leave.allow_past_date_application',
    'false'::JSONB,
    'Determines whether learners can apply for leave for previous dates.'
),

-- 4. Multiple trainer assignment policy

(
    'batch.allow_multiple_trainers',
    'true'::JSONB,
    'Determines whether multiple trainers can be assigned to the same batch.'
),

-- 5. Default batch working days

(
    'batch.default_working_days',
    '[1, 2, 3, 4, 5]'::JSONB,
    'Default working days using ISO weekday numbering.'
),

-- 6. Application timezone

(
    'application.timezone',
    '"Asia/Kolkata"'::JSONB,
    'Default timezone used for business dates and application displays.'
),

-- 7. In-app notification policy

(
    'notifications.enabled',
    'true'::JSONB,
    'Determines whether in-app notifications are generated.'
);