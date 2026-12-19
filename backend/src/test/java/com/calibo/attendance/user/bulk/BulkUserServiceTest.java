package com.calibo.attendance.user.bulk;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.chatbot.activity.*;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.learner.service.LearnerService;
import com.calibo.attendance.trainer.repository.TrainerRepository;
import com.calibo.attendance.trainer.service.TrainerService;
import com.calibo.attendance.user.repository.UserRepository;
import com.calibo.attendance.user.bulk.BulkUserService.Request;
import com.calibo.attendance.user.bulk.BulkUserService.Row;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BulkUserServiceTest {
    private final AuthorizationService auth = mock(AuthorizationService.class, RETURNS_DEEP_STUBS);
    private final UserRepository users = mock(UserRepository.class);
    private final LearnerRepository learners = mock(LearnerRepository.class);
    private final TrainerRepository trainers = mock(TrainerRepository.class);
    private final LearnerService learnerService = mock(LearnerService.class);
    private final TrainerService trainerService = mock(TrainerService.class);
    private final ActivityTrackingService activity = mock(ActivityTrackingService.class);
    private final PasswordService passwords = mock(PasswordService.class);
    private final BulkUserService service = new BulkUserService(auth, users, learners, trainers,
            learnerService, trainerService, passwords, mock(Validator.class), activity);

    private final Row row = new Row("Alice", "Alice@example.org", "ExampleOnly!123",
            "Alice", "", "ab01", "", "2026-12-15");
    private final Request request = new Request("LEARNER", List.of(row));

    @Test void previewChecksPermissionsWithoutWriting() {
        assertEquals(1, service.preview(request).valid());
        verify(auth).requireAdmin();
        verify(auth).requirePermission(Permission.USER_CREATE);
        verify(auth).requirePermission(Permission.LEARNER_CREATE);
        verifyNoInteractions(learnerService, trainerService, activity);
    }

    @Test void accessDeniedBeforeLookups() {
        doThrow(new SecurityException()).when(auth).requireAdmin();
        assertThrows(SecurityException.class, () -> service.confirm(request));
        verifyNoInteractions(users, learners, trainers, learnerService, trainerService, activity);
    }

    @Test void rejectsAdminAndInvalidSizes() {
        assertThrows(BadRequestException.class, () -> service.confirm(new Request("ADMIN", List.of(row))));
        assertThrows(BadRequestException.class, () -> service.preview(new Request("TRAINER", List.of())));
        assertThrows(BadRequestException.class, () -> service.preview(new Request("LEARNER",
                Collections.nCopies(BulkUserService.MAX_ROWS + 1, row))));
    }

    @Test void flagsBothCopiesForEachIdentifier() {
        var second = new Row(" alice ", "ALICE@example.org", row.password(),
                "Alice", "", " AB01 ", "", row.date());
        var result = service.confirm(new Request("LEARNER", List.of(row, second)));
        assertEquals(2, result.invalid());
        assertEquals(6, result.issues().size());
        verifyNoInteractions(learnerService, trainerService, activity);
    }

    @Test void invalidCalendarDateBlocksEntireImport() {
        var other = new Row("bob", "bob@example.org", row.password(),
                "Bob", "", "B02", "", "2026-02-29");
        var result = service.confirm(new Request("TRAINER", List.of(row, other)));
        assertEquals(2, result.issues().getFirst().row());
        assertEquals(1, result.skipped());
        assertEquals(0, result.created());
        verifyNoInteractions(learnerService, trainerService, activity);
    }

    @Test void confirmationRechecksDatabase() {
        assertEquals(1, service.preview(request).valid());
        when(users.existsByEmailIgnoreCase("alice@example.org")).thenReturn(true);
        when(learners.existsByLearnerCode("AB01")).thenReturn(true);
        assertEquals(2, service.confirm(request).issues().size());
        verifyNoInteractions(learnerService, activity);
    }

    @Test void redactsPasswordInErrorsAndLogs() {
        doThrow(new BadRequestException(row.password())).when(passwords).validateNewPassword(row.password());
        var result = service.confirm(request);
        assertEquals(1, result.invalid());
        assertFalse((row.toString() + request + result).contains(row.password()));
        verifyNoInteractions(learnerService, activity);
    }

    @Test void createsLearnerAndAudits() {
        when(auth.getCurrentUser().userId()).thenReturn(1L);
        assertEquals(1, service.confirm(request).created());
        verify(learnerService).createLearner(argThat(dto ->
                "AB01".equals(dto.learnerCode()) && "alice".equals(dto.user().username())));
        verify(activity).recordSystemActivity(eq(1L), eq(ActivityEventType.BULK_USERS_CREATED),
                eq(ActivityModule.BULK_IMPORT), eq("USER"), isNull(), anyString(), anyString());
        verifyNoInteractions(trainerService);
    }

    @Test void trainerJoiningDateIsOptional() {
        when(auth.getCurrentUser().userId()).thenReturn(1L);
        var trainer = new Row("trainer", "t@example.org", row.password(), "Tom", "", "T1", "Java", "");
        assertEquals(1, service.confirm(new Request("TRAINER", List.of(trainer))).created());
        verify(auth).requirePermission(Permission.TRAINER_CREATE);
        verify(trainerService).createTrainer(argThat(dto -> dto.joiningDate() == null));
        verifyNoInteractions(learnerService);
    }

    @Test void creationFailurePropagatesForRollback() {
        doThrow(new IllegalStateException()).when(learnerService).createLearner(any());
        assertThrows(IllegalStateException.class, () -> service.confirm(request));
        verifyNoInteractions(activity);
    }
}
