package com.calibo.attendance.holiday.dto;

import com.calibo.attendance.batch.dto.BatchSummaryResponse;

import java.time.LocalDate;
import java.util.List;

public record HolidayCalendarResponse(

        BatchSummaryResponse batch,

        LocalDate fromDate,

        LocalDate toDate,

        long totalHolidays,

        long globalHolidayCount,

        long batchHolidayCount,

        long distinctHolidayDays,

        List<LocalDate> holidayDates,

        List<HolidayResponse> holidays

) {

    public HolidayCalendarResponse {

        holidayDates = holidayDates == null
                ? List.of()
                : List.copyOf(holidayDates);

        holidays = holidays == null
                ? List.of()
                : List.copyOf(holidays);
    }
}