package com.calibo.attendance.audit.dto;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.Role;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record AttendanceAuditResponse(

        Long id,

        Long attendanceId,

        Long learnerId,

        String learnerName,

        Long batchId,

        String batchName,

        LocalDate attendanceDate,

        AttendanceStatus oldStatus,

        AttendanceStatus newStatus,

        Map<String, Object> oldValues,

        Map<String, Object> newValues,

        Long changedById,

        String changedByName,

        Role changedByRole,

        String changeReason,

        Instant changedAt

) {

    public AttendanceAuditResponse {

        oldValues = immutableCopy(oldValues);
        newValues = immutableCopy(newValues);
    }

    private static Map<String, Object> immutableCopy(
            Map<String, Object> values
    ) {

        if (values == null) {
            return null;
        }

        return Collections.unmodifiableMap(
                new LinkedHashMap<>(values)
        );
    }
}