package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.dto.LoginRequest;
import com.calibo.attendance.auth.mapper.AuthMapper;
import com.calibo.attendance.auth.model.IssuedRefreshToken;
import com.calibo.attendance.auth.model.LoginResult;
import com.calibo.attendance.auth.security.CustomUserDetails;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.repository.LearnerRepository;

import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.repository.TrainerRepository;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;

import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.time.ZoneOffset;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private static final Long USER_ID = 100L;

    private static final String USERNAME =
            "attendance_user";

    private static final String EMAIL =
            "attendance@example.com";

    private static final String PASSWORD =
            "Attendance@2026";

    private static final String PASSWORD_HASH =
            "existing-password-hash";

    private static final String ACCESS_TOKEN =
            "test-access-token";

    private static final Instant NOW =
            Instant.parse("2026-12-15T10:00:00Z");

    private AuthenticationManager authenticationManager;

    private UserRepository userRepository;

    private LearnerRepository learnerRepository;

    private TrainerRepository trainerRepository;

    private PasswordService passwordService;

    private JwtService jwtService;

    private RefreshTokenService refreshTokenService;

    private AuthService authService;

    private IssuedRefreshToken issuedRefreshToken;

    private User user;

    @BeforeEach
    void setUp() {

        authenticationManager =
                mock(AuthenticationManager.class);

        userRepository =
                mock(UserRepository.class);

        learnerRepository =
                mock(LearnerRepository.class);

        trainerRepository =
                mock(TrainerRepository.class);

        passwordService =
                mock(PasswordService.class);

        jwtService =
                mock(JwtService.class);

        refreshTokenService =
                mock(RefreshTokenService.class);

        authService = new AuthService(
                authenticationManager,
                userRepository,
                learnerRepository,
                trainerRepository,
                passwordService,
                jwtService,
                refreshTokenService,
                new AuthMapper(),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        issuedRefreshToken =
                new IssuedRefreshToken(
                        "A".repeat(43),
                        NOW.plus(Duration.ofDays(7))
                );
    }

    private LoginRequest validRequest() {

        return new LoginRequest(
                USERNAME,
                PASSWORD
        );
    }

    private void prepareSuccessfulLogin(Role role) {

        user = mock(User.class);

        when(user.getId())
                .thenReturn(USER_ID);

        when(user.getUsername())
                .thenReturn(USERNAME);

        when(user.getEmail())
                .thenReturn(EMAIL);

        when(user.getFullName())
                .thenReturn("Attendance User");

        when(user.getPasswordHash())
                .thenReturn(PASSWORD_HASH);

        when(user.getRole())
                .thenReturn(role);

        when(user.isActive())
                .thenReturn(true);

        when(user.getLastLoginAt())
                .thenReturn(NOW);

        CustomUserDetails principal =
                new CustomUserDetails(user);

        Authentication authentication =
                UsernamePasswordAuthenticationToken
                        .authenticated(
                                principal,
                                null,
                                principal.getAuthorities()
                        );

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenReturn(authentication);

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(passwordService.matches(
                PASSWORD,
                PASSWORD_HASH
        )).thenReturn(true);

        when(jwtService.generateAccessToken(
                any(CustomUserDetails.class)
        )).thenReturn(ACCESS_TOKEN);

        when(jwtService.getAccessTokenExpirationSeconds())
                .thenReturn(900L);

        when(refreshTokenService.issueToken(USER_ID))
                .thenReturn(issuedRefreshToken);
    }

    @Test
    void shouldLoginAdminSuccessfully() {

        prepareSuccessfulLogin(Role.ADMIN);

        LoginResult result =
                authService.login(validRequest());

        assertNotNull(result);

        assertEquals(
                ACCESS_TOKEN,
                result.response().accessToken()
        );

        assertEquals(
                Role.ADMIN,
                result.response().user().role()
        );

        assertEquals(
                USER_ID,
                result.response().user().id()
        );

        assertNull(
                result.response().user().learnerId()
        );

        assertNull(
                result.response().user().trainerId()
        );

        verifyNoInteractions(
                learnerRepository,
                trainerRepository
        );
    }

    @Test
    void shouldLoginLearnerSuccessfully() {

        prepareSuccessfulLogin(Role.LEARNER);

        Learner learner = mock(Learner.class);

        when(learner.getId())
                .thenReturn(200L);

        when(learnerRepository.findByUser_Id(USER_ID))
                .thenReturn(Optional.of(learner));

        LoginResult result =
                authService.login(validRequest());

        assertEquals(
                Role.LEARNER,
                result.response().user().role()
        );

        assertEquals(
                200L,
                result.response().user().learnerId()
        );

        assertNull(
                result.response().user().trainerId()
        );

        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldLoginTrainerSuccessfully() {

        prepareSuccessfulLogin(Role.TRAINER);

        Trainer trainer = mock(Trainer.class);

        when(trainer.getId())
                .thenReturn(300L);

        when(trainerRepository.findByUser_Id(USER_ID))
                .thenReturn(Optional.of(trainer));

        LoginResult result =
                authService.login(validRequest());

        assertEquals(
                Role.TRAINER,
                result.response().user().role()
        );

        assertEquals(
                300L,
                result.response().user().trainerId()
        );

        assertNull(
                result.response().user().learnerId()
        );

        verifyNoInteractions(learnerRepository);
    }

    @Test
    void shouldSupportEmailLogin() {

        prepareSuccessfulLogin(Role.ADMIN);

        authService.login(
                new LoginRequest(EMAIL, PASSWORD)
        );

        ArgumentCaptor<Authentication> captor =
                ArgumentCaptor.forClass(
                        Authentication.class
                );

        verify(authenticationManager)
                .authenticate(captor.capture());

        assertEquals(
                EMAIL,
                captor.getValue().getPrincipal()
        );

        assertEquals(
                PASSWORD,
                captor.getValue().getCredentials()
        );
    }

    @Test
    void shouldReturnBearerTokenType() {

        prepareSuccessfulLogin(Role.ADMIN);

        LoginResult result =
                authService.login(validRequest());

        assertEquals(
                "Bearer",
                result.response().tokenType()
        );
    }

    @Test
    void shouldReturnAccessTokenExpiration() {

        prepareSuccessfulLogin(Role.ADMIN);

        LoginResult result =
                authService.login(validRequest());

        assertEquals(
                900L,
                result.response().expiresIn()
        );
    }

    @Test
    void shouldReturnIssuedRefreshToken() {

        prepareSuccessfulLogin(Role.ADMIN);

        LoginResult result =
                authService.login(validRequest());

        assertEquals(
                issuedRefreshToken,
                result.refreshToken()
        );

        verify(refreshTokenService)
                .issueToken(USER_ID);
    }

    @Test
    void shouldUpdateLastLoginTime() {

        prepareSuccessfulLogin(Role.ADMIN);

        authService.login(validRequest());

        verify(user)
                .setLastLoginAt(NOW);

        verify(userRepository)
                .saveAndFlush(user);
    }

    @Test
    void shouldLockUserBeforeRecheckingPassword() {

        prepareSuccessfulLogin(Role.ADMIN);

        authService.login(validRequest());

        InOrder order = inOrder(
                authenticationManager,
                userRepository,
                passwordService
        );

        order.verify(authenticationManager)
                .authenticate(any(Authentication.class));

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(passwordService)
                .matches(PASSWORD, PASSWORD_HASH);
    }

    @Test
    void shouldSaveUserBeforeIssuingTokens() {

        prepareSuccessfulLogin(Role.ADMIN);

        authService.login(validRequest());

        InOrder order = inOrder(
                userRepository,
                jwtService,
                refreshTokenService
        );

        order.verify(userRepository)
                .saveAndFlush(user);

        order.verify(jwtService)
                .generateAccessToken(
                        any(CustomUserDetails.class)
                );

        order.verify(refreshTokenService)
                .issueToken(USER_ID);
    }

    @Test
    void shouldGenerateTokenForCorrectUser() {

        prepareSuccessfulLogin(Role.ADMIN);

        authService.login(validRequest());

        ArgumentCaptor<CustomUserDetails> captor =
                ArgumentCaptor.forClass(
                        CustomUserDetails.class
                );

        verify(jwtService)
                .generateAccessToken(captor.capture());

        assertEquals(
                USER_ID,
                captor.getValue().getUserId()
        );

        assertEquals(
                Role.ADMIN,
                captor.getValue().getRole()
        );
    }

    @Test
    void shouldRejectNullLoginRequest() {

        assertThrows(
                NullPointerException.class,
                () -> authService.login(null)
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectNullIdentifier() {

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(
                        new LoginRequest(null, PASSWORD)
                )
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectBlankIdentifier() {

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(
                        new LoginRequest("   ", PASSWORD)
                )
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectNullPassword() {

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(
                        new LoginRequest(USERNAME, null)
                )
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectBlankPassword() {

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(
                        new LoginRequest(USERNAME, "   ")
                )
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectOversizedPassword() {

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(
                        new LoginRequest(
                                USERNAME,
                                "A".repeat(73)
                        )
                )
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectOversizedUnicodePassword() {

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(
                        new LoginRequest(
                                USERNAME,
                                "\u00E9".repeat(37)
                        )
                )
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectPasswordWithNullCharacter() {

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(
                        new LoginRequest(
                                USERNAME,
                                "Attendance\0Password"
                        )
                )
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectMalformedUnicodePassword() {

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(
                        new LoginRequest(
                                USERNAME,
                                "AttendancePassword\uD800"
                        )
                )
        );

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void shouldRejectIncorrectCredentials() {

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenThrow(
                new BadCredentialsException(
                        "Incorrect credentials"
                )
        );

        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> authService.login(validRequest())
                );

        assertEquals(
                "Invalid username or password",
                exception.getMessage()
        );

        verifyNoInteractions(
                userRepository,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectDisabledAccount() {

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenThrow(
                new DisabledException("Account disabled")
        );

        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> authService.login(validRequest())
                );

        assertEquals(
                "Invalid username or password",
                exception.getMessage()
        );

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectUnauthenticatedResult() {

        Authentication authentication =
                UsernamePasswordAuthenticationToken
                        .unauthenticated(USERNAME, PASSWORD);

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenReturn(authentication);

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(validRequest())
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectUnexpectedPrincipalType() {

        Authentication authentication =
                UsernamePasswordAuthenticationToken
                        .authenticated(
                                USERNAME,
                                null,
                                List.of()
                        );

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenReturn(authentication);

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(validRequest())
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRejectDeletedUserAfterAuthentication() {

        prepareSuccessfulLogin(Role.ADMIN);

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(validRequest())
        );

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectUserDeactivatedAfterAuthentication() {

        prepareSuccessfulLogin(Role.ADMIN);

        when(user.isActive())
                .thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(validRequest())
        );

        verify(userRepository, never())
                .saveAndFlush(any(User.class));

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectChangedPasswordAfterAuthentication() {

        prepareSuccessfulLogin(Role.ADMIN);

        when(passwordService.matches(
                PASSWORD,
                PASSWORD_HASH
        )).thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(validRequest())
        );

        verify(userRepository, never())
                .saveAndFlush(any(User.class));

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectLearnerWithoutProfile() {

        prepareSuccessfulLogin(Role.LEARNER);

        when(learnerRepository.findByUser_Id(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(validRequest())
        );

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectTrainerWithoutProfile() {

        prepareSuccessfulLogin(Role.TRAINER);

        when(trainerRepository.findByUser_Id(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(validRequest())
        );

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldUpgradeOutdatedPasswordHash() {

        prepareSuccessfulLogin(Role.ADMIN);

        when(passwordService.needsUpgrade(PASSWORD_HASH))
                .thenReturn(true);

        when(passwordService.encode(PASSWORD))
                .thenReturn("upgraded-password-hash");

        authService.login(validRequest());

        verify(passwordService)
                .validateNewPassword(PASSWORD);

        verify(user)
                .setPasswordHash(
                        "upgraded-password-hash"
                );

        verify(userRepository)
                .saveAndFlush(user);
    }

    @Test
    void shouldNotUpgradeCurrentPasswordHash() {

        prepareSuccessfulLogin(Role.ADMIN);

        when(passwordService.needsUpgrade(PASSWORD_HASH))
                .thenReturn(false);

        authService.login(validRequest());

        verify(passwordService, never())
                .encode(anyString());

        verify(user, never())
                .setPasswordHash(anyString());
    }

    @Test
    void shouldAllowLegacyPasswordWithoutUpgrade() {

        prepareSuccessfulLogin(Role.ADMIN);

        when(passwordService.needsUpgrade(PASSWORD_HASH))
                .thenReturn(true);

        doThrow(
                new BadRequestException(
                        "Password does not satisfy current policy"
                )
        ).when(passwordService)
                .validateNewPassword(PASSWORD);

        LoginResult result =
                authService.login(validRequest());

        assertNotNull(result);

        verify(passwordService, never())
                .encode(anyString());

        verify(user, never())
                .setPasswordHash(anyString());
    }

    @Test
    void shouldNotIssueRefreshTokenWhenJwtGenerationFails() {

        prepareSuccessfulLogin(Role.ADMIN);

        when(jwtService.generateAccessToken(
                any(CustomUserDetails.class)
        )).thenThrow(
                new IllegalStateException(
                        "Token generation failed"
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> authService.login(validRequest())
        );

        verifyNoInteractions(refreshTokenService);
    }

    @Test
    void shouldProtectRefreshTokenInResultToString() {

        prepareSuccessfulLogin(Role.ADMIN);

        LoginResult result =
                authService.login(validRequest());

        assertFalse(
                result.toString()
                        .contains(
                                issuedRefreshToken.rawToken()
                        )
        );
    }
}