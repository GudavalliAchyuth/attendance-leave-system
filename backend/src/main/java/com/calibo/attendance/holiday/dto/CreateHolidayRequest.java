package com.calibo.attendance.holiday.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateHolidayRequest(

        @NotBlank(message = "Holiday name is required")
        @Size(
                max = 150,
                message = "Holiday name cannot exceed 150 characters"
        )
        String holidayName,

        @NotNull(message = "Holiday date is required")
        LocalDate holidayDate,

        @Positive(message = "Invalid batch ID")
        Long batchId,

        @Size(
                max = 1000,
                message = "Description cannot exceed 1000 characters"
        )
        String description

) {
}