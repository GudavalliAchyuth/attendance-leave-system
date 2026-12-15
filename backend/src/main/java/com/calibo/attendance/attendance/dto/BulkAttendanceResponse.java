package com.calibo.attendance.attendance.dto;

import java.time.LocalDate;

public record BulkAttendanceResponse(

        Long batchId,

        LocalDate attendanceDate,

        int requestedCount,

        int createdCount,

        int updatedCount,

        int unchangedCount,

        int processedCount,

        String message

) {
}