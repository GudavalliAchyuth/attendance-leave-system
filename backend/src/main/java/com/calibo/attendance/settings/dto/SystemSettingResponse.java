package com.calibo.attendance.settings.dto;

import java.time.Instant;

public record SystemSettingResponse(

        String settingKey,

        Object settingValue,

        String description,

        Long updatedById,

        String updatedByName,

        Instant updatedAt

) {
}