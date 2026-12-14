package com.calibo.attendance.leave.repository;

import com.calibo.attendance.common.enums.LeaveDecision;
import com.calibo.attendance.leave.entity.LeaveApproval;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface LeaveApprovalRepository
        extends JpaRepository<LeaveApproval, Long> {

    Optional<LeaveApproval> findByLeaveApplication_Id(
            Long leaveApplicationId
    );

    boolean existsByLeaveApplication_Id(
            Long leaveApplicationId
    );

    Page<LeaveApproval>
    findByReviewedBy_IdOrderByReviewedAtDescIdDesc(
            Long reviewerId,
            Pageable pageable
    );

    Page<LeaveApproval>
    findByDecisionOrderByReviewedAtDescIdDesc(
            LeaveDecision decision,
            Pageable pageable
    );

    Page<LeaveApproval>
    findByReviewedAtGreaterThanEqualAndReviewedAtLessThan(
            Instant fromTime,
            Instant toTime,
            Pageable pageable
    );

    long countByDecision(LeaveDecision decision);

    long countByReviewedBy_Id(Long reviewerId);
}