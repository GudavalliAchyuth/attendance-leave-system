package com.calibo.attendance.user.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.user.dto.ChangeUsernameRequest;
import com.calibo.attendance.user.service.UsernameChangeService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile/username")
@PreAuthorize("isAuthenticated()")
public class UsernameChangeController {
    private final UsernameChangeService service;

    public UsernameChangeController(UsernameChangeService service) {
        this.service = service;
    }

    @PutMapping
    public ResponseEntity<ApiResponse<Void>> change(@Valid @RequestBody ChangeUsernameRequest request) {
        service.change(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.<Void>success("Username changed. Please log in again.", null));
    }
}
