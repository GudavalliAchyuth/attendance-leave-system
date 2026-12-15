package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {

    private UserRepository userRepository;

    private CustomUserDetailsService userDetailsService;

    private static final Long USER_ID = 100L;

    private static final String USERNAME =
            "attendance_user";

    private static final String EMAIL =
            "attendance@example.com";

    private static final String PASSWORD_HASH =
            "test-password-hash";

    @BeforeEach
    void setUp() {

        userRepository = mock(UserRepository.class);

        userDetailsService =
                new CustomUserDetailsService(
                        userRepository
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
                .thenReturn(PASSWORD_HASH);

        when(user.getRole())
                .thenReturn(role);

        when(user.isActive())
                .thenReturn(active);

        return user;
    }

    @Test
    @DisplayName("Should load user by username")
    void shouldLoadUserByUsername() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        CustomUserDetails details =
                userDetailsService
                        .loadUserByUsername(USERNAME);

        assertEquals(
                USER_ID,
                details.getUserId()
        );

        assertEquals(
                USERNAME,
                details.getUsername()
        );

        assertEquals(
                Role.ADMIN,
                details.getRole()
        );

        verify(userRepository)
                .findByUsernameIgnoreCase(USERNAME);

        verify(userRepository, never())
                .findByEmailIgnoreCase(anyString());
    }

    @Test
    @DisplayName("Should load user by email")
    void shouldLoadUserByEmail() {

        User user =
                createUser(Role.TRAINER, true);

        when(userRepository
                .findByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(user));

        CustomUserDetails details =
                userDetailsService
                        .loadUserByUsername(EMAIL);

        assertEquals(
                USER_ID,
                details.getUserId()
        );

        assertEquals(
                EMAIL,
                details.getEmail()
        );

        assertEquals(
                Role.TRAINER,
                details.getRole()
        );

        verify(userRepository)
                .findByEmailIgnoreCase(EMAIL);

        verify(userRepository, never())
                .findByUsernameIgnoreCase(anyString());
    }

    @Test
    @DisplayName("Should use case-insensitive username lookup")
    void shouldSupportCaseInsensitiveUsername() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository.findByUsernameIgnoreCase(
                anyString()
        )).thenReturn(Optional.of(user));

        CustomUserDetails details =
                userDetailsService.loadUserByUsername(
                        "ATTENDANCE_USER"
                );

        assertEquals(
                USERNAME,
                details.getUsername()
        );

        verify(userRepository)
                .findByUsernameIgnoreCase(
                        argThat(value ->
                                USERNAME.equalsIgnoreCase(value))
                );
    }

    @Test
    @DisplayName("Should use case-insensitive email lookup")
    void shouldSupportCaseInsensitiveEmail() {

        User user =
                createUser(Role.LEARNER, true);

        when(userRepository.findByEmailIgnoreCase(
                anyString()
        )).thenReturn(Optional.of(user));

        CustomUserDetails details =
                userDetailsService.loadUserByUsername(
                        "ATTENDANCE@EXAMPLE.COM"
                );

        assertEquals(
                EMAIL,
                details.getEmail()
        );

        verify(userRepository)
                .findByEmailIgnoreCase(
                        argThat(value ->
                                EMAIL.equalsIgnoreCase(value))
                );
    }

    @Test
    @DisplayName("Should remove surrounding username whitespace")
    void shouldTrimUsername() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        CustomUserDetails details =
                userDetailsService.loadUserByUsername(
                        "  " + USERNAME + "  "
                );

        assertEquals(
                USERNAME,
                details.getUsername()
        );

        verify(userRepository)
                .findByUsernameIgnoreCase(USERNAME);
    }

    @Test
    @DisplayName("Should remove surrounding email whitespace")
    void shouldTrimEmail() {

        User user =
                createUser(Role.TRAINER, true);

        when(userRepository
                .findByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(user));

        CustomUserDetails details =
                userDetailsService.loadUserByUsername(
                        "  " + EMAIL + "  "
                );

        assertEquals(
                EMAIL,
                details.getEmail()
        );

        verify(userRepository)
                .findByEmailIgnoreCase(EMAIL);
    }

    @Test
    @DisplayName("Should reject unknown username")
    void shouldRejectUnknownUsername() {

        when(userRepository.findByUsernameIgnoreCase(
                "unknown_user"
        )).thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadUserByUsername("unknown_user")
        );
    }

    @Test
    @DisplayName("Should reject unknown email")
    void shouldRejectUnknownEmail() {

        when(userRepository.findByEmailIgnoreCase(
                "unknown@example.com"
        )).thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(
                        "unknown@example.com"
                )
        );
    }

    @Test
    @DisplayName("Should reject null identifier")
    void shouldRejectNullIdentifier() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadUserByUsername(null)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject empty identifier")
    void shouldRejectEmptyIdentifier() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadUserByUsername("")
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject blank identifier")
    void shouldRejectBlankIdentifier() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadUserByUsername("   ")
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject oversized identifier")
    void shouldRejectOversizedIdentifier() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(
                        "A".repeat(256)
                )
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject identifier containing null character")
    void shouldRejectNullCharacter() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(
                        "attendance\0user"
                )
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should preserve active account status")
    void shouldPreserveActiveStatus() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        assertTrue(
                userDetailsService
                        .loadUserByUsername(USERNAME)
                        .isEnabled()
        );
    }

    @Test
    @DisplayName("Should preserve inactive account status")
    void shouldPreserveInactiveStatus() {

        User user =
                createUser(Role.LEARNER, false);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        assertFalse(
                userDetailsService
                        .loadUserByUsername(USERNAME)
                        .isEnabled()
        );
    }

    @Test
    @DisplayName("Should load user by database ID")
    void shouldLoadUserById() {

        User user =
                createUser(Role.TRAINER, true);

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        CustomUserDetails details =
                userDetailsService.loadUserById(USER_ID);

        assertEquals(
                USER_ID,
                details.getUserId()
        );

        assertEquals(
                Role.TRAINER,
                details.getRole()
        );

        verify(userRepository).findById(USER_ID);
    }

    @Test
    @DisplayName("Should reject unknown user ID")
    void shouldRejectUnknownUserId() {

        when(userRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserById(999L)
        );
    }

    @Test
    @DisplayName("Should reject null user ID")
    void shouldRejectNullUserId() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserById(null)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject zero user ID")
    void shouldRejectZeroUserId() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserById(0L)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject negative user ID")
    void shouldRejectNegativeUserId() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserById(-1L)
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should return generic error for unknown username")
    void shouldReturnGenericErrorMessage() {

        String identifier = "unknown_sensitive_user";

        when(userRepository
                .findByUsernameIgnoreCase(identifier))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception =
                assertThrows(
                        UsernameNotFoundException.class,
                        () -> userDetailsService
                                .loadUserByUsername(identifier)
                );

        assertEquals(
                "Invalid username or password",
                exception.getMessage()
        );

        assertFalse(
                exception.getMessage()
                        .contains(identifier)
        );
    }

    @Test
    @DisplayName("Should preserve password hash for authentication")
    void shouldPreservePasswordHash() {

        User user =
                createUser(Role.ADMIN, true);

        when(userRepository
                .findByUsernameIgnoreCase(USERNAME))
                .thenReturn(Optional.of(user));

        CustomUserDetails details =
                userDetailsService
                        .loadUserByUsername(USERNAME);

        assertEquals(
                PASSWORD_HASH,
                details.getPassword()
        );
    }
}