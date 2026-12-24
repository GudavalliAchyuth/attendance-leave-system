package com.calibo.attendance.chatbot.activity;

public enum ActivityEventType {

    // Account management
    ACCOUNT_CREATED,
    ACCOUNT_UPDATED,
    ACCOUNT_ACTIVATED,
    ACCOUNT_DEACTIVATED,
    PROFILE_UPDATED,
    PASSWORD_CHANGED,

    // Batch management
    BATCH_CREATED,
    BATCH_UPDATED,
    BATCH_ACTIVATED,
    BATCH_COMPLETED,
    BATCH_CANCELLED,

    // Assignment management
    LEARNER_ASSIGNED,
    TRAINER_ASSIGNED,
    LEARNER_TRANSFERRED,
    LEARNER_ASSIGNMENT_ENDED,
    TRAINER_ASSIGNMENT_ENDED,
    LEARNER_ASSIGNMENT_EXTENDED,
    TRAINER_ASSIGNMENT_EXTENDED,

    // Attendance management
    ATTENDANCE_MARKED,
    ATTENDANCE_CORRECTED,

    // Leave management
    LEAVE_SUBMITTED,
    LEAVE_APPROVED,
    LEAVE_REJECTED,
    LEAVE_CANCELLED,

    // Holiday management
    HOLIDAY_CREATED,
    HOLIDAY_UPDATED,
    HOLIDAY_DELETED,

    // Application settings
    SETTINGS_UPDATED,

    // Platform updates
    PLATFORM_UPDATE_PUBLISHED,

    // Bulk operations
    BULK_USERS_CREATED
}