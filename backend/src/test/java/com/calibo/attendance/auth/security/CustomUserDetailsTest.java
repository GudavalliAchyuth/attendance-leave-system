package com.calibo.attendance.auth.security;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsTest {

    private static final Long USER_ID = 100L;

    private static final String USERNAME =
            "attendance_user";

    private static final String EMAIL =
            "attendance@example.com";

    private static final String PASSWORD_HASH =
            "test-password-hash";

    /**
     * Creates a mock persisted user for unit testing.
     */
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
    @DisplayName("Should implement Spring Security UserDetails")
    void shouldImplementUserDetails() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertInstanceOf(
                UserDetails.class,
                details
        );
    }

    @Test
    @DisplayName("Should implement CredentialsContainer")
    void shouldImplementCredentialsContainer() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertInstanceOf(
                CredentialsContainer.class,
                details
        );
    }

    @Test
    @DisplayName("Should return the correct user ID")
    void shouldReturnCorrectUserId() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertEquals(
                USER_ID,
                details.getUserId()
        );
    }

    @Test
    @DisplayName("Should return the correct username")
    void shouldReturnCorrectUsername() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertEquals(
                USERNAME,
                details.getUsername()
        );
    }

    @Test
    @DisplayName("Should return the correct email")
    void shouldReturnCorrectEmail() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertEquals(
                EMAIL,
                details.getEmail()
        );
    }

    @Test
    @DisplayName("Should return the stored password hash")
    void shouldReturnPasswordHash() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertEquals(
                PASSWORD_HASH,
                details.getPassword()
        );
    }

    @Test
    @DisplayName("Should return the correct role")
    void shouldReturnCorrectRole() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.TRAINER, true)
                );

        assertEquals(
                Role.TRAINER,
                details.getRole()
        );
    }

    @Test
    @DisplayName("Should assign ROLE_ADMIN authority")
    void shouldAssignAdminAuthority() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertEquals(
                List.of("ROLE_ADMIN"),
                details.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList()
        );
    }

    @Test
    @DisplayName("Should assign ROLE_TRAINER authority")
    void shouldAssignTrainerAuthority() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.TRAINER, true)
                );

        assertEquals(
                List.of("ROLE_TRAINER"),
                details.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList()
        );
    }

    @Test
    @DisplayName("Should assign ROLE_LEARNER authority")
    void shouldAssignLearnerAuthority() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.LEARNER, true)
                );

        assertEquals(
                List.of("ROLE_LEARNER"),
                details.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList()
        );
    }

    @Test
    @DisplayName("Should enable active user accounts")
    void shouldEnableActiveAccount() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertTrue(
                details.isEnabled()
        );
    }

    @Test
    @DisplayName("Should disable inactive user accounts")
    void shouldDisableInactiveAccount() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.LEARNER, false)
                );

        assertFalse(
                details.isEnabled()
        );
    }

    @Test
    @DisplayName("Should report account as non-expired")
    void shouldReportAccountNonExpired() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertTrue(
                details.isAccountNonExpired()
        );
    }

    @Test
    @DisplayName("Should report account as non-locked")
    void shouldReportAccountNonLocked() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertTrue(
                details.isAccountNonLocked()
        );
    }

    @Test
    @DisplayName("Should report credentials as non-expired")
    void shouldReportCredentialsNonExpired() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertTrue(
                details.isCredentialsNonExpired()
        );
    }

    @Test
    @DisplayName("Should erase password credentials")
    void shouldEraseCredentials() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertNotNull(
                details.getPassword()
        );

        details.eraseCredentials();

        assertNull(
                details.getPassword()
        );
    }

    @Test
    @DisplayName("Should preserve identity after erasing credentials")
    void shouldPreserveIdentityAfterErasingCredentials() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.TRAINER, true)
                );

        details.eraseCredentials();

        assertAll(

                () -> assertNull(
                        details.getPassword()
                ),

                () -> assertEquals(
                        USER_ID,
                        details.getUserId()
                ),

                () -> assertEquals(
                        USERNAME,
                        details.getUsername()
                ),

                () -> assertEquals(
                        EMAIL,
                        details.getEmail()
                ),

                () -> assertEquals(
                        Role.TRAINER,
                        details.getRole()
                ),

                () -> assertTrue(
                        details.isEnabled()
                )
        );
    }

    @Test
    @DisplayName("Should preserve authorities after erasing credentials")
    void shouldPreserveAuthoritiesAfterErasingCredentials() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.LEARNER, true)
                );

        details.eraseCredentials();

        assertEquals(
                List.of("ROLE_LEARNER"),
                details.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList()
        );
    }

    @Test
    @DisplayName("Should allow repeated credential removal")
    void shouldAllowRepeatedCredentialRemoval() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        details.eraseCredentials();

        assertDoesNotThrow(
                details::eraseCredentials
        );

        assertNull(
                details.getPassword()
        );
    }

    @Test
    @DisplayName("Should not modify the original user password")
    void shouldNotModifyOriginalUserPassword() {

        User user =
                createUser(Role.ADMIN, true);

        CustomUserDetails details =
                new CustomUserDetails(user);

        details.eraseCredentials();

        verify(
                user,
                never()
        ).setPasswordHash(any());

        assertEquals(
                PASSWORD_HASH,
                user.getPasswordHash()
        );
    }

    @Test
    @DisplayName("Should protect password hash in toString")
    void shouldProtectPasswordHashInToString() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertFalse(
                details.toString()
                        .contains(PASSWORD_HASH)
        );
    }

    @Test
    @DisplayName("Should expose immutable authorities")
    void shouldExposeImmutableAuthorities() {

        CustomUserDetails details =
                new CustomUserDetails(
                        createUser(Role.ADMIN, true)
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> details.getAuthorities().clear()
        );
    }

    @Test
    @DisplayName("Should reject null user")
    void shouldRejectNullUser() {

        assertThrows(
                RuntimeException.class,
                () -> new CustomUserDetails(null)
        );
    }

    @Test
    @DisplayName("Should reject user without persisted ID")
    void shouldRejectUserWithoutId() {

        User user =
                createUser(Role.ADMIN, true);

        when(user.getId())
                .thenReturn(null);

        assertThrows(
                RuntimeException.class,
                () -> new CustomUserDetails(user)
        );
    }

    @Test
    @DisplayName("Should reject user without username")
    void shouldRejectUserWithoutUsername() {

        User user =
                createUser(Role.ADMIN, true);

        when(user.getUsername())
                .thenReturn(null);

        assertThrows(
                RuntimeException.class,
                () -> new CustomUserDetails(user)
        );
    }

    @Test
    @DisplayName("Should reject user without email")
    void shouldRejectUserWithoutEmail() {

        User user =
                createUser(Role.ADMIN, true);

        when(user.getEmail())
                .thenReturn(null);

        assertThrows(
                RuntimeException.class,
                () -> new CustomUserDetails(user)
        );
    }

    @Test
    @DisplayName("Should reject user without password hash")
    void shouldRejectUserWithoutPasswordHash() {

        User user =
                createUser(Role.ADMIN, true);

        when(user.getPasswordHash())
                .thenReturn(null);

        assertThrows(
                RuntimeException.class,
                () -> new CustomUserDetails(user)
        );
    }

    @Test
    @DisplayName("Should reject user without role")
    void shouldRejectUserWithoutRole() {

        User user =
                createUser(Role.ADMIN, true);

        when(user.getRole())
                .thenReturn(null);

        assertThrows(
                RuntimeException.class,
                () -> new CustomUserDetails(user)
        );
    }
}