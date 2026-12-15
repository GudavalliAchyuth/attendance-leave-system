package com.calibo.attendance.audit.mapper;

import com.calibo.attendance.audit.dto.AttendanceAuditResponse;
import com.calibo.attendance.audit.entity.AttendanceAuditLog;
import com.calibo.attendance.attendance.entity.Attendance;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class AttendanceAuditMapper {

    public AttendanceAuditResponse toResponse(
            AttendanceAuditLog auditLog
    ) {

        Objects.requireNonNull(
                auditLog,
                "Attendance audit log is required"
        );

        Attendance attendance =
                auditLog.getAttendance();

        return new AttendanceAuditResponse(
                auditLog.getId(),
                attendance.getId(),

                attendance.getLearner().getId(),

                attendance.getLearner()
                        .getUser()
                        .getFullName(),

                attendance.getBatch().getId(),
                attendance.getBatch().getBatchName(),
                attendance.getAttendanceDate(),

                auditLog.getOldStatus(),
                auditLog.getNewStatus(),
                auditLog.getOldValues(),
                auditLog.getNewValues(),

                auditLog.getChangedBy().getId(),
                auditLog.getChangedBy().getFullName(),
                auditLog.getChangedBy().getRole(),

                auditLog.getChangeReason(),
                auditLog.getChangedAt()
        );
    }
}