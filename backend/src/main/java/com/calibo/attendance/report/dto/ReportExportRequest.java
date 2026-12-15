package com.calibo.attendance.report.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.YearMonth;

public record ReportExportRequest(

        @NotNull(message = "Report type is required")
        ReportType reportType,

        @NotNull(message = "Export format is required")
        ReportExportFormat format,

        @NotNull(message = "Report filters are required")
        @Valid
        ReportFilterRequest filters

) {

    @AssertTrue(
            message = "Selected report requires valid report-specific filters"
    )
    public boolean isReportSelectionValid() {

        if (reportType == null || filters == null) {
            return true;
        }

        return switch (reportType) {

            case DAILY ->
                    filters.fromDate() != null
                            && filters.fromDate()
                            .equals(filters.toDate());

            case MONTHLY ->
                    isCompleteMonth();

            case INDIVIDUAL ->
                    filters.learnerId() != null;

            case BATCH ->
                    filters.batchId() != null;
        };
    }

    private boolean isCompleteMonth() {

        LocalDate fromDate = filters.fromDate();
        LocalDate toDate = filters.toDate();

        if (fromDate == null || toDate == null) {
            return false;
        }

        YearMonth month = YearMonth.from(fromDate);

        return fromDate.equals(month.atDay(1))
                && toDate.equals(month.atEndOfMonth());
    }
}