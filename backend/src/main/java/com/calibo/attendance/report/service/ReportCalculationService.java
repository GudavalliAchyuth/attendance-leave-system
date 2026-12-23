
package com.calibo.attendance.report.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.attendance.service.AttendanceCalculationService;
import com.calibo.attendance.attendance.service.WorkingDayService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
class ReportCalculationService {

    private final LearnerBatchRepository assignmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveApplicationRepository leaveRepository;
    private final WorkingDayService workingDayService;
    private final AttendanceCalculationService calculationService;

    ReportCalculationService(
            LearnerBatchRepository assignmentRepository,
            AttendanceRepository attendanceRepository,
            LeaveApplicationRepository leaveRepository,
            WorkingDayService workingDayService,
            AttendanceCalculationService calculationService) {

        this.assignmentRepository = assignmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;
        this.workingDayService = workingDayService;
        this.calculationService = calculationService;
    }

    AttendanceSummaryResponse calculate(
            Learner learner,
            Batch batch,
            LocalDate fromDate,
            LocalDate toDate) {

        return calculate(learner, batch, fromDate, toDate, null);
    }

    AttendanceSummaryResponse calculate(Learner learner, Batch batch, LocalDate fromDate, LocalDate toDate,
            java.util.function.Consumer<TrainerLearnerReportService.Day> capture) {
        return calculate(learner, batch, fromDate, toDate, capture,
                holidayDates(batch, fromDate, toDate));
    }

    java.util.Set<LocalDate> holidayDates(Batch batch, LocalDate fromDate, LocalDate toDate) {
        return workingDayService.getHolidayDates(batch, fromDate, toDate);
    }

    AttendanceSummaryResponse calculate(Learner learner, Batch batch, LocalDate fromDate, LocalDate toDate,
            java.util.function.Consumer<TrainerLearnerReportService.Day> capture,
            java.util.Set<LocalDate> holidays) {
        var assignments =
                assignmentRepository.findOverlappingAssignments(
                        learner.getId(), fromDate, toDate)
                        .stream()
                        .filter(assignment ->
                                assignment.getBatch().getId()
                                        .equals(batch.getId()))
                        .toList();

        Map<LocalDate, Attendance> attendanceMap =
                new HashMap<>();

        attendanceRepository
                .findByLearner_IdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                        learner.getId(),
                        fromDate,
                        toDate)
                .stream()
                .filter(record ->
                        record.getBatch().getId()
                                .equals(batch.getId()))
                .forEach(record ->
                        attendanceMap.put(
                                record.getAttendanceDate(),
                                record));

        List<LeaveApplication> leaves =
                leaveRepository.findOverlappingLeave(
                        learner.getId(),
                        List.of(
                                LeaveStatus.PENDING,
                                LeaveStatus.APPROVED),
                        fromDate,
                        toDate);

        List<AttendanceCalculationService.DayAttendance> days =
                new ArrayList<>();

        long holidayDays = 0;
        long nonWorkingDays = 0;

        for (LocalDate date = fromDate;
             !date.isAfter(toDate);
             date = date.plusDays(1)) {

            LocalDate currentDate = date;

            boolean assigned = assignments.stream()
                    .anyMatch(assignment ->
                            !currentDate.isBefore(
                                    assignment.getAssignedFrom())
                            && (assignment.getAssignedTo() == null
                                || !currentDate.isAfter(
                                        assignment.getAssignedTo())));

            if (!assigned
                    || date.isBefore(learner.getEnrollmentDate())
                    || !workingDayService.isWithinBatchPeriod(
                            batch, date)) {

                continue;
            }

            if (!workingDayService.isScheduledWorkingDay(
                    batch, date)) {

                nonWorkingDays++;
                continue;
            }

            if (holidays.contains(date)) {

                holidayDays++;
                continue;
            }

            LeaveApplication approvedLeave =
                    leaves.stream()
                            .filter(leave ->
                                    leave.isApproved()
                                    && leave.coversDate(currentDate))
                            .findFirst()
                            .orElse(null);

            boolean pendingLeave =
                    leaves.stream()
                            .anyMatch(leave ->
                                    leave.isPending()
                                    && leave.coversDate(currentDate));

            BigDecimal fraction = BigDecimal.ZERO;

            if (approvedLeave != null) {

                fraction = approvedLeave.isHalfDay()
                        ? new BigDecimal("0.5")
                        : BigDecimal.ONE;
            }

            Attendance attendance =
                    attendanceMap.get(date);

            AttendanceStatus status;

            if (fraction.compareTo(BigDecimal.ONE) == 0) {

                status = AttendanceStatus.ON_LEAVE;

            } else if (pendingLeave || attendance == null) {

                status = AttendanceStatus.PENDING;

            } else {

                status = attendance.getStatus();
            }

            if (status == AttendanceStatus.ON_LEAVE
                    && fraction.compareTo(BigDecimal.ONE) != 0) {

                throw new com.calibo.attendance.common.exception.ConflictException(
                        "Attendance and approved leave are inconsistent");
            }

            if (capture != null) {
                capture.accept(new TrainerLearnerReportService.Day(date, status.name(), fraction));
            }
            days.add(
                    new AttendanceCalculationService.DayAttendance(
                            status,
                            fraction));
        }

        var result = calculationService.calculate(days);

        return new AttendanceSummaryResponse(
                fromDate,
                toDate,
                result.totalWorkingDays(),
                holidayDays,
                nonWorkingDays,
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
}
