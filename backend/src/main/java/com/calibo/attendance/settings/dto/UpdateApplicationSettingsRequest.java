package com.calibo.attendance.settings.dto;

import com.calibo.attendance.common.validation.annotation.ValidTimezone;
import com.calibo.attendance.common.validation.annotation.ValidWorkingDays;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record UpdateApplicationSettingsRequest(

        @NotBlank(message = "Application timezone is required")
        @Size(max = 100)
        @ValidTimezone
        String timezone,

        @NotNull(
                message = "Attendance correction window is required"
        )
        @Min(
                value = 0,
                message = "Correction window cannot be negative"
        )
        @Max(
                value = 365,
                message = "Correction window cannot exceed 365 days"
        )
        Integer attendanceCorrectionWindowDays,

        @NotNull(
                message = "Multiple trainer policy is required"
        )
        Boolean allowMultipleTrainers,

        @NotNull(message = "Default working days are required")
        @ValidWorkingDays
        List<Integer> defaultWorkingDays,

        @NotNull(
                message = "Past-date leave policy is required"
        )
        Boolean allowPastDateLeaveApplication,

        @NotNull(
                message = "Trainer approval policy is required"
        )
        Boolean trainerApprovalEnabled,

        @NotNull(
                message = "Notification policy is required"
        )
        Boolean notificationsEnabled,

        @Min(1) @Max(99) Integer attendanceWarningTarget,

        Map<String, Object> attendanceCalculationPolicy

) {
    public UpdateApplicationSettingsRequest(String timezone, Integer window, Boolean multiple,
            List<Integer> days, Boolean past, Boolean approval, Boolean notifications, Integer target) {
        this(timezone, window, multiple, days, past, approval, notifications, target, null);
    }

    public UpdateApplicationSettingsRequest(String timezone, Integer window, Boolean multiple,
            List<Integer> days, Boolean past, Boolean approval, Boolean notifications) {
        this(timezone, window, multiple, days, past, approval, notifications, null);
    }

}
