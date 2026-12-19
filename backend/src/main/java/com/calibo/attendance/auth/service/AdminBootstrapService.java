
package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.config.AdminBootstrapProperties;

import com.calibo.attendance.common.enums.Role;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AdminBootstrapService {

    private final UserRepository userRepository;

    private final PasswordService passwordService;

    private final AdminBootstrapProperties properties;

    private final EntityManager entityManager;

    public AdminBootstrapService(
            UserRepository userRepository,
            PasswordService passwordService,
            AdminBootstrapProperties properties,
            EntityManager entityManager) {

        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.properties = properties;
        this.entityManager = entityManager;
    }

    @Transactional
    public boolean initializeAdmin() {

        if (!properties.isEnabled()) {
            return false;
        }

        // Serialize initial administrator creation.
        entityManager.createNativeQuery(
                "LOCK TABLE public.users "
                + "IN SHARE ROW EXCLUSIVE MODE")
                .executeUpdate();

        // Never overwrite or recreate an existing admin.
        if (userRepository.countByRole(Role.ADMIN) > 0) {
            return false;
        }

        String username = properties.getUsername()
                .strip()
                .toLowerCase(Locale.ROOT);

        String email = properties.getEmail()
                .strip()
                .toLowerCase(Locale.ROOT);

        String fullName = properties.getFullName()
                .strip();

        String password = properties.getPassword();

        validateConfiguration(
                username,
                email,
                fullName,
                password);

        if (userRepository.existsByUsernameIgnoreCase(
                username)) {

            throw new IllegalStateException(
                    "Bootstrap administrator username already exists");
        }

        if (userRepository.existsByEmailIgnoreCase(
                email)) {

            throw new IllegalStateException(
                    "Bootstrap administrator email already exists");
        }

        String passwordHash =
                passwordService.encode(password);

        User admin = new User(
                username,
                email,
                passwordHash,
                fullName,
                null,
                Role.ADMIN);

        userRepository.saveAndFlush(admin);

        return true;
    }

    private void validateConfiguration(
            String username,
            String email,
            String fullName,
            String password) {

        if (!username.matches(
                "^[A-Za-z0-9_.-]{3,100}$")) {

            throw new IllegalStateException(
                    "Invalid bootstrap administrator username");
        }

        if (email.length() > 255
                || !email.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalStateException(
                    "Invalid bootstrap administrator email");
        }

        if (fullName.isBlank()
                || fullName.length() > 150) {

            throw new IllegalStateException(
                    "Invalid bootstrap administrator full name");
        }

        if (password == null || password.isBlank()) {

            throw new IllegalStateException(
                    "Administrator bootstrap password is required");
        }

        passwordService.validateNewPassword(password);
    }
}
