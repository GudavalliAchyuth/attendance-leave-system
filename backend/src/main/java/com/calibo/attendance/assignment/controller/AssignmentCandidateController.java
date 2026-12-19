package com.calibo.attendance.assignment.controller;

import com.calibo.attendance.assignment.service.AssignmentCandidateService;
import com.calibo.attendance.assignment.service.AssignmentCandidateService.Results;
import com.calibo.attendance.common.dto.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/assignments/candidates")
@PreAuthorize("hasRole('ADMIN')")
public class AssignmentCandidateController {
    private final AssignmentCandidateService service;

    public AssignmentCandidateController(AssignmentCandidateService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<Results> search(
            @RequestParam("role") String role,
            @RequestParam(value = "keyword", defaultValue = "") String keyword,
            @RequestParam(value = "status", defaultValue = "UNASSIGNED") String status,
            @RequestParam(value = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.success("Assignment candidates retrieved",
                service.search(role, keyword, status, date, page, size));
    }
}
