package com.calibo.attendance.attendance.mapper;

import com.calibo.attendance.attendance.dto.AttendanceResponse;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Component
public class AttendanceMapper {

    private final LearnerMapper learnerMapper;

    private final BatchMapper batchMapper;

    public AttendanceMapper(
            LearnerMapper learnerMapper,
            BatchMapper batchMapper
    ) {

        this.learnerMapper = learnerMapper;
        this.batchMapper = batchMapper;
    }

    public AttendanceResponse toResponse(
            Attendance attendance
    ) {

        Objects.requireNonNull(
                attendance,
                "Attendance is required"
        );

        return new AttendanceResponse(
                attendance.getId(),

                learnerMapper.toSummary(
                        attendance.getLearner()
                ),

                batchMapper.toSummary(
                        attendance.getBatch()
                ),

                attendance.getAttendanceDate(),
                attendance.getStatus(),
                attendance.getLeaveFraction(),

                attendance.getLeaveApplication() == null
                        ? null
                        : attendance.getLeaveApplication().getId(),

                attendance.getMarkedBy() == null
                        ? null
                        : attendance.getMarkedBy().getId(),

                attendance.getMarkedBy() == null
                        ? null
                        : attendance.getMarkedBy().getFullName(),

                attendance.getRemarks(),
                attendance.getCreatedAt(),
                attendance.getUpdatedAt(),
                attendance.getVersion()
        );
    }

    public AttendanceResponse toPendingResponse(
            Learner learner,
            Batch batch,
            LocalDate attendanceDate
    ) {

        Objects.requireNonNull(
                learner,
                "Learner is required"
        );

        Objects.requireNonNull(
                batch,
                "Batch is required"
        );

        Objects.requireNonNull(
                attendanceDate,
                "Attendance date is required"
        );

        return new AttendanceResponse(
                null,
                learnerMapper.toSummary(learner),
                batchMapper.toSummary(batch),
                attendanceDate,
                AttendanceStatus.PENDING,
                new BigDecimal("0.0"),
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}