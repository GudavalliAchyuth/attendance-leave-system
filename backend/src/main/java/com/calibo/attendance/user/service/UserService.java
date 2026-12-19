
package com.calibo.attendance.user.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.service.TokenRevocationService;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.BusinessRuleException;
import com.calibo.attendance.common.exception.DuplicateResourceException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.user.dto.UpdateUserRequest;
import com.calibo.attendance.user.dto.UpdateAccountStatusRequest;
import com.calibo.attendance.user.dto.UserResponse;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.mapper.UserMapper;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final AuthorizationService authorizationService;
    private final TokenRevocationService tokenRevocationService;

    public UserService(
            UserRepository userRepository,
            UserMapper userMapper,
            AuthorizationService authorizationService,
            TokenRevocationService tokenRevocationService) {

        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.authorizationService = authorizationService;
        this.tokenRevocationService = tokenRevocationService;
    }

    public Page<UserResponse> getUsers(
            String keyword,
            Role role,
            Boolean active,
            int page,
            int size) {

        authorizationService.requirePermission(
                Permission.USER_READ
        );

        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException(
                    "Invalid pagination parameters"
            );
        }

        String search = keyword == null
                ? ""
                : keyword.strip();

        if (search.length() > 255) {
            throw new BadRequestException(
                    "Search keyword is too long"
            );
        }

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by("fullName").ascending()
                        .and(Sort.by("id").ascending())
        );

        return userRepository.searchUsers(
                search,
                role,
                active,
                pageable
        ).map(userMapper::toResponse);
    }

    public UserResponse getUser(Long userId) {

        authorizationService.requirePermission(
                Permission.USER_READ
        );

        return userMapper.toResponse(
                findUser(userId)
        );
    }

    @Transactional
    public UserResponse updateUser(
            Long userId,
            UpdateUserRequest request) {

        authorizationService.requirePermission(
                Permission.USER_UPDATE
        );

        User user = findUserForUpdate(userId);

        requireManageableAccount(user);

        String username = request.username()
                .strip()
                .toLowerCase(Locale.ROOT);

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        if (userRepository
                .existsByUsernameIgnoreCaseAndIdNot(
                        username,
                        userId)) {

            throw new DuplicateResourceException(
                    "Username already exists"
            );
        }

        if (userRepository
                .existsByEmailIgnoreCaseAndIdNot(
                        email,
                        userId)) {

            throw new DuplicateResourceException(
                    "Email already exists"
            );
        }

        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(request.fullName().strip());
        user.setPhone(normalizeOptional(request.phone()));

        return userMapper.toResponse(
                userRepository.saveAndFlush(user)
        );
    }

    @Transactional
    public UserResponse updateAccountStatus(
            Long userId,
            UpdateAccountStatusRequest request) {

        authorizationService.requirePermission(
                Permission.USER_MANAGE_STATUS
        );

        User user = findUserForUpdate(userId);

        requireManageableAccount(user);

        if (request.active() == null) {

            throw new BadRequestException(
                    "Account status is required"
            );
        }

        boolean active = request.active();

        user.setActive(active);

        User savedUser =
                userRepository.saveAndFlush(user);

        UserResponse response =
                userMapper.toResponse(savedUser);

        if (!active) {

            tokenRevocationService
                    .revokeAllUserTokens(userId);
        }

        return response;
    }

    private User findUser(Long userId) {

        validateUserId(userId);

        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User account not found"
                        )
                );
    }

    private User findUserForUpdate(Long userId) {

        validateUserId(userId);

        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User account not found"
                        )
                );
    }

    private void validateUserId(Long userId) {

        if (userId == null || userId <= 0) {

            throw new BadRequestException(
                    "Invalid user ID"
            );
        }
    }

    private void requireManageableAccount(User user) {

        if (user.getRole() == Role.ADMIN) {

            throw new BusinessRuleException(
                    "Administrator accounts cannot be modified "
                    + "through general user management"
            );
        }
    }

    private String normalizeOptional(String value) {

        return value == null || value.isBlank()
                ? null
                : value.strip();
    }
}
