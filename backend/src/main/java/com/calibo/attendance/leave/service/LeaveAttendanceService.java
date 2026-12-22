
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

    record Schedule(Map<LocalDate, Batch> working, Map<LocalDate, String> excluded) {}

    @Transactional(readOnly = true)
    public Map<LocalDate, Batch> getWorkingDates(Long learnerId, LocalDate from, LocalDate to) {
        return schedule(learnerId, from, to).working();
    }

    // One membership range query, then one holiday lookup per membership.
    Schedule schedule(Long learnerId, LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)
                || java.time.temporal.ChronoUnit.DAYS.between(from, to) > 365) {
            throw new BusinessRuleException("Invalid leave date range");
        }
        Map<LocalDate, Batch> working = new TreeMap<>();
        Map<LocalDate, String> excluded = new TreeMap<>();
        from.datesUntil(to.plusDays(1)).forEach(d -> excluded.put(d, "NO_BATCH"));
        Set<LocalDate> covered = new HashSet<>();
        for (var membership : assignmentRepository.findOverlappingAssignments(learnerId, from, to)) {
            var batch = membership.getBatch();
            var start = membership.getAssignedFrom().isAfter(from) ? membership.getAssignedFrom() : from;
            var end = membership.getAssignedTo() == null || membership.getAssignedTo().isAfter(to)
                    ? to : membership.getAssignedTo();
            var dates = new HashSet<>(workingDayService.getWorkingDates(batch, start, end));
            for (var d = start; !d.isAfter(end); d = d.plusDays(1)) {
                if (!covered.add(d)) {
                    throw new BusinessRuleException("Two batches cover the same day. Please contact your administrator.");
                }
                if (dates.contains(d)) {
                    working.put(d, batch);
                    excluded.remove(d);
                } else if (!workingDayService.isWithinBatchPeriod(batch, d)) {
                    excluded.put(d, "OUTSIDE_BATCH");
                } else if (!workingDayService.isScheduledWorkingDay(batch, d)) {
                    excluded.put(d, "DAY_OFF");
                } else {
                    excluded.put(d, "HOLIDAY");
                }
            }
        }
        return new Schedule(working, excluded);
    }

    @Transactional(readOnly = true)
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
