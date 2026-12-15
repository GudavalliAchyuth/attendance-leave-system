package com.calibo.attendance.leave.dto;

import com.calibo.attendance.common.enums.LeaveType;
import com.calibo.attendance.common.validation.annotation.ValidDateRange;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@ValidDateRange(
        startField = "fromDate",
        endField = "toDate",
        message = "Leave end date cannot be before start date"
)
public record CreateLeaveRequest(

        @NotNull(message = "Leave type is required")
        LeaveType leaveType,

        @NotNull(message = "Leave start date is required")
        LocalDate fromDate,

        @NotNull(message = "Leave end date is required")
        LocalDate toDate,

        @NotBlank(message = "Leave reason is required")
        @Size(max = 2000)
        String reason,

        @Size(
                max = 500,
                message = "Invalid supporting document reference"
        )
        String documentKey

) {

    @AssertTrue(
            message = "Half-day leave must be for a single date"
    )
    public boolean isHalfDayRangeValid() {

        return leaveType != LeaveType.HALF_DAY
                || fromDate == null
                || toDate == null
                || fromDate.equals(toDate);
    }
}