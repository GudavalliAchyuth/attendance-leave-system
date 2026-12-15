package com.calibo.attendance.assignment.dto;

import com.calibo.attendance.batch.dto.BatchSummaryResponse;
import com.calibo.attendance.learner.dto.LearnerSummaryResponse;
import com.calibo.attendance.trainer.dto.TrainerSummaryResponse;

import java.time.LocalDate;
import java.util.List;

public record BatchRosterResponse(

        BatchSummaryResponse batch,

        LocalDate rosterDate,

        boolean workingDay,

        boolean holiday,

        long learnerCount,

        long trainerCount,

        List<LearnerSummaryResponse> learners,

        List<TrainerSummaryResponse> trainers

) {

    public BatchRosterResponse {

        learners = learners == null
                ? List.of()
                : List.copyOf(learners);

        trainers = trainers == null
                ? List.of()
                : List.copyOf(trainers);
    }
}