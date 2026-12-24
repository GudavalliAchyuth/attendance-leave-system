
package com.calibo.attendance.attendance.service;
import com.calibo.attendance.attendance.mapper.AttendanceMapper;
import jakarta.persistence.EntityManager;
import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.attendance.dto.*;
import com.calibo.attendance.notification.service.NotificationEventService;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.audit.entity.AttendanceAuditLog;
import com.calibo.attendance.audit.repository.AttendanceAuditLogRepository;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.ActiveActor;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.BatchStatus;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.*;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final AttendanceAuditLogRepository auditRepository;
    private final BatchRepository batchRepository;
    private final LearnerRepository learnerRepository;
    private final LearnerBatchRepository learnerBatchRepository;
    private final LeaveApplicationRepository leaveRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;
    private final WorkingDayService workingDayService;
    private final AttendanceMapper attendanceMapper;
    private final EntityManager entityManager;
    private final NotificationEventService notificationEventService;


    public AttendanceService(
            AttendanceRepository attendanceRepository,
            AttendanceAuditLogRepository auditRepository,
            BatchRepository batchRepository,
            LearnerRepository learnerRepository,
            LearnerBatchRepository learnerBatchRepository,
            LeaveApplicationRepository leaveRepository,
            UserRepository userRepository,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader,
            WorkingDayService workingDayService,
AttendanceMapper attendanceMapper,
            EntityManager entityManager,
            NotificationEventService notificationEventService) {

        this.attendanceRepository = attendanceRepository;
        this.auditRepository = auditRepository;
        this.batchRepository = batchRepository;
        this.learnerRepository = learnerRepository;
        this.learnerBatchRepository = learnerBatchRepository;
        this.leaveRepository = leaveRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;
        this.settingsReader = settingsReader;
        this.workingDayService = workingDayService;
        this.attendanceMapper = attendanceMapper;
        this.entityManager = entityManager;
        this.notificationEventService = notificationEventService;
    }

    @Transactional
    public BulkAttendanceResponse markAttendance(
            BulkAttendanceRequest request) {

        authorizationService.requireAdminOrTrainer();

        authorizationService.requirePermission(
                Permission.ATTENDANCE_MARK);

        validateRequest(request);

        Long batchId = request.batchId();
        LocalDate date = request.attendanceDate();

        if (date.isAfter(settingsReader.today())) {

            throw new BusinessRuleException(
                    "Future attendance cannot be marked");
        }

        resourceAuthorizationService
                .requireBatchReadAccess(batchId, date);

        // Acquire learner locks in a consistent order.
        List<AttendanceEntryRequest> entries =
                request.entries().stream()
                        .sorted(Comparator.comparing(
                                AttendanceEntryRequest::learnerId))
                        .toList();

        Map<Long, Learner> learners = new HashMap<>();

        for (AttendanceEntryRequest entry : entries) {

            Learner learner = learnerRepository
                    .findByIdForUpdate(entry.learnerId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Learner not found"));

            learners.put(learner.getId(), learner);
        }

        Batch batch = batchRepository
                .findByIdForUpdate(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));

        if (batch.getStatus() != BatchStatus.ACTIVE) {

            throw new BusinessRuleException(
                    "Attendance marking requires an active batch");
        }

        workingDayService.requireWorkingDay(batch, date);

        User markedBy = currentUser();

        int createdCount = 0;
        int updatedCount = 0;
        int unchangedCount = 0;

        for (AttendanceEntryRequest entry : entries) {

            Learner learner = learners.get(
                    entry.learnerId());

            validateLearner(learner, batch, date);

            resourceAuthorizationService
                    .requireAttendanceMarkAccess(
                            learner.getId(),
                            batchId,
                            date);

            requireNoPendingLeave(learner.getId(), date);
            List<LeaveApplication> approvedLeaves =
                    leaveRepository.findOverlappingLeave(
                            learner.getId(),
                            List.of(LeaveStatus.APPROVED),
                            date,
                            date);

            if (approvedLeaves.size() > 1) {

                throw new ConflictException(
                        "Conflicting approved leave records");
            }

            LeaveApplication approvedLeave =
                    approvedLeaves.isEmpty()
                            ? null
                            : approvedLeaves.getFirst();

            Attendance attendance =
                    attendanceRepository
                            .findAttendanceForUpdate(
                                    learner.getId(),
                                    batchId,
                                    date)
                            .orElse(null);

            boolean newRecord = attendance == null;

            if (newRecord) {

                attendance = new Attendance(
                        learner, batch, date);
            }

            String remarks = normalizeRemarks(
                    entry.remarks());

            if (attendance.isFullDayLeave()
                    || (approvedLeave != null
                        && !approvedLeave.isHalfDay())) {

                throw new BusinessRuleException(
                        "Learner " + learner.getId()
                        + " has approved full-day leave");
            }

            // Existing marked attendance must be corrected
            // through the dedicated correction endpoint.
            if (!newRecord && !attendance.isPending()) {

                if (attendance.getStatus() == entry.status()
                        && Objects.equals(
                                attendance.getRemarks(),
                                remarks)) {

                    if (approvedLeave != null
                            && !attendance.isHalfDayLeave()) {

                        throw new ConflictException(
                                "Approved leave requires "
                                + "attendance reconciliation");
                    }

                    unchangedCount++;
                    continue;
                }

                throw new ConflictException(
                        "Attendance already marked for learner "
                        + learner.getId()
                        + ". Use the correction endpoint");
            }

            AttendanceStatus oldStatus = newRecord
                    ? null
                    : attendance.getStatus();

            Map<String, Object> oldValues = newRecord
                    ? null
                    : AttendanceAuditLog.snapshot(attendance);

            if (approvedLeave != null) {

                attendance.applyApprovedLeave(
                        approvedLeave, markedBy);
            }

            attendance.markAttendance(
                    entry.status(),
                    markedBy,
                    remarks);

            Attendance savedAttendance =
                attendanceRepository.saveAndFlush(
                        attendance);

        notificationEventService.onAttendanceMarked(
                savedAttendance);

            auditRepository.save(
                    new AttendanceAuditLog(
                            savedAttendance,
                            oldStatus,
                            oldValues,
                            markedBy,
                            newRecord
                                    ? "Initial attendance marking"
                                    : "Pending attendance marked"));

            if (newRecord) {
                createdCount++;
            } else {
                updatedCount++;
            }
        }

        return new BulkAttendanceResponse(
                batchId,
                date,
                entries.size(),
                createdCount,
                updatedCount,
                unchangedCount,
                createdCount + updatedCount + unchangedCount,
                "Attendance processed successfully");
    }

    private void validateRequest(
            BulkAttendanceRequest request) {

        if (request == null
                || request.batchId() == null
                || request.batchId() <= 0
                || request.attendanceDate() == null
                || request.entries() == null
                || request.entries().isEmpty()
                || request.entries().size() > 1000) {

            throw new BadRequestException(
                    "Invalid attendance request");
        }

        for (AttendanceEntryRequest entry :
                request.entries()) {

            if (entry == null
                    || entry.learnerId() == null
                    || entry.learnerId() <= 0
                    || entry.status() == null) {

                throw new BadRequestException(
                        "Invalid attendance entry");
            }

            if (entry.status() != AttendanceStatus.PRESENT
                    && entry.status() != AttendanceStatus.ABSENT
                    && entry.status() != AttendanceStatus.LATE) {

                throw new BadRequestException(
                        "Manual attendance must be "
                        + "PRESENT, ABSENT or LATE");
            }

            if (entry.remarks() != null
                    && entry.remarks().length() > 1000) {

                throw new BadRequestException(
                        "Attendance remarks are too long");
            }
        }

        if (!request.isLearnerEntriesUnique()) {

            throw new BadRequestException(
                    "Duplicate learner entries are not allowed");
        }
    }

    private void validateLearner(
            Learner learner,
            Batch batch,
            LocalDate date) {

        if (!learner.getUser().isActive()) {

            throw new BusinessRuleException(
                    "Learner account is inactive");
        }

        if (date.isBefore(learner.getEnrollmentDate())) {

            throw new BusinessRuleException(
                    "Attendance cannot precede enrollment");
        }

        boolean assigned =
                learnerBatchRepository
                        .findAssignmentOnDate(
                                learner.getId(), date)
                        .map(assignment ->
                                assignment.getBatch()
                                        .getId()
                                        .equals(batch.getId()))
                        .orElse(false);

        if (!assigned) {

            throw new BusinessRuleException(
                    "Learner is not assigned to this batch "
                    + "on the selected date");
        }
    }

    private User currentUser() {
        return ActiveActor.require(authorizationService, userRepository);
    }

    private String normalizeRemarks(String remarks) {

        return remarks == null || remarks.isBlank()
                ? null
                : remarks.strip();
    }


    @Transactional
    public AttendanceResponse correctAttendance(
            Long attendanceId,
            AttendanceCorrectionRequest request) {

        authorizationService.requireAdminOrTrainer();

        authorizationService.requirePermission(
                Permission.ATTENDANCE_CORRECT);

        Attendance attendance = attendanceRepository
                .findById(attendanceId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Attendance record not found"));

        Long learnerId = attendance.getLearner().getId();
        Long batchId = attendance.getBatch().getId();

        LocalDate date = attendance.getAttendanceDate();

        learnerRepository.findByIdForUpdate(learnerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));

        Batch batch = batchRepository
                .findByIdForUpdate(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));

        entityManager.refresh(
                attendance,
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);

        resourceAuthorizationService
                .requireAttendanceCorrectionAccess(
                        learnerId, batchId, date);

        requireNoPendingLeave(
                attendance.getLearner().getId(),
                attendance.getAttendanceDate());

        LocalDate today = settingsReader.today();

        if (date.isAfter(today)) {

            throw new BusinessRuleException(
                    "Future attendance cannot be corrected");
        }

        if (!authorizationService.getCurrentUser().isAdmin()) {

            int correctionWindow =
                    settingsReader.getCorrectionWindowDays();

            if (date.isBefore(
                    today.minusDays(correctionWindow))) {

                throw new BusinessRuleException(
                        "Attendance correction window has expired");
            }
        }

        workingDayService.requireWorkingDay(batch, date);

        if (!Objects.equals(
                attendance.getVersion(),
                request.version())) {

            throw new ConflictException(
                    "Attendance has changed. Refresh and try again");
        }

        if (attendance.isPending()) {

            throw new BusinessRuleException(
                    "Pending attendance must be marked first");
        }

        if (attendance.isFullDayLeave()) {

            throw new BusinessRuleException(
                    "Approved full-day leave cannot be overwritten");
        }

        List<LeaveApplication> approvedLeaves =
                leaveRepository.findOverlappingLeave(
                        learnerId,
                        List.of(LeaveStatus.APPROVED),
                        date,
                        date);

        if (approvedLeaves.size() > 1) {

            throw new ConflictException(
                    "Conflicting approved leave records");
        }

        if (approvedLeaves.stream()
                .anyMatch(leave -> !leave.isHalfDay())) {

            throw new BusinessRuleException(
                    "Approved full-day leave cannot be overwritten");
        }

        if (request.status() != AttendanceStatus.PRESENT
                && request.status() != AttendanceStatus.ABSENT
                && request.status() != AttendanceStatus.LATE) {

            throw new BadRequestException(
                    "Invalid correction status");
        }

        if (request.changeReason() == null
                || request.changeReason().isBlank()) {

            throw new BadRequestException(
                    "Correction reason is required");
        }

        String remarks = normalizeRemarks(request.remarks());

        boolean leaveReconciliationRequired =
                !approvedLeaves.isEmpty()
                        && !attendance.isHalfDayLeave();

        if (attendance.getStatus() == request.status()
                && Objects.equals(
                        attendance.getRemarks(), remarks)
                && !leaveReconciliationRequired) {

            return attendanceMapper.toResponse(attendance);
        }

        AttendanceStatus oldStatus =
                attendance.getStatus();

        Map<String, Object> oldValues =
                AttendanceAuditLog.snapshot(attendance);

        User changedBy = currentUser();

        if (!approvedLeaves.isEmpty()) {

            attendance.applyApprovedLeave(
                    approvedLeaves.getFirst(),
                    changedBy);
        }

        attendance.markAttendance(
                request.status(),
                changedBy,
                remarks);

        Attendance saved =
                attendanceRepository.saveAndFlush(attendance);

        notificationEventService.onAttendanceCorrected(saved);

        auditRepository.save(
                new AttendanceAuditLog(
                        saved,
                        oldStatus,
                        oldValues,
                        changedBy,
                        request.changeReason().strip()));

        return attendanceMapper.toResponse(saved);
    }

    public List<AttendanceResponse> getDailyAttendance(
            Long batchId,
            LocalDate date) {

        authorizationService.requireAdminOrTrainer();

        authorizationService.requireAnyPermission(
                Permission.ATTENDANCE_READ_ALL,
                Permission.ATTENDANCE_READ_ASSIGNED);

        LocalDate referenceDate =
                date == null ? settingsReader.today() : date;

        resourceAuthorizationService
                .requireBatchReadAccess(
                        batchId, referenceDate);

        Batch batch = batchRepository.findById(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));

        Map<Long, Attendance> existingRecords =
                new HashMap<>();

        attendanceRepository
                .findDailyAttendance(
                        batchId, referenceDate)
                .forEach(attendance ->
                        existingRecords.put(
                                attendance.getLearner().getId(),
                                attendance));

        List<AttendanceResponse> responses =
                new java.util.ArrayList<>();

        learnerBatchRepository
                .findActiveRosterOnDate(
                        batchId, referenceDate)
                .forEach(assignment -> {

                    Learner learner =
                            assignment.getLearner();

                    Attendance attendance =
                            existingRecords.remove(
                                    learner.getId());

                    if (attendance != null) {

                        responses.add(
                                attendanceMapper.toResponse(
                                        attendance));

                    } else if (workingDayService.isWorkingDay(
                            batch, referenceDate)) {

                        responses.add(
                                attendanceMapper.toPendingResponse(
                                        learner,
                                        batch,
                                        referenceDate));
                    }
                });

        // Preserve historical records of inactive learners.
        existingRecords.values().forEach(attendance ->
                responses.add(
                        attendanceMapper.toResponse(attendance)));

        return List.copyOf(responses);
    }

    public Page<AttendanceResponse> getLearnerHistory(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {
        return getLearnerHistory(learnerId, fromDate, toDate, null, page, size);
    }

    public Page<AttendanceResponse> getLearnerHistory(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate,
            AttendanceStatus status,
            int page,
            int size) {

        authorizationService.requireAnyPermission(
                Permission.ATTENDANCE_READ_ALL,
                Permission.ATTENDANCE_READ_OWN);

        validateHistoryRequest(
                fromDate, toDate, page, size);

        if (!authorizationService.getCurrentUser().isAdmin()) {

            resourceAuthorizationService
                    .requireLearnerOwnership(learnerId);
        }

        if (!learnerRepository.existsById(learnerId)) {

            throw new ResourceNotFoundException(
                    "Learner not found");
        }

        if (status != null) {
            return attendanceRepository.searchAttendance(fromDate, toDate, null, learnerId,
                    status, historyPage(page, size)).map(attendanceMapper::toResponse);
        }
        return attendanceRepository
                .findByLearner_IdAndAttendanceDateBetween(
                        learnerId,
                        fromDate,
                        toDate,
                        PageRequest.of(
                                page,
                                size,
                                Sort.by("attendanceDate")
                                        .descending()
                                        .and(Sort.by("id")
                                                .descending())))
                .map(attendanceMapper::toResponse);
    }

    public Page<AttendanceResponse> getOwnHistory(
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {
        return getOwnHistory(fromDate, toDate, null, page, size);
    }

    public Page<AttendanceResponse> getOwnHistory(
            LocalDate fromDate,
            LocalDate toDate,
            AttendanceStatus status,
            int page,
            int size) {

        Long learnerId =
                resourceAuthorizationService
                        .getCurrentLearnerId();

        return getLearnerHistory(
                learnerId,
                fromDate,
                toDate,
                status,
                page,
                size);
    }

    private void validateHistoryRequest(
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {

        if (fromDate == null
                || toDate == null
                || toDate.isBefore(fromDate)) {

            throw new BadRequestException(
                    "Invalid attendance date range");
        }

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }
    }

    public Page<AttendanceResponse> getBatchHistory(
            Long batchId,
            LocalDate fromDate,
            LocalDate toDate,
            AttendanceStatus status,
            int page,
            int size) {
        return getBatchHistory(batchId, fromDate, toDate, status, "", page, size);
    }

    public Page<AttendanceResponse> getBatchHistory(
            Long batchId,
            LocalDate fromDate,
            LocalDate toDate,
            AttendanceStatus status,
            String keyword,
            int page,
            int size) {

        authorizationService.requireAdminOrTrainer();

        authorizationService.requireAnyPermission(
                Permission.ATTENDANCE_READ_ALL,
                Permission.ATTENDANCE_READ_ASSIGNED);

        validateHistoryRequest(
                fromDate, toDate, page, size);

        if (!batchRepository.existsById(batchId)) {

            throw new ResourceNotFoundException(
                    "Batch not found");
        }

        if (!authorizationService.getCurrentUser().isAdmin()) {

            if (java.time.temporal.ChronoUnit.DAYS.between(
                    fromDate, toDate) > 365) {

                throw new BadRequestException(
                        "Maximum history range is 366 days");
            }

            String query = keyword == null ? "" : keyword.strip();
            if (query.length() > 100) throw new BadRequestException("Search is limited to 100 characters");
            var dates = resourceAuthorizationService.requireTrainerHistoryDates(batchId, fromDate, toDate);
            return attendanceRepository.searchScopedHistory(batchId, dates, status, query,
                    historyPage(page, size)).map(attendanceMapper::toResponse);
        }

        if (keyword == null || keyword.isBlank()) {
            return attendanceRepository.searchAttendance(fromDate, toDate, batchId, null,
                    status, historyPage(page, size)).map(attendanceMapper::toResponse);
        }
        return matchingHistory(batchId, fromDate, toDate, status, keyword, page, size);
    }

    public Page<AttendanceResponse> getAcademyHistory(LocalDate fromDate, LocalDate toDate,
            AttendanceStatus status, String keyword, int page, int size) {
        authorizationService.requirePermission(Permission.ATTENDANCE_READ_ALL);
        if (!authorizationService.getCurrentUser().isAdmin()) {
            throw new org.springframework.security.access.AccessDeniedException("Admin access required");
        }
        validateHistoryRequest(fromDate, toDate, page, size);
        if (java.time.temporal.ChronoUnit.DAYS.between(fromDate, toDate) > 365) {
            throw new BadRequestException("Maximum history range is 366 days");
        }
        return matchingHistory(null, fromDate, toDate, status, keyword, page, size);
    }

    private Page<AttendanceResponse> matchingHistory(Long batchId, LocalDate fromDate,
            LocalDate toDate, AttendanceStatus status, String keyword, int page, int size) {
        String query = keyword == null ? "" : keyword.strip();
        if (query.length() > 100) throw new BadRequestException("Search is limited to 100 characters");
        return attendanceRepository.searchHistory(fromDate, toDate, batchId, status, query,
                historyPage(page, size)).map(attendanceMapper::toResponse);
    }

    private PageRequest historyPage(int page, int size) {
        return PageRequest.of(page, size, Sort.by("attendanceDate", "id").descending());
    }

    private void requireNoPendingLeave(
        Long learnerId,
        LocalDate attendanceDate) {

    var pendingLeaves =
            leaveRepository.findOverlappingLeave(
                    learnerId,
                    java.util.List.of(
                            com.calibo.attendance.common.enums
                                    .LeaveStatus.PENDING),
                    attendanceDate,
                    attendanceDate);

    if (!pendingLeaves.isEmpty()) {

        throw new BusinessRuleException(
                "Attendance cannot be marked or corrected "
                + "while a leave application is pending");
    }
}

}
