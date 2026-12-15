package com.calibo.attendance.audit.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record AttendanceAuditFilterRequest(

        @Positive(message = "Invalid attendance ID")
        Long attendanceId,

        @Positive(message = "Invalid learner ID")
        Long learnerId,

        @Positive(message = "Invalid batch ID")
        Long batchId,

        @Positive(message = "Invalid user ID")
        Long changedById,

        Instant fromTime,

        Instant toTime

) {

    @AssertTrue(
            message = "Audit end time must be after start time"
    )
    public boolean isTimeRangeValid() {

        return fromTime == null
                || toTime == null
                || toTime.isAfter(fromTime);
    }

    @AssertTrue(
            message = "Both audit start and end times must be provided"
    )
    public boolean isTimeRangeComplete() {

        return (fromTime == null && toTime == null)
                || (fromTime != null && toTime != null);
    }
}