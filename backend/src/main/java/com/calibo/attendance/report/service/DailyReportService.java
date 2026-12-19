
package com.calibo.attendance.report.service;

import com.calibo.attendance.attendance.dto.AttendanceResponse;
import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import com.calibo.attendance.attendance.service.DailyAttendanceService;
import com.calibo.attendance.attendance.service.DashboardSummaryService;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.repository.BatchRepository;

import com.calibo.attendance.report.dto.DailyReportResponse;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DailyReportService {

    private final ReportSupportService reportSupportService;
    private final DailyAttendanceService dailyAttendanceService;
    private final AttendanceSummaryService attendanceSummaryService;
    private final DashboardSummaryService dashboardSummaryService;
    private final BatchRepository batchRepository;
    private final AuthorizationService authorizationService;
    private final SystemSettingsReader settingsReader;
    private final Clock clock;

    public DailyReportService(
            ReportSupportService reportSupportService,
            DailyAttendanceService dailyAttendanceService,
            AttendanceSummaryService attendanceSummaryService,
            DashboardSummaryService dashboardSummaryService,
            BatchRepository batchRepository,
            AuthorizationService authorizationService,
            SystemSettingsReader settingsReader,
            Clock clock) {

        this.reportSupportService = reportSupportService;
        this.dailyAttendanceService = dailyAttendanceService;
        this.attendanceSummaryService = attendanceSummaryService;
        this.dashboardSummaryService = dashboardSummaryService;
        this.batchRepository = batchRepository;
        this.authorizationService = authorizationService;
        this.settingsReader = settingsReader;
        this.clock = clock;
    }

    public DailyReportResponse getDailyReport(
            LocalDate requestedDate,
            Long batchId,
            int page,
            int size) {

        LocalDate date = requestedDate == null
                ? settingsReader.today()
                : requestedDate;

        reportSupportService.validatePeriod(date, date);

        reportSupportService.validatePagination(page, size);

        List<Batch> batches;

        String batchName = null;

        if (batchId != null) {

            Batch batch =
                    reportSupportService.requireBatchAccess(
                            batchId, date, date);

            batches = List.of(batch);

            batchName = batch.getBatchName();

        } else {

            authorizationService.requireAdmin();

            authorizationService.requirePermission(
                    Permission.REPORT_READ_ALL);

            batches = batchRepository.findAll()
                    .stream()
                    .filter(batch ->
                            !batch.getStartDate().isAfter(date)
                            && (batch.getEndDate() == null
                                || !batch.getEndDate()
                                        .isBefore(date)))
                    .toList();
        }

        List<AttendanceResponse> records =
                new ArrayList<>();

        List<AttendanceSummaryResponse> summaries =
                new ArrayList<>();

        long totalEligibleLearners = 0;
        long present = 0;
        long absent = 0;
        long late = 0;
        long onLeave = 0;
        long pending = 0;
        long halfDayLeave = 0;

        for (Batch batch : batches) {

            var daily =
                    dailyAttendanceService.getDailyOverview(
                            batch.getId(), date);

            if (!daily.workingDay()) {
                continue;
            }

            totalEligibleLearners += daily.totalLearners();
            present += daily.presentCount();
            absent += daily.absentCount();
            late += daily.lateCount();
            onLeave += daily.onLeaveCount();
            pending += daily.pendingCount();
            halfDayLeave += daily.halfDayLeaveCount();

            records.addAll(daily.attendance());

            summaries.add(
                    attendanceSummaryService.getBatchSummary(
                            batch.getId(), date, date));
        }

        records.sort(
                Comparator.comparing(
                        (AttendanceResponse record) ->
                                record.batch().id())
                        .thenComparing(
                                record ->
                                        record.learner().id()));

        AttendanceSummaryResponse summary =
                dashboardSummaryService.combine(
                        date,
                        date,
                        summaries);

        return new DailyReportResponse(
                date,
                batchId,
                batchName,
                totalEligibleLearners,
                present,
                absent,
                late,
                onLeave,
                pending,
                halfDayLeave,
                summary.attendancePercentage(),
                summary.calculationComplete(),
                reportSupportService.paginate(
                        records, page, size),
                clock.instant());
    }
}
