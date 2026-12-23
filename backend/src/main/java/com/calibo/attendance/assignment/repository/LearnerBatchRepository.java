package com.calibo.attendance.assignment.repository;

import com.calibo.attendance.assignment.entity.LearnerBatch;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface LearnerBatchRepository
        extends JpaRepository<LearnerBatch, Long> {

    Optional<LearnerBatch>
    findByLearner_IdAndAssignedToIsNull(Long learnerId);

    Page<LearnerBatch>
    findByLearner_IdOrderByAssignedFromDesc(
            Long learnerId,
            Pageable pageable
    );

    Page<LearnerBatch> findByBatch_Id(
            Long batchId,
            Pageable pageable
    );

    @Query("""
            SELECT lb
            FROM LearnerBatch lb
            WHERE lb.learner.id = :learnerId
              AND lb.assignedFrom <= :date
              AND (
                    lb.assignedTo IS NULL
                    OR lb.assignedTo >= :date
              )
            """)
    Optional<LearnerBatch> findAssignmentOnDate(
            @Param("learnerId") Long learnerId,
            @Param("date") LocalDate date
    );

    @Query("""
            SELECT lb
            FROM LearnerBatch lb
            WHERE lb.batch.id = :batchId
              AND lb.assignedFrom <= :date
              AND (
                    lb.assignedTo IS NULL
                    OR lb.assignedTo >= :date
              )
            """)
    Page<LearnerBatch> findBatchAssignmentsOnDate(
            @Param("batchId") Long batchId,
            @Param("date") LocalDate date,
            Pageable pageable
    );

    @Query("""
            SELECT lb
            FROM LearnerBatch lb
            JOIN FETCH lb.learner l
            JOIN FETCH l.user u
            WHERE lb.batch.id = :batchId
              AND u.active = true
              AND lb.assignedFrom <= :date
              AND (
                    lb.assignedTo IS NULL
                    OR lb.assignedTo >= :date
              )
            ORDER BY u.fullName, l.id
            """)
    List<LearnerBatch> findActiveRosterOnDate(
            @Param("batchId") Long batchId,
            @Param("date") LocalDate date
    );

    @Query("""
            SELECT COUNT(lb)
            FROM LearnerBatch lb
            WHERE lb.batch.id = :batchId
              AND lb.assignedFrom <= :date
              AND (
                    lb.assignedTo IS NULL
                    OR lb.assignedTo >= :date
              )
            """)
    long countAssignmentsOnDate(
            @Param("batchId") Long batchId,
            @Param("date") LocalDate date
    );

    @Query("""
            SELECT lb
            FROM LearnerBatch lb
            WHERE lb.learner.id = :learnerId
              AND lb.assignedFrom <= :toDate
              AND (
                    lb.assignedTo IS NULL
                    OR lb.assignedTo >= :fromDate
              )
            ORDER BY lb.assignedFrom
            """)
    List<LearnerBatch> findOverlappingAssignments(
            @Param("learnerId") Long learnerId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT lb FROM LearnerBatch lb
            JOIN FETCH lb.learner l
            JOIN FETCH l.user
            WHERE lb.batch.id = :batchId
              AND lb.assignedFrom <= :toDate
              AND (lb.assignedTo IS NULL OR lb.assignedTo >= :fromDate)
            """)
    List<LearnerBatch> findReportAssignments(
            @Param("batchId") Long batchId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT lb
            FROM LearnerBatch lb
            WHERE lb.learner.id = :learnerId
              AND lb.assignedTo IS NULL
            """)
    Optional<LearnerBatch> findOpenAssignmentForUpdate(
            @Param("learnerId") Long learnerId
    );
}