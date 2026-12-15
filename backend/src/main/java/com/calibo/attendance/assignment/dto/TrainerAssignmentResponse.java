package com.calibo.attendance.assignment.dto;

import com.calibo.attendance.batch.dto.BatchSummaryResponse;
import com.calibo.attendance.trainer.dto.TrainerSummaryResponse;

import java.time.Instant;
import java.time.LocalDate;

public record TrainerAssignmentResponse(

        Long id,

        TrainerSummaryResponse trainer,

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