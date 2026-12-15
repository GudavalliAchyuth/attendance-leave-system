package com.calibo.attendance.learner.mapper;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.learner.dto.LearnerResponse;
import com.calibo.attendance.learner.dto.LearnerSummaryResponse;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.user.mapper.UserMapper;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class LearnerMapper {

    private final UserMapper userMapper;

    public LearnerMapper(UserMapper userMapper) {

        this.userMapper = userMapper;
    }

    public LearnerResponse toResponse(
            Learner learner,
            Batch currentBatch
    ) {

        Objects.requireNonNull(
                learner,
                "Learner is required"
        );

        return new LearnerResponse(
                learner.getId(),
                userMapper.toResponse(learner.getUser()),
                learner.getLearnerCode(),
                learner.getInstitution(),
                learner.getEnrollmentDate(),

                currentBatch == null
                        ? null
                        : currentBatch.getId(),

                currentBatch == null
                        ? null
                        : currentBatch.getBatchCode(),

                currentBatch == null
                        ? null
                        : currentBatch.getBatchName(),

                learner.getCreatedAt(),
                learner.getUpdatedAt()
        );
    }

    public LearnerSummaryResponse toSummary(
            Learner learner
    ) {

        Objects.requireNonNull(
                learner,
                "Learner is required"
        );

        return new LearnerSummaryResponse(
                learner.getId(),
                learner.getUser().getId(),
                learner.getLearnerCode(),
                learner.getUser().getFullName(),
                learner.getUser().isActive()
        );
    }
}