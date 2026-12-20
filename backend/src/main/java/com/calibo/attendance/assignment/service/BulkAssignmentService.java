package com.calibo.attendance.assignment.service;

import com.calibo.attendance.assignment.dto.AssignLearnerRequest;
import com.calibo.attendance.assignment.dto.AssignTrainerRequest;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.chatbot.activity.ActivityEventType;
import com.calibo.attendance.chatbot.activity.ActivityModule;
import com.calibo.attendance.chatbot.activity.ActivityTrackingService;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.BusinessRuleException;
import com.calibo.attendance.common.exception.ConflictException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.repository.TrainerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

@Service
public class BulkAssignmentService {
    private static final int MAX_SELECTION = 50;

    public record Learners(Long batchId, List<Long> learnerIds,
                           LocalDate assignedFrom, LocalDate assignedTo) {}
    public record Trainers(Long trainerId, List<Long> batchIds,
                           LocalDate assignedFrom, LocalDate assignedTo) {}
    public record Issue(Long learnerId, Long trainerId, Long batchId, String message) {}
    public record Result(int total, int eligible, int created, List<Issue> issues) {
        public Result {
            issues = List.copyOf(issues);
        }
    }

    private final AuthorizationService auth;
    private final AssignmentService assignments;
    private final LearnerRepository learners;
    private final TrainerRepository trainers;
    private final BatchRepository batches;
    private final SystemSettingsReader settings;
    private final ActivityTrackingService activity;

