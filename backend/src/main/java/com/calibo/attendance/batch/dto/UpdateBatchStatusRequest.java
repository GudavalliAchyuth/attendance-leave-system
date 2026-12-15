package com.calibo.attendance.batch.dto;

import com.calibo.attendance.common.enums.BatchStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateBatchStatusRequest(

        @NotNull(message = "Batch status is required")
        BatchStatus status

) {
}