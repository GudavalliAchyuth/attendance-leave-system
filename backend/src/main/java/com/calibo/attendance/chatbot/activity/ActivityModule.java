package com.calibo.attendance.chatbot.activity;

public enum ActivityModule {

    ACCOUNT("Account Management"),
    PROFILE("Profile Management"),
    AUTHENTICATION("Authentication"),
    BATCH("Batch Management"),
    ASSIGNMENT("Assignment Management"),
    ATTENDANCE("Attendance Management"),
    LEAVE("Leave Management"),
    HOLIDAY("Holiday Management"),
    REPORT("Reports"),
    NOTIFICATION("Notifications"),
    SETTINGS("Application Settings"),
    PLATFORM("Platform Updates"),
    CHATBOT("Academy Assistant"),
    BULK_IMPORT("Bulk User Import");

    private final String displayName;

    ActivityModule(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}