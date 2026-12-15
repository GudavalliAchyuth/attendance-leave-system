package com.calibo.attendance.attendance.dto;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.learner.dto.LearnerSummaryResponse;
import com.calibo.attendance.batch.dto.BatchSummaryResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AttendanceResponse(

        Long id,

        LearnerSummaryResponse learner,

        BatchSummaryResponse batch,

        LocalDate attendanceDate,

        AttendanceStatus status,

        BigDecimal leaveFraction,

        Long leaveApplicationId,

        Long markedById,

        String markedByName,

        String remarks,

        Instant createdAt,

        Instant updatedAt,

        Long version

) {
}