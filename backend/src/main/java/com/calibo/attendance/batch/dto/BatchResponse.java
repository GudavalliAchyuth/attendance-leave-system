package com.calibo.attendance.batch.dto;

import com.calibo.attendance.common.enums.BatchStatus;
import com.calibo.attendance.trainer.dto.TrainerSummaryResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record BatchResponse(

        Long id,

        String batchCode,

        String batchName,

        String courseName,

        LocalDate startDate,

        LocalDate endDate,

        BatchStatus status,

        List<Integer> workingDays,

        long activeLearnerCount,

        long activeTrainerCount,

        List<TrainerSummaryResponse> trainers,

        Long createdById,

        String createdByName,

        Instant createdAt,

        Instant updatedAt

) {

    public BatchResponse {

        workingDays = workingDays == null
                ? List.of()
                : List.copyOf(workingDays);

        trainers = trainers == null
                ? List.of()
                : List.copyOf(trainers);
    }
}