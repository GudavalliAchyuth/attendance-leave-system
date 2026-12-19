
package com.calibo.attendance.batch.controller;

import com.calibo.attendance.batch.dto.*;
import com.calibo.attendance.batch.service.BatchService;
import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.common.enums.BatchStatus;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/batches")
public class BatchController {

    private final BatchService batchService;

    public BatchController(
            BatchService batchService) {

        this.batchService = batchService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<BatchResponse> createBatch(
            @Valid @RequestBody CreateBatchRequest request) {

        return ApiResponse.success(
                "Batch created successfully",
                batchService.createBatch(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<BatchResponse>> getBatches(
            @RequestParam(defaultValue = "")
            String keyword,

            @RequestParam(required = false)
            BatchStatus status,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Batches retrieved successfully",
                PageResponse.from(
                        batchService.getBatches(
                                keyword,
                                status,
                                page,
                                size)));
    }

    @GetMapping("/{batchId}")
    @PreAuthorize(
            "hasAnyRole('ADMIN','TRAINER','LEARNER')")
    public ApiResponse<BatchResponse> getBatch(
            @PathVariable Long batchId) {

        return ApiResponse.success(
                "Batch retrieved successfully",
                batchService.getBatch(batchId));
    }

    @GetMapping("/me")
    @PreAuthorize(
            "hasAnyRole('TRAINER','LEARNER')")
    public ApiResponse<List<BatchResponse>> getMyBatches() {

        return ApiResponse.success(
                "Assigned batches retrieved successfully",
                batchService.getMyBatches());
    }

    @PutMapping("/{batchId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<BatchResponse> updateBatch(
            @PathVariable Long batchId,
            @Valid @RequestBody UpdateBatchRequest request) {

        return ApiResponse.success(
                "Batch updated successfully",
                batchService.updateBatch(
                        batchId, request));
    }

    @PatchMapping("/{batchId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<BatchResponse> updateBatchStatus(
            @PathVariable Long batchId,

            @Valid @RequestBody
            UpdateBatchStatusRequest request) {

        return ApiResponse.success(
                "Batch status updated successfully",
                batchService.updateBatchStatus(
                        batchId, request));
    }
}
