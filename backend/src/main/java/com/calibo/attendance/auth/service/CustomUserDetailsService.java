package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Optional;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    private static final int MAX_IDENTIFIER_LENGTH = 255;

    private static final String INVALID_CREDENTIALS =
            "Invalid username or password";

    private final UserRepository userRepository;

    public CustomUserDetailsService(
            UserRepository userRepository) {

        this.userRepository = Objects.requireNonNull(
                userRepository,
                "User repository is required"
        );
    }

    /**
     * Loads a user using either username or email.
     */
    @Override
    @Transactional(readOnly = true)
    public CustomUserDetails loadUserByUsername(
            String identifier) {

        String normalizedIdentifier =
                normalizeIdentifier(identifier);

        Optional<User> user;

        if (normalizedIdentifier.contains("@")) {

            user = userRepository.findByEmailIgnoreCase(
                    normalizedIdentifier
            );

        } else {

            user = userRepository.findByUsernameIgnoreCase(
                    normalizedIdentifier
            );
        }

        return user
                .map(CustomUserDetails::new)
                .orElseThrow(
                        () -> new UsernameNotFoundException(
                                INVALID_CREDENTIALS
                        )
                );
    }

    /**
     * Loads an account using its permanent database ID.
     */
    @Transactional(readOnly = true)
    public CustomUserDetails loadUserById(Long userId) {

        if (userId == null || userId <= 0) {

            throw new UsernameNotFoundException(
                    INVALID_CREDENTIALS
            );
        }

        return userRepository.findById(userId)
                .map(CustomUserDetails::new)
                .orElseThrow(
                        () -> new UsernameNotFoundException(
                                INVALID_CREDENTIALS
                        )
                );
    }

    /**
     * Validates and normalizes the login identifier.
     */
    private String normalizeIdentifier(
            String identifier) {

        if (identifier == null
                || identifier.isBlank()
                || identifier.length()
                        > MAX_IDENTIFIER_LENGTH
                || identifier.indexOf('\0') >= 0) {

            throw new UsernameNotFoundException(
                    INVALID_CREDENTIALS
            );
        }

        return identifier.strip();
    }
}