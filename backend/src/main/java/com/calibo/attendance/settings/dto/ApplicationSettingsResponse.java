package com.calibo.attendance.settings.dto;

import java.util.List;

public record ApplicationSettingsResponse(

        String timezone,

        int attendanceCorrectionWindowDays,

        boolean allowMultipleTrainers,

        List<Integer> defaultWorkingDays,

        boolean allowPastDateLeaveApplication,

        boolean trainerApprovalEnabled,

        boolean notificationsEnabled,

        int attendanceWarningTarget

) {
    public ApplicationSettingsResponse(String timezone, int window, boolean multiple,
            List<Integer> days, boolean past, boolean approval, boolean notifications) {
        this(timezone, window, multiple, days, past, approval, notifications, 75);
    }


    public ApplicationSettingsResponse {

        defaultWorkingDays = defaultWorkingDays == null
                ? List.of()
                : List.copyOf(defaultWorkingDays);
    }
}
