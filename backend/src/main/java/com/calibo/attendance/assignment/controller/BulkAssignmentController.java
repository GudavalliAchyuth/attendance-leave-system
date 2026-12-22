package com.calibo.attendance.assignment.controller;

import com.calibo.attendance.assignment.service.BulkAssignmentService;
import com.calibo.attendance.assignment.service.BulkAssignmentService.Learners;
import com.calibo.attendance.assignment.service.BulkAssignmentService.Trainers;
import com.calibo.attendance.assignment.service.BulkAssignmentService.Result;
import com.calibo.attendance.common.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assignments/bulk")
@PreAuthorize("hasRole('ADMIN')")
public class BulkAssignmentController {
    private final BulkAssignmentService service;

    public BulkAssignmentController(BulkAssignmentService service) {
        this.service = service;
    }

    @PostMapping("/roster/preview")
    public ApiResponse<Result> previewRoster(@RequestBody BulkAssignmentService.BatchRoster request) {
        return ApiResponse.success("Batch assignments checked", service.previewRoster(request));
    }

    @PostMapping("/roster/confirm")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Result> assignRoster(@RequestBody BulkAssignmentService.BatchRoster request) {
        return ApiResponse.success("Batch assignments saved", service.assignRoster(request));
    }

    @PostMapping("/learners/preview")
    public ApiResponse<Result> previewLearners(@RequestBody Learners request) {
        return ApiResponse.success("Learner assignments checked", service.previewLearners(request));
    }

    @PostMapping("/learners/confirm")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Result> assignLearners(@RequestBody Learners request) {
        return ApiResponse.success("Learners assigned", service.assignLearners(request));
    }

    @PostMapping("/trainers/preview")
    public ApiResponse<Result> previewTrainers(@RequestBody Trainers request) {
        return ApiResponse.success("Trainer assignments checked", service.previewTrainers(request));
    }

    @PostMapping("/trainers/confirm")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Result> assignTrainers(@RequestBody Trainers request) {
        return ApiResponse.success("Trainer assigned", service.assignTrainers(request));
    }

    @PostMapping("/import/preview")
    public ApiResponse<BulkAssignmentService.ImportReport> previewImport(
            @RequestBody BulkAssignmentService.ImportRequest input) {
        return ApiResponse.success("Import checked", service.previewImport(input));
    }

    @PostMapping("/import/confirm")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<BulkAssignmentService.ImportReport> confirmImport(
            @RequestBody BulkAssignmentService.ImportRequest input) {
        return ApiResponse.success("Assignments saved", service.confirmImport(input));
    }
}
