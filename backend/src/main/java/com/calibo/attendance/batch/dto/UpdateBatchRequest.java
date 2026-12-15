package com.calibo.attendance.batch.dto;

import com.calibo.attendance.common.validation.annotation.ValidDateRange;
import com.calibo.attendance.common.validation.annotation.ValidWorkingDays;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

@ValidDateRange(
        startField = "startDate",
        endField = "endDate"
)
public record UpdateBatchRequest(

        @NotBlank(message = "Batch code is required")
        @Size(max = 50)
        String batchCode,

        @NotBlank(message = "Batch name is required")
        @Size(max = 150)
        String batchName,

        @NotBlank(message = "Course name is required")
        @Size(max = 150)
        String courseName,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "End date is required")
        LocalDate endDate,

        @NotNull(message = "Working days are required")
        @ValidWorkingDays
        List<Integer> workingDays

) {
}