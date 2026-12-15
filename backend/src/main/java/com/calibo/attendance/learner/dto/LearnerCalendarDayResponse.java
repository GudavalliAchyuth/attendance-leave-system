package com.calibo.attendance.learner.dto;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.LeaveStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LearnerCalendarDayResponse(

        LocalDate date,

        Long batchId,

        String batchName,

        boolean assigned,

        boolean workingDay,

        boolean holiday,

        String holidayName,

        boolean futureDate,

        AttendanceStatus attendanceStatus,

        BigDecimal leaveFraction,

        LeaveStatus leaveStatus,

        Long attendanceId,

        Long leaveApplicationId,

        String remarks

) {
}