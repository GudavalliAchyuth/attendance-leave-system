package com.calibo.attendance.assignment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record TransferLearnerRequest(

        @NotNull(message = "Learner ID is required")
        @Positive(message = "Invalid learner ID")
        Long learnerId,

        @NotNull(message = "Target batch ID is required")
        @Positive(message = "Invalid target batch ID")
        Long targetBatchId,

        @NotNull(message = "Transfer date is required")
        LocalDate transferDate

) {
}