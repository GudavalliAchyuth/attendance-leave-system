package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import com.calibo.attendance.chatbot.tools.ChatbotToolRegistry;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Set;

@Service
public class ChatbotConversationContextService {

    private final ChatbotToolRegistry toolRegistry;
    public record ResolvedContext(
        String question,
        Long applicationId,
        boolean clarificationRequired
) {}

    public ChatbotConversationContextService(
            ChatbotToolRegistry toolRegistry
    ) {
        this.toolRegistry = toolRegistry;
    }

    private static final Set<ChatbotToolName>
            SUPPORTED_CONTEXT_TOOLS = Set.of(

            ChatbotToolName.GET_DAILY_REPORT,
            ChatbotToolName.GET_MONTHLY_REPORT,
            ChatbotToolName.GET_MY_REPORT,
            ChatbotToolName.GET_MY_LEAVE_APPLICATIONS,
            ChatbotToolName.GET_MY_LEAVE_BALANCE,
            ChatbotToolName.GET_PENDING_LEAVE_APPLICATIONS,
            ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY,
            ChatbotToolName.GET_TODAY_ATTENDANCE,
            ChatbotToolName.GET_MY_BATCHES,
            ChatbotToolName.GET_MY_NOTIFICATIONS,
            ChatbotToolName.GET_MY_DASHBOARD,
            ChatbotToolName.GET_ACADEMY_OVERVIEW
    );

    // =========================================
// Resolve record-specific conversation context
// =========================================

public ResolvedContext resolveContext(
        String question,
        String previousTool,
        Long previousApplicationId
) {

    if (question == null || question.isBlank()) {

        return new ResolvedContext(
                question,
                null,
                false
        );
    }

    String resolved = resolveQuestion(
            question,
            previousTool
    );

    boolean leaveContext =
            ChatbotToolName.GET_MY_LEAVE_APPLICATIONS
                    .name()
                    .equalsIgnoreCase(previousTool);

    if (!leaveContext
            || !toolRegistry.isAllowed(
                    ChatbotToolName.GET_MY_LEAVE_APPLICATIONS
            )) {

        return new ResolvedContext(
                resolved,
                null,
                false
        );
    }

    boolean requiresReference =
            "Clarify my leave application reference."
                    .equals(resolved);

    if (!requiresReference) {

        return new ResolvedContext(
                resolved,
                null,
                false
        );
    }

    if (previousApplicationId == null
            || previousApplicationId <= 0) {

        return new ResolvedContext(
                question,
                null,
                true
        );
    }

    return new ResolvedContext(
            question.trim(),
            previousApplicationId,
            false
    );
}
    // =========================================
    // Resolve contextual question
    // =========================================

