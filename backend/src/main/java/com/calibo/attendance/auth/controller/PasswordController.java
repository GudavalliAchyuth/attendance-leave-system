
package com.calibo.attendance.auth.controller;

import com.calibo.attendance.auth.dto.ChangePasswordRequest;
import com.calibo.attendance.auth.dto.ForgotPasswordRequest;
import com.calibo.attendance.auth.dto.ResetPasswordRequest;

import com.calibo.attendance.auth.service.ChangePasswordService;
import com.calibo.attendance.auth.service.PasswordRecoveryService;

import com.calibo.attendance.common.dto.ApiResponse;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        value = "/api/auth",
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class PasswordController {

    private final PasswordRecoveryService passwordRecoveryService;

    private final ChangePasswordService changePasswordService;

    public PasswordController(
            PasswordRecoveryService passwordRecoveryService,
            ChangePasswordService changePasswordService) {

        this.passwordRecoveryService =
                passwordRecoveryService;

        this.changePasswordService =
                changePasswordService;
    }

    @PostMapping(
            value = "/forgot-password",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiResponse<Void>> forgotPassword(

            @Valid @RequestBody
            ForgotPasswordRequest request) {

        passwordRecoveryService.forgotPassword(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(
                        "If the email is registered, "
                        + "password reset instructions will be sent.",
                        null));
    }

    @PostMapping(
            value = "/reset-password",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiResponse<Void>> resetPassword(

            @Valid @RequestBody
            ResetPasswordRequest request) {

        passwordRecoveryService.resetPassword(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(
                        "Password reset successfully. "
                        + "Please log in with your new password.",
                        null));
    }

    @PostMapping(
            value = "/change-password",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize(
            "hasAnyRole('ADMIN','TRAINER','LEARNER')")
    public ResponseEntity<ApiResponse<Void>> changePassword(

            @Valid @RequestBody
            ChangePasswordRequest request) {

        changePasswordService.changePassword(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(
                        "Password changed successfully. "
                        + "Please log in again.",
                        null));
    }
}
