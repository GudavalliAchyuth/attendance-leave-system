package com.calibo.attendance.user.bulk;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.chatbot.activity.ActivityEventType;
import com.calibo.attendance.chatbot.activity.ActivityModule;
import com.calibo.attendance.chatbot.activity.ActivityTrackingService;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.learner.dto.CreateLearnerRequest;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.learner.service.LearnerService;
import com.calibo.attendance.trainer.dto.CreateTrainerRequest;
import com.calibo.attendance.trainer.repository.TrainerRepository;
import com.calibo.attendance.trainer.service.TrainerService;
import com.calibo.attendance.user.dto.CreateUserRequest;
import com.calibo.attendance.user.repository.UserRepository;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class BulkUserService {
    public static final int MAX_ROWS = 50;

    public record Request(String role, List<Row> rows) {
        @Override public String toString() { return "Request[rows=REDACTED]"; }
    }

    // The role applies to the whole upload. Dates stay strings until row validation.
    public record Row(String username, String email, String password, String fullName,
                      String phone, String code, String additionalInfo, String date) {
        @Override public String toString() { return "Row[REDACTED]"; }
    }

    public record Issue(int row, String field, String message) {}
    public record Result(int total, int valid, int invalid, int created,
                         int skipped, List<Issue> issues) {}

    private final AuthorizationService auth;
    private final UserRepository users;
    private final LearnerRepository learners;
    private final TrainerRepository trainers;
    private final LearnerService learnerService;
    private final TrainerService trainerService;
    private final PasswordService passwords;
    private final Validator validator;
    private final ActivityTrackingService activity;

    public BulkUserService(AuthorizationService auth, UserRepository users,
            LearnerRepository learners, TrainerRepository trainers,
            LearnerService learnerService, TrainerService trainerService,
            PasswordService passwords, Validator validator, ActivityTrackingService activity) {
        this.auth = auth;
        this.users = users;
        this.learners = learners;
        this.trainers = trainers;
        this.learnerService = learnerService;
        this.trainerService = trainerService;
        this.passwords = passwords;
        this.validator = validator;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public Result preview(Request request) {
        return process(request, false);
    }

    @Transactional(rollbackFor = Exception.class)
    public Result confirm(Request request) {
        return process(request, true);
    }

    private Result process(Request request, boolean commit) {
        auth.requireAdmin();
        auth.requirePermission(Permission.USER_CREATE);
        if (request == null || request.rows() == null || request.rows().isEmpty()
                || request.rows().size() > MAX_ROWS) {
            throw new BadRequestException("Submit between 1 and " + MAX_ROWS + " rows.");
        }
        boolean learner = "LEARNER".equals(request.role());
        if (!learner && !"TRAINER".equals(request.role())) {
            throw new BadRequestException("Choose LEARNER or TRAINER.");
        }
        auth.requirePermission(learner ? Permission.LEARNER_CREATE : Permission.TRAINER_CREATE);

        int total = request.rows().size();
        Set<Issue> issues = new LinkedHashSet<>();
        Map<String, Integer> first = new HashMap<>();
        List<Runnable> writes = new ArrayList<>();

        for (int i = 0; i < total; i++) {
            int number = i + 1;
            Row row = request.rows().get(i);
            if (row == null) {
                issues.add(new Issue(number, "row", "Missing row."));
                continue;
            }
            String username = clean(row.username()).toLowerCase(Locale.ROOT);
            String email = clean(row.email()).toLowerCase(Locale.ROOT);
            String code = clean(row.code()).toUpperCase(Locale.ROOT);
            String info = clean(row.additionalInfo());
            LocalDate date = parseDate(row.date(), number, issues);
            CreateUserRequest user = new CreateUserRequest(username, email, row.password(),
                    clean(row.fullName()), clean(row.phone()));

            if (learner) {
                var dto = new CreateLearnerRequest(user, code, info, date);
                validate(dto, number, issues);
                writes.add(() -> learnerService.createLearner(dto));
            } else {
                var dto = new CreateTrainerRequest(user, code, info, date);
                validate(dto, number, issues);
                writes.add(() -> trainerService.createTrainer(dto));
            }

            try {
                passwords.validateNewPassword(row.password());
            } catch (BadRequestException ex) {
                issues.add(new Issue(number, "password", "Enter a valid initial password."));
            }

            duplicate(first, issues, number, "username", username);
            duplicate(first, issues, number, "email", email);
            duplicate(first, issues, number, "code", code);

            if (!username.isBlank() && username.length() <= 100
                    && users.existsByUsernameIgnoreCase(username)) {
                issues.add(new Issue(number, "username", "Username already exists."));
            }
            if (!email.isBlank() && email.length() <= 255 && users.existsByEmailIgnoreCase(email)) {
                issues.add(new Issue(number, "email", "Email already exists."));
            }
            if (!code.isBlank() && code.length() <= 50 && (learner
                    ? learners.existsByLearnerCode(code) : trainers.existsByTrainerCode(code))) {
                issues.add(new Issue(number, "code", "Account code already exists."));
            }
        }

        int invalid = (int) issues.stream().map(Issue::row).distinct().count();
        if (!commit || invalid > 0) {
            return new Result(total, total - invalid, invalid, 0, commit ? total - invalid : 0,
                    issues.stream().sorted(Comparator.comparingInt(Issue::row)
                            .thenComparing(Issue::field).thenComparing(Issue::message)).toList());
        }

        // Recheck on every confirmation. Let write failures roll back the whole transaction.
        writes.forEach(Runnable::run);
        activity.recordSystemActivity(auth.getCurrentUser().userId(),
                ActivityEventType.BULK_USERS_CREATED, ActivityModule.BULK_IMPORT,
                "USER", null, "Bulk account creation",
                "Created " + total + " accounts with role " + request.role() + ".");
        return new Result(total, total, 0, total, 0, List.of());
    }

    private void validate(Object dto, int row, Set<Issue> issues) {
        for (var violation : validator.validate(dto)) {
            String path = violation.getPropertyPath().toString();
            String field = switch (path) {
                case "learnerCode", "trainerCode" -> "code";
                case "institution", "specialization" -> "additionalInfo";
                case "enrollmentDate", "joiningDate" -> "date";
                default -> path.startsWith("user.") ? path.substring(5) : path;
            };
            if (field.equals("date") && issues.stream()
                    .anyMatch(issue -> issue.row() == row && issue.field().equals("date"))) {
                continue;
            }
            issues.add(new Issue(row, field, field.equals("password")
                    ? "Enter a valid initial password." : violation.getMessage()));
        }
    }

    private static LocalDate parseDate(String value, int row, Set<Issue> issues) {
        if (value == null || value.isBlank()) return null;
        try {
            LocalDate date = LocalDate.parse(value.strip());
            if (date.getYear() >= 1 && date.getYear() <= 9999) return date;
        } catch (DateTimeParseException ignored) {
            // Provide the same error for malformed dates and out-of-range years.
        }
        issues.add(new Issue(row, "date", "Enter a valid date in YYYY-MM-DD format."));
        return null;
    }

    private static void duplicate(Map<String, Integer> first, Set<Issue> issues,
                                  int row, String field, String value) {
        if (value.isBlank()) return;
        Integer previous = first.putIfAbsent(field + ":" + value, row);
        if (previous != null) {
            String message = "Repeated within this import.";
            issues.add(new Issue(previous, field, message));
            issues.add(new Issue(row, field, message));
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip();
    }
}
