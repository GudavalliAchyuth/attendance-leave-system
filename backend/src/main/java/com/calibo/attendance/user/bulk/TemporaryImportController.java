package com.calibo.attendance.user.bulk;

import com.calibo.attendance.common.dto.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/bulk/temporary")
@PreAuthorize("hasRole('ADMIN')")
public class TemporaryImportController {
    private final TemporaryImportService service;

    public TemporaryImportController(TemporaryImportService service) {
        this.service = service;
    }

    @PostMapping("/preview")
    public ApiResponse<BulkUserService.Result> preview(@RequestBody TemporaryImportService.Import input) {
        return ApiResponse.success("Preview only.", service.preview(input));
    }

    @PostMapping("/confirm")
    public ResponseEntity<ApiResponse<TemporaryImportService.Created>> confirm(
            @RequestBody TemporaryImportService.Import input) {
        var result = service.confirm(input);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(
                ApiResponse.success(result.result().invalid() == 0
                        ? "Accounts created." : "Correct the highlighted rows.", result));
    }

    @PostMapping("/{userId}/approve-email")
    public ResponseEntity<Void> approve(@PathVariable("userId") long userId,
            @RequestBody TemporaryImportService.Approval input) {
        service.approve(userId, input);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @PostMapping("/{userId}/reissue")
    public ResponseEntity<ApiResponse<TemporaryImportService.Delivery>> reissue(
            @PathVariable("userId") long userId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(
                ApiResponse.success("Temporary password replaced.", service.reissue(userId)));
    }
}
