package com.calibo.attendance.learner.dto;

public record LearnerSummaryResponse(

        Long id,

        Long userId,

        String learnerCode,

        String fullName,

        boolean active

) {
}