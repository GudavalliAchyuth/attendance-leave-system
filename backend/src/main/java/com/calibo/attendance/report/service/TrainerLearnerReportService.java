package com.calibo.attendance.report.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.attendance.service.DashboardSummaryService;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.ForbiddenException;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;
import com.calibo.attendance.report.dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class TrainerLearnerReportService {
    private final MonthlyReportService monthly;
    private final BatchReportService batches;
    private final LearnerBatchRepository memberships;
    private final LeaveApplicationRepository leaves;
    private final ReportCalculationService calculator;
    private final DashboardSummaryService summaries;
    private final ReportSupportService support;
    private final AuthorizationService authorization;
    private final ReportFileWriter writer;

    public TrainerLearnerReportService(MonthlyReportService monthly, BatchReportService batches,
            LearnerBatchRepository memberships, LeaveApplicationRepository leaves,
            ReportCalculationService calculator, DashboardSummaryService summaries,
            ReportSupportService support, AuthorizationService authorization, ReportFileWriter writer) {
        this.monthly = monthly;
        this.batches = batches;
        this.memberships = memberships;
        this.leaves = leaves;
        this.calculator = calculator;
        this.summaries = summaries;
        this.support = support;
        this.authorization = authorization;
        this.writer = writer;
    }

    public record Day(LocalDate date, String status, java.math.BigDecimal approvedLeave) {}
    public record Leave(ReportPeriod period, String type, String status) {}
    public record Detail(String code, String name, String batchCode, String batchName,
            List<ReportPeriod> periods, long workingDays, java.math.BigDecimal percentage,
            boolean complete, List<Day> days, List<Leave> history) {}

    private static ForbiddenException denied() {
        return new ForbiddenException("No shared batch assignment for this month");
    }

    public Detail read(YearMonth month, Long batchId, Long learnerId) {
        var start = month.atDay(1);
        var end = monthly.reportEnd(month);
        var scope = batches.assignedMonths(start, end).stream()
                .filter(item -> item.batch().getId().equals(batchId))
                .findFirst().orElseThrow(TrainerLearnerReportService::denied);
        var matches = memberships.findOverlappingAssignments(learnerId, start, end).stream()
                .filter(m -> m.getBatch().getId().equals(batchId)).toList();
        if (matches.isEmpty()) throw denied();
        var learner = matches.getFirst().getLearner();
        var shared = new TreeSet<LocalDate>();
        for (var range : scope.periods()) {
            range.from().datesUntil(range.to().plusDays(1))
                    .filter(d -> !d.isBefore(learner.getEnrollmentDate()))
                    .filter(d -> matches.stream().anyMatch(m -> !d.isBefore(m.getAssignedFrom())
                            && (m.getAssignedTo() == null || !d.isAfter(m.getAssignedTo()))))
                    .forEach(shared::add);
        }
        if (shared.isEmpty()) throw denied();
        var periods = ReportPeriod.ranges(shared);
        var days = new ArrayList<Day>();
        var parts = periods.stream().map(period -> {
            support.requireBatchAccess(batchId, period.from(), period.to());
            return calculator.calculate(learner, scope.batch(), period.from(), period.to(), days::add);
        }).toList();
        var summary = parts.size() == 1 ? parts.getFirst()
                : summaries.combine(shared.first(), shared.last(), parts);
        var row = support.toLearnerRow(learner, scope.batch(), summary);

        // Leave is learner-wide. Expose only intersections, never reasons or attachments.
        var history = new ArrayList<Leave>();
        for (var application : leaves.findOverlappingLeave(learnerId, EnumSet.allOf(LeaveStatus.class),
                shared.first(), shared.last())) {
            for (var period : periods) {
                var from = application.getFromDate();
                var to = application.getToDate();
                if (!period.overlaps(from, to)) continue;
                var clipped = new ReportPeriod(from.isAfter(period.from()) ? from : period.from(),
                        to.isBefore(period.to()) ? to : period.to());
                history.add(new Leave(clipped, application.getLeaveType().name(), application.getStatus().name()));
            }
        }
        history.sort(Comparator.comparing((Leave item) -> item.period().from()));
        return new Detail(row.learner().learnerCode(), row.learner().fullName(),
                scope.batch().getBatchCode(), scope.batch().getBatchName(), periods,
                row.workingDays(), row.attendancePercentage(), row.calculationComplete(), days, history);
    }

    public byte[] export(YearMonth month, Long batchId, Long learnerId, ReportExportFormat format) {
        authorization.requirePermission(Permission.REPORT_EXPORT);
        var data = read(month, batchId, learnerId);
        var headers = List.of("Learner Code", "Learner Name", "Batch Code", "Batch Name", "Month",
                "Row Type", "From", "To", "Status", "Leave Type", "Approved Leave Days",
                "Working Days", "Attendance Percentage", "Calculation Complete");
        var rows = new ArrayList<List<Object>>();
        rows.add(Arrays.asList(data.code(), data.name(), data.batchCode(), data.batchName(),
                month.toString(), "Summary", null, null, null, null, null, data.workingDays(),
                data.percentage(), data.complete()));
        for (var period : data.periods()) {
            rows.add(line(data, month, "Shared dates", period.from(), period.to(), null, null, null));
        }
        for (var day : data.days()) {
            rows.add(line(data, month, "Attendance", day.date(), day.date(), day.status(), null, day.approvedLeave()));
        }
        for (var leave : data.history()) {
            rows.add(line(data, month, "Leave", leave.period().from(), leave.period().to(),
                    leave.status(), leave.type(), null));
        }
        return writer.write(format, headers, rows);
    }

    private List<Object> line(Detail data, YearMonth month, String kind, LocalDate from, LocalDate to,
            String status, String type, java.math.BigDecimal fraction) {
        return Arrays.asList(data.code(), data.name(), data.batchCode(), data.batchName(),
                month.toString(), kind, from, to, status, type, fraction, null, null, null);
    }
}
