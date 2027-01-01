package com.calibo.attendance.integration;

import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.trainer.repository.TrainerRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.*;

class ProfileRepositoryIntegrationTest
        extends RepositoryTestSupport {

    @Autowired
    private LearnerRepository learnerRepository;

    @Autowired
    private TrainerRepository trainerRepository;

    @Test
    void findLearnerByUserId() {
        var learner = createLearner();

        assertEquals(
                learner.getId(),
                learnerRepository.findByUser_Id(
                        learner.getUser().getId()
                ).orElseThrow().getId()
        );
    }

    @Test
    void findLearnerByCode() {
        var learner = createLearner();

        assertEquals(
                learner.getId(),
                learnerRepository.findByLearnerCode(
                        learner.getLearnerCode()
                ).orElseThrow().getId()
        );
    }

    @Test
    void detectDuplicateLearnerProfile() {
        var learner = createLearner();

        assertTrue(learnerRepository.existsByUser_Id(
                learner.getUser().getId()
        ));

        assertTrue(learnerRepository.existsByLearnerCode(
                learner.getLearnerCode()
        ));

        assertFalse(
                learnerRepository.existsByLearnerCodeAndIdNot(
                        learner.getLearnerCode(),
                        learner.getId()
                )
        );
    }

    @Test
    void searchLearnersByUsernameIgnoresCaseAndRespectsStatus() {
        var profile = createLearner();
        profile.getUser().setUsername("qa_search_learner");
        createLearner();
        flushAndClear();

        var page = PageRequest.of(0, 10);
        var result = learnerRepository.searchLearners("QA_SEARCH_LEARNER", true, page);
        assertEquals(1, result.getTotalElements());
        assertEquals(profile.getId(), result.getContent().get(0).getId());
        assertTrue(learnerRepository.searchLearners("SEARCH_", false, page).isEmpty());
        assertEquals(1, learnerRepository.searchLearners("search_", null, page).getTotalElements());
    }

    @Test
    void searchLearnersByInstitution() {
        createLearner();

        var page = learnerRepository.searchLearners(
                "test institution",
                true,
                PageRequest.of(0, 10)
        );

        assertEquals(1, page.getTotalElements());
    }

    @Test
    void filterLearnersByActiveStatus() {
        createLearner();

        var inactive = createLearner();
        inactive.getUser().setActive(false);

        flushAndClear();

        assertEquals(
                1,
                learnerRepository.countByUser_Active(true)
        );

        assertEquals(
                1,
                learnerRepository.findByUser_Active(
                        false,
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );
    }

    @Test
    void findTrainerByUserId() {
        var trainer = createTrainer();

        assertEquals(
                trainer.getId(),
                trainerRepository.findByUser_Id(
                        trainer.getUser().getId()
                ).orElseThrow().getId()
        );
    }

    @Test
    void findTrainerByCode() {
        var trainer = createTrainer();

        assertEquals(
                trainer.getId(),
                trainerRepository.findByTrainerCode(
                        trainer.getTrainerCode()
                ).orElseThrow().getId()
        );
    }

    @Test
    void detectDuplicateTrainerProfile() {
        var trainer = createTrainer();

        assertTrue(trainerRepository.existsByUser_Id(
                trainer.getUser().getId()
        ));

        assertTrue(trainerRepository.existsByTrainerCode(
                trainer.getTrainerCode()
        ));

        assertFalse(
                trainerRepository.existsByTrainerCodeAndIdNot(
                        trainer.getTrainerCode(),
                        trainer.getId()
                )
        );
    }

    @Test
    void searchTrainersByUsernameIgnoresCaseAndRespectsStatus() {
        var profile = createTrainer();
        profile.getUser().setUsername("qa_search_trainer");
        createTrainer();
        flushAndClear();

        var page = PageRequest.of(0, 10);
        var result = trainerRepository.searchTrainers("QA_SEARCH_TRAINER", true, page);
        assertEquals(1, result.getTotalElements());
        assertEquals(profile.getId(), result.getContent().get(0).getId());
        assertTrue(trainerRepository.searchTrainers("SEARCH_", false, page).isEmpty());
        assertEquals(1, trainerRepository.searchTrainers("search_", null, page).getTotalElements());
    }

    @Test
    void searchTrainersBySpecialization() {
        createTrainer();

        var page = trainerRepository.searchTrainers(
                "java",
                true,
                PageRequest.of(0, 10)
        );

        assertEquals(1, page.getTotalElements());
    }

    @Test
    void filterTrainersByActiveStatus() {
        createTrainer();

        var inactive = createTrainer();
        inactive.getUser().setActive(false);

        flushAndClear();

        assertEquals(
                1,
                trainerRepository.countByUser_Active(true)
        );

        assertEquals(
                1,
                trainerRepository.findByUser_Active(
                        false,
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );
    }

    @Test
    void lockLearnerAndTrainerProfiles() {
        var learner = createLearner();
        var trainer = createTrainer();

        flushAndClear();

        assertTrue(
                learnerRepository.findByIdForUpdate(
                        learner.getId()
                ).isPresent()
        );

        assertTrue(
                trainerRepository.findByIdForUpdate(
                        trainer.getId()
                ).isPresent()
        );
    }
}