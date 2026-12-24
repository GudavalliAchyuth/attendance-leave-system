
package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotLeaveResponseServiceTest {

    private ChatbotLeaveResponseService service;

    @BeforeEach
    void setUp() {

        SystemSettingsReader settingsReader =
                mock(SystemSettingsReader.class);

        when(settingsReader.getTimezone())
                .thenReturn(ZoneId.of("Asia/Kolkata"));

        service = new ChatbotLeaveResponseService(
                settingsReader
        );
    }

    // =========================================
    // Test application data
    // =========================================

    private Map<String, Object> application(
            String status
    ) {

        Map<String, Object> record =
                new LinkedHashMap<>();

        record.put("applicationId", 25L);
        record.put("leaveType", "FULL_DAY");

        record.put(
                "fromDate",
                LocalDate.of(2026, 12, 15)
        );

        record.put(
                "toDate",
                LocalDate.of(2026, 12, 15)
        );

        record.put(
                "requestedLeaveDays",
                BigDecimal.ONE
        );

        record.put("status", status);

        record.put(
                "submittedAt",
                Instant.parse("2026-12-13T04:30:00Z")
        );

        record.put(
                "reviewedAt",
                Instant.parse("2026-12-14T05:00:00Z")
        );

        record.put("reviewRemarks", null);

        return record;
    }

    private Map<String, Object> result(
            Map<String, Object> application
    ) {

        Map<String, Object> data =
                new LinkedHashMap<>();

        data.put("filtered", false);
        data.put("totalApplications", 1L);
        data.put("returnedApplications", 1);
        data.put("hasMore", false);
        data.put("inferredYear", false);

        data.put("latestApplication", application);

        data.put(
                "applications",
                List.of(application)
        );

        return data;
    }

    // =========================================
    // Application status messages
    // =========================================

    @ParameterizedTest
    @CsvSource({
        "APPROVED, has been approved",
        "PENDING, still pending approval",
        "REJECTED, has been rejected",
        "CANCELLED, has been cancelled",
        "UNKNOWN, couldn't confirm"
    })
    void shouldFormatApplicationStatus(
            String status,
            String expectedText
    ) {

        String message = service.buildMessage(
                "What is my latest leave status?",
                result(application(status))
        );

        assertTrue(
                message.contains(expectedText),
                message
        );

        assertTrue(
                message.contains("15 December 2026")
        );
    }

    // =========================================
    // Approval timestamp
    // =========================================

    @Test
    void shouldFormatApprovalTimestamp() {

        String message = service.buildMessage(
                "When was it approved?",
                result(application("APPROVED"))
        );

        assertAll(
                () -> assertTrue(
                        message.contains("Approved")
                ),

                () -> assertTrue(
                        message.contains(
                                "14 December 2026 at 10:30 AM"
                        )
                ),

                () -> assertTrue(
                        message.contains("Asia/Kolkata")
                )
        );
    }

    @Test
    void shouldHandleMissingReviewTimestamp() {

        var application = application("APPROVED");

        application.put("reviewedAt", null);

        String message = service.buildMessage(
                "When was it approved?",
                result(application)
        );

        assertTrue(
                message.contains(
                        "review timestamp is unavailable"
                )
        );
    }

    @Test
    void shouldNotClaimPendingLeaveWasReviewed() {

        var application = application("PENDING");

        application.put("reviewedAt", null);

        String message = service.buildMessage(
                "When was it approved?",
                result(application)
        );

        assertTrue(
                message.contains(
                        "No review decision has been recorded"
                )
        );
    }

    // =========================================
    // Submission timestamp
    // =========================================

    @Test
    void shouldFormatSubmissionTimestamp() {

        String message = service.buildMessage(
                "When did I apply?",
                result(application("APPROVED"))
        );

        assertTrue(
                message.contains(
                        "13 December 2026 at 10:00 AM"
                )
        );
    }

    // =========================================
    // Reviewer remarks
    // =========================================

    @Test
    void shouldDisplayReviewerRemarks() {

        var application = application("REJECTED");

        application.put(
                "reviewRemarks",
                "Insufficient supporting information."
        );

        String message = service.buildMessage(
                "Why was it rejected?",
                result(application)
        );

        assertTrue(
                message.contains(
                        "Insufficient supporting information."
                )
        );

        assertTrue(message.contains("Rejected"));
    }

    @Test
    void shouldNotInventReviewerRemarks() {

        String message = service.buildMessage(
                "Why was it rejected?",
                result(application("REJECTED"))
        );

        assertTrue(
                message.contains(
                        "No reviewer remarks are available"
                )
        );
    }

    @Test
    void shouldNotExposeReviewerIdentity() {

        var application = application("APPROVED");

        application.put(
                "reviewedByName",
                "Private reviewer name"
        );

        String message = service.buildMessage(
                "Who approved it?",
                result(application)
        );

        assertTrue(
                message.contains(
                        "Reviewer identity is not available"
                )
        );

        assertFalse(
                message.contains("Private reviewer name")
        );
    }

    // =========================================
    // Half-day leave
    // =========================================

    @Test
    void shouldFormatHalfDayLeave() {

        var application = application("APPROVED");

        application.put("leaveType", "HALF_DAY");

        application.put(
                "requestedLeaveDays",
                new BigDecimal("0.5")
        );

        String message = service.buildMessage(
                "Was it half day?",
                result(application)
        );

        assertTrue(message.contains("Half day"));
        assertTrue(message.contains("0.5"));
    }

    // =========================================
    // Empty history
    // =========================================

    @Test
    void shouldHandleEmptyLeaveHistory() {

        String message = service.buildMessage(
                "Show my leave history",
                Map.of(
                        "applications", List.of(),
                        "filtered", false
                )
        );

        assertTrue(
                message.contains(
                        "haven't submitted any leave applications"
                )
        );
    }

    @Test
    void shouldHandleNoMatchingApplications() {

        LocalDate date =
                LocalDate.of(2026, 12, 15);

        String message = service.buildMessage(
                "Show my leave on 15 December",
                Map.of(
                        "applications", List.of(),
                        "filtered", true,
                        "filterFromDate", date,
                        "filterToDate", date,
                        "inferredYear", true
                )
        );

        assertTrue(
                message.contains("couldn't find any")
        );

        assertTrue(
                message.contains("15 December 2026")
        );

        assertTrue(
                message.contains(
                        "did not specify a year"
                )
        );
    }

    // =========================================
    // Multiple matching applications
    // =========================================

    @Test
    void shouldNotGuessBetweenMultipleApplications() {

        var first = application("APPROVED");
        var second = application("PENDING");

        second.put("applicationId", 26L);

        var data = result(first);

        data.put("filtered", true);
        data.put("totalApplications", 2L);

        data.put(
                "applications",
                List.of(first, second)
        );

        String message = service.buildMessage(
                "Was my leave approved?",
                data
        );

        assertTrue(
                message.contains(
                        "Multiple applications match"
                )
        );

        assertTrue(message.contains("Approved"));
        assertTrue(message.contains("Pending"));
    }

    // =========================================
    // Pagination
    // =========================================

    @Test
    void shouldIndicateAdditionalHistoryRecords() {

        var data = result(application("APPROVED"));

        data.put("totalApplications", 15L);
        data.put("hasMore", true);

        String message = service.buildMessage(
                "Show my leave history",
                data
        );

        assertTrue(
                message.contains("Showing 1 of 15")
        );
    }

    // =========================================
    // Invalid or unavailable data
    // =========================================

    @Test
    void shouldHandleNullData() {

        String message = service.buildMessage(
                "Was my leave approved?",
                null
        );

        assertTrue(
                message.contains("currently unavailable")
        );
    }

    @Test
    void shouldHandleMissingApplicationsList() {

        String message = service.buildMessage(
                "Was my leave approved?",
                Map.of()
        );

        assertTrue(
                message.contains(
                        "couldn't retrieve your leave applications"
                )
        );
    }

    @Test
    void shouldRequestApplicationClarification() {

        String message = service.buildMessage(
                "Clarify my leave application reference.",
                null
        );

        assertTrue(
                message.contains(
                        "Which leave application do you mean?"
                )
        );
    }

    @Test
    void shouldUseTotalPersonalLeaveCountRatherThanReturnedRows() {
        Map<String, Object> data = result(application("APPROVED"));
        data.put("filtered", true);
        data.put("filterStatus", "APPROVED");
        data.put("totalApplications", 12L);
        data.put("hasMore", true);
        String message = service.buildMessage("How many approved leave applications do I have?", data);
        assertTrue(message.contains("You have 12 approved leave applications."), message);
    }
    @Test
    void shouldReturnExplicitZeroPendingCount() {
        var data = Map.of("applications", List.of(), "filtered", true,
                "filterStatus", "PENDING", "totalApplications", 0L);
        assertEquals("You have 0 pending leave applications.",
                service.buildMessage("How many pending leaves do I have?", data));
    }

    @Test
    void shouldUseSingularAndAvoidSelectingApplicationForCount() {
        var data = result(application("APPROVED"));
        data.put("filtered", true);
        data.put("filterStatus", "APPROVED");
        String question = "How many approved leaves do I have?";
        assertEquals("You have 1 approved leave application.", service.buildMessage(question, data));
        assertSame(data, ChatbotLeaveResponseService.withSelection(question, data));
    }

}
