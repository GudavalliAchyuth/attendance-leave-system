package com.calibo.attendance.assignment;

import com.calibo.attendance.assignment.service.BulkAssignmentService;
import com.calibo.attendance.assignment.service.BulkAssignmentService.Learners;
import com.calibo.attendance.assignment.service.BulkAssignmentService.Trainers;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.ForbiddenException;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.LongStream;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BulkAssignmentGuardTest {
    private final AuthorizationService auth = mock(AuthorizationService.class);
    // No repository should be reached for any of these requests.
    private final BulkAssignmentService service = new BulkAssignmentService(
            auth, null, null, null, null, null, null);
    private final LocalDate start = LocalDate.of(2027, 1, 1);
    private final Learners learners = new Learners(1L, List.of(2L), start, null);
    private final Trainers trainers = new Trainers(2L, List.of(1L), start, null);

    private final BulkAssignmentService.BatchRoster roster =
            new BulkAssignmentService.BatchRoster(1L, List.of(2L), List.of(2L), start, start);

    @Test void rejectsInvalidRosterBeforeDatabaseAccess() {
        for (var ids : List.of(List.<Long>of(), List.of(0L), List.of(1L, 1L),
                LongStream.rangeClosed(1, 51).boxed().toList())) {
            var r = new BulkAssignmentService.BatchRoster(1L, List.of(), ids, start, null);
            assertThrows(BadRequestException.class, () -> service.previewRoster(r));
            assertThrows(BadRequestException.class, () -> service.assignRoster(r));
        }
    }

    @Test void enforcesCombinedLimit() {
        var r = new BulkAssignmentService.BatchRoster(1L,
                LongStream.rangeClosed(1, 50).boxed().toList(), List.of(1L), start, start);
        assertThrows(BadRequestException.class, () -> service.previewRoster(r));
        assertThrows(BadRequestException.class, () -> service.assignRoster(r));
    }

    @Test void validatesBothListsAndDates() {
        for (var r : List.of(
                new BulkAssignmentService.BatchRoster(1L, List.of(1L, 1L), List.of(3L), start, null),
                new BulkAssignmentService.BatchRoster(1L, List.of(1L), List.of(3L), start, start.minusDays(1)),
                new BulkAssignmentService.BatchRoster(1L, List.of(1L), null, start, start))) {
            assertThrows(BadRequestException.class, () -> service.previewRoster(r));
            assertThrows(BadRequestException.class, () -> service.assignRoster(r));
        }
    }

    private void assertBlocked() {
        assertThrows(ForbiddenException.class, () -> service.previewRoster(roster));
        assertThrows(ForbiddenException.class, () -> service.assignRoster(roster));
        assertThrows(ForbiddenException.class, () -> service.previewLearners(learners));
        assertThrows(ForbiddenException.class, () -> service.assignLearners(learners));
        assertThrows(ForbiddenException.class, () -> service.previewTrainers(trainers));
        assertThrows(ForbiddenException.class, () -> service.assignTrainers(trainers));
    }

    @Test void requiresAdmin() {
        doThrow(new ForbiddenException("Admin required")).when(auth).requireAdmin();
        assertBlocked();
    }

    @Test void requiresCreate() {
        doThrow(new ForbiddenException("Create required")).when(auth)
                .requirePermission(Permission.ASSIGNMENT_CREATE);
        assertBlocked();
    }

    @Test void requiresRead() {
        doThrow(new ForbiddenException("Read required")).when(auth)
                .requirePermission(Permission.ASSIGNMENT_READ);
        assertBlocked();
    }

    @Test void rejectsInvalidSelectionsBeforeDatabaseAccess() {
        for (var ids : List.of(List.<Long>of(), List.of(0L), List.of(1L, 1L),
                LongStream.rangeClosed(1, 51).boxed().toList())) {
            var l = new Learners(1L, ids, start, null);
            var t = new Trainers(2L, ids, start, null);
            assertThrows(BadRequestException.class, () -> service.previewLearners(l));
            assertThrows(BadRequestException.class, () -> service.assignLearners(l));
            assertThrows(BadRequestException.class, () -> service.previewTrainers(t));
            assertThrows(BadRequestException.class, () -> service.assignTrainers(t));
        }
    }
}
