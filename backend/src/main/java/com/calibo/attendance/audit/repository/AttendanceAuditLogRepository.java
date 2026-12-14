package com.calibo.attendance.audit.repository;

import com.calibo.attendance.audit.entity.AttendanceAuditLog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface AttendanceAuditLogRepository
        extends JpaRepository<AttendanceAuditLog, Long> {

    Page<AttendanceAuditLog>
    findByAttendance_IdOrderByChangedAtDescIdDesc(
            Long attendanceId,
            Pageable pageable
    );

    Page<AttendanceAuditLog>
    findByChangedBy_IdOrderByChangedAtDescIdDesc(
            Long userId,
            Pageable pageable
    );

    long countByAttendance_Id(Long attendanceId);

    @Query("""
            SELECT al
            FROM AttendanceAuditLog al
            WHERE al.attendance.batch.id = :batchId
              AND al.changedAt >= :fromTime
              AND al.changedAt < :toTime
            ORDER BY al.changedAt DESC, al.id DESC
            """)
    Page<AttendanceAuditLog> findBatchAuditHistory(
            @Param("batchId") Long batchId,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable
    );

    @Query("""
            SELECT al
            FROM AttendanceAuditLog al
            WHERE al.attendance.learner.id = :learnerId
            ORDER BY al.changedAt DESC, al.id DESC
            """)
    Page<AttendanceAuditLog> findLearnerAuditHistory(
            @Param("learnerId") Long learnerId,
            Pageable pageable
    );
}