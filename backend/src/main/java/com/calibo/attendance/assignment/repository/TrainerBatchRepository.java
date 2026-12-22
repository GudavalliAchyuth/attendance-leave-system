package com.calibo.attendance.assignment.repository;

import com.calibo.attendance.assignment.entity.TrainerBatch;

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
public interface TrainerBatchRepository
        extends JpaRepository<TrainerBatch, Long> {

    @Query("""
            select a from TrainerBatch a join fetch a.batch b
            where a.trainer.id = :trainerId
              and a.assignedFrom <= :periodEnd and (a.assignedTo is null or a.assignedTo >= :periodStart)
              and b.startDate <= :periodEnd and (b.endDate is null or b.endDate >= :periodStart)
            order by b.id, a.assignedFrom
            """)
    List<TrainerBatch> reportMemberships(@Param("trainerId") Long trainerId,
            @Param("periodStart") LocalDate first, @Param("periodEnd") LocalDate last);

    Page<TrainerBatch> findByTrainer_Id(
            Long trainerId,
            Pageable pageable
    );

    Page<TrainerBatch> findByBatch_Id(
            Long batchId,
            Pageable pageable
    );

    Optional<TrainerBatch>
    findByTrainer_IdAndBatch_IdAndAssignedToIsNull(
            Long trainerId,
            Long batchId
    );

    @Query("""
            SELECT tb
            FROM TrainerBatch tb
            JOIN FETCH tb.batch
            WHERE tb.trainer.id = :trainerId
              AND tb.assignedFrom <= :date
              AND (
                    tb.assignedTo IS NULL
                    OR tb.assignedTo >= :date
              )
            """)
    List<TrainerBatch> findTrainerAssignmentsOnDate(
            @Param("trainerId") Long trainerId,
            @Param("date") LocalDate date
    );

    @Query("""
            SELECT tb
            FROM TrainerBatch tb
            JOIN FETCH tb.trainer t
            JOIN FETCH t.user
            WHERE tb.batch.id = :batchId
              AND tb.assignedFrom <= :date
              AND (
                    tb.assignedTo IS NULL
                    OR tb.assignedTo >= :date
              )
            """)
    List<TrainerBatch> findBatchTrainersOnDate(
            @Param("batchId") Long batchId,
            @Param("date") LocalDate date
    );

    @Query("""
            SELECT COUNT(tb)
            FROM TrainerBatch tb
            WHERE tb.trainer.id = :trainerId
              AND tb.batch.id = :batchId
              AND tb.assignedFrom <= :date
              AND (
                    tb.assignedTo IS NULL
                    OR tb.assignedTo >= :date
              )
            """)
    long countTrainerAssignmentsOnDate(
            @Param("trainerId") Long trainerId,
            @Param("batchId") Long batchId,
            @Param("date") LocalDate date
    );

    @Query("""
            SELECT tb
            FROM TrainerBatch tb
            WHERE tb.batch.id = :batchId
              AND tb.assignedFrom <= :toDate
              AND (
                    tb.assignedTo IS NULL
                    OR tb.assignedTo >= :fromDate
              )
            """)
    List<TrainerBatch> findOverlappingBatchAssignments(
            @Param("batchId") Long batchId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT tb
            FROM TrainerBatch tb
            WHERE tb.trainer.id = :trainerId
              AND tb.batch.id = :batchId
              AND tb.assignedTo IS NULL
            """)
    Optional<TrainerBatch> findOpenAssignmentForUpdate(
            @Param("trainerId") Long trainerId,
            @Param("batchId") Long batchId
    );
}
