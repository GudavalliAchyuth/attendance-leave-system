package com.calibo.attendance.assignment.dto;

import com.calibo.attendance.batch.dto.BatchSummaryResponse;
import com.calibo.attendance.learner.dto.LearnerSummaryResponse;

import java.time.Instant;
import java.time.LocalDate;

public record LearnerAssignmentResponse(

        Long id,

        LearnerSummaryResponse learner,

        BatchSummaryResponse batch,

        LocalDate assignedFrom,

        LocalDate assignedTo,

        boolean openEnded,

        boolean currentlyAssigned,

        Long assignedById,

        String assignedByName,

        Instant createdAt

) {
}