package com.calibo.attendance.trainer.dto;

import com.calibo.attendance.user.dto.UserResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TrainerResponse(

        Long id,

        UserResponse user,

        String trainerCode,

        String specialization,

        LocalDate joiningDate,

        List<Long> currentBatchIds,

        Instant createdAt,

        Instant updatedAt

) {

    public TrainerResponse {

        currentBatchIds = currentBatchIds == null
                ? List.of()
                : List.copyOf(currentBatchIds);
    }
}