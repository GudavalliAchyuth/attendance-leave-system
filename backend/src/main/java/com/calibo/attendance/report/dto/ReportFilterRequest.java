package com.calibo.attendance.report.dto;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.validation.annotation.ValidDateRange;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@ValidDateRange(
        startField = "fromDate",
        endField = "toDate",
        message = "Report end date cannot be before start date"
)
public record ReportFilterRequest(

        @NotNull(message = "Report start date is required")
        LocalDate fromDate,

        @NotNull(message = "Report end date is required")
        LocalDate toDate,

        @Positive(message = "Invalid batch ID")
        Long batchId,

        @Positive(message = "Invalid learner ID")
        Long learnerId,

        @Positive(message = "Invalid trainer ID")
        Long trainerId,

        AttendanceStatus status

) {

    @AssertTrue(
            message = "Report period cannot exceed 366 days"
    )
    public boolean isReportPeriodValid() {

        if (fromDate == null || toDate == null) {
            return true;
        }

        if (toDate.isBefore(fromDate)) {
            return true;
        }

        return ChronoUnit.DAYS.between(
                fromDate,
                toDate
        ) <= 365;
    }
}