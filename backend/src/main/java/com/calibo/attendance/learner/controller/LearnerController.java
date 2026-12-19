
package com.calibo.attendance.learner.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.dto.PageResponse;

import com.calibo.attendance.learner.dto.*;
import com.calibo.attendance.learner.service.LearnerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/learners")
public class LearnerController {

    private final LearnerService learnerService;

    public LearnerController(
            LearnerService learnerService) {

        this.learnerService = learnerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LearnerResponse> createLearner(
            @Valid @RequestBody CreateLearnerRequest request) {

        return ApiResponse.success(
                "Learner created successfully",
                learnerService.createLearner(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<LearnerResponse>> getLearners(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                "Learners retrieved successfully",
                PageResponse.from(
                        learnerService.getLearners(
                                keyword, active, page, size)));
    }

    @GetMapping("/{learnerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LearnerResponse> getLearner(
            @PathVariable Long learnerId) {

        return ApiResponse.success(
                "Learner retrieved successfully",
                learnerService.getLearner(learnerId));
    }

    @PutMapping("/{learnerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LearnerResponse> updateLearner(
            @PathVariable Long learnerId,
            @Valid @RequestBody UpdateLearnerRequest request) {

        return ApiResponse.success(
                "Learner updated successfully",
                learnerService.updateLearner(
                        learnerId, request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('LEARNER')")
    public ApiResponse<LearnerResponse> getOwnProfile() {

        return ApiResponse.success(
                "Learner profile retrieved successfully",
                learnerService.getOwnProfile());
    }
}
