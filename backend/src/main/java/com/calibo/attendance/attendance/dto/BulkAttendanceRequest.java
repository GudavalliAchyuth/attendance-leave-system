package com.calibo.attendance.attendance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record BulkAttendanceRequest(

        @NotNull(message = "Batch ID is required")
        @Positive(message = "Invalid batch ID")
        Long batchId,

        @NotNull(message = "Attendance date is required")
        LocalDate attendanceDate,

        @NotEmpty(message = "Attendance entries are required")
        @Size(
                max = 1000,
                message = "Maximum 1000 attendance entries are allowed"
        )
        List<
                @NotNull
                @Valid
                AttendanceEntryRequest
        > entries

) {

    @AssertTrue(
            message = "Duplicate learner attendance entries are not allowed"
    )
    public boolean isLearnerEntriesUnique() {

        if (entries == null) {
            return true;
        }

        Set<Long> learnerIds = new HashSet<>();

        for (AttendanceEntryRequest entry : entries) {

            if (entry == null || entry.learnerId() == null) {
                continue;
            }

            if (!learnerIds.add(entry.learnerId())) {
                return false;
            }
        }

        return true;
    }
}