package com.calibo.attendance.batch.controller;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.batch.dto.CreateBatchRequest;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.batch.service.BatchService;
import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.chatbot.activity.ActivityTrackingService;
import com.calibo.attendance.chatbot.activity.ActivityEventType;
import com.calibo.attendance.chatbot.activity.ActivityModule;
import jakarta.validation.Validator;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/batches/bulk")
@PreAuthorize("hasRole('ADMIN')")
public class BulkBatchController {
    public record Input(List<CreateBatchRequest> rows) {}
    public record Issue(int row, String message) {}
    public record Result(int total, int created, List<Issue> issues) {}

    private final BatchRepository repository;
    private final BatchService service;
    private final ActivityTrackingService activity;
    private final Validator validator;
    private final AuthorizationService auth;

    public BulkBatchController(BatchRepository repository, BatchService service,
                               Validator validator, AuthorizationService auth,
                               ActivityTrackingService activity) {
        this.activity = activity;
        this.repository = repository;
        this.service = service;
        this.validator = validator;
        this.auth = auth;
    }

    @PostMapping("/preview")
    @Transactional(readOnly = true)
    public ApiResponse<Result> preview(@RequestBody Input input) {
        return ApiResponse.success("Batches checked", check(input));
    }

    @PostMapping("/confirm")
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<Result> confirm(@RequestBody Input input) {
        Result result = check(input);
        if (!result.issues().isEmpty()) {
            return ApiResponse.success("Resolve conflicts before saving", result);
        }
        for (CreateBatchRequest row : input.rows()) {
            var saved = service.createBatch(row);
            activity.recordSystemActivity(auth.getCurrentUser().userId(),
                    ActivityEventType.BATCH_CREATED, ActivityModule.BATCH,
                    "BATCH", saved.id(), "Batch created",
                    "Created batch " + saved.batchCode() + " by bulk import.");
        }
        return ApiResponse.success("Batches created",
                new Result(result.total(), result.total(), List.of()));
    }

    private Result check(Input input) {
        auth.requireAdmin();
        auth.requirePermission(Permission.BATCH_CREATE);
        auth.requirePermission(Permission.BATCH_READ);
        if (input == null || input.rows() == null || input.rows().isEmpty()
                || input.rows().size() > 50) {
            throw new BadRequestException("Provide 1 to 50 batches");
        }
        var issues = new ArrayList<Issue>();
        var codes = new HashSet<String>();
        for (int i = 0; i < input.rows().size(); i++) {
            int rowNumber = i + 1;
            var row = input.rows().get(i);
            if (row == null) {
                issues.add(new Issue(rowNumber, "Missing batch"));
                continue;
            }
            for (var violation : validator.validate(row)) {
                issues.add(new Issue(rowNumber,
                        (violation.getPropertyPath() + " " + violation.getMessage()).strip()));
            }
            if (row.batchCode() == null || row.batchCode().isBlank()) continue;
            String code = row.batchCode().strip().toUpperCase(Locale.ROOT);
            if (code.length() > 50) {
                issues.add(new Issue(rowNumber, "Batch code exceeds 50 characters"));
            } else if (!codes.add(code)) {
                issues.add(new Issue(rowNumber, "Duplicate batch code in this import"));
            } else if (repository.existsByBatchCode(code)) {
                issues.add(new Issue(rowNumber, "Batch code already exists"));
            }
        }
        return new Result(input.rows().size(), 0, List.copyOf(issues));
    }
}
