package com.calibo.attendance.user.bulk;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.user.bulk.BulkUserService.Request;
import com.calibo.attendance.user.bulk.BulkUserService.Result;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/bulk")
@PreAuthorize("hasRole('ADMIN')")
public class BulkUserController {
    private final BulkUserService service;

    public BulkUserController(BulkUserService service) {
        this.service = service;
    }

    @PostMapping("/preview")
    public ApiResponse<Result> preview(@RequestBody Request request) {
        return ApiResponse.success("Preview complete. No accounts created.", service.preview(request));
    }

    @PostMapping("/confirm")
    public ApiResponse<Result> confirm(@RequestBody Request request) {
        Result result = service.confirm(request);
        return ApiResponse.success(result.invalid() == 0
                ? "Accounts created." : "Correct the highlighted rows. No accounts created.", result);
    }
}