    public BulkAssignmentService(AuthorizationService auth, AssignmentService assignments,
            LearnerRepository learners, TrainerRepository trainers, BatchRepository batches,
            SystemSettingsReader settings, ActivityTrackingService activity) {
        this.auth = auth;
        this.assignments = assignments;
        this.learners = learners;
        this.trainers = trainers;
        this.batches = batches;
        this.settings = settings;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public Result previewLearners(Learners request) {
        checkAccess();
        var ids = validate(request);
        Batch batch = batches.findById(request.batchId())
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
        List<Issue> issues = new ArrayList<>();
        for (Long id : ids) {
            try {
                var learner = learners.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
                assignments.validateLearnerAssignment(forLearner(request, id), learner, batch);
            } catch (BadRequestException | BusinessRuleException | ConflictException
                    | ResourceNotFoundException ex) {
                issues.add(new Issue(id, null, batch.getId(), ex.getMessage()));
            }
        }
        return new Result(ids.size(), ids.size() - issues.size(), 0, issues);
    }

    @Transactional(readOnly = true)
    public Result previewTrainers(Trainers request) {
        checkAccess();
        var ids = validate(request);
        Trainer trainer = trainers.findById(request.trainerId())
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found"));
        boolean multiple = settings.isMultipleTrainersAllowed();
        List<Issue> issues = new ArrayList<>();
        for (Long id : ids) {
            try {
                var batch = batches.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
                assignments.validateTrainerAssignment(forTrainer(request, id), trainer, batch, multiple);
            } catch (BadRequestException | BusinessRuleException | ConflictException
                    | ResourceNotFoundException ex) {
                issues.add(new Issue(null, trainer.getId(), id, ex.getMessage()));
            }
        }
        return new Result(ids.size(), ids.size() - issues.size(), 0, issues);
    }

    @Transactional(rollbackFor = Exception.class)
    public Result assignLearners(Learners request) {
        checkAccess();
        var ids = validate(request);
        // Acquire every learner lock before the batch lock, including for concurrent transfers.
        List<Learner> selected = ids.stream().map(id -> learners.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found"))).toList();
        Long actor = auth.getCurrentUser().userId();
        for (Learner learner : selected) {
            var saved = assignments.assignLearner(forLearner(request, learner.getId()));
            activity.recordForUser(actor, learner.getUser().getId(), ActivityEventType.LEARNER_ASSIGNED,
                    ActivityModule.ASSIGNMENT, "LEARNER_BATCH", saved.id(),
                    "Learner assigned", "Assigned to batch " + request.batchId()
                            + " from " + request.assignedFrom() + ".");
        }
        return new Result(ids.size(), ids.size(), ids.size(), List.of());
    }

    @Transactional(rollbackFor = Exception.class)
    public Result assignTrainers(Trainers request) {
        checkAccess();
        var ids = validate(request);
        Long actor = auth.getCurrentUser().userId();
        for (Long id : ids) {
            // The single-assignment service locks the policy, trainer and batch and rechecks conflicts.
            var saved = assignments.assignTrainer(forTrainer(request, id));
            var trainer = trainers.findById(request.trainerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Trainer not found"));
            activity.recordForUser(actor, trainer.getUser().getId(), ActivityEventType.TRAINER_ASSIGNED,
                    ActivityModule.ASSIGNMENT, "TRAINER_BATCH", saved.id(),
                    "Trainer assigned", "Assigned to batch " + id + " from " + request.assignedFrom() + ".");
        }
        return new Result(ids.size(), ids.size(), ids.size(), List.of());
    }

    public record BatchRoster(Long batchId, List<Long> learnerIds, List<Long> trainerIds,
                              LocalDate assignedFrom, LocalDate assignedTo) {
        int total() { return learnerIds.size() + trainerIds.size(); }
        Learners learnersRequest() {
            return new Learners(batchId, learnerIds, assignedFrom, assignedTo);
        }
        Trainers trainerRequest(Long id) {
            return new Trainers(id, List.of(batchId), assignedFrom, assignedTo);
        }
    }

    private BatchRoster checkedRoster(BatchRoster request) {
        checkAccess();
        if (request == null || request.learnerIds() == null || request.trainerIds() == null
                || request.total() < 1 || request.total() > MAX_SELECTION) {
            throw new BadRequestException("Select 1 to 50 people in total");
        }
        var learnerIds = request.learnerIds().isEmpty() ? List.<Long>of()
                : validate(request.learnersRequest());
        var trainerIds = request.trainerIds().isEmpty() ? List.<Long>of()
                : validate(request.batchId(), request.trainerIds(),
                        request.assignedFrom(), request.assignedTo());
        return new BatchRoster(request.batchId(), learnerIds, trainerIds,
                request.assignedFrom(), request.assignedTo());
    }

    @Transactional(readOnly = true)
    public Result previewRoster(BatchRoster request) {
        var r = checkedRoster(request);
        List<Issue> issues = new ArrayList<>();
        if (!r.learnerIds().isEmpty()) {
            issues.addAll(previewLearners(r.learnersRequest()).issues());
        }
        boolean tooMany = r.trainerIds().size() > 1 && !settings.isMultipleTrainersAllowed();
        for (Long id : r.trainerIds()) {
            if (tooMany) {
                issues.add(new Issue(null, id, r.batchId(),
                        "Academy settings allow only one trainer. Select one trainer."));
            } else {
                issues.addAll(previewTrainers(r.trainerRequest(id)).issues());
            }
        }
        return new Result(r.total(), r.total() - issues.size(), 0, issues);
    }

    @Transactional(rollbackFor = Exception.class)
    public Result assignRoster(BatchRoster request) {
        var r = checkedRoster(request);
        // Lock all people in stable order before taking the batch lock.
        if (!r.trainerIds().isEmpty()) {
            boolean multiple = settings.lockMultipleTrainerPolicy();
            if (!multiple && r.trainerIds().size() > 1) {
                throw new BusinessRuleException("Academy settings allow only one trainer");
            }
            for (Long id : r.trainerIds()) {
                trainers.findByIdForUpdate(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Trainer not found"));
            }
        }
        for (Long id : r.learnerIds()) {
            learners.findByIdForUpdate(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
        }
        // Reuse per-person validation, notifications and audit events in this transaction.
        if (!r.learnerIds().isEmpty()) assignLearners(r.learnersRequest());
        for (Long id : r.trainerIds()) assignTrainers(r.trainerRequest(id));
        return new Result(r.total(), r.total(), r.total(), List.of());
    }

    private void checkAccess() {
        auth.requireAdmin();
        auth.requirePermission(Permission.ASSIGNMENT_CREATE);
        auth.requirePermission(Permission.ASSIGNMENT_READ);
    }

    private static List<Long> validate(Learners request) {
        if (request == null) throw new BadRequestException("Request required");
        return validate(request.batchId(), request.learnerIds(), request.assignedFrom(), request.assignedTo());
    }

    private static List<Long> validate(Trainers request) {
        if (request == null) throw new BadRequestException("Request required");
        return validate(request.trainerId(), request.batchIds(), request.assignedFrom(), request.assignedTo());
    }

    private static List<Long> validate(Long target, List<Long> ids, LocalDate from, LocalDate to) {
        if (target == null || target <= 0 || ids == null || ids.isEmpty()
                || ids.size() > MAX_SELECTION || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new BadRequestException("Select a valid target and 1 to 50 valid IDs");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new BadRequestException("Remove duplicate selections");
        }
        if (from == null || (to != null && to.isBefore(from))) {
            throw new BadRequestException("Provide a valid assignment date range");
        }
        return ids.stream().sorted().toList();
    }

    private static AssignLearnerRequest forLearner(Learners r, Long id) {
        return new AssignLearnerRequest(id, r.batchId(), r.assignedFrom(), r.assignedTo());
    }

    private static AssignTrainerRequest forTrainer(Trainers r, Long id) {
        return new AssignTrainerRequest(r.trainerId(), id, r.assignedFrom(), r.assignedTo());
    }
}
