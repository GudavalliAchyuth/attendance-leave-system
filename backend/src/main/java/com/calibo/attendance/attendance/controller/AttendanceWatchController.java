package com.calibo.attendance.attendance.controller;

import com.calibo.attendance.attendance.service.AttendanceWatch;
import com.calibo.attendance.common.dto.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/attendance/watch")
public class AttendanceWatchController {
    private final AttendanceWatch watch;

    public AttendanceWatchController(AttendanceWatch watch) {
        this.watch = watch;
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<AttendanceWatch.Warning>> warnings() {
        return ApiResponse.success("Monthly attendance warnings", watch.warnings());
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('LEARNER')")
    public ApiResponse<List<String>> mine() {
        return ApiResponse.success("Personal attendance warning", watch.mine());
    }
}
