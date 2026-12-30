package com.calibo.attendance.leave.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.common.enums.*;
import com.calibo.attendance.common.exception.*;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.leave.dto.*;
import com.calibo.attendance.leave.entity.*;
import com.calibo.attendance.leave.mapper.LeaveMapper;
import com.calibo.attendance.leave.repository.*;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import com.calibo.attendance.notification.service.NotificationEventService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class LeaveService {

    private final LeaveApplicationRepository leaveRepository;
    private final LeaveApprovalRepository approvalRepository;
    private final LearnerRepository learnerRepository;
    private final UserRepository userRepository;
    private final LeaveMapper mapper;
    private final LeaveAttendanceService leaveAttendanceService;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;
    private final EntityManager entityManager;
    private final NotificationEventService notificationEventService;

    public LeaveService(
            LeaveApplicationRepository leaveRepository,
            LeaveApprovalRepository approvalRepository,
            LearnerRepository learnerRepository,
            UserRepository userRepository,
            LeaveMapper mapper,
            LeaveAttendanceService leaveAttendanceService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader,
            EntityManager entityManager,
            NotificationEventService notificationEventService) {

        this.leaveRepository = leaveRepository;
        this.approvalRepository = approvalRepository;
        this.learnerRepository = learnerRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.leaveAttendanceService = leaveAttendanceService;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService = resourceAuthorizationService;
        this.settingsReader = settingsReader;
        this.entityManager = entityManager;
        this.notificationEventService = notificationEventService;
    }

    @Transactional
    public LeaveResponse applyLeave(CreateLeaveRequest request) {
        return submit(request, null);
    }

    @Transactional
    public LeaveResponse applyWithDocument(CreateLeaveRequest request,
            org.springframework.web.multipart.MultipartFile file) {
        authorizationService.requireLearner();
        return submit(request, LeaveUpload.read(file));
    }

    public LeaveDocument readDocument(Long leaveId) {
        var application = findLeave(leaveId);
        requireDocumentAccess(application);
        var document = entityManager.find(LeaveDocument.class, leaveId);
        if (document == null) throw new ResourceNotFoundException("Document not found");
        return document;
    }

    private void requireDocumentAccess(LeaveApplication application) {
        requireReadAccess(application);
        if (authorizationService.getCurrentUser().isTrainer()) {
            var days = leaveAttendanceService.getWorkingDates(application.getLearner().getId(),
                    application.getFromDate(), application.getToDate());
            if (days.isEmpty()) throw new ForbiddenException("No assigned leave dates");
            days.forEach((day, batch) ->
                    resourceAuthorizationService.requireTrainerBatchAccess(batch.getId(), day));
        }
    }

    public record ChatLeaves(long applications, long learners, List<LeaveResponse> rows) {}

    public ChatLeaves chatLeaves(LocalDate from, LocalDate to, LeaveStatus status, String code, int page, boolean submitted) {
        authorizationService.requirePermission(Permission.CHATBOT_ACCESS);
        var params = new HashMap<String,Object>();
        String filter = " from LeaveApplication la where 1=1";
        switch (authorizationService.getCurrentUser().role()) {
            case LEARNER -> {
                authorizationService.requirePermission(Permission.LEAVE_READ_OWN);
                if (code != null) throw new ForbiddenException("Personal only");
                filter += " and la.learner.id = :owner";
                params.put("owner", resourceAuthorizationService.getCurrentLearnerId());
            }
            case TRAINER -> {
                authorizationService.requirePermission(Permission.LEAVE_READ_ASSIGNED);
                params.put("trainer", resourceAuthorizationService.getCurrentTrainerId());
                params.put("today", settingsReader.today());
                filter += """
                         and exists (select lb.id from LearnerBatch lb, TrainerBatch tb
                           where lb.learner.id=la.learner.id and tb.batch.id=lb.batch.id
                           and tb.trainer.id=:trainer
                           and lb.assignedFrom<=:today and (lb.assignedTo is null or lb.assignedTo>=:today)
                           and tb.assignedFrom<=:today and (tb.assignedTo is null or tb.assignedTo>=:today))
                        """;
            }
            case ADMIN -> authorizationService.requirePermission(Permission.LEAVE_READ_ALL);
            default -> throw new ForbiddenException("Unavailable");
        }
        if (from != null && to != null && submitted) {
            filter += " and la.submittedAt>=:afterDate and la.submittedAt<:beforeDate";
            params.put("afterDate",from.atStartOfDay(settingsReader.getTimezone()).toInstant());
            params.put("beforeDate",to.plusDays(1).atStartOfDay(settingsReader.getTimezone()).toInstant());
        } else if (from != null && to != null) {
            filter += " and la.fromDate<=:endDate and la.toDate>=:startDate";
            params.put("startDate",from);
            params.put("endDate",to);
        }
        if (code != null) {
            filter += " and lower(la.learner.learnerCode)=:code";
            params.put("code",code);
        }
        if (status != null) {
            filter += " and la.status=:status";
            params.put("status",status);
        }
        var totals = entityManager.createQuery("select count(la), count(distinct la.learner.id)" + filter, Object[].class);
        var records = entityManager.createQuery("select la" + filter + " order by la.submittedAt desc, la.id desc", LeaveApplication.class);
        params.forEach((k,v) -> {
            totals.setParameter(k,v);
            records.setParameter(k,v);
        });
        var counts = totals.getSingleResult();
        var rows = records.setFirstResult(20*(page-1)).setMaxResults(20).getResultList().stream()
                .map(a -> { requireReadAccess(a); return toResponse(a); }).toList();
        return new ChatLeaves((Long)counts[0],(Long)counts[1],rows);
    }

    public boolean canDownloadForChat(Long id) {
        try {
            requireDocumentAccess(findLeave(id));
            return true;
        } catch (ForbiddenException | ResourceNotFoundException denied) {
            return false;
        }
    }

    public record LeaveCalendar(LocalDate today, LocalDate from, LocalDate to,
                                LocalDate earliest, List<LocalDate> available, Map<LocalDate, String> excluded) {}

    public LeaveCalendar calendar(LocalDate from, LocalDate to) {
        authorizationService.requireLearner();
        authorizationService.requirePermission(Permission.LEAVE_APPLY);
        Long id = resourceAuthorizationService.getCurrentLearnerId();
        var learner = learnerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found"));
        var today = settingsReader.today();
        if (from == null && to == null) {
            from = today.withDayOfMonth(1);
            to = today.withDayOfMonth(today.lengthOfMonth());
        }
        if (from == null || to == null || from.getYear() < 1 || to.getYear() > 9999
                || to.isBefore(from) || to.isAfter(from.plusDays(365))) {
            throw new BadRequestException("Choose a date range of 366 days or less.");
        }
        var schedule = leaveAttendanceService.schedule(id, from, to);
        var excluded = schedule.excluded();
        var enrollment = learner.getEnrollmentDate();
        boolean pastAllowed = settingsReader.isPastDateLeaveAllowed();
        var earliest = !pastAllowed && enrollment.isBefore(today) ? today : enrollment;
        for (var d = from; d.isBefore(earliest) && !d.isAfter(to); d = d.plusDays(1)) {
            excluded.put(d, d.isBefore(enrollment) ? "BEFORE_ENROLLMENT" : "PAST");
        }
        for (var existing : overlaps(id, from, to)) {
            var start = existing.getFromDate().isAfter(from) ? existing.getFromDate() : from;
            var end = existing.getToDate().isBefore(to) ? existing.getToDate() : to;
            for (var d = start; !d.isAfter(end); d = d.plusDays(1)) {
                excluded.put(d, existing.getStatus().name());
            }
        }
        var available = schedule.working().keySet().stream().filter(d -> !excluded.containsKey(d)).toList();
        return new LeaveCalendar(today, from, to, earliest, available, excluded);
    }

    private List<LeaveApplication> overlaps(Long id, LocalDate from, LocalDate to) {
        return leaveRepository.findOverlappingLeave(id,
                List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED), from, to);
    }

    private String unavailable(Collection<String> reasons) {
        if (new HashSet<>(reasons).size() != 1) {
            return "There are no scheduled working days in this range. Check your batch dates and holidays.";
        }
        return switch (reasons.iterator().next()) {
            case "NO_BATCH" -> "You do not belong to a batch on these dates. Check your batch membership.";
            case "OUTSIDE_BATCH" -> "These dates are outside your batch period.";
            case "DAY_OFF" -> "Your batch has no classes on these dates.";
            default -> "These dates are holidays. Choose a working day.";
        };
    }

    private LeaveResponse submit(CreateLeaveRequest request, LeaveUpload upload) {
        if (request.documentKey() != null && !request.documentKey().isBlank()) {
            throw new BadRequestException("Use the document upload form");
        }

        authorizationService.requireLearner();

        authorizationService.requirePermission(
                Permission.LEAVE_APPLY);

        Long learnerId =
                resourceAuthorizationService.getCurrentLearnerId();

        Learner learner = lockLearner(learnerId);

        LocalDate from = request.fromDate();
        LocalDate to = request.toDate();

        if (from == null || to == null
                || to.isBefore(from)
                || to.isAfter(from.plusDays(365))) {

            throw new BadRequestException(
                    "Invalid leave date range");
        }

        if (!settingsReader.isPastDateLeaveAllowed()
                && from.isBefore(settingsReader.today())) {

            throw new BusinessRuleException(
                    "Past-date leave applications are disabled");
        }

        if (from.isBefore(learner.getEnrollmentDate())) {

            throw new BusinessRuleException(
                    "Leave cannot precede enrollment");
        }

        if (request.leaveType() == LeaveType.HALF_DAY
                && !from.equals(to)) {

            throw new BusinessRuleException(
                    "Half-day leave must cover one date");
        }

        var schedule = leaveAttendanceService.schedule(learnerId, from, to);
        if (schedule.working().isEmpty()) {
            throw new BusinessRuleException(unavailable(schedule.excluded().values()));
        }
        if (!overlaps(learnerId, from, to).isEmpty()) {
            throw new ConflictException("You already have pending or approved leave in this range.");
        }

        LeaveApplication application = new LeaveApplication(
                learner,
                request.leaveType(),
                from,
                to,
                request.reason().strip(),
                upload == null ? null : UUID.randomUUID().toString());

        LeaveApplication saved =
                leaveRepository.saveAndFlush(application);

        if (upload != null) {
            entityManager.persist(new LeaveDocument(saved.getId(), upload.extension(), upload.bytes()));
        }
        notificationEventService.onLeaveSubmitted(saved);

        return toResponse(saved);
    }

    public LeaveResponse getLeave(Long leaveId) {

        LeaveApplication application = findLeave(leaveId);

        requireReadAccess(application);

        return toResponse(application);
    }

    public Page<LeaveResponse> getOwnApplications(
            int page,
            int size) {

        authorizationService.requireLearner();

        authorizationService.requirePermission(
                Permission.LEAVE_READ_OWN);

        Long learnerId =
                resourceAuthorizationService.getCurrentLearnerId();

        return leaveRepository
                .findByLearner_IdOrderBySubmittedAtDescIdDesc(
                        learnerId, pageable(page, size))
                .map(this::toResponse);
    }

    // =========================================
    // Search authenticated learner's applications
    // =========================================

