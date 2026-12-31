package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;

@Service
public class ChatbotIntentService {

    public record ToolSelection(
            ChatbotToolName toolName,
            Map<String, Object> arguments
    ) {}

    static boolean isAssignedLearnerCount(String question) {
        return question.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").matches(
                "(?:how many assigned learners do i have|how many learners (?:are )?assigned to me)"
                + "(?: today)?[?!.]*");
    }

    public ToolSelection identifyIntent(String question) {

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Question is required."
            );
        }

        if (question.length() > 500) {
            throw new IllegalArgumentException(
                    "Question cannot exceed 500 characters."
            );
        }

        String text = question
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        boolean personal = containsAny(
                text,
                "my ",
                "mine",
                "for me",
                "did i",
                "do i",
                "am i",
                "was i",
                "have i",
                "can i",
                "will i",
                "i have",
                "i applied",
                "i submitted",
                "assigned to me"
        );

        boolean leave = text.contains("leave");

        if (containsAny(text, "my monthly attendance report", "my personal attendance report", "my attendance report", "my monthly report", "my personal report")) {
            return reportSelection(ChatbotToolName.GET_MY_REPORT, question);
        }
        if (containsAny(text, "daily attendance report", "today s attendance report", "today attendance report", "daily report")) {
            return reportSelection(ChatbotToolName.GET_DAILY_REPORT, question);
        }
        if (containsAny(text, "monthly attendance report", "monthly report", "average learner attendance", "weighted attendance", "attendance report for batch", "attendance report for an unassigned batch", "attendance report for an assigned batch")) {
            return reportSelection(ChatbotToolName.GET_MONTHLY_REPORT, question);
        }

        if (containsAny(text, "current attendance policy", "current attendance policies", "current leave policy",
                "current academy policies", "current academy policy", "current academy settings",
                "applicable policies", "current system settings", "attendance warning target",
                "attendance threshold", "correction window", "past date leave",
                "trainer approval enabled", "default working days", "multiple trainers allowed")) {
            return select(ChatbotToolName.GET_APPLICABLE_POLICIES);
        }

        // =========================================
        // Platform documentation and procedures
        // =========================================

        if (startsWithAny(
                text,
                "how to",
                "how do i apply",
                "how can i apply",
                "how should i apply",
                "how do i cancel",
                "how can i cancel",
                "how do i submit",
                "how can i submit",
                "how do i mark",
                "how can i mark",
                "what is the policy",
                "what are the rules",
                "explain",
                "what does"
        )) {

            return knowledge(question);
        }

        // =========================================
        // Advanced leave intent recognition
        // =========================================

        if (leave) {

            // Explicit status counts only; do not reinterpret personal or dated queries.
            if (!personal && !containsLeaveDate(question)
                    && !containsAny(text, "batch", "today", "yesterday", "month", "week", "year", "between", "since", "how to")
                    && containsAny(text, "how many", "count", "number of")
                    && containsAny(text, "application", "request")) {
                var statuses = java.util.Arrays.stream(
                        com.calibo.attendance.common.enums.LeaveStatus.values())
                        .filter(status -> java.util.regex.Pattern.compile("\\b" + status.name().toLowerCase(Locale.ROOT) + "\\b").matcher(text).find())
                        .toList();
                if (statuses.size() == 1 && statuses.get(0) != com.calibo.attendance.common.enums.LeaveStatus.PENDING) {
                    return select(ChatbotToolName.GET_SCOPED_LEAVE_COUNT,
                            Map.of("status", statuses.get(0).name()));
                }
            }


            boolean dateSpecific =
                    containsLeaveDate(question);

            boolean listRequest = startsWithAny(
                    text,
                    "show ",
                    "list ",
                    "display ",
                    "find ",
                    "get "
            );

            boolean leaveTotals = containsAny(
                    text,
                    "leave balance",
                    "leave summary",
                    "leaves taken",
                    "how much leave",
                    "remaining leave",
                    "leaves left",
                    "total approved leave",
                    "total leave days",
                    "used leave",
                    "leave usage",
                    "leave entitlement",
                    "how many leaves have i taken",
                    "how many leaves did i take"
            );

            boolean pendingCount = containsAny(
                    text,
                    "how many pending",
                    "pending leave count",
                    "number of pending",
                    "count of pending",
                    "total pending applications",
                    "any pending"
            );

            boolean statusQuestion = containsAny(
                    text,
                    "approved",
                    "approval",
                    "rejected",
                    "accepted",
                    "declined",
                    "cancelled",
                    "canceled",
                    "pending",
                    "status",
                    "reviewed",
                    "reviewer remarks",
                    "rejection reason",
                    "waiting for approval",
                    "awaiting approval"
            );

            boolean applicationQuestion = containsAny(
                    text,
                    "application",
                    "request",
                    "history",
                    "latest leave",
                    "previous leave",
                    "show my leave",
                    "list my leave",
                    "check my leave",
                    "when is my leave",
                    "what happened to my leave",
                    "did my leave",
                    "is my leave",
                    "do i have leave",
                    "have i applied",
                    "full day",
                    "half day",
                    "leave type",
                    "leave duration"
            );

            // -------------------------------------
            // Date-specific personal leave searches
            // -------------------------------------

            if (personal && dateSpecific && !leaveTotals) {

                return leaveApplications(question);
            }

            // -------------------------------------
            // Personal leave history and filters
            // -------------------------------------

            if (personal
                    && listRequest
                    && !leaveTotals
                    && (statusQuestion
                        || applicationQuestion)) {

                return leaveApplications(question);
            }

            // -------------------------------------
            // Role-scoped pending application counts
            // -------------------------------------

            if (personal && containsAny(text, "how many", "count", "number of")
                    && statusQuestion && !leaveTotals) {
                return leaveApplications(question);
            }

            if (pendingCount) {

                return select(
                        ChatbotToolName.GET_PENDING_LEAVE_APPLICATIONS
                );
            }

            // -------------------------------------
            // Personal leave balance and totals
            // -------------------------------------

            if (leaveTotals) {

                return select(
                        ChatbotToolName.GET_MY_LEAVE_BALANCE
                );
            }

            // -------------------------------------
            // Personal application status
            // -------------------------------------

            if (personal
                    && (statusQuestion
                        || applicationQuestion)) {

                return leaveApplications(question);
            }

            // -------------------------------------
            // General pending application counts
            // -------------------------------------

            if (containsAny(
                    text,
                    "pending leave applications",
                    "pending leave requests",
                    "pending leaves",
                    "leave applications awaiting approval"
            )) {

                return select(
                        ChatbotToolName.GET_PENDING_LEAVE_APPLICATIONS
                );
            }

            // -------------------------------------
            // Additional personal leave questions
            // -------------------------------------

            if (personal && containsAny(
                    text,
                    "how many leaves",
                    "leave days",
                    "approved leave"
            )) {

                return select(
                        ChatbotToolName.GET_MY_LEAVE_BALANCE
                );
            }
        }

        if (isAssignedLearnerCount(text) || containsAny(text, "my assigned learners", "learners assigned to me", "learners are assigned to me", "my learners", "my batch roster")) {
            return select(ChatbotToolName.GET_ASSIGNED_LEARNERS);
        }
        if (containsAny(text, "my calendar", "my monthly calendar")) {
            return select(ChatbotToolName.GET_MY_CALENDAR);
        }
        if (containsAny(text, "upcoming holidays", "next holiday", "upcoming holiday")) {
            return select(ChatbotToolName.GET_UPCOMING_HOLIDAYS);
        }
        if (containsAny(text, "my profile", "my username", "my account details", "my full name")) {
            return select(ChatbotToolName.GET_MY_PROFILE);
        }
        if (containsAny(text, "my attendance history", "my attendance records", "my daily attendance")) {
            return select(ChatbotToolName.GET_MY_ATTENDANCE_HISTORY);
        }
        if (containsAny(text, "my trainer", "who is my trainer", "trainers assigned to me")) {
            return select(ChatbotToolName.GET_MY_TRAINERS);
        }

        // Today's attendance

        if ((text.contains("attendance")
                && containsAny(
                        text,
                        "today",
                        "current day"
                ))
                || containsAny(
                        text,
                        "am i present today",
                        "am i absent today",
                        "was i marked present",
                        "was i marked absent",
                        "was i marked late",
                        "did i attend today",
                        "my status today",
                        "marked my attendance"
                )) {

            return select(
                    ChatbotToolName.GET_TODAY_ATTENDANCE
            );
        }

        // Personal attendance summary

        if (containsAny(
                text,
                "attendance percentage",
                "attendance summary",
                "my attendance",
                "attendance rate",
                "present days",
                "absent days",
                "late days",
                "how many days was i present",
                "how many days was i absent",
                "how many days did i attend"
        )) {

            return select(
                    ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY
            );
        }

        // Platform features

        if (containsAny(
                text,
                "available modules",
                "available features",
                "what can you do",
                "platform features",
                "how can you help"
        )) {

            return select(
                    ChatbotToolName.GET_AVAILABLE_MODULES
            );
        }

        // Platform updates

        if (containsAny(
                text,
                "latest updates",
                "platform updates",
                "new features",
                "what s new",
                "whats new",
                "recent updates"
        )) {

            return select(
                    ChatbotToolName.GET_LATEST_PLATFORM_UPDATES
            );
        }

        // Academy activity

        if (containsAny(
                text,
                "academy activity", "academy activities",
                "academy changes",
                "academy recent changes",
                "system activity"
        )) {

            return select(
                    ChatbotToolName.GET_ACADEMY_RECENT_CHANGES,
                    Map.of("days", 7)
            );
        }

        // Personal activity

        if (containsAny(
                text,
                "my recent changes",
                "my activity",
                "recent account changes",
                "my recent activity",
                "my activity history"
        )) {

            return select(
                    ChatbotToolName.GET_MY_RECENT_CHANGES,
                    Map.of("days", 7)
            );
        }

        // Unassigned learners

        if (containsAny(
                text,
                "unassigned learners",
                "learners without batches",
                "learners not assigned"
        )) {

            return select(
                    ChatbotToolName.GET_UNASSIGNED_LEARNERS
            );
        }

        // Unassigned trainers

        if (containsAny(
                text,
                "unassigned trainers",
                "trainers without batches",
                "trainers not assigned"
        )) {

            return select(
                    ChatbotToolName.GET_UNASSIGNED_TRAINERS
            );
        }

        // Match read-only status questions, never an instruction to update a batch.
        if (text.matches("(?:did|have|has|were|was|are|is) (?:the )?(?:new |latest |recent )?"
                + "batch(?:es)? (?:get |been )?(?:updated|saved|added|created)")) {
            return select(ChatbotToolName.GET_ACADEMY_OVERVIEW, Map.of("view", "recentBatches"));
        }

        // Assigned batches

        if (containsAny(
                text,
                "my batch",
                "assigned batch",
                "which batch",
                "current batch",
                "my course",
                "batches assigned to me",
                "which course"
        )) {

            return select(
                    ChatbotToolName.GET_MY_BATCHES
            );
        }

        // Academy overview

        if (containsAny(
                text,
                "academy overview",
                "academy statistics",
                "total learners",
                "total trainers",
                "total users",
                "total batches",
                "active learners",
                "active trainers",
                "active users",
                "active batches",
                "how many learners",
                "how many trainers", "how many users", "how many batches", "number of batches", "batch count"
        )) {

            return select(
                    ChatbotToolName.GET_ACADEMY_OVERVIEW
            );
        }

        // Notifications

        if (containsAny(
                text,
                "notification",
                "unread alerts",
                "unread messages",
                "new alerts",
                "any alerts"
        )) {

            return select(
                    ChatbotToolName.GET_MY_NOTIFICATIONS
            );
        }

        // Personal dashboard

        if (containsAny(
                text,
                "dashboard",
                "my statistics",
                "my overview",
                "my account summary",
                "my performance"
        )) {

            return select(
                    ChatbotToolName.GET_MY_DASHBOARD
            );
        }

        // Documentation fallback

        return knowledge(question);
    }

    // =========================================
    // Personal leave application tool selection
    // =========================================

    private ToolSelection leaveApplications(
            String question
    ) {

        return select(
                ChatbotToolName.GET_MY_LEAVE_APPLICATIONS,
                Map.of(
                        "question",
                        question.trim()
                )
        );
    }

    // =========================================
    // Recognize leave date expressions
    // =========================================

    private boolean containsLeaveDate(
            String question
    ) {

        String text = question
                .toLowerCase(Locale.ROOT)
                .trim();

        boolean relativeDate = text.matches(
                "(?s).*\\b(today|tomorrow|yesterday|"
                + "this week|next week|last week|"
                + "this month|next month|last month)\\b.*"
        );

        boolean namedDate = text.matches(
                "(?s).*\\b\\d{1,2}"
                + "(?:st|nd|rd|th)?\\s+"
                + "(january|february|march|april|may|"
                + "june|july|august|september|october|"
                + "november|december|jan|feb|mar|apr|"
                + "jun|jul|aug|sep|sept|oct|nov|dec)"
                + "\\b.*"
        );

        boolean numericDate = text.matches(
                "(?s).*\\b\\d{1,4}[/.-]"
                + "\\d{1,2}(?:[/.-]\\d{1,4})?\\b.*"
        );

        return relativeDate
                || namedDate
                || numericDate;
    }

    private ToolSelection knowledge(String question) {

        return select(
                ChatbotToolName.SEARCH_PLATFORM_KNOWLEDGE,
                Map.of("question", question.trim())
        );
    }

    ToolSelection reportSelection(ChatbotToolName tool, String question) {
        String text = question.toLowerCase(Locale.ROOT);
        var args = new java.util.LinkedHashMap<String, Object>();
        var batch = java.util.regex.Pattern.compile("\\bbatch[0-9]+\\b").matcher(text);
        if (batch.find()) {
            args.put("batchCode", batch.group());
            if (batch.find()) throw new IllegalArgumentException("Select one batch code at a time.");
        }
        if (!args.containsKey("batchCode") && tool != ChatbotToolName.GET_MY_REPORT) {
            var named = java.util.regex.Pattern.compile("\\breport\\s+for\\s+(.+)$").matcher(text);
            if (named.find()) {
                String name = named.group(1).replaceFirst("\\s+(?:on|in|for)\\s+\\d{4}-\\d{2}(?:-\\d{2})?.*$", "")
                        .replaceFirst("\\s+(?:last month|this month|yesterday|today)$", "")
                        .replaceFirst("[?.!]+$", "").strip();
                if (!name.isBlank() && !java.util.Set.of("today", "yesterday", "last month", "this month", "the academy", "academy").contains(name)
                        && !name.matches("\\d{4}-\\d{2}(?:-\\d{2})?")) {
                    args.put("batchCode", name);
                }
            }
        }
        var date = java.util.regex.Pattern.compile("\\b\\d{4}-\\d{2}(?:-\\d{2})?\\b").matcher(text);
        if (date.find()) {
            args.put("period", date.group());
            if (date.find()) throw new IllegalArgumentException("Select one report date or month.");
        } else if (text.contains("last month")) args.put("period", "last month");
        else if (text.contains("yesterday")) args.put("period", "yesterday");
        return select(tool, args);
    }

    private ToolSelection select(
            ChatbotToolName toolName
    ) {

        return select(toolName, Map.of());
    }

    private ToolSelection select(
            ChatbotToolName toolName,
            Map<String, Object> arguments
    ) {

        return new ToolSelection(
                toolName,
                Map.copyOf(arguments)
        );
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

    private boolean startsWithAny(
            String text,
            String... prefixes
    ) {

        for (String prefix : prefixes) {

            if (text.startsWith(prefix)) {
                return true;
            }
        }

        return false;
    }
}