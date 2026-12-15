package com.calibo.attendance.attendance.dto;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.validation.annotation.MarkableAttendanceStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record AttendanceCorrectionRequest(

        @NotNull(message = "Attendance status is required")
        @MarkableAttendanceStatus
        AttendanceStatus status,

        @Size(max = 1000)
        String remarks,

        @NotBlank(message = "Correction reason is required")
        @Size(max = 1000)
        String changeReason,

        @NotNull(message = "Record version is required")
        @PositiveOrZero(message = "Invalid record version")
        Long version

) {
}