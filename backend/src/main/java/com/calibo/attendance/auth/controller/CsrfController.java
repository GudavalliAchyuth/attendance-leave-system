package com.calibo.attendance.auth.controller;

import com.calibo.attendance.auth.dto.CsrfTokenResponse;
import com.calibo.attendance.common.dto.ApiResponse;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.web.csrf.CsrfToken;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
        value = "/api/auth",
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class CsrfController {

    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<CsrfTokenResponse>>
            getCsrfToken(CsrfToken csrfToken) {

        CsrfTokenResponse response =
                new CsrfTokenResponse(
                        csrfToken.getHeaderName(),
                        csrfToken.getParameterName(),
                        csrfToken.getToken()
                );

        return ResponseEntity.ok()

                .cacheControl(
                        CacheControl.noStore()
                )

                .header(
                        HttpHeaders.PRAGMA,
                        "no-cache"
                )

                .body(
                        ApiResponse.success(
                                "CSRF token generated successfully",
                                response
                        )
                );
    }
}