package com.calibo.attendance.batch.mapper;

import com.calibo.attendance.batch.dto.BatchResponse;
import com.calibo.attendance.batch.dto.BatchSummaryResponse;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.trainer.dto.TrainerSummaryResponse;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Component
public class BatchMapper {

    public BatchResponse toResponse(
            Batch batch,
            long activeLearnerCount,
            long activeTrainerCount,
            List<TrainerSummaryResponse> trainers
    ) {

        Objects.requireNonNull(
                batch,
                "Batch is required"
        );

        return new BatchResponse(
                batch.getId(),
                batch.getBatchCode(),
                batch.getBatchName(),
                batch.getCourseName(),
                batch.getStartDate(),
                batch.getEndDate(),
                batch.getStatus(),
                toWorkingDays(batch.getWorkingDays()),
                activeLearnerCount,
                activeTrainerCount,
                trainers,
                batch.getCreatedBy().getId(),
                batch.getCreatedBy().getFullName(),
                batch.getCreatedAt(),
                batch.getUpdatedAt()
        );
    }

    public BatchSummaryResponse toSummary(
            Batch batch
    ) {

        Objects.requireNonNull(
                batch,
                "Batch is required"
        );

        return new BatchSummaryResponse(
                batch.getId(),
                batch.getBatchCode(),
                batch.getBatchName(),
                batch.getCourseName(),
                batch.getStartDate(),
                batch.getEndDate(),
                batch.getStatus()
        );
    }

    public List<Integer> toWorkingDays(
            Short[] workingDays
    ) {

        if (workingDays == null) {
            return List.of();
        }

        return Arrays.stream(workingDays)
                .map(Short::intValue)
                .toList();
    }

    public Short[] toWorkingDaysArray(
            List<Integer> workingDays
    ) {

        Objects.requireNonNull(
                workingDays,
                "Working days are required"
        );

        if (workingDays.isEmpty()
                || workingDays.size() > 7
                || workingDays.stream().anyMatch(
                        day -> day == null
                                || day < 1
                                || day > 7
                )
                || workingDays.stream().distinct().count()
                        != workingDays.size()) {

            throw new IllegalArgumentException(
                    "Invalid working days"
            );
        }

        return workingDays.stream()
                .map(Integer::shortValue)
                .toArray(Short[]::new);
    }
}