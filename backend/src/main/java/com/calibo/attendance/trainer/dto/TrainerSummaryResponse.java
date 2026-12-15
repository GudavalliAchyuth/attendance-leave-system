package com.calibo.attendance.trainer.dto;

public record TrainerSummaryResponse(

        Long id,

        Long userId,

        String trainerCode,

        String fullName,

        String specialization,

        boolean active

) {
}