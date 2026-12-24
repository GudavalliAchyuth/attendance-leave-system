package com.calibo.attendance.report.service;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import com.calibo.attendance.attendance.service.DashboardSummaryService;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.report.dto.AttendanceTrendResponse;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AttendanceAnalyticsService {
    private final MonthlyReportService monthly;
    private final BatchReportService batches;
    private final AttendanceSummaryService attendance;
    private final DashboardSummaryService summaries;
    private final AuthorizationService authorization;
    private final SystemSettingsReader settings;

    public AttendanceAnalyticsService(MonthlyReportService monthly,
            BatchReportService batches, AttendanceSummaryService attendance,
            DashboardSummaryService summaries, AuthorizationService authorization,
            SystemSettingsReader settings) {
        this.monthly = monthly;
        this.batches = batches;
        this.attendance = attendance;
        this.summaries = summaries;
        this.authorization = authorization;
        this.settings = settings;
    }

    public AttendanceTrendResponse trend(int months) {
        if (months < 1 || months > 3) {
            throw new BadRequestException("Select between 1 and 3 months");
        }
        var today = settings.today();
        var current = YearMonth.from(today);
        var user = authorization.getCurrentUser();
        List<AttendanceTrendResponse.Point> points = new ArrayList<>();
        for (int offset = months - 1; offset >= 0; offset--) {
            var month = current.minusMonths(offset);
            var first = month.atDay(1);
            var last = offset == 0 ? today : month.atEndOfMonth();
            AttendanceSummaryResponse summary;
            if (user.isAdmin()) {
                summary = monthly.monthlyData(month, null).summary();
            } else if (user.isTrainer()) {
                List<AttendanceSummaryResponse> scoped = new ArrayList<>();
                for (var assignment : batches.assignedMonths(first, last)) {
                    scoped.add(batches.calculatePeriods(assignment.batch(), assignment.periods()).summary());
                }
                summary = summaries.combine(first, last, scoped);
            } else {
                authorization.requireLearner();
                summary = attendance.getOwnSummary(first, last);
            }
            points.add(new AttendanceTrendResponse.Point(month, summary));
        }
        return new AttendanceTrendResponse(settings.getWarningTarget(), List.copyOf(points));
    }
}
