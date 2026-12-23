package com.calibo.attendance.user.controller;
import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.user.dto.*;
import com.calibo.attendance.user.service.ProfileEmailChangeService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/profile/email")
@PreAuthorize("isAuthenticated()")
public class ProfileEmailChangeController {
 private final ProfileEmailChangeService service;
 public ProfileEmailChangeController(ProfileEmailChangeService service){this.service=service;}
 @PostMapping("/request")
 public ResponseEntity<ApiResponse<Void>> request(@Valid @RequestBody ProfileEmailChangeRequest request){
 service.request(request); return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success("Verification code sent"));
 }
 @PutMapping("/verify")
 public ResponseEntity<ApiResponse<Void>> verify(@Valid @RequestBody ProfileEmailVerifyRequest request){
 service.verify(request); return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success("Email changed. Please log in again."));
 }
}
