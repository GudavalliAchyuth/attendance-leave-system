package com.calibo.attendance.user.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateAccountStatusRequest(

        @NotNull(
                message = "Account status is required"
        )
        Boolean active

) {
}