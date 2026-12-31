package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.admin.service.AdminDashboardService;
import com.calibo.attendance.trainer.service.TrainerDashboardService;
import com.calibo.attendance.learner.service.LearnerDashboardService;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import com.calibo.attendance.batch.service.BatchService;
import com.calibo.attendance.notification.service.NotificationService;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.common.exception.ForbiddenException;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.leave.service.LeaveService;
import com.calibo.attendance.leave.dto.LeaveResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Page;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotLiveDataServiceTest {

    private AuthorizationService authorizationService;
    private LeaveService leaveService;
    private AdminDashboardService adminDashboardService;
    private ChatbotLeaveQueryService leaveQueryService;
    private ChatbotLiveDataService service;

    @BeforeEach
    void setUp() {

        authorizationService =
                mock(AuthorizationService.class);

        leaveService = mock(LeaveService.class);
        adminDashboardService = mock(AdminDashboardService.class);

        leaveQueryService =
                mock(ChatbotLeaveQueryService.class);

        service = new ChatbotLiveDataService(
                adminDashboardService,
                mock(TrainerDashboardService.class),
                mock(LearnerDashboardService.class),
                mock(AttendanceSummaryService.class),
                mock(BatchService.class),
                mock(NotificationService.class),
                authorizationService,
                leaveService,
                leaveQueryService,
                mock(com.calibo.attendance.user.service.ProfileService.class),
                mock(com.calibo.attendance.learner.service.LearnerAttendanceHistoryService.class),
                mock(com.calibo.attendance.assignment.service.AssignmentService.class),
                mock(com.calibo.attendance.learner.service.LearnerCalendarService.class),
                mock(com.calibo.attendance.holiday.service.HolidayService.class),
                mock(com.calibo.attendance.settings.service.SystemSettingsReader.class),
                mock(com.calibo.attendance.report.service.DailyReportService.class),
                mock(com.calibo.attendance.report.service.MonthlyReportService.class),
                mock(com.calibo.attendance.report.service.IndividualReportService.class)
        );
    }

    @Test
    void academyOverviewReadsFreshBatchCountOnEveryRequest() {
        var first = mock(com.calibo.attendance.admin.dto.AdminDashboardResponse.class);
        var second = mock(com.calibo.attendance.admin.dto.AdminDashboardResponse.class);
        when(first.totalBatches()).thenReturn(2L);
        when(second.totalBatches()).thenReturn(3L);
        when(adminDashboardService.getDashboard()).thenReturn(first, second);
        assertEquals(2L, service.getAcademyOverview().get("totalBatches"));
        assertEquals(3L, service.getAcademyOverview().get("totalBatches"));
        verify(adminDashboardService, times(2)).getDashboard();
        verify(authorizationService, times(2)).requireAdmin();
    }

    @Test
    void unauthorizedAcademyOverviewDoesNotReadDashboard() {
        doThrow(new ForbiddenException("Denied")).when(authorizationService).requireAdmin();
        assertThrows(ForbiddenException.class, service::getAcademyOverview);
        verifyNoInteractions(adminDashboardService);
    }

    @Test
    void learnerCannotReadScopedLeaveCounts() {
        doThrow(new ForbiddenException("Denied")).when(authorizationService).requireAdminOrTrainer();
        assertThrows(ForbiddenException.class, () -> service.getScopedLeaveCount("APPROVED"));
        verifyNoInteractions(leaveService);
    }

    // =========================================
    // Authorized application retrieval
    // =========================================

    @Test
    void shouldRetrieveAuthorizedApplication() {

        LeaveResponse application =
                mock(LeaveResponse.class);

        when(application.id()).thenReturn(25L);

        when(application.status())
                .thenReturn(LeaveStatus.APPROVED);

        when(leaveService.getLeave(25L))
                .thenReturn(application);

        var result =
                service.getMyLeaveApplicationById(25L);

        assertAll(
                () -> assertEquals(
                        true, result.get("recordSpecific")
                ),

                () -> assertEquals(
                        25L, result.get("selectedApplicationId")
                ),

                () -> assertEquals(
                        1, result.get("totalApplications")
                ),

                () -> assertEquals(
                        false, result.get("hasMore")
                )
        );

        var order = inOrder(
                authorizationService,
                leaveService
        );

        order.verify(authorizationService)
                .requireLearner();

        order.verify(authorizationService)
                .requirePermission(
                        Permission.LEAVE_READ_OWN
                );

        order.verify(leaveService)
                .getLeave(25L);

        verifyNoInteractions(leaveQueryService);
    }

    // =========================================
    // Safe data projection
    // =========================================

    @Test
    void shouldExposeOnlyAllowedApplicationFields() {
        checkApplicationProjection(false);
    }

    @Test
    void shouldExposeOnlyAllowedFieldsWithDocument() {
        checkApplicationProjection(true);
    }

    private void checkApplicationProjection(boolean available) {

        LeaveResponse application =
                mock(LeaveResponse.class);

        when(application.supportingDocumentAvailable()).thenReturn(available);
        when(application.id()).thenReturn(25L);

        when(leaveService.getLeave(25L))
                .thenReturn(application);

        var result =
                service.getMyLeaveApplicationById(25L);

        Map<?, ?> record = assertInstanceOf(
                Map.class,
                result.get("latestApplication")
        );

        assertEquals(
                Set.of(
                        "applicationId",
                        "document",
                        "leaveType",
                        "fromDate",
                        "toDate",
                        "requestedLeaveDays",
                        "status",
                        "submittedAt",
                        "reviewedAt",
                        "reviewRemarks"
                ),
                record.keySet()
        );

        assertEquals(Boolean.valueOf(available), record.get("document"));
        assertNull(record.get("reviewedAt"));
        assertNull(record.get("reviewRemarks"));

        assertFalse(record.containsKey("learner"));
        assertFalse(record.containsKey("reason"));
        assertFalse(record.containsKey("reviewedById"));
        assertFalse(record.containsKey("supportingDocument"));
    }

    // =========================================
    // Unauthorized role
    // =========================================

    @Test
    void shouldRejectUnauthorizedRole() {

        doThrow(new ForbiddenException(
                "Access denied."
        )).when(authorizationService)
                .requireLearner();

        assertThrows(
                ForbiddenException.class,
                () -> service.getMyLeaveApplicationById(25L)
        );

        verifyNoInteractions(leaveService);
    }

    // =========================================
    // Missing permission
    // =========================================

    @Test
    void shouldRejectMissingPermission() {

        doThrow(new ForbiddenException(
                "Permission denied."
        )).when(authorizationService)
                .requirePermission(
                        Permission.LEAVE_READ_OWN
                );

        assertThrows(
                ForbiddenException.class,
                () -> service.getMyLeaveApplicationById(25L)
        );

        verifyNoInteractions(leaveService);
    }

    // =========================================
    // Ownership rejection from LeaveService
    // =========================================

    @Test
    void shouldPropagateOwnershipRejection() {

        when(leaveService.getLeave(99L))
                .thenThrow(new ForbiddenException(
                        "Application access denied."
                ));

        assertThrows(
                ForbiddenException.class,
                () -> service.getMyLeaveApplicationById(99L)
        );
    }

    // =========================================
    // Invalid application references
    // =========================================

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    void shouldRejectInvalidApplicationId(long id) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getMyLeaveApplicationById(id)
        );

        verifyNoInteractions(leaveService);
    }

    @Test
    void shouldRejectNullApplicationId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.getMyLeaveApplicationById(null)
        );

        verifyNoInteractions(leaveService);
    }

    @Test
    void shouldRejectUnavailableApplication() {

        when(leaveService.getLeave(25L))
                .thenReturn(null);

        assertThrows(
                ForbiddenException.class,
                () -> service.getMyLeaveApplicationById(25L)
        );
    }

    // =========================================
    // Personal leave history
    // =========================================

    @Test
    void shouldRetrieveOwnLeaveHistory() {

        when(leaveQueryService.parse(null))
                .thenReturn(
                        new ChatbotLeaveQueryService.LeaveQuery(
                                null, null, null, false
                        )
                );

        when(leaveService.getOwnApplications(0, 10))
                .thenReturn(Page.empty());

        var result = service.getMyLeaveApplications();

        assertEquals(
                0L, result.get("totalApplications")
        );

        assertEquals(
                List.of(), result.get("applications")
        );

        assertNull(result.get("latestApplication"));

        assertEquals(false, result.get("filtered"));

        verify(leaveService)
                .getOwnApplications(0, 10);
    }

    // =========================================
    // Date and status filtering
    // =========================================

    @Test
    void shouldUseFilteredOwnApplicationSearch() {

        LocalDate date =
                LocalDate.of(2026, 12, 15);

        String question =
                "Show my approved leave on 15 December 2026";

        when(leaveQueryService.parse(question))
                .thenReturn(
                        new ChatbotLeaveQueryService.LeaveQuery(
                                date,
                                date,
                                LeaveStatus.APPROVED,
                                false
                        )
                );

        when(leaveService.searchOwnApplications(
                date,
                date,
                LeaveStatus.APPROVED,
                0,
                10
        )).thenReturn(Page.empty());

        var result =
                service.getMyLeaveApplications(question);

        assertAll(
                () -> assertEquals(
                        true, result.get("filtered")
                ),

                () -> assertEquals(
                        true, result.get("dateFilterApplied")
                ),

                () -> assertEquals(
                        date, result.get("filterFromDate")
                ),

                () -> assertEquals(
                        LeaveStatus.APPROVED,
                        result.get("filterStatus")
                )
        );

        verify(leaveService)
                .searchOwnApplications(
                        date,
                        date,
                        LeaveStatus.APPROVED,
                        0,
                        10
                );

        verify(leaveService, never())
                .getOwnApplications(anyInt(), anyInt());
    }
}