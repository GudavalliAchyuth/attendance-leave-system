package com.calibo.attendance.trainer.dto;

import com.calibo.attendance.user.dto.CreateUserRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateTrainerRequest(

        @NotNull(message = "User information is required")
        @Valid
        CreateUserRequest user,

        @NotBlank(message = "Trainer code is required")
        @Size(
                max = 50,
                message = "Trainer code cannot exceed 50 characters"
        )
        String trainerCode,

        @Size(
                max = 150,
                message = "Specialization cannot exceed 150 characters"
        )
        String specialization,

        LocalDate joiningDate

) {

    @Override
    public String toString() {
        return "CreateTrainerRequest[credentials=REDACTED]";
    }
}