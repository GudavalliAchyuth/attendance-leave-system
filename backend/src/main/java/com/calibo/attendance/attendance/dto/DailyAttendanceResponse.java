package com.calibo.attendance.attendance.dto;

import com.calibo.attendance.batch.dto.BatchSummaryResponse;

import java.time.LocalDate;
import java.util.List;

public record DailyAttendanceResponse(

        BatchSummaryResponse batch,

        LocalDate attendanceDate,

        boolean workingDay,

        boolean holiday,

        boolean markingAllowed,

        long totalLearners,

        long presentCount,

        long absentCount,

        long lateCount,

        long onLeaveCount,

        long pendingCount,

        long halfDayLeaveCount,

        List<AttendanceResponse> attendance

) {

    public DailyAttendanceResponse {

        attendance = attendance == null
                ? List.of()
                : List.copyOf(attendance);
    }
}