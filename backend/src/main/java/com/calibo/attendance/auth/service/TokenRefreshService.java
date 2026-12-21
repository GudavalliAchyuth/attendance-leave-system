package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.dto.TokenResponse;
import com.calibo.attendance.auth.mapper.AuthMapper;

import com.calibo.attendance.auth.model.IssuedRefreshToken;
import com.calibo.attendance.auth.model.RefreshResult;

import com.calibo.attendance.auth.security.CustomUserDetails;

import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenRefreshService {

    private final RefreshTokenService refreshTokenService;

    private final UserRepository userRepository;

    private final JwtService jwtService;

    private final AuthMapper authMapper;

    public TokenRefreshService(
            RefreshTokenService refreshTokenService,
            UserRepository userRepository,
            JwtService jwtService,
            AuthMapper authMapper) {

        this.refreshTokenService =
                refreshTokenService;

        this.userRepository =
                userRepository;

        this.jwtService =
                jwtService;

        this.authMapper =
                authMapper;
    }

    /**
     * Rotates a refresh token and generates
     * a replacement access token.
     */
    @Transactional
    public RefreshResult refresh(
            String rawRefreshToken) {

        Long userId =
                refreshTokenService
                        .validateAndGetUserId(
                                rawRefreshToken
                        );

        /*
         * Preliminary validation is not sufficient.
         * rotateToken performs the atomic database
         * check and consumes the existing token.
         */
        IssuedRefreshToken replacementToken =
                refreshTokenService.rotateToken(
                        rawRefreshToken
                );

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(
                        this::invalidToken
                );

        if (!user.isActive() || user.requiresInitialChange()) {

            throw invalidToken();
        }

        CustomUserDetails userDetails =
                new CustomUserDetails(user);

        String accessToken =
                jwtService.generateAccessToken(
                        userDetails
                );

        TokenResponse response =
                authMapper.toTokenResponse(
                        accessToken,
                        jwtService
                                .getAccessTokenExpirationSeconds()
                );

        return new RefreshResult(
                response,
                replacementToken
        );
    }

    private UnauthorizedException invalidToken() {

        return new UnauthorizedException(
                "Invalid or expired refresh token"
        );
    }
}