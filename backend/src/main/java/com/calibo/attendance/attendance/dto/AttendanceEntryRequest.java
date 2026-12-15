package com.calibo.attendance.attendance.dto;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.validation.annotation.MarkableAttendanceStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AttendanceEntryRequest(

        @NotNull(message = "Learner ID is required")
        @Positive(message = "Invalid learner ID")
        Long learnerId,

        @NotNull(message = "Attendance status is required")
        @MarkableAttendanceStatus
        AttendanceStatus status,

        @Size(
                max = 1000,
                message = "Remarks cannot exceed 1000 characters"
        )
        String remarks

) {
}