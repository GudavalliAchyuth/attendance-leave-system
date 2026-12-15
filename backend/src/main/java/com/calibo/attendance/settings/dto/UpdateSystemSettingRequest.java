package com.calibo.attendance.settings.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateSystemSettingRequest(

        @NotNull(message = "Setting value is required")
        Object settingValue

) {
}