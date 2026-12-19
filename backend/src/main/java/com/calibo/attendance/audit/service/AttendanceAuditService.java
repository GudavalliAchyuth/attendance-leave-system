
package com.calibo.attendance.audit.service;

import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.audit.dto.AttendanceAuditResponse;
import com.calibo.attendance.audit.mapper.AttendanceAuditMapper;
import com.calibo.attendance.audit.repository.AttendanceAuditLogRepository;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
@Transactional(readOnly = true)
public class AttendanceAuditService {

    private final AttendanceAuditLogRepository auditRepository;
    private final AttendanceRepository attendanceRepository;
    private final LearnerRepository learnerRepository;
    private final BatchRepository batchRepository;
    private final AttendanceAuditMapper auditMapper;
    private final AuthorizationService authorizationService;
    private final SystemSettingsReader settingsReader;

    public AttendanceAuditService(
            AttendanceAuditLogRepository auditRepository,
            AttendanceRepository attendanceRepository,
            LearnerRepository learnerRepository,
            BatchRepository batchRepository,
            AttendanceAuditMapper auditMapper,
            AuthorizationService authorizationService,
            SystemSettingsReader settingsReader) {

        this.auditRepository = auditRepository;
        this.attendanceRepository = attendanceRepository;
        this.learnerRepository = learnerRepository;
        this.batchRepository = batchRepository;
        this.auditMapper = auditMapper;
        this.authorizationService = authorizationService;
        this.settingsReader = settingsReader;
    }

    public Page<AttendanceAuditResponse> getAttendanceAudit(
            Long attendanceId,
            int page,
            int size) {

        requireAuditAccess();

        PageRequest pageable =
                createPageRequest(page, size);

        if (!attendanceRepository.existsById(attendanceId)) {

            throw new ResourceNotFoundException(
                    "Attendance record not found");
        }

        return auditRepository
                .findByAttendance_IdOrderByChangedAtDescIdDesc(
                        attendanceId,
                        pageable)
                .map(auditMapper::toResponse);
    }

    public Page<AttendanceAuditResponse> getLearnerAudit(
            Long learnerId,
            int page,
            int size) {

        requireAuditAccess();

        PageRequest pageable =
                createPageRequest(page, size);

        if (!learnerRepository.existsById(learnerId)) {

            throw new ResourceNotFoundException(
                    "Learner not found");
        }

        return auditRepository
                .findLearnerAuditHistory(
                        learnerId,
                        pageable)
                .map(auditMapper::toResponse);
    }

    public Page<AttendanceAuditResponse> getBatchAudit(
            Long batchId,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {

        requireAuditAccess();

        PageRequest pageable =
                createPageRequest(page, size);

        if (fromDate == null
                || toDate == null
                || toDate.isBefore(fromDate)) {

            throw new BadRequestException(
                    "Invalid audit date range");
        }

        if (!batchRepository.existsById(batchId)) {

            throw new ResourceNotFoundException(
                    "Batch not found");
        }

        ZoneId timezone = settingsReader.getTimezone();

        Instant fromTime = fromDate
                .atStartOfDay(timezone)
                .toInstant();

        Instant toTime = toDate.plusDays(1)
                .atStartOfDay(timezone)
                .toInstant();

        return auditRepository.findBatchAuditHistory(
                        batchId,
                        fromTime,
                        toTime,
                        pageable)
                .map(auditMapper::toResponse);
    }

    private void requireAuditAccess() {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.ATTENDANCE_AUDIT_READ);
    }

    private PageRequest createPageRequest(
            int page,
            int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }

        return PageRequest.of(page, size);
    }
}
