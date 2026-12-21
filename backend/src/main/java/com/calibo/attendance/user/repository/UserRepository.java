package com.calibo.attendance.user.repository;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository
        extends JpaRepository<User, Long> {

    // Find user by username

    Optional<User> findByUsernameIgnoreCase(
            String username
    );

    // Find user by email

    Optional<User> findByEmailIgnoreCase(
            String email
    );

    // Find active user by username

    Optional<User> findByUsernameIgnoreCaseAndActiveTrue(
            String username
    );

    // Find active user by email

    Optional<User> findByEmailIgnoreCaseAndActiveTrue(
            String email
    );

    // Check whether username already exists

    boolean existsByUsernameIgnoreCase(
            String username
    );

    // Check whether email already exists

    boolean existsByEmailIgnoreCase(
            String email
    );

    // Check duplicate username during profile update

    boolean existsByUsernameIgnoreCaseAndIdNot(
            String username,
            Long id
    );

    // Check duplicate email during profile update

    boolean existsByEmailIgnoreCaseAndIdNot(
            String email,
            Long id
    );

    // Retrieve users by role

    Page<User> findByRole(
            Role role,
            Pageable pageable
    );

    // Retrieve users by account status

    Page<User> findByActive(
            boolean active,
            Pageable pageable
    );

    // Retrieve users by role and account status

    Page<User> findByRoleAndActive(
            Role role,
            boolean active,
            Pageable pageable
    );

    // Count users by role

    long countByRole(
            Role role
    );

    // Count users by account status

    long countByActive(
            boolean active
    );

    // Count users by role and account status

    long countByRoleAndActive(
            Role role,
            boolean active
    );

    // Search users with optional filters

    @Query("""
            SELECT u
            FROM User u
            WHERE (:role IS NULL OR u.role = :role)
              AND (:active IS NULL OR u.active = :active)
              AND (
                    :keyword = ''
                    OR LOCATE(
                        LOWER(:keyword),
                        LOWER(u.fullName)
                    ) > 0
                    OR LOCATE(
                        LOWER(:keyword),
                        LOWER(u.username)
                    ) > 0
                    OR LOCATE(
                        LOWER(:keyword),
                        LOWER(u.email)
                    ) > 0
              )
            """)
    Page<User> searchUsers(
            @Param("keyword") String keyword,
            @Param("role") Role role,
            @Param("active") Boolean active,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> lockByEmail(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where lower(u.username) = lower(:name)")
    Optional<User> lockByUsername(@Param("name") String name);

    // Lock user record during sensitive updates

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT u
            FROM User u
            WHERE u.id = :id
            """)
    Optional<User> findByIdForUpdate(
            @Param("id") Long id
    );
}
