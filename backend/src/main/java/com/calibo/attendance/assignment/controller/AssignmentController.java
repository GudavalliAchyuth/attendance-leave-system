
package com.calibo.attendance.assignment.controller;

import com.calibo.attendance.common.dto.ApiResponse;

import com.calibo.attendance.assignment.dto.*;
import com.calibo.attendance.assignment.service.AssignmentService;
import com.calibo.attendance.common.dto.PageResponse;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(
            AssignmentService assignmentService) {

        this.assignmentService = assignmentService;
    }

    @PostMapping("/learners")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LearnerAssignmentResponse> assignLearner(
            @Valid @RequestBody AssignLearnerRequest request) {

        return ApiResponse.success(
                "Learner assigned successfully",
                assignmentService.assignLearner(request));
    }

    @PostMapping("/trainers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TrainerAssignmentResponse> assignTrainer(
            @Valid @RequestBody AssignTrainerRequest request) {

        return ApiResponse.success(
                "Trainer assigned successfully",
                assignmentService.assignTrainer(request));
    }

    @GetMapping("/batches/{batchId}/trainer-roster")
    @PreAuthorize("hasRole('TRAINER')")
    public ApiResponse<List<AssignmentService.RosterEntry>> currentRoster(@PathVariable Long batchId) {
        return ApiResponse.success("Current learner contacts",
                assignmentService.currentTrainerRoster(batchId));
    }

    @GetMapping("/batches/{batchId}/learners")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<List<LearnerAssignmentResponse>> getRoster(
            @PathVariable Long batchId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        return ApiResponse.success(
                "Batch roster retrieved successfully",
                assignmentService.getBatchRoster(
                        batchId, date));
    }

    @GetMapping("/batches/{batchId}/trainers")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<List<TrainerAssignmentResponse>> getTrainers(
            @PathVariable Long batchId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        return ApiResponse.success(
                "Batch trainers retrieved successfully",
                assignmentService.getBatchTrainers(
                        batchId, date));
    }

    @PostMapping("/learners/transfer")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LearnerAssignmentResponse> transferLearner(
            @Valid @RequestBody TransferLearnerRequest request) {

        return ApiResponse.success(
                "Learner transferred successfully",
                assignmentService.transferLearner(request));
    }

    @PatchMapping("/learners/{assignmentId}/extend")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LearnerAssignmentResponse> extendLearnerAssignment(
            @PathVariable Long assignmentId, @Valid @RequestBody EndAssignmentRequest request) {
        return ApiResponse.success("Learner assignment extended successfully",
                assignmentService.extendLearnerAssignment(assignmentId, request));
    }

    @PatchMapping("/trainers/{assignmentId}/extend")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TrainerAssignmentResponse> extendTrainerAssignment(
            @PathVariable Long assignmentId, @Valid @RequestBody EndAssignmentRequest request) {
        return ApiResponse.success("Trainer assignment extended successfully",
                assignmentService.extendTrainerAssignment(assignmentId, request));
    }

    @PatchMapping("/learners/{assignmentId}/end")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LearnerAssignmentResponse> endLearnerAssignment(
            @PathVariable Long assignmentId,
            @Valid @RequestBody EndAssignmentRequest request) {

        return ApiResponse.success(
                "Learner assignment ended successfully",
                assignmentService.endLearnerAssignment(
                        assignmentId, request));
    }

    @PatchMapping("/trainers/{assignmentId}/end")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TrainerAssignmentResponse> endTrainerAssignment(
            @PathVariable Long assignmentId,
            @Valid @RequestBody EndAssignmentRequest request) {

        return ApiResponse.success(
                "Trainer assignment ended successfully",
                assignmentService.endTrainerAssignment(
                        assignmentId, request));
    }

    @GetMapping("/learners/{learnerId}/history")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<LearnerAssignmentResponse>>
            getLearnerHistory(
                    @PathVariable Long learnerId,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                "Learner assignment history retrieved",
                PageResponse.from(
                        assignmentService.getLearnerHistory(
                                learnerId, page, size)));
    }

    @GetMapping("/trainers/{trainerId}/history")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<TrainerAssignmentResponse>>
            getTrainerHistory(
                    @PathVariable Long trainerId,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                "Trainer assignment history retrieved",
                PageResponse.from(
                        assignmentService.getTrainerHistory(
                                trainerId, page, size)));
    }

}
