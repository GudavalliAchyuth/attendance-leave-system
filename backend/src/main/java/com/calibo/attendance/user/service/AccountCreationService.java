
package com.calibo.attendance.user.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.BusinessRuleException;
import com.calibo.attendance.common.exception.DuplicateResourceException;
import com.calibo.attendance.user.dto.CreateUserRequest;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.util.Locale;

@Service
public class AccountCreationService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final AuthorizationService authorizationService;

    public AccountCreationService(
            UserRepository userRepository,
            PasswordService passwordService,
            AuthorizationService authorizationService) {

        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.authorizationService = authorizationService;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public User createAccount(
            CreateUserRequest request,
            Role role) {

        authorizationService.requirePermission(
                Permission.USER_CREATE
        );

        if (role != Role.TRAINER
                && role != Role.LEARNER) {

            throw new BusinessRuleException(
                    "Unsupported account role"
            );
        }

        String username = request.username()
                .strip()
                .toLowerCase(Locale.ROOT);

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        if (userRepository
                .existsByUsernameIgnoreCase(username)) {

            throw new DuplicateResourceException(
                    "Username already exists"
            );
        }

        if (userRepository
                .existsByEmailIgnoreCase(email)) {

            throw new DuplicateResourceException(
                    "Email already exists"
            );
        }

        String phone = request.phone();

        User user = new User(
                username,
                email,
                passwordService.encode(request.password()),
                request.fullName().strip(),
                phone == null || phone.isBlank()
                        ? null
                        : phone.strip(),
                role
        );

        return userRepository.saveAndFlush(user);
    }
}
