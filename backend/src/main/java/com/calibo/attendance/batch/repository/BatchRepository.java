package com.calibo.attendance.batch.repository;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.BatchStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface BatchRepository
        extends JpaRepository<Batch, Long> {

    Optional<Batch> findByBatchCode(String batchCode);

    boolean existsByBatchCode(String batchCode);

    boolean existsByBatchCodeAndIdNot(
            String batchCode,
            Long id
    );

    Page<Batch> findByStatus(
            BatchStatus status,
            Pageable pageable
    );

    long countByStatus(BatchStatus status);

    @Query("""
            SELECT b
            FROM Batch b
            WHERE b.status = :status
              AND b.startDate <= :date
              AND b.endDate >= :date
            """)
    Page<Batch> findBatchesOnDate(
            @Param("status") BatchStatus status,
            @Param("date") LocalDate date,
            Pageable pageable
    );

    @Query("""
            SELECT b
            FROM Batch b
            WHERE (:status IS NULL OR b.status = :status)
              AND (
                    :keyword = ''
                    OR LOCATE(LOWER(:keyword), LOWER(b.batchCode)) > 0
                    OR LOCATE(LOWER(:keyword), LOWER(b.batchName)) > 0
                    OR LOCATE(LOWER(:keyword), LOWER(b.courseName)) > 0
              )
            """)
    Page<Batch> searchBatches(
            @Param("keyword") String keyword,
            @Param("status") BatchStatus status,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b
            FROM Batch b
            WHERE b.id = :id
            """)
    Optional<Batch> findByIdForUpdate(
            @Param("id") Long id
    );

    @Query("""
            SELECT b FROM Batch b
            WHERE b.startDate <= :toDate
              AND (b.endDate IS NULL OR b.endDate >= :fromDate)
            ORDER BY b.id
            """)
    java.util.List<Batch> findReportBatches(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    java.util.List<Batch> findByBatchCodeIn(java.util.Collection<String> codes);
    @Query(value = """
            SELECT EXISTS (
                SELECT 1 FROM learner_batches
                WHERE batch_id = :batchId
                  AND (assigned_to IS NULL OR assigned_to > :endDate)
                UNION ALL
                SELECT 1 FROM trainer_batches
                WHERE batch_id = :batchId
                  AND (assigned_to IS NULL OR assigned_to > :endDate)
            )
            """, nativeQuery = true)
    boolean hasAssignmentsBeyondEnd(@Param("batchId") Long batchId,
                                    @Param("endDate") LocalDate endDate);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1 FROM attendance
                WHERE batch_id = :batchId AND attendance_date > :endDate
                UNION ALL
                SELECT 1 FROM holidays
                WHERE batch_id = :batchId AND holiday_date > :endDate
                UNION ALL
                SELECT 1 FROM leave_applications l
                JOIN learner_batches a ON a.learner_id = l.learner_id
                WHERE a.batch_id = :batchId
                  AND l.status IN ('PENDING', 'APPROVED')
                  AND l.to_date > :endDate
                  AND l.to_date >= a.assigned_from
                  AND (a.assigned_to IS NULL OR l.from_date <= a.assigned_to)
            )
            """, nativeQuery = true)
    boolean hasRecordsBeyondEnd(@Param("batchId") Long batchId,
                                @Param("endDate") LocalDate endDate);
}
