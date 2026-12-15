package com.calibo.attendance.assignment.dto;

import com.calibo.attendance.common.validation.annotation.ValidDateRange;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

@ValidDateRange(
        startField = "assignedFrom",
        endField = "assignedTo",
        message = "Assignment end date cannot be before start date"
)
public record AssignLearnerRequest(

        @NotNull(message = "Learner ID is required")
        @Positive(message = "Invalid learner ID")
        Long learnerId,

        @NotNull(message = "Batch ID is required")
        @Positive(message = "Invalid batch ID")
        Long batchId,

        @NotNull(message = "Assignment start date is required")
        LocalDate assignedFrom,

        LocalDate assignedTo

) {
}