
package com.calibo.attendance.leave.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.attendance.service.WorkingDayService;
import com.calibo.attendance.audit.entity.AttendanceAuditLog;
import com.calibo.attendance.audit.repository.AttendanceAuditLogRepository;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.exception.BusinessRuleException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.user.entity.User;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class LeaveAttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final AttendanceAuditLogRepository auditRepository;
    private final LearnerBatchRepository assignmentRepository;
    private final BatchRepository batchRepository;
    private final WorkingDayService workingDayService;

    public LeaveAttendanceService(
            AttendanceRepository attendanceRepository,
            AttendanceAuditLogRepository auditRepository,
            LearnerBatchRepository assignmentRepository,
            BatchRepository batchRepository,
            WorkingDayService workingDayService) {

        this.attendanceRepository = attendanceRepository;
        this.auditRepository = auditRepository;
        this.assignmentRepository = assignmentRepository;
        this.batchRepository = batchRepository;
        this.workingDayService = workingDayService;
    }

    public Map<LocalDate, Batch> getWorkingDates(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate) {

        if (fromDate == null || toDate == null
                || toDate.isBefore(fromDate)
                || toDate.isAfter(fromDate.plusDays(365))) {

            throw new BusinessRuleException(
                    "Invalid leave date range");
        }

        Map<LocalDate, Batch> result = new TreeMap<>();

        for (LocalDate date = fromDate;
             !date.isAfter(toDate);
             date = date.plusDays(1)) {

            var assignment =
                    assignmentRepository.findAssignmentOnDate(
                            learnerId, date);

            if (assignment.isEmpty()) {
                continue;
            }

            Batch batch = assignment.get().getBatch();

            if (workingDayService.isWorkingDay(batch, date)) {

                result.put(date, batch);
            }
        }

        return result;
    }

    public BigDecimal calculateLeaveDays(
            LeaveApplication application) {

        int workingDays = getWorkingDates(
                application.getLearner().getId(),
                application.getFromDate(),
                application.getToDate()).size();

        if (application.isHalfDay()) {

            return workingDays == 0
                    ? BigDecimal.ZERO
                    : new BigDecimal("0.5");
        }

        return BigDecimal.valueOf(workingDays);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void synchronizeApprovedLeave(
            LeaveApplication application,
            User reviewedBy) {

        if (!application.isApproved()) {

            throw new BusinessRuleException(
                    "Only approved leave can update attendance");
        }

        Long learnerId =
                application.getLearner().getId();

        Map<LocalDate, Batch> dates = getWorkingDates(
                learnerId,
                application.getFromDate(),
                application.getToDate());

        if (dates.isEmpty()) {

            throw new BusinessRuleException(
                    "Leave contains no eligible working days");
        }

        Map<Long, Batch> lockedBatches = new HashMap<>();

        dates.values().stream()
                .map(Batch::getId)
                .distinct()
                .sorted()
                .forEach(batchId -> {

                    Batch batch = batchRepository
                            .findByIdForUpdate(batchId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Batch not found"));

                    lockedBatches.put(batchId, batch);
                });

        for (var entry : dates.entrySet()) {

            LocalDate date = entry.getKey();

            Batch batch = lockedBatches.get(
                    entry.getValue().getId());

            workingDayService.requireWorkingDay(batch, date);

            var existing = attendanceRepository
                    .findAttendanceForUpdate(
                            learnerId,
                            batch.getId(),
                            date);

            Attendance attendance = existing.orElseGet(() ->
                    new Attendance(
                            application.getLearner(),
                            batch,
                            date));

            AttendanceStatus oldStatus = existing.isPresent()
                    ? attendance.getStatus()
                    : null;

            Map<String, Object> oldValues = existing.isPresent()
                    ? AttendanceAuditLog.snapshot(attendance)
                    : null;

            attendance.applyApprovedLeave(
                    application, reviewedBy);

            Attendance saved =
                    attendanceRepository.saveAndFlush(attendance);

            auditRepository.save(
                    new AttendanceAuditLog(
                            saved,
                            oldStatus,
                            oldValues,
                            reviewedBy,
                            "Approved leave synchronized with attendance"));
        }
    }
}
