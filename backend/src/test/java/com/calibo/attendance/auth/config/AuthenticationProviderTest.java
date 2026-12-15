package com.calibo.attendance.auth.config;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.CustomUserDetailsService;

import com.calibo.attendance.common.enums.Role;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationProviderTest {

    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;

    private DaoAuthenticationProvider authenticationProvider;

    private AuthenticationManager authenticationManager;

    private static final Long USER_ID = 100L;

    private static final String USERNAME =
            "attendance_user";

    private static final String EMAIL =
            "attendance@example.com";

    private static final String PASSWORD =
            "Attendance@2026";

    @BeforeEach
    void setUp() {

        userRepository =
                mock(UserRepository.class);

        passwordEncoder =
                new BCryptPasswordEncoder(4);

        CustomUserDetailsService userDetailsService =
                new CustomUserDetailsService(
                        userRepository
                );

        AuthenticationProviderConfiguration configuration =
                new AuthenticationProviderConfiguration();

        authenticationProvider =
                configuration.authenticationProvider(
                        userDetailsService,
                        passwordEncoder
                );

        authenticationManager =
                configuration.authenticationManager(
                        authenticationProvider
                );
    }

    private User createUser(
            Role role,
            boolean active) {

        User user = mock(User.class);

        when(user.getId())
                .thenReturn(USER_ID);

        when(user.getUsername())
                .thenReturn(USERNAME);

        when(user.getEmail())
                .thenReturn(EMAIL);

        when(user.getPasswordHash())
                .thenReturn(
                        passwordEncoder.encode(PASSWORD)
                );

        when(user.getRole())
                .thenReturn(role);

        when(user.isActive())
                .thenReturn(active);

        return user;
    }

    private Authentication authenticate(
            String identifier,
            String password) {

        return authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken
                        .unauthenticated(
                                identifier,
                                password
                        )
        );
    }

    @Test
    @DisplayName("Should create authentication provider")
    void shouldCreateAuthenticationProvider() {

        assertNotNull(
                authenticationProvider
        );
    }

    @Test
    @DisplayName("Should create authentication manager")
    void shouldCreateAuthenticationManager() {

        assertNotNull(
                authenticationManager
        );
    }

    @Test
    @DisplayName("Should support username password authentication")
    void shouldSupportUsernamePasswordAuthentication() {

        assertTrue(
                authenticationProvider.supports(
                        UsernamePasswordAuthenticationToken.class
                )
        );
    }

    @Test
    @DisplayName("Should authenticate valid username and password")
    void shouldAuthenticateValidUsername() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        Authentication authentication =
                authenticate(
                        USERNAME,
                        PASSWORD
                );

        assertTrue(
                authentication.isAuthenticated()
        );

        assertInstanceOf(
                CustomUserDetails.class,
                authentication.getPrincipal()
        );
    }

    @Test
    @DisplayName("Should authenticate valid email and password")
    void shouldAuthenticateValidEmail() {

        User user =
                createUser(Role.TRAINER, true);

        when(userRepository
                .findByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(user));

        Authentication authentication =
                authenticate(
                        EMAIL,
                        PASSWORD
                );

        assertTrue(
                authentication.isAuthenticated()
        );
    }

    @Test
    @DisplayName("Should reject incorrect password")
    void shouldRejectIncorrectPassword() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        assertThrows(
                BadCredentialsException.class,
                () -> authenticate(
                        USERNAME,
                        "IncorrectPassword@2026"
                )
        );
    }

    @Test
    @DisplayName("Should reject unknown username")
    void shouldRejectUnknownUsername() {

        when(userRepository.findByUsernameIgnoreCase(
                "unknown_user"
        )).thenReturn(Optional.empty());

        assertThrows(
                BadCredentialsException.class,
                () -> authenticate(
                        "unknown_user",
                        PASSWORD
                )
        );
    }

    @Test
    @DisplayName("Should reject unknown email")
    void shouldRejectUnknownEmail() {

        when(userRepository.findByEmailIgnoreCase(
                "unknown@example.com"
        )).thenReturn(Optional.empty());

        assertThrows(
                BadCredentialsException.class,
                () -> authenticate(
                        "unknown@example.com",
                        PASSWORD
                )
        );
    }

    @Test
    @DisplayName("Should reject inactive user account")
    void shouldRejectInactiveAccount() {

        User user =
                createUser(Role.LEARNER, false);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        assertThrows(
                DisabledException.class,
                () -> authenticate(
                        USERNAME,
                        PASSWORD
                )
        );
    }

    @Test
    @DisplayName("Should reject null password")
    void shouldRejectNullPassword() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        assertThrows(
                BadCredentialsException.class,
                () -> authenticate(
                        USERNAME,
                        null
                )
        );
    }

    @Test
    @DisplayName("Should reject empty password")
    void shouldRejectEmptyPassword() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        assertThrows(
                BadCredentialsException.class,
                () -> authenticate(
                        USERNAME,
                        ""
                )
        );
    }

    @Test
    @DisplayName("Should reject blank password")
    void shouldRejectBlankPassword() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        assertThrows(
                BadCredentialsException.class,
                () -> authenticate(
                        USERNAME,
                        "   "
                )
        );
    }

    @Test
    @DisplayName("Should assign ADMIN authority")
    void shouldAssignAdminAuthority() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        Authentication authentication =
                authenticate(USERNAME, PASSWORD);

        assertEquals(
                List.of("ROLE_ADMIN", "FACTOR_PASSWORD"),
                authentication.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList()
        );
    }

    @Test
    @DisplayName("Should assign TRAINER authority")
    void shouldAssignTrainerAuthority() {

        User user =
                createUser(Role.TRAINER, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        Authentication authentication =
                authenticate(USERNAME, PASSWORD);

        assertEquals(
                List.of("ROLE_TRAINER", "FACTOR_PASSWORD"),
                authentication.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList()
        );
    }

    @Test
    @DisplayName("Should assign LEARNER authority")
    void shouldAssignLearnerAuthority() {

        User user =
                createUser(Role.LEARNER, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        Authentication authentication =
                authenticate(USERNAME, PASSWORD);

        assertEquals(
                List.of("ROLE_LEARNER", "FACTOR_PASSWORD"),
                authentication.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList()
        );
    }

    @Test
    @DisplayName("Should preserve authenticated user identity")
    void shouldPreserveAuthenticatedIdentity() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        Authentication authentication =
                authenticate(USERNAME, PASSWORD);

        CustomUserDetails principal =
                assertInstanceOf(
                        CustomUserDetails.class,
                        authentication.getPrincipal()
                );

        assertEquals(
                USER_ID,
                principal.getUserId()
        );

        assertEquals(
                USERNAME,
                principal.getUsername()
        );

        assertEquals(
                EMAIL,
                principal.getEmail()
        );
    }

    @Test
    @DisplayName("Should erase raw credentials after authentication")
    void shouldEraseRawCredentials() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        Authentication authentication =
                authenticate(USERNAME, PASSWORD);

        assertNull(
                authentication.getCredentials()
        );
    }

    @Test
    @DisplayName("Should erase principal password hash")
    void shouldErasePrincipalPasswordHash() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        Authentication authentication =
                authenticate(USERNAME, PASSWORD);

        CustomUserDetails principal =
                assertInstanceOf(
                        CustomUserDetails.class,
                        authentication.getPrincipal()
                );

        assertNull(
                principal.getPassword()
        );
    }

    @Test
    @DisplayName("Should preserve stored password hash")
    void shouldPreserveStoredPasswordHash() {

        User user =
                createUser(Role.ADMIN, true);

        String originalHash =
                user.getPasswordHash();

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        authenticate(USERNAME, PASSWORD);

        assertEquals(
                originalHash,
                user.getPasswordHash()
        );

        verify(user, never())
                .setPasswordHash(anyString());
    }

    @Test
    @DisplayName("Should hide username not found exception")
    void shouldHideUsernameNotFoundException() {

        when(userRepository.findByUsernameIgnoreCase(
                "unknown_user"
        )).thenReturn(Optional.empty());

        BadCredentialsException exception =
                assertThrows(
                        BadCredentialsException.class,
                        () -> authenticate(
                                "unknown_user",
                                PASSWORD
                        )
                );

        assertFalse(
                exception.getMessage()
                        .contains("unknown_user")
        );

        assertFalse(
                exception.getMessage()
                        .contains(PASSWORD)
        );
    }

    @Test
    @DisplayName("Should return same error for unknown user and wrong password")
    void shouldReturnConsistentCredentialErrors() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        when(userRepository.findByUsernameIgnoreCase(
                "unknown_user"
        )).thenReturn(Optional.empty());

        BadCredentialsException wrongPassword =
                assertThrows(
                        BadCredentialsException.class,
                        () -> authenticate(
                                USERNAME,
                                "WrongPassword@2026"
                        )
                );

        BadCredentialsException unknownUser =
                assertThrows(
                        BadCredentialsException.class,
                        () -> authenticate(
                                "unknown_user",
                                PASSWORD
                        )
                );

        assertEquals(
                wrongPassword.getMessage(),
                unknownUser.getMessage()
        );
    }
}