
package com.calibo.attendance.settings.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.settings.dto.*;
import com.calibo.attendance.settings.service.SystemSettingsService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/settings")
@PreAuthorize("hasRole('ADMIN')")
public class SystemSettingsController {

    private final SystemSettingsService settingsService;

    public SystemSettingsController(
            SystemSettingsService settingsService) {

        this.settingsService = settingsService;
    }

    @GetMapping
    public ApiResponse<List<SystemSettingResponse>>
            getAllSettings() {

        return ApiResponse.success(
                "Settings retrieved successfully",
                settingsService.getAllSettings());
    }

    @GetMapping("/application")
    public ApiResponse<ApplicationSettingsResponse>
            getApplicationSettings() {

        return ApiResponse.success(
                "Application settings retrieved successfully",
                settingsService.getApplicationSettings());
    }

    @GetMapping("/{key}")
    public ApiResponse<SystemSettingResponse> getSetting(
            @PathVariable String key) {

        return ApiResponse.success(
                "Setting retrieved successfully",
                settingsService.getSetting(key));
    }

    @PutMapping("/{key}")
    public ApiResponse<SystemSettingResponse> updateSetting(
            @PathVariable String key,
            @Valid @RequestBody UpdateSystemSettingRequest request) {

        return ApiResponse.success(
                "Setting updated successfully",
                settingsService.updateSetting(key, request));
    }

    @PutMapping("/application")
    public ApiResponse<ApplicationSettingsResponse>
            updateApplicationSettings(

            @Valid @RequestBody
            UpdateApplicationSettingsRequest request) {

        return ApiResponse.success(
                "Application settings updated successfully",
                settingsService.updateApplicationSettings(request));
    }
}
