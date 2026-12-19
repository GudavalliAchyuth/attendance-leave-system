
package com.calibo.attendance.user.controller;

import com.calibo.attendance.auth.dto.ChangePasswordRequest;
import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.user.dto.UpdateProfileRequest;
import com.calibo.attendance.user.dto.UserResponse;
import com.calibo.attendance.user.service.ProfileService;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@PreAuthorize("isAuthenticated()")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(
            ProfileService profileService) {

        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<UserResponse>>
    getProfile() {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Profile retrieved successfully",
                                profileService.getProfile()
                        )
                );
    }

    @PutMapping
    public ResponseEntity<ApiResponse<UserResponse>>
    updateProfile(
            @Valid @RequestBody UpdateProfileRequest request) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Profile updated successfully",
                                profileService.updateProfile(request)
                        )
                );
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request) {

        profileService.changePassword(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.<Void>success(
                                "Password changed successfully. "
                                + "Please log in again.",
                                null
                        )
                );
    }
}
