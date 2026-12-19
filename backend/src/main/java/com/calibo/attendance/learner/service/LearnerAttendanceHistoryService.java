
package com.calibo.attendance.learner.service;

import com.calibo.attendance.attendance.dto.AttendanceHistoryResponse;
import com.calibo.attendance.attendance.service.AttendanceService;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;

import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;

import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.learner.repository.LearnerRepository;

import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
@Transactional(readOnly = true)
public class LearnerAttendanceHistoryService {

    private final LearnerRepository learnerRepository;
    private final LearnerMapper learnerMapper;

    private final AttendanceService attendanceService;
    private final AttendanceSummaryService attendanceSummaryService;

    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    public LearnerAttendanceHistoryService(
            LearnerRepository learnerRepository,
            LearnerMapper learnerMapper,
            AttendanceService attendanceService,
            AttendanceSummaryService attendanceSummaryService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader) {

        this.learnerRepository = learnerRepository;
        this.learnerMapper = learnerMapper;

        this.attendanceService = attendanceService;
        this.attendanceSummaryService = attendanceSummaryService;

        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;

        this.settingsReader = settingsReader;
    }

    public AttendanceHistoryResponse getOwnHistory(
            LocalDate requestedFromDate,
            LocalDate requestedToDate,
            int page,
            int size) {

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

        LocalDate toDate = requestedToDate == null
                ? today
                : requestedToDate;

        LocalDate fromDate = requestedFromDate == null
                ? toDate.withDayOfMonth(1)
                : requestedFromDate;

        if (fromDate.isAfter(toDate)) {

            throw new BadRequestException(
                    "Invalid attendance history date range");
        }

        if (toDate.isAfter(today)) {

            throw new BadRequestException(
                    "Attendance history cannot include future dates");
        }

        if (ChronoUnit.DAYS.between(
                fromDate, toDate) > 365) {

            throw new BadRequestException(
                    "Attendance history period cannot exceed 366 days");
        }

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }

        var summary =
                attendanceSummaryService.getOwnSummary(
                        fromDate,
                        toDate);

        var records =
                attendanceService.getOwnHistory(
                        fromDate,
                        toDate,
                        page,
                        size);

        return new AttendanceHistoryResponse(
                learnerMapper.toSummary(learner),
                fromDate,
                toDate,
                summary,
                PageResponse.from(records));
    }
}
