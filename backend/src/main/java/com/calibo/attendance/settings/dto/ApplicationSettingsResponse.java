package com.calibo.attendance.settings.dto;

import java.util.List;
import com.calibo.attendance.attendance.service.AttendanceCalculationPolicy;

public record ApplicationSettingsResponse(

        String timezone,

        int attendanceCorrectionWindowDays,

        boolean allowMultipleTrainers,

        List<Integer> defaultWorkingDays,

        boolean allowPastDateLeaveApplication,

        boolean trainerApprovalEnabled,

        boolean notificationsEnabled,

        int attendanceWarningTarget,

        AttendanceCalculationPolicy attendanceCalculationPolicy

) {
    public ApplicationSettingsResponse(String timezone, int window, boolean multiple,
            List<Integer> days, boolean past, boolean approval, boolean notifications) {
        this(timezone, window, multiple, days, past, approval, notifications, 75);
    }


    public ApplicationSettingsResponse(String timezone, int window, boolean multiple,
            List<Integer> days, boolean past, boolean approval, boolean notifications, int target) {
        this(timezone, window, multiple, days, past, approval, notifications, target,
                AttendanceCalculationPolicy.BRD_DEFAULT);
    }

    public ApplicationSettingsResponse {

        defaultWorkingDays = defaultWorkingDays == null
                ? List.of()
                : List.copyOf(defaultWorkingDays);
    }
}
