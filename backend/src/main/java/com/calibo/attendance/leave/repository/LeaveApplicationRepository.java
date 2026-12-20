package com.calibo.attendance.leave.repository;

import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.leave.entity.LeaveApplication;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface LeaveApplicationRepository
        extends JpaRepository<LeaveApplication, Long> {

    Page<LeaveApplication>
    findByLearner_IdOrderBySubmittedAtDescIdDesc(
            Long learnerId,
            Pageable pageable
    );

    Page<LeaveApplication>
    findByStatusOrderBySubmittedAtAscIdAsc(
            LeaveStatus status,
            Pageable pageable
    );

    Page<LeaveApplication> findByLearner_IdAndStatus(
            Long learnerId,
            LeaveStatus status,
            Pageable pageable
    );

    Optional<LeaveApplication> findByIdAndLearner_Id(
            Long id,
            Long learnerId
    );

    long countByStatus(LeaveStatus status);

    long countByLearner_IdAndStatus(
            Long learnerId,
            LeaveStatus status
    );

    @Query("""
            SELECT la
            FROM LeaveApplication la
            WHERE la.learner.id = :learnerId
              AND la.status IN :statuses
              AND la.fromDate <= :toDate
              AND la.toDate >= :fromDate
            ORDER BY la.fromDate, la.id
            """)
    List<LeaveApplication> findOverlappingLeave(
            @Param("learnerId") Long learnerId,
            @Param("statuses") Collection<LeaveStatus> statuses,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Query("""
            SELECT la
            FROM LeaveApplication la
            WHERE la.fromDate <= :toDate
              AND la.toDate >= :fromDate
              AND (:status IS NULL OR la.status = :status)
              AND (:learnerId IS NULL OR la.learner.id = :learnerId)
            """)
    Page<LeaveApplication> searchLeaveApplications(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("status") LeaveStatus status,
            @Param("learnerId") Long learnerId,
            Pageable pageable
    );

    @Query("""
            SELECT la
            FROM LeaveApplication la
            WHERE (:status IS NULL OR la.status = :status)
              AND EXISTS (
                    SELECT lb.id
                    FROM LearnerBatch lb, TrainerBatch tb
                    WHERE lb.learner.id = la.learner.id
                      AND lb.batch.id = tb.batch.id
                      AND tb.trainer.id = :trainerId
                      AND lb.assignedFrom <= :scopeDate
                      AND (
                            lb.assignedTo IS NULL
                            OR lb.assignedTo >= :scopeDate
                      )
                      AND tb.assignedFrom <= :scopeDate
                      AND (
                            tb.assignedTo IS NULL
                            OR tb.assignedTo >= :scopeDate
                      )
              )
            ORDER BY la.submittedAt, la.id
            """)
    Page<LeaveApplication> findTrainerScopedApplications(
            @Param("trainerId") Long trainerId,
            @Param("status") LeaveStatus status,
            @Param("scopeDate") LocalDate scopeDate,
            Pageable pageable
    );

    @Query("""
            SELECT la FROM LeaveApplication la
            WHERE la.fromDate <= coalesce(:toDate, la.toDate)
              AND la.toDate >= coalesce(:fromDate, la.fromDate)
              AND (:status IS NULL OR la.status = :status)
              AND (:learnerId IS NULL OR la.learner.id = :learnerId)
              AND (:learner = '' OR locate(lower(:learner), lower(la.learner.learnerCode)) > 0
                   OR locate(lower(:learner), lower(la.learner.user.fullName)) > 0)
              AND (:batch = '' OR EXISTS (
                   SELECT lb.id FROM LearnerBatch lb WHERE lb.learner = la.learner
                     AND lb.assignedFrom <= la.toDate
                     AND (lb.assignedTo IS NULL OR lb.assignedTo >= la.fromDate)
                     AND lb.assignedFrom <= coalesce(:toDate, la.toDate)
                     AND (lb.assignedTo IS NULL OR lb.assignedTo >= coalesce(:fromDate, la.fromDate))
                     AND (locate(lower(:batch), lower(lb.batch.batchCode)) > 0
                       OR locate(lower(:batch), lower(lb.batch.batchName)) > 0)))
            """)
    Page<LeaveApplication> searchFilteredApplications(
            @Param("batch") String batch, @Param("learner") String learner,
            @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate,
            @Param("status") LeaveStatus status, @Param("learnerId") Long learnerId,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT la
            FROM LeaveApplication la
            WHERE la.id = :id
            """)
    Optional<LeaveApplication> findByIdForUpdate(
            @Param("id") Long id
    );
}