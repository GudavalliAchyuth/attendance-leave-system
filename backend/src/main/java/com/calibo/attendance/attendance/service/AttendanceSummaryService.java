
package com.calibo.attendance.attendance.service;

import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.*;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AttendanceSummaryService {

    private final AttendanceRepository attendanceRepository;
    private final LearnerBatchRepository assignmentRepository;
    private final LearnerRepository learnerRepository;
    private final BatchRepository batchRepository;
    private final LeaveApplicationRepository leaveRepository;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;
    private final WorkingDayService workingDayService;
    private final AttendanceCalculationService calculationService;

    public AttendanceSummaryService(
            AttendanceRepository attendanceRepository,
            LearnerBatchRepository assignmentRepository,
            LearnerRepository learnerRepository,
            BatchRepository batchRepository,
            LeaveApplicationRepository leaveRepository,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader,
            WorkingDayService workingDayService,
            AttendanceCalculationService calculationService) {

        this.attendanceRepository = attendanceRepository;
        this.assignmentRepository = assignmentRepository;
        this.learnerRepository = learnerRepository;
        this.batchRepository = batchRepository;
        this.leaveRepository = leaveRepository;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;
        this.settingsReader = settingsReader;
        this.workingDayService = workingDayService;
        this.calculationService = calculationService;
    }

    private record AttendanceKey(
            Long learnerId,
            Long batchId,
            LocalDate date) {
    }

    private record CalendarKey(Long batch, LocalDate day) {}

    private static class SummaryData {
        private final Map<CalendarKey, Boolean> holidays;
        private final Map<Long, AttendanceCalculationService.DayAttendance> lastDay = new HashMap<>();
        private final java.util.Set<Long> pendingBatches = new java.util.HashSet<>();

        SummaryData() { this(new HashMap<>()); }
        SummaryData(Map<CalendarKey, Boolean> holidays) { this.holidays = holidays; }


        private java.util.Set<LocalDate> authorizedDates;
        private long holidayDays;
        private long nonWorkingDays;

        private final List<
                AttendanceCalculationService.DayAttendance>
                workingDays = new ArrayList<>();
    }

    public AttendanceSummaryResponse getLearnerSummary(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate) {

        authorizationService.requireAnyPermission(
                Permission.ATTENDANCE_READ_ALL,
                Permission.ATTENDANCE_READ_OWN);

        validateDateRange(fromDate, toDate);

        if (!authorizationService.getCurrentUser().isAdmin()) {

            resourceAuthorizationService
                    .requireLearnerOwnership(learnerId);
        }

        Learner learner = learnerRepository
                .findById(learnerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));

        LocalDate effectiveEnd = earlier(
                toDate, settingsReader.today());

        SummaryData data = new SummaryData();

        if (effectiveEnd.isBefore(fromDate)) {

            return buildResponse(fromDate, toDate, data);
        }

        List<LearnerBatch> assignments =
                assignmentRepository.findOverlappingAssignments(
                        learnerId,
                        fromDate,
                        effectiveEnd);

        Map<AttendanceKey, Attendance> records =
                new HashMap<>();

        attendanceRepository
                .findByLearner_IdAndAttendanceDateBetween(
                        learnerId,
                        fromDate,
                        effectiveEnd,
                        Pageable.unpaged())
                .forEach(attendance ->
                        records.put(
                                keyOf(attendance),
                                attendance));

        List<LeaveApplication> leaves =
                findRelevantLeaves(
                        learner.getId(),
                        fromDate,
                        effectiveEnd);

        for (LearnerBatch assignment : assignments) {

            collectAssignmentDays(
                    assignment,
                    fromDate,
                    effectiveEnd,
                    records,
                    leaves,
                    data);
        }

        return buildResponse(fromDate, toDate, data);
    }

    public AttendanceSummaryResponse getOwnSummary(
            LocalDate fromDate,
            LocalDate toDate) {

        return getLearnerSummary(
                resourceAuthorizationService
                        .getCurrentLearnerId(),
                fromDate,
                toDate);
    }

    public AttendanceSummaryResponse getBatchSummary(
            Long batchId,
            LocalDate fromDate,
            LocalDate toDate) {

        authorizationService.requireAdminOrTrainer();

        authorizationService.requireAnyPermission(
                Permission.ATTENDANCE_READ_ALL,
                Permission.ATTENDANCE_READ_ASSIGNED);

        validateDateRange(fromDate, toDate);

        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));

        LocalDate start = later(
                fromDate, batch.getStartDate());

        LocalDate end = earlier(
                earlier(toDate, settingsReader.today()),
                batch.getEndDate());

        SummaryData data = new SummaryData();

        if (!authorizationService.getCurrentUser().isAdmin()) {

            data.authorizedDates = resourceAuthorizationService.requireTrainerHistoryDates(
                    batchId, fromDate, toDate);
        }

        if (end.isBefore(start)) {

            return buildResponse(fromDate, toDate, data);
        }

        Map<AttendanceKey, Attendance> records =
                new HashMap<>();

        (data.authorizedDates == null
                ? attendanceRepository.searchAttendance(start, end, batchId, null, null, Pageable.unpaged())
                : attendanceRepository.searchScopedHistory(batchId, data.authorizedDates, null, "", Pageable.unpaged()))
                .forEach(attendance ->
                        records.put(
                                keyOf(attendance),
                                attendance));

        Map<Long, List<LeaveApplication>> leaveCache =
                new HashMap<>();

        assignmentRepository
                .findByBatch_Id(
                        batchId,
                        Pageable.unpaged())
                .forEach(assignment -> {

                    if (assignment.getAssignedFrom()
                            .isAfter(end)) {
                        return;
                    }

                    if (assignment.getAssignedTo() != null
                            && assignment.getAssignedTo()
                                    .isBefore(start)) {
                        return;
                    }

                    Long learnerId =
                            assignment.getLearner().getId();

                    List<LeaveApplication> leaves =
                            leaveCache.computeIfAbsent(
                                    learnerId,
                                    id -> findRelevantLeaves(
                                            id, start, end));

                    collectAssignmentDays(
                            assignment,
                            start,
                            end,
                            records,
                            leaves,
                            data);
                });

        return buildResponse(fromDate, toDate, data);
    }

    private void collectAssignmentDays(
            LearnerBatch assignment,
            LocalDate fromDate,
            LocalDate toDate,
            Map<AttendanceKey, Attendance> records,
            List<LeaveApplication> leaves,
            SummaryData data) {

        Batch batch = assignment.getBatch();
        Learner learner = assignment.getLearner();

        LocalDate start = later(
                fromDate,
                assignment.getAssignedFrom());

        start = later(start, batch.getStartDate());

        start = later(
                start, learner.getEnrollmentDate());

        LocalDate end = earlier(
                toDate, batch.getEndDate());

        if (assignment.getAssignedTo() != null) {

            end = earlier(
                    end, assignment.getAssignedTo());
        }

        if (end.isBefore(start)) {
            return;
        }

        for (LocalDate date = start;
                !date.isAfter(end);
                date = date.plusDays(1)) {

            if (data.authorizedDates != null && !data.authorizedDates.contains(date)) continue;

            if (!workingDayService.isScheduledWorkingDay(
                    batch, date)) {

                data.nonWorkingDays++;
                continue;
            }

            if (data.holidays.computeIfAbsent(new CalendarKey(batch.getId(), date),
                    key -> workingDayService.isHoliday(batch, key.day()))) {

                data.holidayDays++;
                continue;
            }

            Attendance attendance = records.get(
                    new AttendanceKey(
                            learner.getId(),
                            batch.getId(),
                            date));

            var day = resolveDay(date, attendance, leaves);
            data.workingDays.add(day);
            // Only reached after assignment, schedule and holiday checks.
            if (date.equals(toDate)) data.lastDay.put(batch.getId(), day);
            if (date.equals(toDate) && day.status() == AttendanceStatus.PENDING
                    && leaves.stream().noneMatch(l -> l.isPending() && l.coversDate(toDate))) {
                data.pendingBatches.add(batch.getId());
            }
        }
    }

    private AttendanceCalculationService.DayAttendance
            resolveDay(
                    LocalDate date,
                    Attendance attendance,
                    List<LeaveApplication> leaves) {

        List<LeaveApplication> approvedLeaves =
                leaves.stream()
                        .filter(LeaveApplication::isApproved)
                        .filter(leave ->
                                leave.coversDate(date))
                        .toList();

        if (approvedLeaves.size() > 1) {

            throw new ConflictException(
                    "Overlapping approved leave detected");
        }

        BigDecimal leaveFraction = BigDecimal.ZERO;

        if (!approvedLeaves.isEmpty()) {

            LeaveApplication approved =
                    approvedLeaves.getFirst();

            leaveFraction = approved.isHalfDay()
                    ? new BigDecimal("0.5")
                    : BigDecimal.ONE;
        }

        if (leaveFraction.compareTo(
                BigDecimal.ONE) == 0) {

            return new AttendanceCalculationService
                    .DayAttendance(
                            AttendanceStatus.ON_LEAVE,
                            leaveFraction);
        }

        boolean pendingLeave =
                leaves.stream()
                        .filter(LeaveApplication::isPending)
                        .anyMatch(leave ->
                                leave.coversDate(date));

        AttendanceStatus status;

        if (pendingLeave || attendance == null) {

            status = AttendanceStatus.PENDING;

        } else {

            status = attendance.getStatus();

            if (status == AttendanceStatus.ON_LEAVE) {

                throw new ConflictException(
                        "Attendance leave status requires "
                        + "reconciliation");
            }
        }

        return new AttendanceCalculationService
                .DayAttendance(status, leaveFraction);
    }

    private List<LeaveApplication> findRelevantLeaves(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate) {

        return leaveRepository.findOverlappingLeave(
                learnerId,
                List.of(
                        LeaveStatus.APPROVED,
                        LeaveStatus.PENDING),
                fromDate,
                toDate);
    }

    private AttendanceSummaryResponse buildResponse(
            LocalDate fromDate,
            LocalDate toDate,
            SummaryData data) {

        AttendanceCalculationService.CalculationResult result =
                calculationService.calculate(
                        data.workingDays);

        return new AttendanceSummaryResponse(
                fromDate,
                toDate,
                result.totalWorkingDays(),
                data.holidayDays,
                data.nonWorkingDays,
                result.presentCount(),
                result.absentCount(),
                result.lateCount(),
                result.pendingCount(),
                result.fullDayLeaveCount(),
                result.halfDayLeaveCount(),
                result.approvedLeaveDays(),
                result.countableWorkingDays(),
                result.attendedDays(),
                result.absentDays(),
                result.pendingDays(),
                result.attendancePercentage(),
                result.pendingCount() == 0);
    }

    private AttendanceKey keyOf(
            Attendance attendance) {

        return new AttendanceKey(
                attendance.getLearner().getId(),
                attendance.getBatch().getId(),
                attendance.getAttendanceDate());
    }

    private void validateDateRange(
            LocalDate fromDate,
            LocalDate toDate) {

        if (fromDate == null
                || toDate == null
                || toDate.isBefore(fromDate)) {

            throw new BadRequestException(
                    "Invalid attendance summary date range");
        }

        if (ChronoUnit.DAYS.between(
                fromDate, toDate) > 365) {

            throw new BadRequestException(
                    "Maximum summary range is 366 days");
        }
    }

    private LocalDate earlier(
            LocalDate first,
            LocalDate second) {

        return first.isBefore(second)
                ? first : second;
    }

    private LocalDate later(
            LocalDate first,
            LocalDate second) {

        return first.isAfter(second)
                ? first : second;
    }

    record Snapshot(AttendanceSummaryResponse summary, java.util.Set<Long> pendingBatches,
                    Map<Long, AttendanceCalculationService.DayAttendance> today) {}

    // Internal only. The caller scopes the IDs before loading a month in bulk.
    Map<Long, Snapshot> monthSnapshots(jakarta.persistence.EntityManager em,
            List<Long> ids, LocalDate today) {
        LocalDate start = today.withDayOfMonth(1);
        Map<Long, Snapshot> result = new HashMap<>();
        Map<CalendarKey, Boolean> holidays = new HashMap<>();
        for (int i = 0; i < ids.size(); i += 250) {
            List<Long> chunk = ids.subList(i, Math.min(i + 250, ids.size()));
            var links = em.createQuery("""
                    select a from LearnerBatch a join fetch a.batch join fetch a.learner
                    where a.learner.id in :ids and a.assignedFrom <= :today
                    and (a.assignedTo is null or a.assignedTo >= :start)
                    """, LearnerBatch.class).setParameter("ids", chunk)
                    .setParameter("start", start).setParameter("today", today).getResultList();
            Map<AttendanceKey, Attendance> records = new HashMap<>();
            em.createQuery("""
                    select a from Attendance a where a.learner.id in :ids
                    and a.attendanceDate between :start and :today
                    """, Attendance.class).setParameter("ids", chunk)
                    .setParameter("start", start).setParameter("today", today).getResultList()
                    .forEach(a -> records.put(keyOf(a), a));
            Map<Long, List<LeaveApplication>> leaves = new HashMap<>();
            em.createQuery("""
                    select a from LeaveApplication a where a.learner.id in :ids
                    and a.fromDate <= :today and a.toDate >= :start and a.status in :states
                    """, LeaveApplication.class).setParameter("ids", chunk)
                    .setParameter("states", List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED))
                    .setParameter("start", start).setParameter("today", today).getResultList()
                    .forEach(a -> leaves.computeIfAbsent(a.getLearner().getId(),
                            k -> new ArrayList<>()).add(a));
            Map<Long, SummaryData> totals = new HashMap<>();
            for (var link : links) {
                Long id = link.getLearner().getId();
                collectAssignmentDays(link, start, today, records, leaves.getOrDefault(id, List.of()),
                        totals.computeIfAbsent(id, k -> new SummaryData(holidays)));
            }
            totals.forEach((id, data) -> result.put(id,
                    new Snapshot(buildResponse(start, today, data), data.pendingBatches, Map.copyOf(data.lastDay))));
        }
        return result;
    }
}