    public String resolveQuestion(
            String question,
            String previousTool
    ) {

        if (question == null || question.isBlank()) {
            return question;
        }

        String original = question.trim();

        if (previousTool == null
                || previousTool.isBlank()) {

            return original;
        }

        ChatbotToolName tool;

        try {

            tool = ChatbotToolName.valueOf(
                    previousTool.trim()
                            .toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException exception) {

            return original;
        }

        if (!SUPPORTED_CONTEXT_TOOLS.contains(tool)
                || !toolRegistry.isAllowed(tool)) {

            return original;
        }

        String text = normalize(original);

        if (isIndependentQuestion(text)) {

            return original;
        }

        return switch (tool) {
            case GET_DAILY_REPORT -> reportFollowUp(original, "daily attendance report", true);
            case GET_MONTHLY_REPORT -> reportFollowUp(original, "monthly attendance report", false);
            case GET_MY_REPORT -> reportFollowUp(original, "my personal attendance report", false);

            case GET_MY_LEAVE_APPLICATIONS ->
                    resolveLeaveApplication(original, text);

            case GET_MY_LEAVE_BALANCE ->
                    resolveLeaveBalance(original, text);

            case GET_PENDING_LEAVE_APPLICATIONS ->
                    resolvePendingLeave(original, text);

            case GET_MY_ATTENDANCE_SUMMARY ->
                    resolveAttendance(original, text);

            case GET_TODAY_ATTENDANCE ->
                    resolveTodayAttendance(original, text);

            case GET_MY_BATCHES ->
                    resolveBatches(original, text);

            case GET_MY_NOTIFICATIONS ->
                    resolveNotifications(original, text);

            case GET_MY_DASHBOARD ->
                    resolveDashboard(original, text);

            case GET_ACADEMY_OVERVIEW ->
                    resolveAcademy(original, text);

            default -> original;
        };
    }

    // =========================================
    // Personal leave applications
    // =========================================

// =========================================
// Personal leave application follow-ups
// =========================================

private String resolveLeaveApplication(
        String original,
        String text
) {

    // General application history

    if (containsAny(
            text,
            "show all",
            "list all",
            "other applications",
            "previous applications"
    )) {

        return "Show my leave application history.";
    }

    // Explicit dates represent a new search.

    boolean explicitDate = original.matches(
            "(?is).*\\b\\d{1,4}[/.-]"
            + "\\d{1,2}(?:[/.-]\\d{1,4})?\\b.*"
    ) || text.matches(
            ".*\\b\\d{1,2}(?:st|nd|rd|th)?\\s+"
            + "(january|february|march|april|may|"
            + "june|july|august|september|october|"
            + "november|december|jan|feb|mar|apr|"
            + "jun|jul|aug|sep|sept|oct|nov|dec)"
            + "\\b.*"
    ) || containsAny(
            text,
            "today",
            "tomorrow",
            "yesterday",
            "this week",
            "next week",
            "last week",
            "this month",
            "next month",
            "last month"
    );

    if (explicitDate) {

        return "Check my leave application. "
                + original;
    }

    // Recognize questions about the previous record.

    boolean recordFollowUp = containsAny(
            text,
            "which date",
            "what date",
            "when is it",
            "when was it",
            "when did it",
            "for when",
            "full day",
            "half day",
            "which type",
            "what type",
            "how many days",
            "who approved",
            "who rejected",
            "who reviewed",
            "approval date",
            "rejection date",
            "review date",
            "approval time",
            "rejection time",
            "submission date",
            "when did i apply",
            "when did i submit",
            "why",
            "remarks",
            "reason",
            "is it approved",
            "is it pending",
            "was it approved",
            "was it rejected",
            "was it cancelled",
            "its status",
            "check again",
            "what about it",
            "show details",
            "tell me more"
    );

    if (recordFollowUp) {

        return "Clarify my leave application reference.";
    }

    return original;
}

    // =========================================
    // Leave balance
    // =========================================

    private String resolveLeaveBalance(
            String original,
            String text
    ) {

        if (containsAny(
                text,
                "how many",
                "how much",
                "remaining",
                "total",
                "full day",
                "half day",
                "what period",
                "which period",
                "check again"
        )) {

            return "Show my leave balance and leave totals.";
        }

        return original;
    }

    // =========================================
    // Pending leave
    // =========================================

    private String resolvePendingLeave(
            String original,
            String text
    ) {

        if (containsAny(
                text,
                "still pending",
                "any pending",
                "check again"
        )) {

            return "How many pending leave applications "
                    + "are there?";
        }

        return original;
    }

    // =========================================
    // Attendance summary
    // =========================================

    private String resolveAttendance(
            String original,
            String text
    ) {

        if (containsAny(
                text,
                "absent",
                "present",
                "late",
                "working days",
                "percentage",
                "how many days",
                "which period",
                "what period",
                "check again"
        )) {

            return "Show my attendance summary. "
                    + original;
        }

        return original;
    }

    // =========================================
    // Today's attendance
    // =========================================

    private String resolveTodayAttendance(
            String original,
            String text
    ) {

        if (containsAny(
                text,
                "was i present",
                "was i absent",
                "was i late",
                "marked",
                "what status",
                "check again"
        )) {

            return "What is my attendance status today?";
        }

        return original;
    }

    // =========================================
    // Assigned batches
    // =========================================

    private String resolveBatches(
            String original,
            String text
    ) {

        if (containsAny(
                text,
                "when does it start",
                "when does it end",
                "course name",
                "batch name",
                "batch code",
                "how many",
                "show details",
                "check again"
        )) {

            return "Show my assigned batches and their details.";
        }

        return original;
    }

    // =========================================
    // Notifications
    // =========================================

    private String resolveNotifications(
            String original,
            String text
    ) {

        if (containsAny(
                text,
                "how many",
                "unread",
                "read",
                "check again"
        )) {

            return "Show my notification counts.";
        }

        return original;
    }

    // =========================================
    // Dashboard
    // =========================================

    private String resolveDashboard(
            String original,
            String text
    ) {

        if (containsAny(
                text,
                "show details",
                "show more",
                "refresh",
                "check again"
        )) {

            return "Show my dashboard summary.";
        }

        return original;
    }

    // =========================================
    // Academy overview
    // =========================================

    private String resolveAcademy(
            String original,
            String text
    ) {

        if (containsAny(
                text,
                "how many learners",
                "how many trainers",
                "how many users",
                "how many batches",
                "active users",
                "active learners",
                "active trainers",
                "show details",
                "check again"
        )) {

            return "Show the academy overview. "
                    + original;
        }

        return original;
    }

    // =========================================
    // Detect independent questions
    // =========================================

    private String reportFollowUp(String original, String prefix, boolean daily) {
        String text = original.toLowerCase(Locale.ROOT).trim();
        if (text.matches("(?:what about |and |for )?(?:\\d{4}-\\d{2}(?:-\\d{2})?|yesterday|last month|this month|today)[?.]?")) {
            if (daily && (text.contains("month") || text.matches(".*\\d{4}-\\d{2}[?.]?"))) return original;
            if (!daily && (text.contains("yesterday") || text.contains("today") || text.matches(".*\\d{4}-\\d{2}-\\d{2}[?.]?"))) return original;
            return prefix + " " + original;
        }
        return original;
    }

    private boolean isIndependentQuestion(String text) {

        return containsAny(
                text,
                "my leave",
                "my attendance",
                "my batch",
                "my notification",
                "my dashboard",
                "academy overview",
                "unassigned learners",
                "unassigned trainers",
                "platform updates",
                "available modules",
                "recent changes",
                "leave balance",
                "leave history",
                "attendance summary",
                "attendance percentage",
                "pending leave applications",
                "approved leave", "rejected leave", "cancelled leave", "canceled leave",
                "how many batches", "academy activities", "current attendance policies",
                "current academy policies", "current academy policy", "current academy settings",
                "learners assigned to me", "learners are assigned to me", "my assigned learners", "how many users",
                "attendance report", "monthly report", "daily report", "attendance details of"
        ) || text.startsWith("how to ")
        || text.startsWith("how do i apply")
        || text.startsWith("how can i apply")
        || text.startsWith("how do i cancel")
        || text.startsWith("how can i cancel")
        || text.startsWith("explain ")
        || text.startsWith("what is the policy")
        || text.startsWith("what does ");
        }

    // =========================================
    // Text helpers
    // =========================================

    private String normalize(String value) {

        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean containsAny(
            String text,
            String... keywords
    ) {

        for (String keyword : keywords) {

            if (text.contains(keyword)) {
                return true;
            }
        }

        return false;
    }
}