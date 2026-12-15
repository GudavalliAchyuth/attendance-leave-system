package com.calibo.attendance.learner.dto;

import com.calibo.attendance.user.dto.CreateUserRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateLearnerRequest(

        @NotNull(message = "User information is required")
        @Valid
        CreateUserRequest user,

        @NotBlank(message = "Learner code is required")
        @Size(
                max = 50,
                message = "Learner code cannot exceed 50 characters"
        )
        String learnerCode,

        @Size(
                max = 200,
                message = "Institution cannot exceed 200 characters"
        )
        String institution,

        @NotNull(
                message = "Enrollment date is required"
        )
        LocalDate enrollmentDate

) {

    @Override
    public String toString() {
        return "CreateLearnerRequest[credentials=REDACTED]";
    }
}