package com.calibo.attendance.learner.dto;

import com.calibo.attendance.user.dto.UserResponse;

import java.time.Instant;
import java.time.LocalDate;

public record LearnerResponse(

        Long id,

        UserResponse user,

        String learnerCode,

        String institution,

        LocalDate enrollmentDate,

        Long currentBatchId,

        String currentBatchCode,

        String currentBatchName,

        Instant createdAt,

        Instant updatedAt

) {
}