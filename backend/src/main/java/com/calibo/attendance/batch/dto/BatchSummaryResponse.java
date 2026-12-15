package com.calibo.attendance.batch.dto;

import com.calibo.attendance.common.enums.BatchStatus;

import java.time.LocalDate;

public record BatchSummaryResponse(

        Long id,

        String batchCode,

        String batchName,

        String courseName,

        LocalDate startDate,

        LocalDate endDate,

        BatchStatus status

) {
}