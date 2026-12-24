package com.calibo.attendance.attendance.repository;

import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.common.enums.AttendanceStatus;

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
public interface AttendanceRepository
        extends JpaRepository<Attendance, Long> {

    Optional<Attendance>
    findByLearner_IdAndBatch_IdAndAttendanceDate(
            Long learnerId,
            Long batchId,
            LocalDate attendanceDate
    );

    boolean existsByLearner_IdAndBatch_IdAndAttendanceDate(
            Long learnerId,
            Long batchId,
            LocalDate attendanceDate
    );

    Page<Attendance> findByBatch_IdAndAttendanceDate(
            Long batchId,
            LocalDate attendanceDate,
            Pageable pageable
    );

    Page<Attendance>
    findByLearner_IdAndAttendanceDateBetween(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate,
            Pageable pageable
    );

    Page<Attendance>
    findByBatch_IdAndAttendanceDateBetween(
            Long batchId,
            LocalDate fromDate,
            LocalDate toDate,
            Pageable pageable
    );

    List<Attendance>
    findByLearner_IdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate
    );

    List<Attendance> findByLeaveApplication_Id(
            Long leaveApplicationId
    );

    long countByBatch_IdAndAttendanceDateAndStatus(
            Long batchId,
            LocalDate attendanceDate,
            AttendanceStatus status
    );

    long countByLearner_IdAndAttendanceDateBetweenAndStatus(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate,
            AttendanceStatus status
    );

    @Query("""
            SELECT a
            FROM Attendance a
            JOIN FETCH a.learner l
            JOIN FETCH l.user u
            WHERE a.batch.id = :batchId
              AND a.attendanceDate = :date
            ORDER BY u.fullName, l.id
            """)
    List<Attendance> findDailyAttendance(
            @Param("batchId") Long batchId,
            @Param("date") LocalDate date
    );

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"learner.user", "batch"})
    @Query("""
            SELECT a FROM Attendance a
            JOIN a.learner l JOIN l.user u
            WHERE a.attendanceDate BETWEEN :fromDate AND :toDate
              AND (:batchId IS NULL OR a.batch.id = :batchId)
              AND (:status IS NULL OR a.status = :status)
              AND (:keyword = '' OR LOCATE(LOWER(:keyword), LOWER(u.fullName)) > 0
                   OR LOCATE(LOWER(:keyword), LOWER(l.learnerCode)) > 0)
            """)
    Page<Attendance> searchHistory(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("batchId") Long batchId,
            @Param("status") AttendanceStatus status,
            @Param("keyword") String keyword,
            Pageable pageable);

    @Query("""
            SELECT a FROM Attendance a JOIN a.learner l JOIN l.user u
            WHERE a.batch.id = :batchId AND a.attendanceDate IN :dates
              AND (:status IS NULL OR a.status = :status)
              AND (:keyword = '' OR LOCATE(LOWER(:keyword), LOWER(u.fullName)) > 0
                   OR LOCATE(LOWER(:keyword), LOWER(l.learnerCode)) > 0)
            """)
    Page<Attendance> searchScopedHistory(@Param("batchId") Long batchId,
            @Param("dates") java.util.Set<LocalDate> dates,
            @Param("status") AttendanceStatus status, @Param("keyword") String keyword,
            Pageable pageable);

    @Query("""
            SELECT a
            FROM Attendance a
            WHERE a.attendanceDate BETWEEN :fromDate AND :toDate
              AND (:batchId IS NULL OR a.batch.id = :batchId)
              AND (:learnerId IS NULL OR a.learner.id = :learnerId)
              AND (:status IS NULL OR a.status = :status)
            """)
    Page<Attendance> searchAttendance(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("batchId") Long batchId,
            @Param("learnerId") Long learnerId,
            @Param("status") AttendanceStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT a.status, COUNT(a)
            FROM Attendance a
            WHERE a.batch.id = :batchId
              AND a.attendanceDate BETWEEN :fromDate AND :toDate
            GROUP BY a.status
            """)
    List<Object[]> summarizeBatchAttendance(
            @Param("batchId") Long batchId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT a
            FROM Attendance a
            WHERE a.learner.id = :learnerId
              AND a.batch.id = :batchId
              AND a.attendanceDate = :date
            """)
    Optional<Attendance> findAttendanceForUpdate(
            @Param("learnerId") Long learnerId,
            @Param("batchId") Long batchId,
            @Param("date") LocalDate date
    );
}
