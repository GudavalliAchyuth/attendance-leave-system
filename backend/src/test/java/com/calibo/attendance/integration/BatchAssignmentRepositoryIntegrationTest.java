package com.calibo.attendance.integration;

import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.assignment.repository.TrainerBatchRepository;
import com.calibo.attendance.common.enums.BatchStatus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.*;

class BatchAssignmentRepositoryIntegrationTest
        extends RepositoryTestSupport {

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private LearnerBatchRepository learnerBatchRepository;

    @Autowired
    private TrainerBatchRepository trainerBatchRepository;

    @Test
    void findBatchByCode() {
        var batch = createBatch(createAdmin());

        assertEquals(
                batch.getId(),
                batchRepository.findByBatchCode(
                        batch.getBatchCode()
                ).orElseThrow().getId()
        );

        assertTrue(batchRepository.existsByBatchCode(
                batch.getBatchCode()
        ));
    }

    @Test
    void filterBatchesByStatus() {
        var admin = createAdmin();

        createBatch(admin);

        var inactive = createBatch(admin);
        inactive.setStatus(BatchStatus.INACTIVE);

        flushAndClear();

        assertEquals(
                1,
                batchRepository.countByStatus(BatchStatus.ACTIVE)
        );

        assertEquals(
                1,
                batchRepository.findByStatus(
                        BatchStatus.INACTIVE,
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );
    }

    @Test
    void searchBatchesByCourse() {
        createBatch(createAdmin());

        assertEquals(
                1,
                batchRepository.searchBatches(
                        "java full stack",
                        BatchStatus.ACTIVE,
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );
    }

    @Test
    void retrieveBatchesWithinDateRange() {
        createBatch(createAdmin());

        assertEquals(
                1,
                batchRepository.findBatchesOnDate(
                        BatchStatus.ACTIVE,
                        START_DATE,
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );

        assertEquals(
                0,
                batchRepository.findBatchesOnDate(
                        BatchStatus.ACTIVE,
                        END_DATE.plusDays(1),
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );
    }

    @Test
    void retrieveOpenLearnerAssignment() {
        var admin = createAdmin();
        var learner = createLearner();
        var batch = createBatch(admin);

        var assignment = assignLearner(
                learner, batch, admin
        );

        assertEquals(
                assignment.getId(),
                learnerBatchRepository
                        .findByLearner_IdAndAssignedToIsNull(
                                learner.getId()
                        ).orElseThrow().getId()
        );
    }

    @Test
    void verifyInclusiveLearnerAssignmentDates() {
        var admin = createAdmin();
        var learner = createLearner();
        var batch = createBatch(admin);

        var assignment = assignLearner(
                learner, batch, admin
        );

        assignment.setAssignedTo(TEST_DATE);
        flushAndClear();

        assertTrue(
                learnerBatchRepository.findAssignmentOnDate(
                        learner.getId(), TEST_DATE
                ).isPresent()
        );

        assertTrue(
                learnerBatchRepository.findAssignmentOnDate(
                        learner.getId(), TEST_DATE.plusDays(1)
                ).isEmpty()
        );

        assertTrue(
                learnerBatchRepository.findAssignmentOnDate(
                        learner.getId(), START_DATE.minusDays(1)
                ).isEmpty()
        );
    }

    @Test
    void retrieveActiveLearnerRoster() {
        var admin = createAdmin();
        var batch = createBatch(admin);

        assignLearner(createLearner(), batch, admin);

        var inactive = createLearner();
        assignLearner(inactive, batch, admin);

        inactive.getUser().setActive(false);
        flushAndClear();

        assertEquals(
                1,
                learnerBatchRepository.findActiveRosterOnDate(
                        batch.getId(), TEST_DATE
                ).size()
        );

        assertEquals(
                2,
                learnerBatchRepository.countAssignmentsOnDate(
                        batch.getId(), TEST_DATE
                )
        );
    }

    @Test
    void retrieveLearnerAssignmentHistory() {
        var admin = createAdmin();
        var learner = createLearner();

        assignLearner(
                learner, createBatch(admin), admin
        );

        assertEquals(
                1,
                learnerBatchRepository
                        .findByLearner_IdOrderByAssignedFromDesc(
                                learner.getId(),
                                PageRequest.of(0, 10)
                        ).getTotalElements()
        );
    }

    @Test
    void detectOverlappingLearnerAssignments() {
        var admin = createAdmin();
        var learner = createLearner();

        assignLearner(
                learner, createBatch(admin), admin
        );

        assertEquals(
                1,
                learnerBatchRepository.findOverlappingAssignments(
                        learner.getId(),
                        TEST_DATE,
                        TEST_DATE.plusDays(2)
                ).size()
        );
    }

    @Test
    void retrieveTrainerMultipleBatchAssignments() {
        var admin = createAdmin();
        var trainer = createTrainer();

        assignTrainer(trainer, createBatch(admin), admin);
        assignTrainer(trainer, createBatch(admin), admin);

        assertEquals(
                2,
                trainerBatchRepository.findTrainerAssignmentsOnDate(
                        trainer.getId(), TEST_DATE
                ).size()
        );
    }

    @Test
    void verifyTrainerBatchScope() {
        var admin = createAdmin();
        var trainer = createTrainer();

        var assignedBatch = createBatch(admin);
        var anotherBatch = createBatch(admin);

        assignTrainer(trainer, assignedBatch, admin);

        assertEquals(
                1,
                trainerBatchRepository.countTrainerAssignmentsOnDate(
                        trainer.getId(),
                        assignedBatch.getId(),
                        TEST_DATE
                )
        );

        assertEquals(
                0,
                trainerBatchRepository.countTrainerAssignmentsOnDate(
                        trainer.getId(),
                        anotherBatch.getId(),
                        TEST_DATE
                )
        );
    }

    @Test
    void retrieveBatchTrainers() {
        var admin = createAdmin();
        var batch = createBatch(admin);

        assignTrainer(createTrainer(), batch, admin);
        assignTrainer(createTrainer(), batch, admin);

        assertEquals(
                2,
                trainerBatchRepository.findBatchTrainersOnDate(
                        batch.getId(), TEST_DATE
                ).size()
        );
    }

    @Test
    void detectOverlappingTrainerAssignments() {
        var admin = createAdmin();
        var batch = createBatch(admin);

        assignTrainer(createTrainer(), batch, admin);

        assertEquals(
                1,
                trainerBatchRepository
                        .findOverlappingBatchAssignments(
                                batch.getId(),
                                TEST_DATE,
                                TEST_DATE.plusDays(2)
                        ).size()
        );
    }

    @Test
    void lockBatchAndOpenAssignments() {
        var admin = createAdmin();
        var learner = createLearner();
        var trainer = createTrainer();
        var batch = createBatch(admin);

        assignLearner(learner, batch, admin);
        assignTrainer(trainer, batch, admin);

        flushAndClear();

        assertTrue(
                batchRepository.findByIdForUpdate(
                        batch.getId()
                ).isPresent()
        );

        assertTrue(
                learnerBatchRepository.findOpenAssignmentForUpdate(
                        learner.getId()
                ).isPresent()
        );

        assertTrue(
                trainerBatchRepository.findOpenAssignmentForUpdate(
                        trainer.getId(), batch.getId()
                ).isPresent()
        );
    }
}