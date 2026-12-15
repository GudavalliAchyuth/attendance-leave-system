package com.calibo.attendance.audit.dto;

import com.calibo.attendance.common.dto.PageResponse;

import java.time.Instant;

public record AttendanceAuditHistoryResponse(

        Long attendanceId,

        Long learnerId,

        Long batchId,

        Long changedById,

        Instant fromTime,

        Instant toTime,

        long totalChanges,

        PageResponse<AttendanceAuditResponse> auditRecords,

        Instant generatedAt

) {
}