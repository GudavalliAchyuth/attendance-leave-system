
package com.calibo.attendance.user.controller;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.user.dto.UpdateAccountStatusRequest;
import com.calibo.attendance.user.dto.UpdateUserRequest;
import com.calibo.attendance.user.dto.UserResponse;
import com.calibo.attendance.user.service.UserService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {

        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<PageResponse<UserResponse>> getUsers(

            @RequestParam(defaultValue = "")
            String keyword,

            @RequestParam(required = false)
            Role role,

            @RequestParam(required = false)
            Boolean active,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        PageResponse<UserResponse> response =
                PageResponse.from(
                        userService.getUsers(
                                keyword,
                                role,
                                active,
                                page,
                                size
                        )
                );

        return ApiResponse.success(
                "Users retrieved successfully",
                response
        );
    }

    @GetMapping("/{userId}")
    public ApiResponse<UserResponse> getUser(
            @PathVariable Long userId) {

        return ApiResponse.success(
                "User retrieved successfully",
                userService.getUser(userId)
        );
    }

    @PutMapping("/{userId}")
    public ApiResponse<UserResponse> updateUser(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserRequest request) {

        return ApiResponse.success(
                "User updated successfully",
                userService.updateUser(
                        userId,
                        request
                )
        );
    }

    @PatchMapping("/{userId}/status")
    public ApiResponse<UserResponse> updateAccountStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateAccountStatusRequest request) {

        return ApiResponse.success(
                "Account status updated successfully",
                userService.updateAccountStatus(
                        userId,
                        request
                )
        );
    }
}
