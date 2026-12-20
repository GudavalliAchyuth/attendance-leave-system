package com.calibo.attendance.leave.dto;

import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.enums.LeaveType;
import java.time.Instant;
import java.time.LocalDate;

public record LeaveHistoryRow(Long id, LeaveType leaveType, LocalDate fromDate,
        LocalDate toDate, LeaveStatus status, Instant submittedAt) {}
