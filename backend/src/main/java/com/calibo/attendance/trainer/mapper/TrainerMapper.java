package com.calibo.attendance.trainer.mapper;

import com.calibo.attendance.trainer.dto.TrainerResponse;
import com.calibo.attendance.trainer.dto.TrainerSummaryResponse;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.user.mapper.UserMapper;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class TrainerMapper {

    private final UserMapper userMapper;

    public TrainerMapper(UserMapper userMapper) {

        this.userMapper = userMapper;
    }

    public TrainerResponse toResponse(
            Trainer trainer,
            List<Long> currentBatchIds
    ) {

        Objects.requireNonNull(
                trainer,
                "Trainer is required"
        );

        return new TrainerResponse(
                trainer.getId(),
                userMapper.toResponse(trainer.getUser()),
                trainer.getTrainerCode(),
                trainer.getSpecialization(),
                trainer.getJoiningDate(),
                currentBatchIds,
                trainer.getCreatedAt(),
                trainer.getUpdatedAt()
        );
    }

    public TrainerSummaryResponse toSummary(
            Trainer trainer
    ) {

        Objects.requireNonNull(
                trainer,
                "Trainer is required"
        );

        return new TrainerSummaryResponse(
                trainer.getId(),
                trainer.getUser().getId(),
                trainer.getTrainerCode(),
                trainer.getUser().getFullName(),
                trainer.getSpecialization(),
                trainer.getUser().isActive()
        );
    }
}