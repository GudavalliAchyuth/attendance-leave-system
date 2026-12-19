
package com.calibo.attendance.holiday.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.holiday.dto.*;
import com.calibo.attendance.holiday.service.HolidayService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/holidays")
public class HolidayController {

    private final HolidayService holidayService;

    public HolidayController(
            HolidayService holidayService) {

        this.holidayService = holidayService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<HolidayResponse> createHoliday(
            @Valid @RequestBody CreateHolidayRequest request) {

        return ApiResponse.success(
                "Holiday created successfully",
                holidayService.createHoliday(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<HolidayResponse>>
            getHolidays(

            @RequestParam(required = false)
            Long batchId,

            @RequestParam(required = false)
            Boolean globalOnly,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Holidays retrieved successfully",
                PageResponse.from(
                        holidayService.getHolidays(
                                batchId,
                                globalOnly,
                                page,
                                size)));
    }

    @GetMapping("/{holidayId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','LEARNER')")
    public ApiResponse<HolidayResponse> getHoliday(
            @PathVariable Long holidayId) {

        return ApiResponse.success(
                "Holiday retrieved successfully",
                holidayService.getHoliday(holidayId));
    }

    @GetMapping("/calendar")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','LEARNER')")
    public ApiResponse<HolidayCalendarResponse>
            getCalendar(

            @RequestParam(required = false)
            Long batchId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        return ApiResponse.success(
                "Holiday calendar retrieved successfully",
                holidayService.getCalendar(
                        batchId,
                        fromDate,
                        toDate));
    }

    @PutMapping("/{holidayId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<HolidayResponse> updateHoliday(
            @PathVariable Long holidayId,

            @Valid @RequestBody
            UpdateHolidayRequest request) {

        return ApiResponse.success(
                "Holiday updated successfully",
                holidayService.updateHoliday(
                        holidayId, request));
    }

    @DeleteMapping("/{holidayId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteHoliday(
            @PathVariable Long holidayId) {

        holidayService.deleteHoliday(holidayId);

        return ApiResponse.success(
                "Holiday deleted successfully",
                null);
    }
}
