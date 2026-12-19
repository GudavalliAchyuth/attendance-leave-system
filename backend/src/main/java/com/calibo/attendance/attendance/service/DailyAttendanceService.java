
package com.calibo.attendance.attendance.service;

import com.calibo.attendance.attendance.dto.*;
import com.calibo.attendance.attendance.mapper.AttendanceMapper;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.BatchStatus;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

@Service
@Transactional(readOnly = true)
public class DailyAttendanceService {

    private final AttendanceService attendanceService;
    private final BatchRepository batchRepository;
    private final BatchMapper batchMapper;
    private final AttendanceMapper attendanceMapper;
    private final LearnerBatchRepository learnerBatchRepository;
    private final LeaveApplicationRepository leaveRepository;
    private final WorkingDayService workingDayService;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    public DailyAttendanceService(
            AttendanceService attendanceService,
            BatchRepository batchRepository,
            BatchMapper batchMapper,
            AttendanceMapper attendanceMapper,
            LearnerBatchRepository learnerBatchRepository,
            LeaveApplicationRepository leaveRepository,
            WorkingDayService workingDayService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader) {

        this.attendanceService = attendanceService;
        this.batchRepository = batchRepository;
        this.batchMapper = batchMapper;
        this.attendanceMapper = attendanceMapper;
        this.learnerBatchRepository = learnerBatchRepository;
        this.leaveRepository = leaveRepository;
        this.workingDayService = workingDayService;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;
        this.settingsReader = settingsReader;
    }

    public DailyAttendanceResponse getDailyOverview(
            Long batchId,
            LocalDate date) {

        authorizationService.requireAdminOrTrainer();

        authorizationService.requireAnyPermission(
                Permission.ATTENDANCE_READ_ALL,
                Permission.ATTENDANCE_READ_ASSIGNED);

        LocalDate referenceDate =
                date == null ? settingsReader.today() : date;

        resourceAuthorizationService.requireBatchReadAccess(
                batchId, referenceDate);

        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));

        boolean holiday =
                workingDayService.isHoliday(
                        batch, referenceDate);

        boolean workingDay =
                workingDayService.isWorkingDay(
                        batch, referenceDate);

        boolean markingAllowed =
                workingDay
                        && !referenceDate.isAfter(
                                settingsReader.today())
                        && batch.getStatus() == BatchStatus.ACTIVE
                        && authorizationService.hasPermission(
                                Permission.ATTENDANCE_MARK);

        var roster = learnerBatchRepository
                .findActiveRosterOnDate(
                        batchId, referenceDate);

        List<AttendanceResponse> records =
                new ArrayList<>();

        if (workingDay) {

            Map<Long, AttendanceResponse> existing =
                    new HashMap<>();

            attendanceService
                    .getDailyAttendance(batchId, referenceDate)
                    .forEach(record ->
                            existing.put(
                                    record.learner().id(),
                                    record));

            for (var assignment : roster) {

                var learner = assignment.getLearner();

                AttendanceResponse record =
                        existing.remove(learner.getId());

                boolean pendingLeave =
                        !leaveRepository.findOverlappingLeave(
                                learner.getId(),
                                List.of(LeaveStatus.PENDING),
                                referenceDate,
                                referenceDate)
                                .isEmpty();

                if (record == null || pendingLeave) {

                    record = attendanceMapper.toPendingResponse(
                            learner,
                            batch,
                            referenceDate);
                }

                records.add(record);
            }

            // Preserve historical records.
            records.addAll(existing.values());
        }

        return new DailyAttendanceResponse(
                batchMapper.toSummary(batch),
                referenceDate,
                workingDay,
                holiday,
                markingAllowed,

                workingDay
                        ? records.size()
                        : roster.size(),

                count(records, AttendanceStatus.PRESENT),
                count(records, AttendanceStatus.ABSENT),
                count(records, AttendanceStatus.LATE),
                count(records, AttendanceStatus.ON_LEAVE),
                count(records, AttendanceStatus.PENDING),

                records.stream()
                        .filter(record ->
                                record.leaveFraction() != null
                                && record.leaveFraction()
                                        .compareTo(
                                                new BigDecimal("0.5"))
                                        == 0)
                        .count(),

                records);
    }

    private long count(
            List<AttendanceResponse> records,
            AttendanceStatus status) {

        return records.stream()
                .filter(record -> record.status() == status)
                .count();
    }
}
