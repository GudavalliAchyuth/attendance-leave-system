package com.calibo.attendance.holiday.dto;

import com.calibo.attendance.batch.dto.BatchSummaryResponse;

import java.time.Instant;
import java.time.LocalDate;

public record HolidayResponse(

        Long id,

        String holidayName,

        LocalDate holidayDate,

        boolean globalHoliday,

        BatchSummaryResponse batch,

        String description,

        Long createdById,

        String createdByName,

        Instant createdAt

) {
}