package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.dto.AuthenticatedUserResponse;
import com.calibo.attendance.auth.dto.LoginRequest;
import com.calibo.attendance.auth.dto.LoginResponse;

import com.calibo.attendance.auth.mapper.AuthMapper;
import com.calibo.attendance.auth.model.IssuedRefreshToken;
import com.calibo.attendance.auth.model.LoginResult;
import com.calibo.attendance.auth.security.CustomUserDetails;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.repository.LearnerRepository;

import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.repository.TrainerRepository;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Objects;

@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS =
            "Invalid username or password";

    private final AuthenticationManager authenticationManager;

    private final UserRepository userRepository;

    private final LearnerRepository learnerRepository;

    private final TrainerRepository trainerRepository;

    private final PasswordService passwordService;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    private final AuthMapper authMapper;

    private final Clock clock;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            LearnerRepository learnerRepository,
            TrainerRepository trainerRepository,
            PasswordService passwordService,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            AuthMapper authMapper,
            Clock clock) {

        this.authenticationManager =
                authenticationManager;

        this.userRepository =
                userRepository;

        this.learnerRepository =
                learnerRepository;

        this.trainerRepository =
                trainerRepository;

        this.passwordService =
                passwordService;

        this.jwtService =
                jwtService;

        this.refreshTokenService =
                refreshTokenService;

        this.authMapper =
                authMapper;

        this.clock =
                clock;
    }

    /**
     * Authenticates a user and issues access
     * and refresh tokens.
     */
    @Transactional(noRollbackFor = EmailOtp.Rejected.class)
    public LoginResult login(LoginRequest request) {

        User user = authenticateLocked(request);
        // The password has just been checked again under the user row lock.
        if (user.requiresInitialChange()) {
            FirstLogin.complete(user, request, passwordService, clock.instant(), otp);
        } else {
            if (request.newPassword() != null || request.emailOtp() != null || request.setupToken() != null) {
                throw invalidCredentials();
            }
            upgradePasswordIfRequired(user, request.password());
        }

        return issueSession(user);
    }

    @org.springframework.beans.factory.annotation.Autowired
    private EmailOtp otp;

    @org.springframework.beans.factory.annotation.Autowired
    private com.calibo.attendance.auth.security.AuthRateLimiter rateLimiter =
            new com.calibo.attendance.auth.security.AuthRateLimiter(Clock.systemUTC());

    private User authenticateLocked(LoginRequest request) {
        Objects.requireNonNull(
                request,
                "Login request is required"
        );

        rateLimiter.passwordAttempt(request.identifier());

        if (request.identifier() == null
                || request.identifier().isBlank()
                || request.password() == null
                || request.password().isBlank()
                || request.password().indexOf('\0') >= 0
                || !java.nio.charset.StandardCharsets.UTF_8
                        .newEncoder()
                        .canEncode(request.password())
                || request.password().getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                ).length > 72) {

            throw invalidCredentials();
        }

        Authentication authentication =
                authenticateCredentials(request);

        if (!authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                        instanceof CustomUserDetails principal)) {

            throw invalidCredentials();
        }

        User user = userRepository
                .findByIdForUpdate(
                        principal.getUserId()
                )
                .orElseThrow(
                        this::invalidCredentials
                );

        if (!user.isActive()) {

            throw invalidCredentials();
        }

        /*
         * Recheck the current password after locking
         * the account to protect against concurrent
         * password changes.
         */
        if (!passwordService.matches(
                request.password(),
                user.getPasswordHash()
        )) {

            throw invalidCredentials();
        }

        rateLimiter.passwordSucceeded(request.identifier());
        return user;
    }

    public void requestOtp(String email) {
        otp.enqueue(email, false);
    }

    private User pendingUser(LoginRequest request) {
        User user = authenticateLocked(request);
        if (!user.requiresEmailOtp() || !user.initialPasswordValidAt(clock.instant())
                || !user.emailLoginEnabled() || !otp.ready() || !EmailOtp.usable(user.getEmail())
                || request.newPassword() != null || request.setupToken() != null) {
            throw new EmailOtp.Rejected();
        }
        return user;
    }

    @Transactional
    public void requestFirstOtp(LoginRequest request) {
        User user = pendingUser(request);
        otp.enqueue(user.getEmail(), true);
    }

    @Transactional(noRollbackFor = EmailOtp.Rejected.class)
    public String verifyFirstOtp(LoginRequest request) {
        return otp.exchange(pendingUser(request), request.emailOtp());
    }

    @Transactional(noRollbackFor = EmailOtp.Rejected.class)
    public LoginResult emailLogin(String email, String code) {
        User user = userRepository.lockByEmail(email.strip())
                .orElseThrow(EmailOtp.Rejected::new);
        if (!email.strip().equalsIgnoreCase(user.getEmail())) throw new EmailOtp.Rejected();
        otp.verify(user, false, code);
        return issueSession(user);
    }

    private LoginResult issueSession(User user) {
        user.setLastLoginAt(
                clock.instant()
        );

        userRepository.saveAndFlush(user);

        AuthenticatedUserResponse authenticatedUser =
                buildAuthenticatedUser(user);

        String accessToken =
                jwtService.generateAccessToken(
                        new CustomUserDetails(user)
                );

        IssuedRefreshToken refreshToken =
                refreshTokenService.issueToken(
                        user.getId()
                );

        LoginResponse response =
                authMapper.toLoginResponse(
                        accessToken,
                        jwtService
                                .getAccessTokenExpirationSeconds(),
                        authenticatedUser
                );

        return new LoginResult(
                response,
                refreshToken
        );
    }

    /**
     * Performs username/email and password
     * authentication using Spring Security.
     */
    private Authentication authenticateCredentials(
            LoginRequest request) {

        try {

            return authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken
                            .unauthenticated(
                                    request.identifier(),
                                    request.password()
                            )
            );

        } catch (AuthenticationException exception) {

            throw invalidCredentials();
        }
    }

    /**
     * Upgrades outdated BCrypt hashes when
     * the password satisfies the current policy.
     */
    private void upgradePasswordIfRequired(
            User user,
            String rawPassword) {

        if (!passwordService.needsUpgrade(
                user.getPasswordHash()
        )) {

            return;
        }

        try {

            passwordService.validateNewPassword(
                    rawPassword
            );

        } catch (
                com.calibo.attendance.common.exception
                        .BadRequestException exception
        ) {

            /*
             * Existing valid passwords that do not
             * satisfy the new-password policy remain
             * usable until the user changes them.
             */
            return;
        }

        user.setPasswordHash(
                passwordService.encode(rawPassword)
        );
    }

    /**
     * Resolves the user's role-specific profile.
     */
    private AuthenticatedUserResponse buildAuthenticatedUser(
            User user) {

        Long learnerId = null;

        Long trainerId = null;

        if (user.getRole() == Role.LEARNER) {

            learnerId = learnerRepository
                    .findByUser_Id(user.getId())
                    .map(Learner::getId)
                    .orElseThrow(
                            this::invalidCredentials
                    );
        }

        if (user.getRole() == Role.TRAINER) {

            trainerId = trainerRepository
                    .findByUser_Id(user.getId())
                    .map(Trainer::getId)
                    .orElseThrow(
                            this::invalidCredentials
                    );
        }

        return authMapper.toAuthenticatedUser(
                user,
                learnerId,
                trainerId
        );
    }

    private UnauthorizedException invalidCredentials() {

        return new UnauthorizedException(
                INVALID_CREDENTIALS
        );
    }
}
