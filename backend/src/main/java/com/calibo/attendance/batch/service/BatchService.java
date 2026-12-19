
package com.calibo.attendance.batch.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.assignment.repository.TrainerBatchRepository;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.batch.dto.*;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.common.enums.BatchStatus;
import com.calibo.attendance.common.exception.*;
import com.calibo.attendance.trainer.dto.TrainerSummaryResponse;
import com.calibo.attendance.trainer.mapper.TrainerMapper;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calibo.attendance.settings.service.SystemSettingsReader;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class BatchService {

    private final BatchRepository batchRepository;
    private final LearnerBatchRepository learnerBatchRepository;
    private final TrainerBatchRepository trainerBatchRepository;
    private final UserRepository userRepository;
    private final BatchMapper batchMapper;
    private final TrainerMapper trainerMapper;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    public BatchService(
            BatchRepository batchRepository,
            LearnerBatchRepository learnerBatchRepository,
            TrainerBatchRepository trainerBatchRepository,
            UserRepository userRepository,
            BatchMapper batchMapper,
            TrainerMapper trainerMapper,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader) {

        this.batchRepository = batchRepository;
        this.learnerBatchRepository = learnerBatchRepository;
        this.trainerBatchRepository = trainerBatchRepository;
        this.userRepository = userRepository;
        this.batchMapper = batchMapper;
        this.trainerMapper = trainerMapper;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService = resourceAuthorizationService;
        this.settingsReader = settingsReader;
    }

    @Transactional
    public BatchResponse createBatch(
            CreateBatchRequest request) {

        authorizationService.requirePermission(
                Permission.BATCH_CREATE);

        String code = normalizeCode(request.batchCode());

        validateDateRange(
                request.startDate(),
                request.endDate());

        if (batchRepository.existsByBatchCode(code)) {

            throw new DuplicateResourceException(
                    "Batch code already exists");
        }

        Batch batch = new Batch(
                code,
                request.batchName().strip(),
                request.courseName().strip(),
                request.startDate(),
                request.endDate(),
                batchMapper.toWorkingDaysArray(
        request.workingDays() == null
                ? settingsReader.getDefaultWorkingDays()
                : request.workingDays()),
                currentUser());

        return toResponse(
                batchRepository.saveAndFlush(batch));
    }

    public Page<BatchResponse> getBatches(
            String keyword,
            BatchStatus status,
            int page,
            int size) {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.BATCH_READ);

        validatePagination(page, size);

        String search = keyword == null
                ? "" : keyword.strip();

        if (search.length() > 255) {

            throw new BadRequestException(
                    "Search keyword is too long");
        }

        return batchRepository.searchBatches(
                search,
                status,
                PageRequest.of(
                        page,
                        size,
                        Sort.by("id").descending()))
                .map(this::toResponse);
    }

    public BatchResponse getBatch(Long batchId) {

        validateId(batchId);

        resourceAuthorizationService
                .requireBatchReadAccess(
                        batchId, today());

        return toResponse(findBatch(batchId));
    }

    public List<BatchResponse> getMyBatches() {

        authorizationService.requirePermission(
                Permission.BATCH_READ);

        LocalDate date = today();

        return switch (
                authorizationService
                        .getCurrentUser().role()) {

            case TRAINER -> trainerBatchRepository
                    .findTrainerAssignmentsOnDate(
                            resourceAuthorizationService
                                    .getCurrentTrainerId(),
                            date)
                    .stream()
                    .map(assignment ->
                            assignment.getBatch())
                    .distinct()
                    .map(this::toResponse)
                    .toList();

            case LEARNER -> learnerBatchRepository
                    .findAssignmentOnDate(
                            resourceAuthorizationService
                                    .getCurrentLearnerId(),
                            date)
                    .map(assignment ->
                            toResponse(
                                    assignment.getBatch()))
                    .map(List::of)
                    .orElseGet(List::of);

            default -> throw new ForbiddenException(
                    "This endpoint is for trainers and learners");
        };
    }

    @Transactional
    public BatchResponse updateBatch(
            Long batchId,
            UpdateBatchRequest request) {

        authorizationService.requirePermission(
                Permission.BATCH_UPDATE);

        Batch batch = findBatchForUpdate(batchId);

        String code = normalizeCode(
                request.batchCode());

        validateDateRange(
                request.startDate(),
                request.endDate());

        if (batchRepository.existsByBatchCodeAndIdNot(
                code, batchId)) {

            throw new DuplicateResourceException(
                    "Batch code already exists");
        }

        Short[] workingDays =
                batchMapper.toWorkingDaysArray(
                        request.workingDays());

        boolean scheduleChanged =
                !batch.getStartDate().equals(
                        request.startDate())
                || !batch.getEndDate().equals(
                        request.endDate())
                || !Arrays.equals(
                        batch.getWorkingDays(),
                        workingDays);

        if (scheduleChanged
                && hasAssignments(batchId)) {

            throw new BusinessRuleException(
                    "Batch schedule cannot be changed "
                    + "after assignments have been created");
        }

        batch.setBatchCode(code);
        batch.setBatchName(
                request.batchName().strip());
        batch.setCourseName(
                request.courseName().strip());

        batch.setDateRange(
                request.startDate(),
                request.endDate());

        batch.setWorkingDays(workingDays);

        return toResponse(
                batchRepository.saveAndFlush(batch));
    }

    @Transactional
    public BatchResponse updateBatchStatus(
            Long batchId,
            UpdateBatchStatusRequest request) {

        authorizationService.requirePermission(
                Permission.BATCH_MANAGE_STATUS);

        Batch batch = findBatchForUpdate(batchId);

        BatchStatus newStatus = request.status();

        if (newStatus == null) {

            throw new BadRequestException(
                    "Batch status is required");
        }

        if (batch.getStatus() == newStatus) {
            return toResponse(batch);
        }

        if (batch.getStatus() == BatchStatus.COMPLETED) {

            throw new BusinessRuleException(
                    "A completed batch cannot be reopened");
        }

        if (newStatus == BatchStatus.COMPLETED
                && today().isBefore(batch.getEndDate())) {

            throw new BusinessRuleException(
                    "Batch cannot be completed before its end date");
        }

        if (newStatus == BatchStatus.ACTIVE
                && today().isAfter(batch.getEndDate())) {

            throw new BusinessRuleException(
                    "An expired batch cannot be activated");
        }

        batch.setStatus(newStatus);

        return toResponse(
                batchRepository.saveAndFlush(batch));
    }

    private boolean hasAssignments(Long batchId) {

        PageRequest firstRecord =
                PageRequest.of(0, 1);

        return learnerBatchRepository
                .findByBatch_Id(batchId, firstRecord)
                .hasContent()

                || trainerBatchRepository
                .findByBatch_Id(batchId, firstRecord)
                .hasContent();
    }

    private BatchResponse toResponse(Batch batch) {

        LocalDate date = today();

        long activeLearnerCount =
                learnerBatchRepository
                        .findActiveRosterOnDate(
                                batch.getId(), date)
                        .size();

        List<TrainerSummaryResponse> trainers =
                trainerBatchRepository
                        .findBatchTrainersOnDate(
                                batch.getId(), date)
                        .stream()
                        .map(assignment ->
                                assignment.getTrainer())
                        .filter(trainer ->
                                trainer.getUser().isActive())
                        .distinct()
                        .map(trainerMapper::toSummary)
                        .toList();

        return batchMapper.toResponse(
                batch,
                activeLearnerCount,
                trainers.size(),
                trainers);
    }

    private Batch findBatch(Long batchId) {

        validateId(batchId);

        return batchRepository.findById(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));
    }

    private Batch findBatchForUpdate(Long batchId) {

        validateId(batchId);

        return batchRepository
                .findByIdForUpdate(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));
    }

    private User currentUser() {

        return userRepository.findById(
                        authorizationService
                                .getCurrentUser()
                                .userId())
                .filter(User::isActive)
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "Active user required"));
    }

    private String normalizeCode(String code) {

        if (code == null || code.isBlank()) {

            throw new BadRequestException(
                    "Batch code is required");
        }

        return code.strip()
                .toUpperCase(Locale.ROOT);
    }

    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null
                || endDate == null
                || endDate.isBefore(startDate)) {

            throw new BadRequestException(
                    "Invalid batch date range");
        }
    }

    private void validateId(Long id) {

        if (id == null || id <= 0) {

            throw new BadRequestException(
                    "Invalid batch ID");
        }
    }

    private void validatePagination(
            int page, int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }
    }

    private LocalDate today() {

    return settingsReader.today();
}
}
