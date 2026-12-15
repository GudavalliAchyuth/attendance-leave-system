package com.calibo.attendance.assignment.mapper;

import com.calibo.attendance.assignment.dto.LearnerAssignmentResponse;
import com.calibo.attendance.assignment.dto.TrainerAssignmentResponse;
import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.assignment.entity.TrainerBatch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.trainer.mapper.TrainerMapper;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Objects;

@Component
public class AssignmentMapper {

    private final LearnerMapper learnerMapper;

    private final TrainerMapper trainerMapper;

    private final BatchMapper batchMapper;

    public AssignmentMapper(
            LearnerMapper learnerMapper,
            TrainerMapper trainerMapper,
            BatchMapper batchMapper
    ) {

        this.learnerMapper = learnerMapper;
        this.trainerMapper = trainerMapper;
        this.batchMapper = batchMapper;
    }

    public LearnerAssignmentResponse toLearnerResponse(
            LearnerBatch assignment,
            LocalDate referenceDate
    ) {

        Objects.requireNonNull(
                assignment,
                "Learner assignment is required"
        );

        Objects.requireNonNull(
                referenceDate,
                "Reference date is required"
        );

        return new LearnerAssignmentResponse(
                assignment.getId(),
                learnerMapper.toSummary(
                        assignment.getLearner()
                ),
                batchMapper.toSummary(
                        assignment.getBatch()
                ),
                assignment.getAssignedFrom(),
                assignment.getAssignedTo(),
                assignment.isOpenEnded(),
                assignment.isAssignedOn(referenceDate),
                assignment.getAssignedBy().getId(),
                assignment.getAssignedBy().getFullName(),
                assignment.getCreatedAt()
        );
    }

    public TrainerAssignmentResponse toTrainerResponse(
            TrainerBatch assignment,
            LocalDate referenceDate
    ) {

        Objects.requireNonNull(
                assignment,
                "Trainer assignment is required"
        );

        Objects.requireNonNull(
                referenceDate,
                "Reference date is required"
        );

        return new TrainerAssignmentResponse(
                assignment.getId(),
                trainerMapper.toSummary(
                        assignment.getTrainer()
                ),
                batchMapper.toSummary(
                        assignment.getBatch()
                ),
                assignment.getAssignedFrom(),
                assignment.getAssignedTo(),
                assignment.isOpenEnded(),
                assignment.isAssignedOn(referenceDate),
                assignment.getAssignedBy().getId(),
                assignment.getAssignedBy().getFullName(),
                assignment.getCreatedAt()
        );
    }
}