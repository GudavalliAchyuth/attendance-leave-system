package com.calibo.attendance.mapper;

import com.calibo.attendance.auth.mapper.AuthMapper;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.mapper.UserMapper;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.mapper.TrainerMapper;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.enums.BatchStatus;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CoreMapperTest {

    private final UserMapper userMapper =
            new UserMapper();

    private final AuthMapper authMapper =
            new AuthMapper();

    private final LearnerMapper learnerMapper =
            new LearnerMapper(userMapper);

    private final TrainerMapper trainerMapper =
            new TrainerMapper(userMapper);

    private final BatchMapper batchMapper =
            new BatchMapper();

    private static final LocalDate START =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END =
            LocalDate.of(2027, 3, 31);

    private User createUser(Role role) {

        return new User(
                "test_user",
                "test@example.com",
                "dummy-password-hash",
                "Test User",
                "+919876543210",
                role
        );
    }

    private Learner createLearner() {

        return new Learner(
                createUser(Role.LEARNER),
                "LRN001",
                "Test Institution",
                START
        );
    }

    private Trainer createTrainer() {

        return new Trainer(
                createUser(Role.TRAINER),
                "TRN001",
                "Java",
                START
        );
    }

    private Batch createBatch() {

        return new Batch(
                "BATCH001",
                "Java Batch",
                "Java Full Stack",
                START,
                END,
                new Short[]{1, 2, 3, 4, 5},
                createUser(Role.ADMIN)
        );
    }

    @Test
    void mapsUserIdentity() {

        var response = userMapper.toResponse(
                createUser(Role.ADMIN)
        );

        assertEquals("test_user", response.username());
        assertEquals("test@example.com", response.email());
        assertEquals("Test User", response.fullName());
    }

    @Test
    void mapsUserRole() {

        var response = userMapper.toResponse(
                createUser(Role.TRAINER)
        );

        assertEquals(Role.TRAINER, response.role());
    }

    @Test
    void mapsActiveUser() {

        var response = userMapper.toResponse(
                createUser(Role.LEARNER)
        );

        assertTrue(response.active());
    }

    @Test
    void mapsInactiveUser() {

        User user = createUser(Role.LEARNER);

        user.setActive(false);

        assertFalse(
                userMapper.toResponse(user).active()
        );
    }

    @Test
    void mapsUserPhone() {

        var response = userMapper.toResponse(
                createUser(Role.ADMIN)
        );

        assertEquals(
                "+919876543210",
                response.phone()
        );
    }

    @Test
    void rejectsNullUser() {

        assertThrows(
                NullPointerException.class,
                () -> userMapper.toResponse(null)
        );
    }

    @Test
    void mapsAuthenticatedLearner() {

        var response = authMapper.toAuthenticatedUser(
                createUser(Role.LEARNER),
                10L,
                null
        );

        assertEquals(Role.LEARNER, response.role());
        assertEquals(10L, response.learnerId());
        assertNull(response.trainerId());
    }

    @Test
    void mapsAuthenticatedTrainer() {

        var response = authMapper.toAuthenticatedUser(
                createUser(Role.TRAINER),
                null,
                20L
        );

        assertEquals(Role.TRAINER, response.role());
        assertEquals(20L, response.trainerId());
        assertNull(response.learnerId());
    }

    @Test
    void mapsAuthenticatedAdmin() {

        var response = authMapper.toAuthenticatedUser(
                createUser(Role.ADMIN),
                null,
                null
        );

        assertEquals(Role.ADMIN, response.role());
        assertNull(response.learnerId());
        assertNull(response.trainerId());
    }

    @Test
    void mapsLoginResponse() {

        var user = authMapper.toAuthenticatedUser(
                createUser(Role.ADMIN),
                null,
                null
        );

        var response = authMapper.toLoginResponse(
                "test-access-token",
                900,
                user
        );

        assertEquals(
                "test-access-token",
                response.accessToken()
        );

        assertEquals("Bearer", response.tokenType());
        assertEquals(900L, response.expiresIn());
        assertEquals(user, response.user());
    }

    @Test
    void mapsTokenResponse() {

        var response = authMapper.toTokenResponse(
                "new-access-token",
                900
        );

        assertEquals(
                "new-access-token",
                response.accessToken()
        );

        assertEquals("Bearer", response.tokenType());
        assertEquals(900L, response.expiresIn());
    }

    @Test
    void rejectsNullAccessToken() {

        assertThrows(
                NullPointerException.class,
                () -> authMapper.toTokenResponse(null, 900)
        );
    }

    @Test
    void mapsLearnerDetails() {

        var response = learnerMapper.toResponse(
                createLearner(),
                null
        );

        assertEquals("LRN001", response.learnerCode());

        assertEquals(
                "Test Institution",
                response.institution()
        );

        assertEquals(START, response.enrollmentDate());

        assertEquals(
                Role.LEARNER,
                response.user().role()
        );
    }

    @Test
    void mapsLearnerCurrentBatch() {

        var response = learnerMapper.toResponse(
                createLearner(),
                createBatch()
        );

        assertEquals(
                "BATCH001",
                response.currentBatchCode()
        );

        assertEquals(
                "Java Batch",
                response.currentBatchName()
        );
    }

    @Test
    void mapsLearnerWithoutBatch() {

        var response = learnerMapper.toResponse(
                createLearner(),
                null
        );

        assertNull(response.currentBatchId());
        assertNull(response.currentBatchCode());
        assertNull(response.currentBatchName());
    }

    @Test
    void mapsLearnerSummary() {

        var response = learnerMapper.toSummary(
                createLearner()
        );

        assertEquals("LRN001", response.learnerCode());
        assertEquals("Test User", response.fullName());
        assertTrue(response.active());
    }

    @Test
    void mapsTrainerDetails() {

        var response = trainerMapper.toResponse(
                createTrainer(),
                List.of(1L, 2L)
        );

        assertEquals("TRN001", response.trainerCode());
        assertEquals("Java", response.specialization());
        assertEquals(START, response.joiningDate());

        assertEquals(
                List.of(1L, 2L),
                response.currentBatchIds()
        );
    }

    @Test
    void mapsTrainerWithoutBatches() {

        var response = trainerMapper.toResponse(
                createTrainer(),
                null
        );

        assertTrue(response.currentBatchIds().isEmpty());
    }

    @Test
    void trainerBatchListIsDefensivelyCopied() {

        List<Long> batchIds =
                new ArrayList<>(List.of(1L, 2L));

        var response = trainerMapper.toResponse(
                createTrainer(),
                batchIds
        );

        batchIds.add(3L);

        assertEquals(
                List.of(1L, 2L),
                response.currentBatchIds()
        );
    }

    @Test
    void mapsTrainerSummary() {

        var response = trainerMapper.toSummary(
                createTrainer()
        );

        assertEquals("TRN001", response.trainerCode());
        assertEquals("Java", response.specialization());
        assertTrue(response.active());
    }

    @Test
    void mapsBatchDetails() {

        var response = batchMapper.toResponse(
                createBatch(),
                25,
                2,
                List.of()
        );

        assertEquals("BATCH001", response.batchCode());
        assertEquals("Java Batch", response.batchName());
        assertEquals(START, response.startDate());
        assertEquals(END, response.endDate());
        assertEquals(BatchStatus.ACTIVE, response.status());
        assertEquals(25L, response.activeLearnerCount());
        assertEquals(2L, response.activeTrainerCount());
    }

    @Test
    void mapsBatchSummary() {

        var response = batchMapper.toSummary(
                createBatch()
        );

        assertEquals("BATCH001", response.batchCode());

        assertEquals(
                "Java Full Stack",
                response.courseName()
        );
    }

    @Test
    void convertsWorkingDaysToList() {

        assertEquals(
                List.of(1, 2, 3, 4, 5),
                batchMapper.toWorkingDays(
                        new Short[]{1, 2, 3, 4, 5}
                )
        );
    }

    @Test
    void convertsWorkingDaysToArray() {

        assertArrayEquals(
                new Short[]{1, 2, 3},
                batchMapper.toWorkingDaysArray(
                        List.of(1, 2, 3)
                )
        );
    }

    @Test
    void rejectsDuplicateWorkingDays() {

        assertThrows(
                IllegalArgumentException.class,
                () -> batchMapper.toWorkingDaysArray(
                        List.of(1, 1, 2)
                )
        );
    }

    @Test
    void rejectsOutOfRangeWorkingDays() {

        assertThrows(
                IllegalArgumentException.class,
                () -> batchMapper.toWorkingDaysArray(
                        List.of(1, 8)
                )
        );
    }

    @Test
    void rejectsEmptyWorkingDays() {

        assertThrows(
                IllegalArgumentException.class,
                () -> batchMapper.toWorkingDaysArray(
                        List.of()
                )
        );
    }

    @Test
    void rejectsNullWorkingDayEntry() {

        assertThrows(
                IllegalArgumentException.class,
                () -> batchMapper.toWorkingDaysArray(
                        Arrays.asList(1, null, 3)
                )
        );
    }

    @Test
    void rejectsNullWorkingDaysArrayInput() {

        assertThrows(
                NullPointerException.class,
                () -> batchMapper.toWorkingDaysArray(null)
        );
    }

    @Test
    void mapsNullWorkingDaysToEmptyList() {

        assertTrue(
                batchMapper.toWorkingDays(null).isEmpty()
        );
    }
}