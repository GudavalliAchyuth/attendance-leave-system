
package com.calibo.attendance.learner.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.BusinessRuleException;
import com.calibo.attendance.common.exception.DuplicateResourceException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.learner.dto.*;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.service.AccountCreationService;
import com.calibo.attendance.user.service.UserService;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class LearnerService {

    private final LearnerRepository learnerRepository;
    private final LearnerBatchRepository learnerBatchRepository;
    private final LearnerMapper learnerMapper;
    private final AccountCreationService accountCreationService;
    private final UserService userService;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    public LearnerService(
            LearnerRepository learnerRepository,
            LearnerBatchRepository learnerBatchRepository,
            LearnerMapper learnerMapper,
            AccountCreationService accountCreationService,
            UserService userService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader) {

        this.learnerRepository = learnerRepository;
        this.learnerBatchRepository = learnerBatchRepository;
        this.learnerMapper = learnerMapper;
        this.accountCreationService = accountCreationService;
        this.userService = userService;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService = resourceAuthorizationService;
        this.settingsReader = settingsReader;
    }

    @Transactional
    public LearnerResponse createLearner(
            CreateLearnerRequest request) {

        authorizationService.requirePermission(
                Permission.LEARNER_CREATE);

        String code = normalizeCode(request.learnerCode());

        if (request.enrollmentDate() == null) {
            throw new BadRequestException(
                    "Enrollment date is required");
        }

        if (learnerRepository.existsByLearnerCode(code)) {
            throw new DuplicateResourceException(
                    "Learner code already exists");
        }

        User user = accountCreationService.createAccount(
                request.user(), Role.LEARNER);

        Learner learner = new Learner(
                user,
                code,
                normalizeOptional(request.institution()),
                request.enrollmentDate());

        return toResponse(
                learnerRepository.saveAndFlush(learner));
    }

    public Page<LearnerResponse> getLearners(
            String keyword,
            Boolean active,
            int page,
            int size) {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.LEARNER_READ);

        validatePagination(page, size);

        String search = keyword == null
                ? "" : keyword.strip();

        if (search.length() > 255) {
            throw new BadRequestException(
                    "Search keyword is too long");
        }

        return learnerRepository.searchLearners(
                search,
                active,
                PageRequest.of(page, size,
                        Sort.by("id").ascending()))
                .map(this::toResponse);
    }

    public LearnerResponse getLearner(Long learnerId) {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.LEARNER_READ);

        return toResponse(findLearner(learnerId));
    }

    public LearnerResponse getOwnProfile() {

        Long learnerId =
                resourceAuthorizationService.getCurrentLearnerId();

        return toResponse(findLearner(learnerId));
    }

    @Transactional
    public LearnerResponse updateLearner(
            Long learnerId,
            UpdateLearnerRequest request) {

        authorizationService.requirePermission(
                Permission.LEARNER_UPDATE);

        validateId(learnerId);

        Learner learner = learnerRepository
                .findByIdForUpdate(learnerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));

        String code = normalizeCode(request.learnerCode());

        if (learnerRepository.existsByLearnerCodeAndIdNot(
                code, learnerId)) {

            throw new DuplicateResourceException(
                    "Learner code already exists");
        }

        if (request.enrollmentDate() == null) {
            throw new BadRequestException(
                    "Enrollment date is required");
        }

        if (request.enrollmentDate().isAfter(
                learner.getEnrollmentDate())
                && !learnerBatchRepository
                        .findOverlappingAssignments(
                                learnerId,
                                LocalDate.of(1, 1, 1),
                                request.enrollmentDate().minusDays(1))
                        .isEmpty()) {

            throw new BusinessRuleException(
                    "Enrollment date conflicts with batch history");
        }

        userService.updateUser(
                learner.getUser().getId(),
                request.user());

        learner.setLearnerCode(code);
        learner.setInstitution(
                normalizeOptional(request.institution()));
        learner.setEnrollmentDate(request.enrollmentDate());

        return toResponse(
                learnerRepository.saveAndFlush(learner));
    }

    private Learner findLearner(Long learnerId) {

        validateId(learnerId);

        return learnerRepository.findById(learnerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));
    }

    private LearnerResponse toResponse(Learner learner) {

        LocalDate today = settingsReader.today();

        Batch currentBatch = learnerBatchRepository
                .findAssignmentOnDate(learner.getId(), today)
                .map(assignment -> assignment.getBatch())
                .orElse(null);

        return learnerMapper.toResponse(
                learner, currentBatch);
    }

    private String normalizeCode(String value) {

        if (value == null || value.isBlank()) {
            throw new BadRequestException(
                    "Learner code is required");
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
                    "Invalid learner ID");
        }
    }

    private void validatePagination(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException(
                    "Invalid pagination parameters");
        }
    }
}
