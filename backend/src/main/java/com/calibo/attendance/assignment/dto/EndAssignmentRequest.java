package com.calibo.attendance.assignment.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record EndAssignmentRequest(

        @NotNull(message = "Assignment end date is required")
        LocalDate assignedTo

) {
}