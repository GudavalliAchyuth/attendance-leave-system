
package com.calibo.attendance.auth.authorization.model;

/**
 * Defines the application-level permissions used
 * throughout the authorization layer.
 */
public enum Permission {

    // User management
    USER_CREATE,
    USER_READ,
    USER_UPDATE,
    USER_MANAGE_STATUS,

    // Profile management
    PROFILE_READ_OWN,
    PROFILE_UPDATE_OWN,

    // Learner management
    LEARNER_CREATE,
    LEARNER_READ,
    LEARNER_UPDATE,

    // Trainer management
    TRAINER_CREATE,
    TRAINER_READ,
    TRAINER_UPDATE,

    // Batch management
    BATCH_CREATE,
    BATCH_READ,
    BATCH_UPDATE,
    BATCH_MANAGE_STATUS,

    // Assignment management
    ASSIGNMENT_CREATE,
    ASSIGNMENT_READ,
    ASSIGNMENT_UPDATE,
    ASSIGNMENT_END,
    LEARNER_TRANSFER,

    // Attendance management
    ATTENDANCE_MARK,
    ATTENDANCE_READ_ALL,
    ATTENDANCE_READ_ASSIGNED,
    ATTENDANCE_READ_OWN,
    ATTENDANCE_CORRECT,
    ATTENDANCE_AUDIT_READ,

    // Leave management
    LEAVE_APPLY,
    LEAVE_READ_ALL,
    LEAVE_READ_ASSIGNED,
    LEAVE_READ_OWN,
    LEAVE_APPROVE,
    LEAVE_REJECT,
    LEAVE_CANCEL_OWN,
    LEAVE_BALANCE_READ_OWN,

    // Holiday management
    HOLIDAY_CREATE,
    HOLIDAY_READ,
    HOLIDAY_UPDATE,
    HOLIDAY_DELETE,

    // System settings
    SYSTEM_SETTING_READ,
    SYSTEM_SETTING_UPDATE,

    // Dashboard
    DASHBOARD_ADMIN_READ,
    DASHBOARD_TRAINER_READ,
    DASHBOARD_LEARNER_READ,

    // Reports
    REPORT_READ_ALL,
    REPORT_READ_ASSIGNED,
    REPORT_READ_OWN,
    REPORT_EXPORT,

    // Notifications
    NOTIFICATION_READ_OWN,
    NOTIFICATION_UPDATE_OWN,

    // Account security
    PASSWORD_CHANGE_OWN,

    // Chatbot
    CHATBOT_ACCESS
}
