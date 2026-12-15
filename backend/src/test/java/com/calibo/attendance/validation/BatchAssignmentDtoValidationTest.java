package com.calibo.attendance.validation;

import com.calibo.attendance.batch.dto.*;
import com.calibo.attendance.assignment.dto.*;
import com.calibo.attendance.common.enums.BatchStatus;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BatchAssignmentDtoValidationTest {

    private static ValidatorFactory factory;

    private static Validator validator;

    private static final LocalDate START =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END =
            LocalDate.of(2027, 3, 31);

    @BeforeAll
    static void setup() {

        factory = Validation.buildDefaultValidatorFactory();

        validator = factory.getValidator();
    }

    @AfterAll
    static void cleanup() {

        factory.close();
    }

    private void assertValid(Object request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(Object request) {

        assertFalse(
                validator.validate(request).isEmpty()
        );
    }

    private CreateBatchRequest batch(
            LocalDate start,
            LocalDate end,
            List<Integer> workingDays
    ) {

        return new CreateBatchRequest(
                "BATCH001",
                "Java Batch",
                "Java Full Stack",
                start,
                end,
                workingDays
        );
    }

    @Test
    void acceptsValidBatch() {

        assertValid(batch(
                START, END, List.of(1, 2, 3, 4, 5)
        ));
    }

    @Test
    void acceptsDefaultWorkingDays() {

        assertValid(batch(
                START, END, null
        ));
    }

    @Test
    void rejectsReversedBatchDates() {

        assertInvalid(batch(
                END, START, List.of(1, 2, 3)
        ));
    }

    @Test
    void acceptsEqualBatchDates() {

        assertValid(batch(
                START, START, List.of(1)
        ));
    }

    @Test
    void rejectsMissingBatchStartDate() {

        assertInvalid(batch(
                null, END, List.of(1)
        ));
    }

    @Test
    void rejectsMissingBatchEndDate() {

        assertInvalid(batch(
                START, null, List.of(1)
        ));
    }

    @Test
    void reportsDateViolationAgainstEndDate() {

        var violations = validator.validate(
                batch(END, START, List.of(1))
        );

        assertTrue(violations.stream().anyMatch(
                violation -> violation.getPropertyPath()
                        .toString()
                        .equals("endDate")
        ));
    }

    @Test
    void rejectsDuplicateBatchWorkingDays() {

        assertInvalid(batch(
                START, END, List.of(1, 1, 2)
        ));
    }

    @Test
    void rejectsInvalidBatchWorkingDays() {

        assertInvalid(batch(
                START, END, List.of(1, 8)
        ));
    }

    @Test
    void rejectsEmptyBatchWorkingDays() {

        assertInvalid(batch(
                START, END, List.of()
        ));
    }

    @Test
    void acceptsValidBatchUpdate() {

        assertValid(new UpdateBatchRequest(
                "BATCH001",
                "Updated Batch",
                "Java",
                START,
                END,
                List.of(1, 2, 3)
        ));
    }

    @Test
    void rejectsMissingUpdateWorkingDays() {

        assertInvalid(new UpdateBatchRequest(
                "BATCH001",
                "Updated Batch",
                "Java",
                START,
                END,
                null
        ));
    }

    @Test
    void acceptsBatchStatusUpdate() {

        assertValid(new UpdateBatchStatusRequest(
                BatchStatus.COMPLETED
        ));
    }

    @Test
    void rejectsMissingBatchStatus() {

        assertInvalid(
                new UpdateBatchStatusRequest(null)
        );
    }

    @Test
    void acceptsValidLearnerAssignment() {

        assertValid(new AssignLearnerRequest(
                1L, 2L, START, END
        ));
    }

    @Test
    void acceptsOpenEndedLearnerAssignment() {

        assertValid(new AssignLearnerRequest(
                1L, 2L, START, null
        ));
    }

    @Test
    void rejectsReversedLearnerAssignmentDates() {

        assertInvalid(new AssignLearnerRequest(
                1L, 2L, END, START
        ));
    }

    @Test
    void rejectsInvalidLearnerId() {

        assertInvalid(new AssignLearnerRequest(
                0L, 2L, START, END
        ));
    }

    @Test
    void rejectsMissingAssignmentStartDate() {

        assertInvalid(new AssignLearnerRequest(
                1L, 2L, null, END
        ));
    }

    @Test
    void acceptsTrainerAssignment() {

        assertValid(new AssignTrainerRequest(
                1L, 2L, START, END
        ));
    }

    @Test
    void acceptsOpenEndedTrainerAssignment() {

        assertValid(new AssignTrainerRequest(
                1L, 2L, START, null
        ));
    }

    @Test
    void rejectsReversedTrainerAssignmentDates() {

        assertInvalid(new AssignTrainerRequest(
                1L, 2L, END, START
        ));
    }

    @Test
    void rejectsNegativeTrainerId() {

        assertInvalid(new AssignTrainerRequest(
                -1L, 2L, START, END
        ));
    }

    @Test
    void acceptsLearnerTransfer() {

        assertValid(new TransferLearnerRequest(
                1L, 2L, START
        ));
    }

    @Test
    void rejectsInvalidTransferBatch() {

        assertInvalid(new TransferLearnerRequest(
                1L, 0L, START
        ));
    }

    @Test
    void rejectsMissingTransferDate() {

        assertInvalid(new TransferLearnerRequest(
                1L, 2L, null
        ));
    }

    @Test
    void acceptsAssignmentEndDate() {

        assertValid(new EndAssignmentRequest(END));
    }

    @Test
    void rejectsMissingAssignmentEndDate() {

        assertInvalid(new EndAssignmentRequest(null));
    }
}