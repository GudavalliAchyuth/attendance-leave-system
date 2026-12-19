
package com.calibo.attendance.trainer.service;

import com.calibo.attendance.assignment.repository.TrainerBatchRepository;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.DuplicateResourceException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.trainer.dto.*;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.mapper.TrainerMapper;
import com.calibo.attendance.trainer.repository.TrainerRepository;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.service.AccountCreationService;
import com.calibo.attendance.user.service.UserService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class TrainerService {

    private final TrainerRepository trainerRepository;
    private final TrainerBatchRepository trainerBatchRepository;
    private final TrainerMapper trainerMapper;
    private final AccountCreationService accountCreationService;
    private final UserService userService;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    public TrainerService(
            TrainerRepository trainerRepository,
            TrainerBatchRepository trainerBatchRepository,
            TrainerMapper trainerMapper,
            AccountCreationService accountCreationService,
            UserService userService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader) {

        this.trainerRepository = trainerRepository;
        this.trainerBatchRepository = trainerBatchRepository;
        this.trainerMapper = trainerMapper;
        this.accountCreationService = accountCreationService;
        this.userService = userService;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService = resourceAuthorizationService;
        this.settingsReader = settingsReader;
    }

    @Transactional
    public TrainerResponse createTrainer(
            CreateTrainerRequest request) {

        authorizationService.requirePermission(
                Permission.TRAINER_CREATE);

        String code = normalizeCode(request.trainerCode());

        if (trainerRepository.existsByTrainerCode(code)) {
            throw new DuplicateResourceException(
                    "Trainer code already exists");
        }

        User user = accountCreationService.createAccount(
                request.user(), Role.TRAINER);

        Trainer trainer = new Trainer(
                user,
                code,
                normalizeOptional(request.specialization()),
                request.joiningDate());

        return toResponse(
                trainerRepository.saveAndFlush(trainer));
    }

    public Page<TrainerResponse> getTrainers(
            String keyword,
            Boolean active,
            int page,
            int size) {

        authorizationService.requirePermission(
                Permission.TRAINER_READ);

        validatePagination(page, size);

        String search = keyword == null
                ? "" : keyword.strip();

        if (search.length() > 255) {
            throw new BadRequestException(
                    "Search keyword is too long");
        }

        return trainerRepository.searchTrainers(
                search,
                active,
                PageRequest.of(page, size,
                        Sort.by("id").ascending()))
                .map(this::toResponse);
    }

    public TrainerResponse getTrainer(Long trainerId) {

        authorizationService.requirePermission(
                Permission.TRAINER_READ);

        return toResponse(findTrainer(trainerId));
    }

    public TrainerResponse getOwnProfile() {

        Long trainerId =
                resourceAuthorizationService.getCurrentTrainerId();

        return toResponse(findTrainer(trainerId));
    }

    @Transactional
    public TrainerResponse updateTrainer(
            Long trainerId,
            UpdateTrainerRequest request) {

        authorizationService.requirePermission(
                Permission.TRAINER_UPDATE);

        validateId(trainerId);

        Trainer trainer = trainerRepository
                .findByIdForUpdate(trainerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Trainer not found"));

        String code = normalizeCode(request.trainerCode());

        if (trainerRepository.existsByTrainerCodeAndIdNot(
                code, trainerId)) {

            throw new DuplicateResourceException(
                    "Trainer code already exists");
        }

        userService.updateUser(
                trainer.getUser().getId(),
                request.user());

        trainer.setTrainerCode(code);
        trainer.setSpecialization(
                normalizeOptional(request.specialization()));
        trainer.setJoiningDate(request.joiningDate());

        return toResponse(
                trainerRepository.saveAndFlush(trainer));
    }

    private Trainer findTrainer(Long trainerId) {

        validateId(trainerId);

        return trainerRepository.findById(trainerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Trainer not found"));
    }

    private TrainerResponse toResponse(Trainer trainer) {

        LocalDate today = settingsReader.today();

        List<Long> batchIds = trainerBatchRepository
                .findTrainerAssignmentsOnDate(
                        trainer.getId(), today)
                .stream()
                .map(assignment -> assignment.getBatch().getId())
                .distinct()
                .toList();

        return trainerMapper.toResponse(trainer, batchIds);
    }

    private String normalizeCode(String value) {

        if (value == null || value.isBlank()) {
            throw new BadRequestException(
                    "Trainer code is required");
        }

        return value.strip().toUpperCase(Locale.ROOT);
    }

    private String normalizeOptional(String value) {

        return value == null || value.isBlank()
                ? null : value.strip();
    }

    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new BadRequestException(
                    "Invalid trainer ID");
        }
    }

    private void validatePagination(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException(
                    "Invalid pagination parameters");
        }
    }
}
