package com.calibo.attendance.integration;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class UserRepositoryIntegrationTest
        extends RepositoryTestSupport {

    @Autowired
    private UserRepository repository;

    @Test
    void findUserByUsernameIgnoringCase() {
        User user = createUser(Role.LEARNER);

        assertEquals(
                user.getId(),
                repository.findByUsernameIgnoreCase(
                        user.getUsername().toUpperCase(Locale.ROOT)
                ).orElseThrow().getId()
        );
    }

    @Test
    void findUserByEmailIgnoringCase() {
        User user = createUser(Role.TRAINER);

        assertEquals(
                user.getId(),
                repository.findByEmailIgnoreCase(
                        user.getEmail().toUpperCase(Locale.ROOT)
                ).orElseThrow().getId()
        );
    }

    @Test
    void detectDuplicateUsernameAndEmail() {
        User user = createUser(Role.LEARNER);

        assertTrue(repository.existsByUsernameIgnoreCase(
                user.getUsername()
        ));

        assertTrue(repository.existsByEmailIgnoreCase(
                user.getEmail()
        ));
    }

    @Test
    void excludeCurrentUserFromDuplicateCheck() {
        User user = createUser(Role.LEARNER);
        User another = createUser(Role.LEARNER);

        assertFalse(
                repository.existsByUsernameIgnoreCaseAndIdNot(
                        user.getUsername(), user.getId()
                )
        );

        assertTrue(
                repository.existsByEmailIgnoreCaseAndIdNot(
                        user.getEmail(), another.getId()
                )
        );
    }

    @Test
    void inactiveUserCannotBeFoundByActiveQueries() {
        User user = createUser(Role.LEARNER);

        user.setActive(false);
        flushAndClear();

        assertTrue(
                repository.findByUsernameIgnoreCaseAndActiveTrue(
                        user.getUsername()
                ).isEmpty()
        );

        assertTrue(
                repository.findByEmailIgnoreCaseAndActiveTrue(
                        user.getEmail()
                ).isEmpty()
        );
    }

    @Test
    void retrieveUsersByRoleWithPagination() {
        createUser(Role.LEARNER);
        createUser(Role.LEARNER);
        createUser(Role.TRAINER);

        var page = repository.findByRole(
                Role.LEARNER,
                PageRequest.of(0, 1)
        );

        assertEquals(2, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        assertEquals(2, page.getTotalPages());
    }

    @Test
    void countUsersByRoleAndStatus() {
        createUser(Role.LEARNER);

        User inactive = createUser(Role.LEARNER);
        inactive.setActive(false);

        createUser(Role.TRAINER);
        flushAndClear();

        assertEquals(2, repository.countByRole(Role.LEARNER));

        assertEquals(
                1,
                repository.countByRoleAndActive(
                        Role.LEARNER, true
                )
        );

        assertEquals(1, repository.countByActive(false));
    }

    @Test
    void searchUsersWithOptionalFilters() {
        User user = createUser(Role.LEARNER);

        var result = repository.searchUsers(
                user.getUsername(),
                Role.LEARNER,
                true,
                PageRequest.of(0, 10)
        );

        assertEquals(1, result.getTotalElements());
        assertEquals(
                user.getId(),
                result.getContent().getFirst().getId()
        );
    }

    @Test
    void searchTreatsWildcardCharactersLiterally() {
        createUser(Role.LEARNER);

        var result = repository.searchUsers(
                "%",
                null,
                null,
                PageRequest.of(0, 10)
        );

        assertEquals(0, result.getTotalElements());
    }

    @Test
    void retrieveUserWithWriteLock() {
        User user = createAdmin();

        flushAndClear();

        User locked = repository.findByIdForUpdate(
                user.getId()
        ).orElseThrow();

        assertEquals(user.getId(), locked.getId());
    }
}