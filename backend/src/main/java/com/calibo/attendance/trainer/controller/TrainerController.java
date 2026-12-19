
package com.calibo.attendance.trainer.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.dto.PageResponse;

import com.calibo.attendance.trainer.dto.*;
import com.calibo.attendance.trainer.service.TrainerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/trainers")
public class TrainerController {

    private final TrainerService trainerService;

    public TrainerController(
            TrainerService trainerService) {

        this.trainerService = trainerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TrainerResponse> createTrainer(
            @Valid @RequestBody CreateTrainerRequest request) {

        return ApiResponse.success(
                "Trainer created successfully",
                trainerService.createTrainer(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<TrainerResponse>> getTrainers(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                "Trainers retrieved successfully",
                PageResponse.from(
                        trainerService.getTrainers(
                                keyword, active, page, size)));
    }

    @GetMapping("/{trainerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TrainerResponse> getTrainer(
            @PathVariable Long trainerId) {

        return ApiResponse.success(
                "Trainer retrieved successfully",
                trainerService.getTrainer(trainerId));
    }

    @PutMapping("/{trainerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TrainerResponse> updateTrainer(
            @PathVariable Long trainerId,
            @Valid @RequestBody UpdateTrainerRequest request) {

        return ApiResponse.success(
                "Trainer updated successfully",
                trainerService.updateTrainer(
                        trainerId, request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('TRAINER')")
    public ApiResponse<TrainerResponse> getOwnProfile() {

        return ApiResponse.success(
                "Trainer profile retrieved successfully",
                trainerService.getOwnProfile());
    }
}
