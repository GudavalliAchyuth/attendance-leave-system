package com.calibo.attendance.auth.security;

import com.calibo.attendance.auth.service.CustomUserDetailsService;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomJwtAuthenticationConverterTest {

    private static final Long USER_ID = 100L;

    private static final Instant NOW =
            Instant.parse("2026-12-15T10:00:00Z");

    private CustomUserDetailsService userDetailsService;

    private CustomJwtAuthenticationConverter converter;

    @BeforeEach
    void setUp() {

        userDetailsService =
                mock(CustomUserDetailsService.class);

        converter =
                new CustomJwtAuthenticationConverter(
                        userDetailsService
                );
    }

    private Jwt createJwt(String subject, String role) {

        return createJwt(subject, role, 0L);
    }

    private Jwt createJwt(String subject, String role, Object version) {
        Jwt.Builder builder = Jwt.withTokenValue("test-jwt")
                .header("alg", "HS256")
                .issuedAt(NOW)
                .expiresAt(NOW.plusSeconds(900));

        if (subject != null) {
            builder.subject(subject);
        }

        if (role != null) {
            builder.claim("role", role);
        }

        if (version != null) {
            builder.claim("security_version", version);
        }
        return builder.build();
    }

    private CustomUserDetails prepareUser(
            Role role,
            boolean active) {

        User user = mock(User.class);

        when(user.getId()).thenReturn(USER_ID);

        when(user.getUsername())
                .thenReturn("attendance_user");

        when(user.getEmail())
                .thenReturn("attendance@example.com");

        when(user.getPasswordHash())
                .thenReturn("test-password-hash");

        when(user.getRole()).thenReturn(role);

        when(user.isActive()).thenReturn(active);

        CustomUserDetails details =
                new CustomUserDetails(user);

        when(userDetailsService.loadUserById(USER_ID))
                .thenReturn(details);

        return details;
    }

    private void assertInvalidToken(Jwt jwt) {

        OAuth2AuthenticationException exception =
                assertThrows(
                        OAuth2AuthenticationException.class,
                        () -> converter.convert(jwt)
                );

        assertEquals(
                "invalid_token",
                exception.getError().getErrorCode()
        );

        assertEquals(
                "Invalid or expired access token",
                exception.getError().getDescription()
        );
    }

    @Test
    void shouldConvertValidJwt() {

        prepareUser(Role.ADMIN, true);

        var authentication = converter.convert(
                createJwt("100", "ADMIN")
        );

        assertNotNull(authentication);

        assertInstanceOf(
                JwtAuthenticationToken.class,
                authentication
        );
    }

    @Test
    void shouldReturnAuthenticatedToken() {

        prepareUser(Role.ADMIN, true);

        var authentication = converter.convert(
                createJwt("100", "ADMIN")
        );

        assertTrue(authentication.isAuthenticated());
    }

    @Test
    void shouldUseUserIdAsAuthenticationName() {

        prepareUser(Role.ADMIN, true);

        var authentication = converter.convert(
                createJwt("100", "ADMIN")
        );

        assertEquals("100", authentication.getName());
    }

    @Test
    void shouldPreserveOriginalJwt() {

        prepareUser(Role.ADMIN, true);

        Jwt jwt = createJwt("100", "ADMIN");

        JwtAuthenticationToken authentication =
                (JwtAuthenticationToken) converter.convert(jwt);

        assertSame(jwt, authentication.getToken());
    }

    @Test
    void shouldLoadCurrentUserDetails() {

        prepareUser(Role.ADMIN, true);

        converter.convert(createJwt("100", "ADMIN"));

        verify(userDetailsService)
                .loadUserById(USER_ID);
    }

    @Test
    void shouldAssignAdminAuthority() {

        prepareUser(Role.ADMIN, true);

        var authentication = converter.convert(
                createJwt("100", "ADMIN")
        );

        assertEquals(1, authentication.getAuthorities().size());

        assertEquals(
                "ROLE_ADMIN",
                authentication.getAuthorities()
                        .iterator().next().getAuthority()
        );
    }

    @Test
    void shouldAssignTrainerAuthority() {

        prepareUser(Role.TRAINER, true);

        var authentication = converter.convert(
                createJwt("100", "TRAINER")
        );

        assertEquals(
                "ROLE_TRAINER",
                authentication.getAuthorities()
                        .iterator().next().getAuthority()
        );
    }

    @Test
    void shouldAssignLearnerAuthority() {

        prepareUser(Role.LEARNER, true);

        var authentication = converter.convert(
                createJwt("100", "LEARNER")
        );

        assertEquals(
                "ROLE_LEARNER",
                authentication.getAuthorities()
                        .iterator().next().getAuthority()
        );
    }

    @Test
    void shouldRejectMissingSubject() {

        assertInvalidToken(createJwt(null, "ADMIN"));

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldRejectNonNumericSubject() {

        assertInvalidToken(
                createJwt("invalid-user", "ADMIN")
        );

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldRejectZeroUserId() {

        assertInvalidToken(createJwt("0", "ADMIN"));

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldRejectNegativeUserId() {

        assertInvalidToken(createJwt("-100", "ADMIN"));

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldRejectOverflowingUserId() {

        assertInvalidToken(
                createJwt("999999999999999999999", "ADMIN")
        );

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldRejectDeletedUser() {

        when(userDetailsService.loadUserById(USER_ID))
                .thenThrow(
                        new UsernameNotFoundException(
                                "User not found"
                        )
                );

        assertInvalidToken(createJwt("100", "ADMIN"));
    }

    @Test
    void shouldRejectInactiveUser() {

        prepareUser(Role.ADMIN, false);

        assertInvalidToken(createJwt("100", "ADMIN"));
    }

    @Test
    void shouldRejectRoleMismatch() {

        prepareUser(Role.LEARNER, true);

        assertInvalidToken(createJwt("100", "ADMIN"));
    }

    @Test
    void shouldRejectMissingRole() {

        prepareUser(Role.ADMIN, true);

        assertInvalidToken(createJwt("100", null));
    }

    @Test
    void shouldRejectUnknownRole() {

        prepareUser(Role.ADMIN, true);

        assertInvalidToken(
                createJwt("100", "SUPER_ADMIN")
        );
    }

    @Test
    void shouldRejectIncorrectRoleCase() {

        prepareUser(Role.ADMIN, true);

        assertInvalidToken(createJwt("100", "admin"));
    }

    @Test
    void shouldEraseCredentialsAfterSuccessfulConversion() {

        CustomUserDetails details =
                prepareUser(Role.ADMIN, true);

        converter.convert(createJwt("100", "ADMIN"));

        assertNull(details.getPassword());
    }

    @Test
    void shouldEraseCredentialsForInactiveUser() {

        CustomUserDetails details =
                prepareUser(Role.ADMIN, false);

        assertInvalidToken(createJwt("100", "ADMIN"));

        assertNull(details.getPassword());
    }

    @Test
    void shouldEraseCredentialsAfterRoleMismatch() {

        CustomUserDetails details =
                prepareUser(Role.LEARNER, true);

        assertInvalidToken(createJwt("100", "ADMIN"));

        assertNull(details.getPassword());
    }

    @Test
    void shouldRejectNullJwt() {

        assertInvalidToken(null);

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldRejectMissingSecurityVersion() {
        prepareUser(Role.ADMIN, true);
        assertInvalidToken(createJwt("100", "ADMIN", null));
    }

    @Test
    void shouldRejectMismatchedSecurityVersion() {
        CustomUserDetails details = prepareUser(Role.ADMIN, true);
        assertInvalidToken(createJwt("100", "ADMIN", 1L));
        assertNull(details.getPassword());
    }

    @Test
    void shouldRejectMalformedSecurityVersions() {
        for (Object version : new Object[]{"0", -1L, 0.5, true}) {
            prepareUser(Role.ADMIN, true);
            assertInvalidToken(createJwt("100", "ADMIN", version));
        }
    }

}
