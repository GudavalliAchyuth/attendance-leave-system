package com.calibo.attendance.chatbot.tools;

public enum ChatbotToolName {

    // Platform knowledge
    SEARCH_PLATFORM_KNOWLEDGE,
    GET_AVAILABLE_MODULES,
    GET_MODULE_KNOWLEDGE,

    // Platform updates
    GET_LATEST_PLATFORM_UPDATES,
    GET_MODULE_UPDATES,

    // Activity tracking
    GET_MY_RECENT_CHANGES,
    GET_ACADEMY_RECENT_CHANGES,

    // Account information
    GET_MY_PROFILE,
    GET_MY_DASHBOARD,
    GET_MY_NOTIFICATIONS,

    // Attendance
    GET_MY_ATTENDANCE_SUMMARY,
    GET_MY_ATTENDANCE_HISTORY,
    GET_TODAY_ATTENDANCE,

    // Leave
    GET_MY_LEAVE_APPLICATIONS,
    GET_MY_LEAVE_BALANCE,
    GET_PENDING_LEAVE_APPLICATIONS,
    GET_SCOPED_LEAVE_COUNT,

    // Batches and assignments
    GET_MY_BATCHES,
    GET_MY_TRAINERS,
    GET_ASSIGNED_LEARNERS,

    // Calendar
    GET_MY_CALENDAR,
    GET_UPCOMING_HOLIDAYS,

    // Administrator information
    GET_ACADEMY_OVERVIEW,
    GET_UNASSIGNED_LEARNERS,
    GET_UNASSIGNED_TRAINERS,

    // Application policies
    GET_DAILY_REPORT,
    GET_MONTHLY_REPORT,
    GET_MY_REPORT,
    GET_APPLICABLE_POLICIES
}