package com.calibo.attendance.assignment.service;

import com.calibo.attendance.assignment.dto.*;
import com.calibo.attendance.chatbot.activity.ActivityTrackingService;
import com.calibo.attendance.chatbot.activity.ActivityEventType;
import com.calibo.attendance.chatbot.activity.ActivityModule;
import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.assignment.entity.TrainerBatch;
import com.calibo.attendance.notification.service.NotificationEventService;
import com.calibo.attendance.assignment.mapper.AssignmentMapper;
import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.assignment.repository.TrainerBatchRepository;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.ActiveActor;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.common.enums.BatchStatus;
import com.calibo.attendance.common.exception.*;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.repository.TrainerRepository;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.calibo.attendance.settings.service.SystemSettingsReader;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AssignmentService {

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    private final LearnerBatchRepository learnerBatchRepository;
    private final TrainerBatchRepository trainerBatchRepository;
    private final LearnerRepository learnerRepository;
    private final TrainerRepository trainerRepository;
    private final BatchRepository batchRepository;
    private final UserRepository userRepository;
    private final AssignmentMapper assignmentMapper;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;
    private final NotificationEventService notificationEventService;
    private final ActivityTrackingService activityTrackingService;

    public AssignmentService(
            LearnerBatchRepository learnerBatchRepository,
            TrainerBatchRepository trainerBatchRepository,
            LearnerRepository learnerRepository,
            TrainerRepository trainerRepository,
            BatchRepository batchRepository,
            UserRepository userRepository,
            AssignmentMapper assignmentMapper,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader,
            NotificationEventService notificationEventService,
            ActivityTrackingService activityTrackingService) {

        this.learnerBatchRepository = learnerBatchRepository;
        this.trainerBatchRepository = trainerBatchRepository;
        this.learnerRepository = learnerRepository;
        this.trainerRepository = trainerRepository;
        this.batchRepository = batchRepository;
        this.userRepository = userRepository;
        this.assignmentMapper = assignmentMapper;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService = resourceAuthorizationService;
        this.settingsReader = settingsReader;
        this.notificationEventService = notificationEventService;
        this.activityTrackingService = activityTrackingService;
    }

    @Transactional
    public LearnerAssignmentResponse assignLearner(
            AssignLearnerRequest request) {

        authorizationService.requirePermission(
                Permission.ASSIGNMENT_CREATE);

        Learner learner = learnerRepository
                .findByIdForUpdate(request.learnerId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));

        Batch batch = findBatchForUpdate(request.batchId());

        validateLearnerAssignment(request, learner, batch);

        LearnerBatch assignment = new LearnerBatch(
                learner,
                batch,
                request.assignedFrom(),
                request.assignedTo(),
                currentUser());

        LearnerBatch saved =
        learnerBatchRepository.saveAndFlush(assignment);

        notificationEventService.onBatchAssigned(
                learner.getUser(),
                batch.getBatchName());

        return assignmentMapper.toLearnerResponse(
                saved,
                today());
    }

    @Transactional
    public TrainerAssignmentResponse assignTrainer(
            AssignTrainerRequest request) {

        authorizationService.requirePermission(
                Permission.ASSIGNMENT_CREATE);
        boolean allowMultipleTrainers =
                settingsReader.lockMultipleTrainerPolicy();

        Trainer trainer = trainerRepository
                .findByIdForUpdate(request.trainerId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Trainer not found"));

        Batch batch = findBatchForUpdate(request.batchId());

        validateTrainerAssignment(request, trainer, batch, allowMultipleTrainers);

        TrainerBatch assignment = new TrainerBatch(
                trainer,
                batch,
                request.assignedFrom(),
                request.assignedTo(),
                currentUser());

        TrainerBatch saved =
                trainerBatchRepository.saveAndFlush(assignment);

        notificationEventService.onBatchAssigned(
                trainer.getUser(),
                batch.getBatchName());

        return assignmentMapper.toTrainerResponse(
                saved,
                today());
    }

    @Transactional(readOnly = true, noRollbackFor = {
            BusinessRuleException.class, ConflictException.class, BadRequestException.class})
    void validateLearnerAssignment(AssignLearnerRequest request,
            Learner learner, Batch batch) {
        if (!learner.getUser().isActive()) {
            throw new BusinessRuleException(
                    "Learner account is inactive");
        }

        validateAssignmentDates(
                batch,
                request.assignedFrom(),
                request.assignedTo());

        if (request.assignedFrom().isBefore(
                learner.getEnrollmentDate())) {

            throw new BusinessRuleException(
                    "Assignment cannot precede enrollment");
        }

        LocalDate end = request.assignedTo() == null
                ? LocalDate.of(9999, 12, 31)
                : request.assignedTo();

        if (!learnerBatchRepository
                .findOverlappingAssignments(
                        learner.getId(),
                        request.assignedFrom(),
                        end)
                .isEmpty()) {

            throw new ConflictException(
                    "Learner already has an overlapping assignment");
        }
    }

    @Transactional(readOnly = true, noRollbackFor = {
            BusinessRuleException.class, ConflictException.class, BadRequestException.class})
    void validateTrainerAssignment(AssignTrainerRequest request,
            Trainer trainer, Batch batch, boolean allowMultipleTrainers) {
        if (!trainer.getUser().isActive()) {
            throw new BusinessRuleException(
                    "Trainer account is inactive");
        }

        validateAssignmentDates(
                batch,
                request.assignedFrom(),
                request.assignedTo());

        if (trainer.getJoiningDate() != null
                && request.assignedFrom().isBefore(trainer.getJoiningDate())) {

            throw new BusinessRuleException(
                    "Assignment cannot precede joining date");
        }

        LocalDate end = request.assignedTo() == null
                ? LocalDate.of(9999, 12, 31)
                : request.assignedTo();

        List<TrainerBatch> overlappingAssignments =
                trainerBatchRepository
                        .findOverlappingBatchAssignments(
                                batch.getId(),
                                request.assignedFrom(),
                                end);

        boolean duplicateAssignment =
                overlappingAssignments.stream()
                        .anyMatch(existing ->
                                existing.getTrainer().getId()
                                        .equals(trainer.getId()));

        if (duplicateAssignment) {
            throw new ConflictException(
                    "Trainer already has an overlapping assignment");
        }

        if (!allowMultipleTrainers
                && !overlappingAssignments.isEmpty()) {

            throw new BusinessRuleException(
                    "Multiple trainers are not allowed "
                    + "for overlapping dates in this batch");
        }
    }

    public List<LearnerAssignmentResponse> getBatchRoster(
            Long batchId,
            LocalDate date) {

        authorizationService.requireAdminOrTrainer();

        authorizationService.requirePermission(
                Permission.ASSIGNMENT_READ);

        LocalDate referenceDate =
                date == null ? today() : date;

        resourceAuthorizationService.requireBatchReadAccess(
                batchId, referenceDate);

        findBatch(batchId);

        return learnerBatchRepository
                .findActiveRosterOnDate(
                        batchId, referenceDate)
                .stream()
                .map(assignment ->
                        assignmentMapper.toLearnerResponse(
                                assignment, referenceDate))
                .toList();
    }

    public record RosterEntry(LearnerAssignmentResponse assignment, String email, String phone) {}

    public List<RosterEntry> currentTrainerRoster(Long batchId) {
        authorizationService.requireTrainer();
        authorizationService.requirePermission(Permission.ASSIGNMENT_READ);
        LocalDate day = today();
        resourceAuthorizationService.requireBatchReadAccess(batchId, day);
        return learnerBatchRepository.findActiveRosterOnDate(batchId, day).stream()
                .map(row -> {
                    User user = row.getLearner().getUser();
                    return new RosterEntry(assignmentMapper.toLearnerResponse(row, day),
                            user.isActive() ? user.getEmail() : null,
                            user.isActive() ? user.getPhone() : null);
                }).toList();
    }

    public List<TrainerAssignmentResponse> getBatchTrainers(
            Long batchId,
            LocalDate date) {

        authorizationService.requireAdminOrTrainer();

        authorizationService.requirePermission(
                Permission.ASSIGNMENT_READ);

        LocalDate referenceDate =
                date == null ? today() : date;

        resourceAuthorizationService.requireBatchReadAccess(
                batchId, referenceDate);

        findBatch(batchId);

        return trainerBatchRepository
                .findBatchTrainersOnDate(
                        batchId, referenceDate)
                .stream()
                .map(assignment ->
                        assignmentMapper.toTrainerResponse(
                                assignment, referenceDate))
                .toList();
    }

    private void validateAssignmentDates(
            Batch batch,
            LocalDate from,
            LocalDate to) {

        if (batch.getStatus() != BatchStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "Assignments require an active batch");
        }

        if (from == null) {
            throw new BadRequestException(
                    "Assignment start date is required");
        }

        if (to != null && to.isBefore(from)) {
            throw new BadRequestException(
                    "Invalid assignment date range");
        }

        if (from.isBefore(batch.getStartDate())) {
            throw new BusinessRuleException(
                    "Assignment cannot precede batch start");
        }

        if (batch.getEndDate() != null) {

            if (from.isAfter(batch.getEndDate())
                    || to == null
                    || to.isAfter(batch.getEndDate())) {

                throw new BusinessRuleException(
                        "Assignment must remain within batch dates");
            }
        }
    }

    private Batch findBatch(Long batchId) {

        return batchRepository.findById(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));
    }

    private Batch findBatchForUpdate(Long batchId) {

        return batchRepository.findByIdForUpdate(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));
    }

    private User currentUser() {
        return ActiveActor.require(authorizationService, userRepository);
    }

    private LocalDate today() {

    return settingsReader.today();
}

    @Transactional
    public LearnerAssignmentResponse transferLearner(
            TransferLearnerRequest request) {

        authorizationService.requirePermission(
                Permission.LEARNER_TRANSFER);

        LocalDate transferDate = request.transferDate();

        if (transferDate == null
                || !transferDate.isAfter(today())) {

            throw new BusinessRuleException(
                    "Transfer date must be a future date");
        }

        Learner learner = learnerRepository
                .findByIdForUpdate(request.learnerId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));

        if (!learner.getUser().isActive()) {

            throw new BusinessRuleException(
                    "Learner account is inactive");
        }

        LearnerBatch previous = learnerBatchRepository
                .findAssignmentOnDate(
                        learner.getId(),
                        transferDate.minusDays(1))
                .orElseThrow(() ->
                        new BusinessRuleException(
                                "No previous assignment found"));

        if (previous.getBatch().getId()
                .equals(request.targetBatchId())) {

            throw new BusinessRuleException(
                    "Learner already belongs to the target batch");
        }

        Long sourceId = previous.getBatch().getId();
        Long targetId = request.targetBatchId();

        // Lock batches in a consistent order.
        findBatchForUpdate(Math.min(sourceId, targetId));
        findBatchForUpdate(Math.max(sourceId, targetId));

        Batch targetBatch = findBatch(targetId);

        validateAssignmentDates(
                targetBatch,
                transferDate,
                targetBatch.getEndDate());

        previous.setAssignedTo(
                transferDate.minusDays(1));

        learnerBatchRepository.saveAndFlush(previous);

        // Reuse the existing assignment rules.
        return assignLearner(
                new AssignLearnerRequest(
                        learner.getId(),
                        targetBatch.getId(),
                        transferDate,
                        targetBatch.getEndDate()));
    }

    @Transactional
    public LearnerAssignmentResponse endLearnerAssignment(
            Long assignmentId,
            EndAssignmentRequest request) {

        authorizationService.requirePermission(
                Permission.ASSIGNMENT_END);

        LearnerBatch assignment =
                learnerBatchRepository.findById(assignmentId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Learner assignment not found"));

        learnerRepository.findByIdForUpdate(
                assignment.getLearner().getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));

        findBatchForUpdate(
                assignment.getBatch().getId());

        validateTerminationDate(
                assignment.getAssignedFrom(),
                assignment.getAssignedTo(),
                assignment.getBatch().getEndDate(),
                request.assignedTo());

        assignment.setAssignedTo(request.assignedTo());

        return assignmentMapper.toLearnerResponse(
                learnerBatchRepository.saveAndFlush(assignment),
                today());
    }

    @Transactional
    public TrainerAssignmentResponse endTrainerAssignment(
            Long assignmentId,
            EndAssignmentRequest request) {

        authorizationService.requirePermission(
                Permission.ASSIGNMENT_END);

        TrainerBatch assignment =
                trainerBatchRepository.findById(assignmentId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Trainer assignment not found"));

        trainerRepository.findByIdForUpdate(
                assignment.getTrainer().getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Trainer not found"));

        findBatchForUpdate(
                assignment.getBatch().getId());

        validateTerminationDate(
                assignment.getAssignedFrom(),
                assignment.getAssignedTo(),
                assignment.getBatch().getEndDate(),
                request.assignedTo());

        assignment.setAssignedTo(request.assignedTo());

        return assignmentMapper.toTrainerResponse(
                trainerBatchRepository.saveAndFlush(assignment),
                today());
    }

    public Page<LearnerAssignmentResponse> getLearnerHistory(
            Long learnerId,
            int page,
            int size) {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.ASSIGNMENT_READ);

        validatePagination(page, size);

        if (!learnerRepository.existsById(learnerId)) {

            throw new ResourceNotFoundException(
                    "Learner not found");
        }

        LocalDate referenceDate = today();

        return learnerBatchRepository
                .findByLearner_IdOrderByAssignedFromDesc(
                        learnerId,
                        PageRequest.of(page, size))
                .map(assignment ->
                        assignmentMapper.toLearnerResponse(
                                assignment, referenceDate));
    }

    public Page<TrainerAssignmentResponse> getTrainerHistory(
            Long trainerId,
            int page,
            int size) {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.ASSIGNMENT_READ);

        validatePagination(page, size);

        if (!trainerRepository.existsById(trainerId)) {

            throw new ResourceNotFoundException(
                    "Trainer not found");
        }

        LocalDate referenceDate = today();

        return trainerBatchRepository
                .findByTrainer_Id(
                        trainerId,
                        PageRequest.of(
                                page,
                                size,
                                Sort.by("assignedFrom")
                                        .descending()
                                        .and(Sort.by("id")
                                                .descending())))
                .map(assignment ->
                        assignmentMapper.toTrainerResponse(
                                assignment, referenceDate));
    }

    // Explicit extension only; never alter the original assignment start.
    @Transactional
    public LearnerAssignmentResponse extendLearnerAssignment(Long id, EndAssignmentRequest request) {
        authorizationService.requireAdmin();
        authorizationService.requirePermission(Permission.ASSIGNMENT_UPDATE);
        LearnerBatch initial = learnerBatchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learner assignment not found"));
        Learner learner = learnerRepository.findByIdForUpdate(initial.getLearner().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
        Batch batch = findBatchForUpdate(initial.getBatch().getId());
        entityManager.refresh(initial, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        validateExtension(batch, initial.getAssignedFrom(), initial.getAssignedTo(), request.assignedTo());
        if (!learner.getUser().isActive()) throw new BusinessRuleException("Learner account is inactive");
        if (learnerBatchRepository.findOverlappingAssignments(learner.getId(),
                initial.getAssignedTo().plusDays(1), request.assignedTo()).stream()
                .anyMatch(other -> !other.getId().equals(id))) {
            throw new ConflictException("Learner already has an overlapping assignment");
        }
        LocalDate oldEnd = initial.getAssignedTo();
        initial.setAssignedTo(request.assignedTo());
        LearnerBatch saved = learnerBatchRepository.saveAndFlush(initial);
        activityTrackingService.recordForUser(authorizationService.getCurrentUser().userId(),
                learner.getUser().getId(), ActivityEventType.LEARNER_ASSIGNMENT_EXTENDED,
                ActivityModule.ASSIGNMENT, "LEARNER_BATCH", id, "Assignment extended",
                "Assignment end date changed from " + oldEnd + " to " + request.assignedTo());
        notificationEventService.onAssignmentExtended(learner.getUser(), batch.getBatchName(),
                oldEnd, request.assignedTo());
        return assignmentMapper.toLearnerResponse(saved, today());
    }

    @Transactional
    public TrainerAssignmentResponse extendTrainerAssignment(Long id, EndAssignmentRequest request) {
        authorizationService.requireAdmin();
        authorizationService.requirePermission(Permission.ASSIGNMENT_UPDATE);
        boolean multiple = settingsReader.lockMultipleTrainerPolicy();
        TrainerBatch initial = trainerBatchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer assignment not found"));
        Trainer trainer = trainerRepository.findByIdForUpdate(initial.getTrainer().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found"));
        Batch batch = findBatchForUpdate(initial.getBatch().getId());
        entityManager.refresh(initial, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        validateExtension(batch, initial.getAssignedFrom(), initial.getAssignedTo(), request.assignedTo());
        if (!trainer.getUser().isActive()) throw new BusinessRuleException("Trainer account is inactive");
        if (trainerBatchRepository.findOverlappingBatchAssignments(batch.getId(),
                initial.getAssignedTo().plusDays(1), request.assignedTo()).stream()
                .anyMatch(other -> !other.getId().equals(id) &&
                        (!multiple || other.getTrainer().getId().equals(trainer.getId())))) {
            throw new ConflictException("Trainer assignment conflicts with existing assignments or policy");
        }
        LocalDate oldEnd = initial.getAssignedTo();
        initial.setAssignedTo(request.assignedTo());
        TrainerBatch saved = trainerBatchRepository.saveAndFlush(initial);
        activityTrackingService.recordForUser(authorizationService.getCurrentUser().userId(),
                trainer.getUser().getId(), ActivityEventType.TRAINER_ASSIGNMENT_EXTENDED,
                ActivityModule.ASSIGNMENT, "TRAINER_BATCH", id, "Assignment extended",
                "Assignment end date changed from " + oldEnd + " to " + request.assignedTo());
        notificationEventService.onAssignmentExtended(trainer.getUser(), batch.getBatchName(),
                oldEnd, request.assignedTo());
        return assignmentMapper.toTrainerResponse(saved, today());
    }

    private void validateExtension(Batch batch, LocalDate from, LocalDate oldEnd, LocalDate newEnd) {
        if (oldEnd == null || newEnd == null || !newEnd.isAfter(oldEnd)) {
            throw new BusinessRuleException("New assignment end date must be later than the existing end date");
        }
        if (oldEnd.isBefore(today())) {
            throw new BusinessRuleException("Expired assignments cannot be extended retrospectively");
        }
        validateAssignmentDates(batch, from, newEnd);
    }

    private void validateTerminationDate(
            LocalDate assignedFrom,
            LocalDate existingEnd,
            LocalDate batchEnd,
            LocalDate requestedEnd) {

        if (requestedEnd == null) {

            throw new BadRequestException(
                    "Assignment end date is required");
        }

        if (requestedEnd.isBefore(today())) {

            throw new BusinessRuleException(
                    "Assignment cannot be ended retrospectively");
        }

        if (requestedEnd.isBefore(assignedFrom)) {

            throw new BusinessRuleException(
                    "End date cannot precede assignment start");
        }

        if (batchEnd != null
        && requestedEnd.isAfter(batchEnd)) {

            throw new BusinessRuleException(
                    "End date cannot exceed batch end date");
        }

        if (existingEnd != null
                && requestedEnd.isAfter(existingEnd)) {

            throw new BusinessRuleException(
                    "Ending an assignment cannot extend it");
        }
    }

    private void validatePagination(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }
    }

}
