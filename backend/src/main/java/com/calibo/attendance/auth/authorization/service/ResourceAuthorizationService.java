
package com.calibo.attendance.auth.authorization.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.assignment.repository.TrainerBatchRepository;
import com.calibo.attendance.auth.authorization.model.AuthenticatedUserContext;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.common.exception.ForbiddenException;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.trainer.repository.TrainerRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class ResourceAuthorizationService {

    private final AuthorizationService authorizationService;
    private final LearnerRepository learnerRepository;
    private final TrainerRepository trainerRepository;
    private final LearnerBatchRepository learnerBatchRepository;
    private final TrainerBatchRepository trainerBatchRepository;

    public ResourceAuthorizationService(
            AuthorizationService authorizationService,
            LearnerRepository learnerRepository,
            TrainerRepository trainerRepository,
            LearnerBatchRepository learnerBatchRepository,
            TrainerBatchRepository trainerBatchRepository) {

        this.authorizationService = authorizationService;
        this.learnerRepository = learnerRepository;
        this.trainerRepository = trainerRepository;
        this.learnerBatchRepository = learnerBatchRepository;
        this.trainerBatchRepository = trainerBatchRepository;
    }

    // =========================================
    // Current user profile identifiers
    // =========================================

    public Long getCurrentLearnerId() {

        authorizationService.requireLearner();

        Long userId = authorizationService
                .getCurrentUser()
                .userId();

        return learnerRepository.findByUser_Id(userId)
                .filter(learner -> learner.getUser().isActive())
                .map(learner -> learner.getId())
                .orElseThrow(this::forbidden);
    }

    public Long getCurrentTrainerId() {

        authorizationService.requireTrainer();

        Long userId = authorizationService
                .getCurrentUser()
                .userId();

        return trainerRepository.findByUser_Id(userId)
                .filter(trainer -> trainer.getUser().isActive())
                .map(trainer -> trainer.getId())
                .orElseThrow(this::forbidden);
    }

    // =========================================
    // Resource ownership
    // =========================================

    public void requireUserOwnership(Long userId) {

        requireValidId(userId);

        authorizationService.requireCurrentUser(userId);
    }

    public void requireLearnerOwnership(Long learnerId) {

        requireValidId(learnerId);

        if (!Objects.equals(
                getCurrentLearnerId(),
                learnerId)) {

            throw forbidden();
        }
    }

    public void requireTrainerOwnership(Long trainerId) {

        requireValidId(trainerId);

        if (!Objects.equals(
                getCurrentTrainerId(),
                trainerId)) {

            throw forbidden();
        }
    }

    // =========================================
    // Trainer batch authorization
    // =========================================

    public void requireTrainerBatchAccess(
            Long batchId,
            LocalDate date) {

        requireValidId(batchId);
        requireValidDate(date);

        Long trainerId = getCurrentTrainerId();

        long assignments = trainerBatchRepository
                .countTrainerAssignmentsOnDate(
                        trainerId,
                        batchId,
                        date
                );

        if (assignments == 0) {

            throw forbidden();
        }
    }

    // Read-only scope for history; marking still requires access to its exact date.
    public java.util.Set<LocalDate> requireTrainerHistoryDates(
            Long batchId, LocalDate fromDate, LocalDate toDate) {
        requireValidId(batchId);
        requireValidDate(fromDate);
        requireValidDate(toDate);
        if (toDate.isBefore(fromDate) || java.time.temporal.ChronoUnit.DAYS.between(fromDate, toDate) > 365) {
            throw new com.calibo.attendance.common.exception.BadRequestException("Invalid history date range");
        }
        Long trainerId = getCurrentTrainerId();
        var dates = new java.util.HashSet<LocalDate>();
        for (var assignment : trainerBatchRepository.findOverlappingBatchAssignments(batchId, fromDate, toDate)) {
            if (!Objects.equals(trainerId, assignment.getTrainer().getId())) continue;
            LocalDate start = assignment.getAssignedFrom().isAfter(fromDate) ? assignment.getAssignedFrom() : fromDate;
            LocalDate end = assignment.getAssignedTo() != null && assignment.getAssignedTo().isBefore(toDate)
                    ? assignment.getAssignedTo() : toDate;
            for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) dates.add(date);
        }
        if (dates.isEmpty()) throw forbidden();
        return java.util.Set.copyOf(dates);
    }

    public List<Long> getAssignedTrainerBatchIds(
            LocalDate date) {

        requireValidDate(date);

        Long trainerId = getCurrentTrainerId();

        return trainerBatchRepository
                .findTrainerAssignmentsOnDate(
                        trainerId,
                        date
                )
                .stream()
                .map(assignment ->
                        assignment.getBatch().getId()
                )
                .distinct()
                .toList();
    }

    // =========================================
    // Learner batch authorization
    // =========================================

    public void requireLearnerBatchAccess(
            Long batchId,
            LocalDate date) {

        requireValidId(batchId);
        requireValidDate(date);

        Long learnerId = getCurrentLearnerId();

        requireLearnerAssignment(
                learnerId,
                batchId,
                date
        );
    }

    // =========================================
    // General batch read authorization
    // =========================================

    public void requireBatchReadAccess(
            Long batchId,
            LocalDate date) {

        requireValidId(batchId);
        requireValidDate(date);

        authorizationService.requirePermission(
                Permission.BATCH_READ
        );

        AuthenticatedUserContext currentUser =
                authorizationService.getCurrentUser();

        switch (currentUser.role()) {

            case ADMIN -> {
                return;
            }

            case TRAINER ->
                    requireTrainerBatchAccess(
                            batchId,
                            date
                    );

            case LEARNER ->
                    requireLearnerBatchAccess(
                            batchId,
                            date
                    );
        }
    }

    // =========================================
    // Learner resource authorization
    // =========================================

    public void requireLearnerReadAccess(
            Long learnerId,
            LocalDate date) {

        requireValidId(learnerId);
        requireValidDate(date);

        AuthenticatedUserContext currentUser =
                authorizationService.getCurrentUser();

        switch (currentUser.role()) {

            case ADMIN -> {

                authorizationService.requirePermission(
                        Permission.LEARNER_READ
                );
            }

            case TRAINER -> {

                authorizationService.requirePermission(
                        Permission.LEARNER_READ
                );

                requireTrainerLearnerAccess(
                        learnerId,
                        date
                );
            }

            case LEARNER ->
                    requireLearnerOwnership(learnerId);
        }
    }

    public void requireTrainerLearnerAccess(
            Long learnerId,
            LocalDate date) {

        requireValidId(learnerId);
        requireValidDate(date);

        authorizationService.requireTrainer();

        Long batchId = learnerBatchRepository
                .findAssignmentOnDate(
                        learnerId,
                        date
                )
                .map(assignment ->
                        assignment.getBatch().getId()
                )
                .orElseThrow(this::forbidden);

        requireTrainerBatchAccess(
                batchId,
                date
        );
    }

    // =========================================
    // Attendance authorization
    // =========================================

    public void requireAttendanceReadAccess(
            Long learnerId,
            Long batchId,
            LocalDate attendanceDate) {

        requireValidId(learnerId);
        requireValidId(batchId);
        requireValidDate(attendanceDate);

        AuthenticatedUserContext currentUser =
                authorizationService.getCurrentUser();

        switch (currentUser.role()) {

            case ADMIN ->

                    authorizationService.requirePermission(
                            Permission.ATTENDANCE_READ_ALL
                    );

            case TRAINER -> {

                authorizationService.requirePermission(
                        Permission.ATTENDANCE_READ_ASSIGNED
                );

                requireTrainerBatchAccess(
                        batchId,
                        attendanceDate
                );

                requireLearnerAssignment(
                        learnerId,
                        batchId,
                        attendanceDate
                );
            }

            case LEARNER -> {

                authorizationService.requirePermission(
                        Permission.ATTENDANCE_READ_OWN
                );

                requireLearnerOwnership(learnerId);
            }
        }
    }

    public void requireAttendanceMarkAccess(
            Long learnerId,
            Long batchId,
            LocalDate attendanceDate) {

        requireAttendanceWriteAccess(
                Permission.ATTENDANCE_MARK,
                learnerId,
                batchId,
                attendanceDate
        );
    }

    public void requireAttendanceCorrectionAccess(
            Long learnerId,
            Long batchId,
            LocalDate attendanceDate) {

        requireAttendanceWriteAccess(
                Permission.ATTENDANCE_CORRECT,
                learnerId,
                batchId,
                attendanceDate
        );
    }

    private void requireAttendanceWriteAccess(
            Permission permission,
            Long learnerId,
            Long batchId,
            LocalDate attendanceDate) {

        requireValidId(learnerId);
        requireValidId(batchId);
        requireValidDate(attendanceDate);

        authorizationService.requireAdminOrTrainer();

        authorizationService.requirePermission(permission);

        if (authorizationService.getCurrentUser().isTrainer()) {

            requireTrainerBatchAccess(
                    batchId,
                    attendanceDate
            );
        }

        requireLearnerAssignment(
                learnerId,
                batchId,
                attendanceDate
        );

        boolean activeLearner = learnerRepository
                .findById(learnerId)
                .map(learner ->
                        learner.getUser().isActive()
                )
                .orElse(false);

        if (!activeLearner) {

            throw forbidden();
        }
    }

    // =========================================
    // Leave read authorization
    // =========================================

    public void requireLeaveReadAccess(
            Long learnerId,
            LocalDate scopeDate) {

        requireValidId(learnerId);
        requireValidDate(scopeDate);

        AuthenticatedUserContext currentUser =
                authorizationService.getCurrentUser();

        switch (currentUser.role()) {

            case ADMIN ->

                    authorizationService.requirePermission(
                            Permission.LEAVE_READ_ALL
                    );

            case TRAINER -> {

                authorizationService.requirePermission(
                        Permission.LEAVE_READ_ASSIGNED
                );

                requireTrainerLearnerAccess(
                        learnerId,
                        scopeDate
                );
            }

            case LEARNER -> {

                authorizationService.requirePermission(
                        Permission.LEAVE_READ_OWN
                );

                requireLearnerOwnership(learnerId);
            }
        }
    }

    // =========================================
    // Assignment validation
    // =========================================

    private void requireLearnerAssignment(
            Long learnerId,
            Long batchId,
            LocalDate date) {

        boolean assigned = learnerBatchRepository
                .findAssignmentOnDate(
                        learnerId,
                        date
                )
                .map(assignment ->
                        Objects.equals(
                                assignment.getBatch().getId(),
                                batchId
                        )
                )
                .orElse(false);

        if (!assigned) {

            throw forbidden();
        }
    }

    // =========================================
    // Input validation
    // =========================================

    private void requireValidId(Long id) {

        if (id == null || id <= 0) {

            throw forbidden();
        }
    }

    private void requireValidDate(LocalDate date) {

        if (date == null) {

            throw forbidden();
        }
    }

    private ForbiddenException forbidden() {

        return new ForbiddenException(
                "You do not have permission to access this resource"
        );
    }
}
