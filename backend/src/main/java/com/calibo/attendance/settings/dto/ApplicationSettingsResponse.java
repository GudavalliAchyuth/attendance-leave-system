package com.calibo.attendance.settings.dto;

import java.util.List;

public record ApplicationSettingsResponse(

        String timezone,

        int attendanceCorrectionWindowDays,

        boolean allowMultipleTrainers,

        List<Integer> defaultWorkingDays,

        boolean allowPastDateLeaveApplication,

        boolean trainerApprovalEnabled,

        boolean notificationsEnabled

) {

    public ApplicationSettingsResponse {

        defaultWorkingDays = defaultWorkingDays == null
                ? List.of()
                : List.copyOf(defaultWorkingDays);
    }
}