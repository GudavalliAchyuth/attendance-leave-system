package com.calibo.attendance.integration;

import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.audit.repository.AttendanceAuditLogRepository;
import com.calibo.attendance.audit.entity.AttendanceAuditLog;
import com.calibo.attendance.common.enums.AttendanceStatus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceAuditRepositoryIntegrationTest
        extends RepositoryTestSupport {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private AttendanceAuditLogRepository auditRepository;

    @Test
    void findAttendanceByBusinessKey() {
        var admin = createAdmin();
        var learner = createLearner();
        var batch = createBatch(admin);

        assignLearner(learner, batch, admin);

        var attendance = createAttendance(
                learner, batch, TEST_DATE
        );

        assertEquals(
                attendance.getId(),
                attendanceRepository
                        .findByLearner_IdAndBatch_IdAndAttendanceDate(
                                learner.getId(),
                                batch.getId(),
                                TEST_DATE
                        ).orElseThrow().getId()
        );

        assertTrue(
                attendanceRepository
                        .existsByLearner_IdAndBatch_IdAndAttendanceDate(
                                learner.getId(),
                                batch.getId(),
                                TEST_DATE
                        )
        );
    }

    @Test
    void retrieveDailyBatchAttendance() {
        var admin = createAdmin();
        var batch = createBatch(admin);

        var first = createLearner();
        var second = createLearner();

        assignLearner(first, batch, admin);
        assignLearner(second, batch, admin);

        createAttendance(first, batch, TEST_DATE);
        createAttendance(second, batch, TEST_DATE);

        assertEquals(
                2,
                attendanceRepository.findDailyAttendance(
                        batch.getId(), TEST_DATE
                ).size()
        );
    }

    @Test
    void retrieveLearnerAttendanceHistory() {
        var admin = createAdmin();
        var batch = createBatch(admin);
        var learner = createLearner();

        assignLearner(learner, batch, admin);

        createAttendance(learner, batch, TEST_DATE);
        createAttendance(
                learner, batch, TEST_DATE.plusDays(1)
        );

        assertEquals(
                2,
                attendanceRepository
                        .findByLearner_IdAndAttendanceDateBetween(
                                learner.getId(),
                                TEST_DATE,
                                TEST_DATE.plusDays(1),
                                PageRequest.of(0, 10)
                        ).getTotalElements()
        );
    }

    @Test
    void countAttendanceByStatus() {
        var admin = createAdmin();
        var batch = createBatch(admin);
        var learner = createLearner();

        assignLearner(learner, batch, admin);

        var attendance = createAttendance(
                learner, batch, TEST_DATE
        );

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                admin,
                "Present"
        );

        flushAndClear();

        assertEquals(
                1,
                attendanceRepository
                        .countByBatch_IdAndAttendanceDateAndStatus(
                                batch.getId(),
                                TEST_DATE,
                                AttendanceStatus.PRESENT
                        )
        );

        assertEquals(
                0,
                attendanceRepository
                        .countByBatch_IdAndAttendanceDateAndStatus(
                                batch.getId(),
                                TEST_DATE,
                                AttendanceStatus.ABSENT
                        )
        );
    }

    @Test
    void searchAttendanceWithFilters() {
        var admin = createAdmin();
        var batch = createBatch(admin);
        var learner = createLearner();

        assignLearner(learner, batch, admin);

        createAttendance(learner, batch, TEST_DATE);

        assertEquals(
                1,
                attendanceRepository.searchAttendance(
                        TEST_DATE,
                        TEST_DATE,
                        batch.getId(),
                        learner.getId(),
                        AttendanceStatus.PENDING,
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );
    }

    @Test
    void summarizeBatchAttendance() {
        var admin = createAdmin();
        var batch = createBatch(admin);
        var learner = createLearner();

        assignLearner(learner, batch, admin);

        createAttendance(learner, batch, TEST_DATE);

        var summary =
                attendanceRepository.summarizeBatchAttendance(
                        batch.getId(),
                        TEST_DATE,
                        TEST_DATE
                );

        assertEquals(1, summary.size());

        assertEquals(
                AttendanceStatus.PENDING,
                summary.getFirst()[0]
        );

        assertEquals(
                1L,
                ((Number) summary.getFirst()[1]).longValue()
        );
    }

    @Test
    void retrieveAttendanceWithWriteLock() {
        var admin = createAdmin();
        var batch = createBatch(admin);
        var learner = createLearner();

        assignLearner(learner, batch, admin);

        createAttendance(learner, batch, TEST_DATE);

        flushAndClear();

        assertTrue(
                attendanceRepository.findAttendanceForUpdate(
                        learner.getId(),
                        batch.getId(),
                        TEST_DATE
                ).isPresent()
        );
    }

    @Test
    void retrieveAttendanceAuditHistory() {
        var admin = createAdmin();
        var batch = createBatch(admin);
        var learner = createLearner();

        assignLearner(learner, batch, admin);

        var attendance = createAttendance(
                learner, batch, TEST_DATE
        );

        attendance.markAttendance(
                AttendanceStatus.ABSENT,
                admin,
                "Initially absent"
        );

        entityManager.flush();

        var oldValues =
                AttendanceAuditLog.snapshot(attendance);

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                admin,
                "Corrected"
        );

        entityManager.flush();

        persist(new AttendanceAuditLog(
                attendance,
                AttendanceStatus.ABSENT,
                oldValues,
                admin,
                "Verified attendance correction"
        ));

        flushAndClear();

        var history = auditRepository
                .findByAttendance_IdOrderByChangedAtDescIdDesc(
                        attendance.getId(),
                        PageRequest.of(0, 10)
                );

        assertEquals(1, history.getTotalElements());

        assertEquals(
                AttendanceStatus.PRESENT,
                history.getContent().getFirst().getNewStatus()
        );

        assertEquals(
                1,
                auditRepository.countByAttendance_Id(
                        attendance.getId()
                )
        );

        assertEquals(
                1,
                auditRepository.findLearnerAuditHistory(
                        learner.getId(),
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );

        assertEquals(
                1,
                auditRepository.findBatchAuditHistory(
                        batch.getId(),
                        Instant.now().minusSeconds(3600),
                        Instant.now().plusSeconds(3600),
                        PageRequest.of(0, 10)
                ).getTotalElements()
        );
    }
}