public Page<LeaveResponse> searchOwnApplications(
        LocalDate fromDate,
        LocalDate toDate,
        LeaveStatus status,
        int page,
        int size
) {

    authorizationService.requireLearner();

    authorizationService.requirePermission(
            Permission.LEAVE_READ_OWN
    );

    Long learnerId =
            resourceAuthorizationService
                    .getCurrentLearnerId();

    if (learnerId == null) {

        throw new BadRequestException(
                "Learner account is unavailable."
        );
    }

    if ((fromDate == null) != (toDate == null)) {

        throw new BadRequestException(
                "Both from date and to date are required."
        );
    }

    if (fromDate != null
            && toDate.isBefore(fromDate)) {

        throw new BadRequestException(
                "To date cannot be before from date."
        );
    }

    Pageable validatedPageable =
            pageable(page, size);

    Pageable sortedPageable = PageRequest.of(
            validatedPageable.getPageNumber(),
            validatedPageable.getPageSize(),
            Sort.by(
                    Sort.Order.desc("submittedAt"),
                    Sort.Order.desc("id")
            )
    );

    // No date or status filter.

    if (fromDate == null && status == null) {

        return leaveRepository
                .findByLearner_IdOrderBySubmittedAtDescIdDesc(
                        learnerId,
                        sortedPageable
                )
                .map(this::toResponse);
    }

    // Status-only search across complete history.

    if (fromDate == null) {

        return leaveRepository
                .findByLearner_IdAndStatus(
                        learnerId,
                        status,
                        sortedPageable
                )
                .map(this::toResponse);
    }

    // Date-range search with optional status.

    return leaveRepository
            .searchLeaveApplications(
                    fromDate,
                    toDate,
                    status,
                    learnerId,
                    sortedPageable
            )
            .map(this::toResponse);
}

    public Page<LeaveResponse> getApplications(
            LocalDate fromDate,
            LocalDate toDate,
            LeaveStatus status,
            Long learnerId,
            int page,
            int size) {
        return getApplications(fromDate, toDate, status, learnerId, page, size, "", "");
    }

    public Page<LeaveResponse> getApplications(LocalDate fromDate, LocalDate toDate,
            LeaveStatus status, Long learnerId, int page, int size, String batch, String learner) {
        authorizationService.requireAdminOrTrainer();
        batch = batch == null ? "" : batch.strip();
        learner = learner == null ? "" : learner.strip();
        if (batch.length() > 120 || learner.length() > 120) {
            throw new BadRequestException("Filters accept up to 120 characters");
        }

        if (authorizationService.getCurrentUser().isAdmin()) {

            authorizationService.requirePermission(
                    Permission.LEAVE_READ_ALL);

            if (fromDate != null && toDate != null
                    && toDate.isBefore(fromDate)) {

                throw new BadRequestException(
                        "Invalid date range");
            }

            return leaveRepository.searchFilteredApplications(
                    batch, learner,
                    fromDate,
                    toDate,
                    status,
                    learnerId,
                    pageable(page, size))
                    .map(this::toResponse);
        }

        authorizationService.requirePermission(
                Permission.LEAVE_READ_ASSIGNED);

        if (fromDate != null || toDate != null
                || learnerId != null || !batch.isEmpty() || !learner.isEmpty()) {

            throw new BadRequestException(
                    "Trainer listing supports status filtering only");
        }

        return leaveRepository.findTrainerScopedApplications(
                resourceAuthorizationService.getCurrentTrainerId(),
                status,
                settingsReader.today(),
                pageable(page, size))
                .map(this::toResponse);
    }

    @Transactional
    public LeaveResponse decideLeave(
            Long leaveId,
            LeaveDecisionRequest request) {

        authorizationService.requireAdminOrTrainer();

        if (request.decision() == null) {

            throw new BadRequestException(
                    "Leave decision is required");
        }

        authorizationService.requirePermission(
                request.decision() == LeaveDecision.APPROVED
                        ? Permission.LEAVE_APPROVE
                        : Permission.LEAVE_REJECT);

        if (authorizationService.getCurrentUser().isTrainer()
                && !settingsReader.isTrainerApprovalEnabled()) {

            throw new ForbiddenException(
                    "Trainer leave approval is disabled");
        }

        LeaveApplication application = lockLeave(leaveId);

        requireReadAccess(application);

        if (authorizationService.getCurrentUser().isTrainer()) {

            var workingDates =
                    leaveAttendanceService.getWorkingDates(
                            application.getLearner().getId(),
                            application.getFromDate(),
                            application.getToDate());

            for (var entry : workingDates.entrySet()) {

                resourceAuthorizationService
                        .requireTrainerBatchAccess(
                                entry.getValue().getId(),
                                entry.getKey());
            }
        }

        if (!application.isPending()) {

            throw new ConflictException(
                    "Only pending leave can be reviewed");
        }

        if (!Objects.equals(
                application.getVersion(),
                request.version())) {

            throw new ConflictException(
                    "Leave application has changed. Refresh and retry");
        }

        User reviewer = currentUser();

        application.applyDecision(request.decision());

        leaveRepository.saveAndFlush(application);

        LeaveApproval approval = new LeaveApproval(
                application,
                reviewer,
                request.decision(),
                normalize(request.remarks()));

        approvalRepository.saveAndFlush(approval);

        if (application.isApproved()) {

            leaveAttendanceService.synchronizeApprovedLeave(
                    application, reviewer);
        }

        notificationEventService.onLeaveDecision(application);

        return toResponse(application);
    }

    @Transactional
    public LeaveResponse cancelLeave(Long leaveId) {

        authorizationService.requireLearner();

        authorizationService.requirePermission(
                Permission.LEAVE_CANCEL_OWN);

        LeaveApplication application = lockLeave(leaveId);

        resourceAuthorizationService.requireLearnerOwnership(
                application.getLearner().getId());

        if (!application.isPending()) {

            throw new ConflictException(
                    "Only pending leave can be cancelled");
        }

        application.cancel();

        LeaveApplication saved =
                leaveRepository.saveAndFlush(application);

        notificationEventService.onLeaveCancelled(saved);

        return toResponse(saved);
    }

    private void requireReadAccess(
            LeaveApplication application) {

        authorizationService.requireAnyPermission(
                Permission.LEAVE_READ_ALL,
                Permission.LEAVE_READ_ASSIGNED,
                Permission.LEAVE_READ_OWN);

        resourceAuthorizationService.requireLeaveReadAccess(
                application.getLearner().getId(),
                settingsReader.today());
    }

    private LeaveApplication findLeave(Long leaveId) {

        return leaveRepository.findById(leaveId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Leave application not found"));
    }

    private LeaveApplication lockLeave(Long leaveId) {

        LeaveApplication application = findLeave(leaveId);

        requireReadAccess(application);

        lockLearner(application.getLearner().getId());

        entityManager.refresh(
                application,
                LockModeType.PESSIMISTIC_WRITE);

        return application;
    }

    private Learner lockLearner(Long learnerId) {

        return learnerRepository.findByIdForUpdate(learnerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));
    }

    private LeaveResponse toResponse(
            LeaveApplication application) {

        LeaveApproval approval = entityManager.createQuery("""
                SELECT a
                FROM LeaveApproval a
                WHERE a.leaveApplication.id = :leaveId
                """, LeaveApproval.class)
                .setParameter("leaveId", application.getId())
                .getResultList()
                .stream()
                .findFirst()
                .orElse(null);

        boolean cancellable =
                authorizationService.getCurrentUser().isLearner()
                && authorizationService.getCurrentUser().isOwner(
                        application.getLearner().getUser().getId());

        return mapper.toResponse(
                application,
                approval,
                leaveAttendanceService.calculateLeaveDays(application),
                cancellable);
    }

    private Pageable pageable(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }

        return PageRequest.of(
                page,
                size,
                Sort.by("submittedAt", "id").descending());
    }

    private User currentUser() {

        return userRepository.findById(
                        authorizationService.getCurrentUser().userId())
                .filter(User::isActive)
                .orElseThrow(UnauthorizedException::new);
    }

    private String normalize(String value) {

        return value == null || value.isBlank()
                ? null
                : value.strip();
    }

    public record ChatPerson(Long id,String name,String code) {}

    // Match only people visible in the signed-in user's current leave scope.
    public List<ChatPerson> chatPeople(String target) {
        authorizationService.requireAdminOrTrainer();
        authorizationService.requirePermission(Permission.CHATBOT_ACCESS);
        boolean admin = authorizationService.getCurrentUser().isAdmin();
        authorizationService.requirePermission(admin ? Permission.LEAVE_READ_ALL : Permission.LEAVE_READ_ASSIGNED);
        String scope = admin ? "" : """
                 and exists (select lb.id from LearnerBatch lb, TrainerBatch tb
                    where lb.learner.id=l.id and tb.batch.id=lb.batch.id and tb.trainer.id=:trainer
                    and lb.assignedFrom<=:today and (lb.assignedTo is null or lb.assignedTo>=:today)
                    and tb.assignedFrom<=:today and (tb.assignedTo is null or tb.assignedTo>=:today))
                """;
        var query=entityManager.createQuery("""
                select l from Learner l where
                (lower(l.learnerCode)=:target or lower(l.user.fullName)=:target)
                """ + scope, Learner.class).setParameter("target",target.toLowerCase(Locale.ROOT)).setMaxResults(2);
        if (!admin) {
            query.setParameter("trainer",resourceAuthorizationService.getCurrentTrainerId());
            query.setParameter("today",settingsReader.today());
        }
        return query.getResultList().stream().map(l ->
                new ChatPerson(l.getId(),l.getUser().getFullName(),l.getLearnerCode())).toList();
    }


}
