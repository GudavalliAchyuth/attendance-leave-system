
package com.calibo.attendance.learner.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import com.calibo.attendance.attendance.service.WorkingDayService;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;

import com.calibo.attendance.batch.entity.Batch;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.ResourceNotFoundException;

import com.calibo.attendance.holiday.entity.Holiday;
import com.calibo.attendance.holiday.repository.HolidayRepository;

import com.calibo.attendance.learner.dto.LearnerCalendarDayResponse;
import com.calibo.attendance.learner.dto.LearnerCalendarResponse;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.repository.LearnerRepository;

import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;

import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class LearnerCalendarService {

    private final LearnerRepository learnerRepository;
    private final LearnerBatchRepository learnerBatchRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveApplicationRepository leaveRepository;
    private final HolidayRepository holidayRepository;

    private final WorkingDayService workingDayService;
    private final AttendanceSummaryService attendanceSummaryService;

    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    public LearnerCalendarService(
            LearnerRepository learnerRepository,
            LearnerBatchRepository learnerBatchRepository,
            AttendanceRepository attendanceRepository,
            LeaveApplicationRepository leaveRepository,
            HolidayRepository holidayRepository,
            WorkingDayService workingDayService,
            AttendanceSummaryService attendanceSummaryService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader) {

        this.learnerRepository = learnerRepository;
        this.learnerBatchRepository = learnerBatchRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;
        this.holidayRepository = holidayRepository;

        this.workingDayService = workingDayService;
        this.attendanceSummaryService = attendanceSummaryService;

        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;

        this.settingsReader = settingsReader;
    }

    public LearnerCalendarResponse getOwnCalendar(
            YearMonth requestedMonth) {

        authorizationService.requireLearner();

        authorizationService.requirePermission(
                Permission.ATTENDANCE_READ_OWN);

        Long learnerId =
                resourceAuthorizationService.getCurrentLearnerId();

        Learner learner = learnerRepository.findById(learnerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));

        LocalDate today = settingsReader.today();

        YearMonth month = requestedMonth == null
                ? YearMonth.from(today)
                : requestedMonth;

        LocalDate fromDate = month.atDay(1);
        LocalDate toDate = month.atEndOfMonth();

        var assignments =
                learnerBatchRepository.findOverlappingAssignments(
                        learnerId, fromDate, toDate);

        List<Attendance> attendanceRecords =
                attendanceRepository
                        .findByLearner_IdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                                learnerId,
                                fromDate,
                                toDate);

        List<LeaveApplication> leaveApplications =
                leaveRepository.findOverlappingLeave(
                        learnerId,
                        List.of(
                                LeaveStatus.PENDING,
                                LeaveStatus.APPROVED),
                        fromDate,
                        toDate);

        List<LearnerCalendarDayResponse> days =
                new ArrayList<>();

        for (LocalDate date = fromDate;
             !date.isAfter(toDate);
             date = date.plusDays(1)) {

            LocalDate currentDate = date;

            Batch batch = assignments.stream()
                    .filter(assignment ->
                            !currentDate.isBefore(
                                    assignment.getAssignedFrom())
                            && (assignment.getAssignedTo() == null
                                || !currentDate.isAfter(
                                        assignment.getAssignedTo())))
                    .map(assignment -> assignment.getBatch())
                    .findFirst()
                    .orElse(null);

            if (date.isBefore(learner.getEnrollmentDate())) {
                batch = null;
            }

            days.add(buildDay(
                    date,
                    today,
                    batch,
                    attendanceRecords,
                    leaveApplications));
        }

        return new LearnerCalendarResponse(
                learnerId,
                month,
                attendanceSummaryService.getOwnSummary(
                        fromDate, toDate),
                days);
    }

    private LearnerCalendarDayResponse buildDay(
            LocalDate date,
            LocalDate today,
            Batch batch,
            List<Attendance> attendanceRecords,
            List<LeaveApplication> leaveApplications) {

        boolean futureDate = date.isAfter(today);

        boolean assigned = batch != null;

        boolean workingDay =
                assigned
                && workingDayService.isWorkingDay(batch, date);

        List<Holiday> holidays =
                holidayRepository.findApplicableHolidays(
                        assigned ? batch.getId() : null,
                        date,
                        date);

        boolean holiday = !holidays.isEmpty();

        String holidayName = holidays.stream()
                .map(Holiday::getHolidayName)
                .distinct()
                .collect(Collectors.joining(", "));

        Attendance attendance = assigned
                ? attendanceRecords.stream()
                    .filter(record ->
                            record.getAttendanceDate().equals(date)
                            && Objects.equals(
                                    record.getBatch().getId(),
                                    batch.getId()))
                    .findFirst()
                    .orElse(null)
                : null;

        LeaveApplication leave =
                leaveApplications.stream()
                        .filter(application ->
                                application.coversDate(date))
                        .findFirst()
                        .orElse(null);

        AttendanceStatus attendanceStatus = null;

        BigDecimal leaveFraction = BigDecimal.ZERO;

        Long attendanceId = null;
        String remarks = null;

        if (workingDay) {

            if (leave != null
                    && leave.getStatus() == LeaveStatus.APPROVED) {

                leaveFraction = leave.isHalfDay()
                        ? new BigDecimal("0.5")
                        : BigDecimal.ONE;
            }

            if (!futureDate) {

                if (leave != null
                        && leave.getStatus() == LeaveStatus.PENDING) {

                    attendanceStatus = AttendanceStatus.PENDING;

                } else if (leaveFraction.compareTo(
                        BigDecimal.ONE) == 0) {

                    attendanceStatus = AttendanceStatus.ON_LEAVE;

                    if (attendance != null) {
                        attendanceId = attendance.getId();
                    }

                } else if (attendance != null) {

                    attendanceStatus = attendance.getStatus();
                    attendanceId = attendance.getId();
                    remarks = attendance.getRemarks();

                } else {

                    attendanceStatus = AttendanceStatus.PENDING;
                }
            }
        }

        return new LearnerCalendarDayResponse(
                date,
                assigned ? batch.getId() : null,
                assigned ? batch.getBatchName() : null,
                assigned,
                workingDay,
                holiday,
                holiday ? holidayName : null,
                futureDate,
                attendanceStatus,
                leaveFraction,
                leave == null ? null : leave.getStatus(),
                attendanceId,
                leave == null ? null : leave.getId(),
                remarks);
    }
}
