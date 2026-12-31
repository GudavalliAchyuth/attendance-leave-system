package com.calibo.attendance.settings.mapper;

import com.calibo.attendance.settings.dto.SystemSettingResponse;
import com.calibo.attendance.settings.dto.ApplicationSettingsResponse;
import com.calibo.attendance.settings.entity.SystemSetting;

import org.springframework.stereotype.Component;

import java.util.List;
import com.calibo.attendance.attendance.service.AttendanceCalculationPolicy;
import java.util.Objects;

@Component
public class SystemSettingMapper {

    public SystemSettingResponse toResponse(
            SystemSetting setting
    ) {

        Objects.requireNonNull(
                setting,
                "System setting is required"
        );

        return new SystemSettingResponse(
                setting.getSettingKey(),
                setting.getSettingValue(),
                setting.getDescription(),

                setting.getUpdatedBy() == null
                        ? null
                        : setting.getUpdatedBy().getId(),

                setting.getUpdatedBy() == null
                        ? null
                        : setting.getUpdatedBy().getFullName(),

                setting.getUpdatedAt()
        );
    }

    public ApplicationSettingsResponse toApplicationSettings(
            String timezone,
            int correctionWindowDays,
            boolean allowMultipleTrainers,
            List<Integer> defaultWorkingDays,
            boolean allowPastDateLeaveApplication,
            boolean trainerApprovalEnabled,
            boolean notificationsEnabled
    ) {
        return toApplicationSettings(timezone, correctionWindowDays, allowMultipleTrainers,
                defaultWorkingDays, allowPastDateLeaveApplication, trainerApprovalEnabled,
                notificationsEnabled, 75);
    }

    public ApplicationSettingsResponse toApplicationSettings(
            String timezone,
            int correctionWindowDays,
            boolean allowMultipleTrainers,
            List<Integer> defaultWorkingDays,
            boolean allowPastDateLeaveApplication,
            boolean trainerApprovalEnabled,
            boolean notificationsEnabled,
            int attendanceWarningTarget
    ) {

        return toApplicationSettings(timezone, correctionWindowDays, allowMultipleTrainers,
                defaultWorkingDays, allowPastDateLeaveApplication, trainerApprovalEnabled,
                notificationsEnabled, attendanceWarningTarget, AttendanceCalculationPolicy.BRD_DEFAULT);
    }

    public ApplicationSettingsResponse toApplicationSettings(
            String timezone, int correctionWindowDays, boolean allowMultipleTrainers,
            List<Integer> defaultWorkingDays, boolean allowPastDateLeaveApplication,
            boolean trainerApprovalEnabled, boolean notificationsEnabled, int attendanceWarningTarget,
            AttendanceCalculationPolicy attendanceCalculationPolicy) {
        return new ApplicationSettingsResponse(
                timezone,
                correctionWindowDays,
                allowMultipleTrainers,
                defaultWorkingDays,
                allowPastDateLeaveApplication,
                trainerApprovalEnabled,
                notificationsEnabled,
                attendanceWarningTarget,
                attendanceCalculationPolicy
        );
    }
}
