package com.calibo.attendance.integration;

import com.calibo.attendance.leave.repository.LeaveApplicationRepository;
import com.calibo.attendance.leave.repository.LeaveApprovalRepository;
import com.calibo.attendance.leave.entity.LeaveApproval;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.enums.LeaveDecision;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LeaveRepositoryIntegrationTest
        extends RepositoryTestSupport {

    @Autowired
    private LeaveApplicationRepository leaveRepository;

    @Autowired
    private LeaveApprovalRepository approvalRepository;

    @Test
    void retrieveLearnerLeaveHistory() {
        var learner = createLearner();

        createLeave(learner, TEST_DATE);
        createLeave(learner, TEST_DATE.plusDays(1));

        assertEquals(
                2,
                leaveRepository
                        .findByLearner_IdOrderBySubmittedAtDescIdDesc(
                                learner.getId(),
                                PageRequest.of(0, 10)
                        ).getTotalElements()
        );
    }

    @Test
    void retrievePendingLeaveApplications() {
        createLeave(createLearner(), TEST_DATE);

        assertEquals(
                1,
                leaveRepository
                        .findByStatusOrderBySubmittedAtAscIdAsc(
                                LeaveStatus.PENDING,
                                PageRequest.of(0, 10)
                        ).getTotalElements()
        );

        assertEquals(
                1,
                leaveRepository.countByStatus(
                        LeaveStatus.PENDING
                )
        );
    }

    @Test
    void verifyLearnerOwnershipQuery() {
        var owner = createLearner();
        var another = createLearner();

        var leave = createLeave(owner, TEST_DATE);

        assertTrue(
                leaveRepository.findByIdAndLearner_Id(
                        leave.getId(), owner.getId()
                ).isPresent()
        );

        assertTrue(
                leaveRepository.findByIdAndLearner_Id(
                        leave.getId(), another.getId()
                ).isEmpty()
        );
    }

    @Test
    void detectOverlappingLeave() {
        var learner = createLearner();

        createLeave(learner, TEST_DATE);

        assertEquals(
                1,
                leaveRepository.findOverlappingLeave(
                        learner.getId(),
                        List.of(
                                LeaveStatus.PENDING,
                                LeaveStatus.APPROVED
                        ),
                        TEST_DATE,
                        TEST_DATE.plusDays(2)
                ).size()
        );

        assertTrue(
                leaveRepository.findOverlappingLeave(
                        learner.getId(),
                        List.of(LeaveStatus.PENDING),
                        TEST_DATE.plusDays(1),
                        TEST_DATE.plusDays(2)
                ).isEmpty()
        );
    }

    @Test
    void searchLeaveWithOptionalFilters() {
        var learner = createLearner();

        createLeave(learner, TEST_DATE);

        assertEquals(
                1,
                leaveRepository.searchLeaveApplications(
                        TEST_DATE,
                        TEST_DATE,
                        LeaveStatus.PENDING,
                        learner.getId(),
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );
    }

    @Test
    void retrieveTrainerScopedLeaveApplications() {
        var admin = createAdmin();
        var trainer = createTrainer();

        var assignedBatch = createBatch(admin);
        var anotherBatch = createBatch(admin);

        var assignedLearner = createLearner();
        var anotherLearner = createLearner();

        assignTrainer(trainer, assignedBatch, admin);

        assignLearner(
                assignedLearner, assignedBatch, admin
        );

        assignLearner(
                anotherLearner, anotherBatch, admin
        );

        var allowed = createLeave(
                assignedLearner, TEST_DATE
        );

        createLeave(anotherLearner, TEST_DATE);

        var result =
                leaveRepository.findTrainerScopedApplications(
                        trainer.getId(),
                        LeaveStatus.PENDING,
                        TEST_DATE,
                        PageRequest.of(0, 10)
                );

        assertEquals(1, result.getTotalElements());

        assertEquals(
                allowed.getId(),
                result.getContent().getFirst().getId()
        );
    }

    @Test
    void retrieveLeaveWithWriteLock() {
        var leave = createLeave(
                createLearner(), TEST_DATE
        );

        flushAndClear();

        assertTrue(
                leaveRepository.findByIdForUpdate(
                        leave.getId()
                ).isPresent()
        );
    }

    @Test
    void retrieveApprovalDecision() {
        var admin = createAdmin();

        var leave = createLeave(
                createLearner(), TEST_DATE
        );

        leave.applyDecision(LeaveDecision.APPROVED);
        entityManager.flush();

        persist(new LeaveApproval(
                leave,
                admin,
                LeaveDecision.APPROVED,
                "Approved"
        ));

        flushAndClear();

        var approval =
                approvalRepository.findByLeaveApplication_Id(
                        leave.getId()
                ).orElseThrow();

        assertEquals(
                LeaveDecision.APPROVED,
                approval.getDecision()
        );

        assertTrue(
                approvalRepository.existsByLeaveApplication_Id(
                        leave.getId()
                )
        );
    }

    @Test
    void retrieveReviewerDecisionHistory() {
        var admin = createAdmin();

        var leave = createLeave(
                createLearner(), TEST_DATE
        );

        leave.applyDecision(LeaveDecision.REJECTED);
        entityManager.flush();

        persist(new LeaveApproval(
                leave,
                admin,
                LeaveDecision.REJECTED,
                "Rejected"
        ));

        flushAndClear();

        assertEquals(
                1,
                approvalRepository
                        .findByReviewedBy_IdOrderByReviewedAtDescIdDesc(
                                admin.getId(),
                                PageRequest.of(0, 10)
                        ).getTotalElements()
        );

        assertEquals(
                1,
                approvalRepository.countByDecision(
                        LeaveDecision.REJECTED
                )
        );
    }
}