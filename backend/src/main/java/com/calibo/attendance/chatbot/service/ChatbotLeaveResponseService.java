package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ChatbotLeaveResponseService {

    private final SystemSettingsReader settingsReader;

    public ChatbotLeaveResponseService(
            SystemSettingsReader settingsReader
    ) {
        this.settingsReader = settingsReader;
    }

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMMM yyyy",
                    Locale.ENGLISH
            );

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMMM yyyy 'at' hh:mm a",
                    Locale.ENGLISH
            );

    // =========================================
    // Generate conversational leave response
    // =========================================

    // The displayed answer and the follow-up reference use the same rule.
    private static boolean needsList(String text, Map<?, ?> data, int size) {
        long total = data.get("totalApplications") instanceof Number count
                ? count.longValue() : size;
        if (Boolean.TRUE.equals(data.get("filtered"))
                && (total != 1 || size != 1 || Boolean.TRUE.equals(data.get("hasMore")))) {
            return true;
        }

        text = text.toLowerCase(Locale.ROOT).strip().replaceAll("\\s+", " ");
        if (containsAny(text, "history", "all applications", "all my leave",
                "my leave applications", "my leave requests",
                "previous applications", "previous leave")) {
            return true;
        }
        if (text.matches(".*\\b(?:latest|most recent|last) leave (?:application|request)\\b.*")) {
            return false;
        }
        return startsWithAny(text, "show ", "list ", "display ", "find ", "get ");
    }

    private static boolean isCountQuestion(String question) {
        return question != null && startsWithAny(question.toLowerCase(Locale.ROOT).strip(),
                "how many ", "count ", "number of ");
    }

    static Object withSelection(String question, Object result) {
        if (isCountQuestion(question)) return result;
        if (!(result instanceof Map<?, ?> data)
                || !(data.get("applications") instanceof List<?> rows)
                || rows.isEmpty() || needsList(question, data, rows.size())
                || !(data.get("latestApplication") instanceof Map<?, ?> latest)
                || !(latest.get("applicationId") instanceof Number id)
                || id.longValue() <= 0) {
            return result;
        }
        var selected = new java.util.LinkedHashMap<Object, Object>(data);
        selected.put("selectedApplicationId", id.longValue());
        return selected;
    }

    public String buildMessage(
            String question,
            Object result
    ) {
        if ("Clarify my leave application reference."
        .equalsIgnoreCase(question)) {

            return "Which leave application do you mean? "
                + "Please specify the leave date or say "
                + "'my latest leave application' so I "
                + "can provide the correct information.";
}

        if (!(result instanceof Map<?, ?> data)) {

            return "Your leave application information "
                    + "is currently unavailable.";
        }

        if (!(data.get("applications")
                instanceof List<?> applications)) {

            return "I couldn't retrieve your "
                    + "leave applications right now.";
        }

        String text = question == null
                ? ""
                : question.toLowerCase(Locale.ROOT).trim();

        boolean filtered =
                Boolean.TRUE.equals(data.get("filtered"));

        String filterDescription =
                buildFilterDescription(data);

        String yearNote = Boolean.TRUE.equals(
                data.get("inferredYear")
        )
                ? "\n\nI used the current application year "
                  + "because you did not specify a year."
                : "";

        if (isCountQuestion(text)
                && data.get("filterStatus") != null
                && data.get("totalApplications") instanceof Number count) {
            return "You have " + count.longValue() + " "
                    + data.get("filterStatus").toString().toLowerCase(Locale.ROOT)
                    + " leave application" + (count.longValue() == 1 ? "." : "s.") + yearNote;
        }

        // No matching records

        if (applications.isEmpty()) {

            if (filtered) {

                return "I couldn't find any of your "
                        + "leave applications matching "
                        + filterDescription
                        + "."
                        + yearNote;
            }

            return "You haven't submitted any "
                    + "leave applications yet.";
        }

        if (needsList(text, data, applications.size())) {

            return historyMessage(
                    data,
                    applications,
                    filterDescription,
                    filtered
            ) + yearNote;
        }

        if (!(data.get("latestApplication")
                instanceof Map<?, ?> application)) {

            return "I couldn't identify the requested "
                    + "leave application.";
        }

        String subject = filtered
                ? "Your matching leave application"
                : "Your latest leave application";

        String focused = buildFocusedResponse(
                application,
                text,
                subject
        );

        if (focused != null) {

            return focused + yearNote;
        }

        return applicationMessage(
                application,
                subject
        ) + yearNote;
    }

    // =========================================
    // Focused responses
    // =========================================

    private String buildFocusedResponse(
            Map<?, ?> application,
            String question,
            String subject
    ) {

        String status = statusOf(application);

        if ("what is the status of my leave application?".equals(question)) {
            String period = applicationPeriod(application);
            String label = "Not available".equals(period)
                    ? subject : "Your leave application for " + period;
            return switch (status) {
                case "APPROVED" -> label + " has been approved.";
                case "PENDING" -> label + " is still pending approval.";
                case "REJECTED" -> label + " has been rejected.";
                case "CANCELLED" -> label + " has been cancelled.";
                default -> "I couldn't confirm the application status.";
            };
        }

        // Reviewer identity

        if (containsAny(
                question,
                "who approved",
                "who rejected",
                "who reviewed"
        )) {

            return "Reviewer identity is not available "
                    + "through the assistant. You can check "
                    + "the application on your Leave page.";
        }

        // Review decision timestamp

        if (containsAny(
                question,
                "when was my leave approved",
                "when was my leave rejected",
                "when was my leave reviewed",
                "when was it approved",
                "when was it rejected",
                "when was it reviewed",
                "approval date",
                "rejection date",
                "review date",
                "approval time",
                "rejection time",
                "review time"
        )) {

            if ("PENDING".equals(status)) {

                return subject
                        + " is still pending approval. "
                        + "No review decision has been "
                        + "recorded yet.";
            }

            if ("CANCELLED".equals(status)) {

                return subject
                        + " has been cancelled. "
                        + "Its current status is Cancelled.";
            }

            if (!"APPROVED".equals(status)
                    && !"REJECTED".equals(status)) {

                return "I couldn't confirm the "
                        + "review decision.";
            }

            Object reviewedAt =
                    application.get("reviewedAt");

            if (reviewedAt == null) {

                return subject
                        + " is **"
                        + formatEnum(status)
                        + "**, but the review timestamp "
                        + "is unavailable.";
            }

            return subject
                    + " was **"
                    + formatEnum(status)
                    + "** on "
                    + formatTimestamp(reviewedAt)
                    + ".\n\n**Leave period:** "
                    + applicationPeriod(application);
        }

        // Submission timestamp

        if (containsAny(
                question,
                "when did i apply",
                "when did i submit",
                "when was my leave submitted",
                "submission date",
                "submitted date"
        )) {

            Object submittedAt =
                    application.get("submittedAt");

            if (submittedAt == null) {

                return "The submission timestamp "
                        + "is unavailable.";
            }

            return subject
                    + " was submitted on **"
                    + formatTimestamp(submittedAt)
                    + "**.\n\n**Leave period:** "
                    + applicationPeriod(application);
        }

        // Leave dates

        if (containsAny(
                question,
                "dates of my latest",
                "date of my latest",
                "when is my leave",
                "when is my approved leave",
                "leave dates",
                "leave period"
        )) {

            return subject
                    + " covers **"
                    + applicationPeriod(application)
                    + "**.\n\n**Status:** "
                    + formatEnum(status);
        }

        // Reviewer remarks

        if (containsAny(
                question,
                "reviewer remarks",
                "rejection reason",
                "why was my leave rejected",
                "why my leave was rejected",
                "why was it rejected"
        )) {

            if ("PENDING".equals(status)) {

                return subject
                        + " is still pending approval. "
                        + "A review decision has not "
                        + "been recorded yet.";
            }

            Object remarks =
                    application.get("reviewRemarks");

            StringBuilder message =
                    new StringBuilder(subject)
                            .append(" is **")
                            .append(formatEnum(status))
                            .append("**.");

            if (remarks instanceof String text
                    && !text.isBlank()) {

                message.append(
                        "\n\n**Reviewer remarks:** "
                ).append(text.trim());

            } else {

                message.append(
                        "\n\nNo reviewer remarks "
                        + "are available."
                );
            }

            return message.toString();
        }

        // Leave type and duration

        if (containsAny(
                question,
                "full day",
                "half day",
                "leave type",
                "how many days",
                "leave duration",
                "details of my latest"
        )) {

            StringBuilder message =
                    new StringBuilder(
                            "Here are your leave "
                            + "application details."
                    );

            appendApplicationDetails(
                    message,
                    application
            );

            return message.toString();
        }

        return null;
    }

    // =========================================
    // Individual application response
    // =========================================

    private String applicationMessage(
            Map<?, ?> application,
            String subject
    ) {

        String status = statusOf(application);

        StringBuilder message =
                new StringBuilder();

        switch (status) {

            case "APPROVED" ->
                    message.append(subject)
                            .append(" has been approved.");

            case "PENDING" ->
                    message.append(subject)
                            .append(
                                    " is still pending approval."
                            );

            case "REJECTED" ->
                    message.append(subject)
                            .append(" has been rejected.");

            case "CANCELLED" ->
                    message.append(subject)
                            .append(" has been cancelled.");

            default ->
                    message.append(
                            "I couldn't confirm the "
                            + "application status."
                    );
        }

        message.append("\n\n**Application details**");

        appendApplicationDetails(
                message,
                application
        );

        Object reviewedAt =
                application.get("reviewedAt");

        if (reviewedAt != null
                && ("APPROVED".equals(status)
                    || "REJECTED".equals(status))) {

            message.append("\n- **Reviewed on:** ")
                    .append(
                            formatTimestamp(reviewedAt)
                    );
        }

        Object remarks =
                application.get("reviewRemarks");

        if (remarks instanceof String text
                && !text.isBlank()) {

            message.append(
                    "\n\n**Reviewer remarks:** "
            ).append(text.trim());

        } else if ("REJECTED".equals(status)) {

            message.append(
                    "\n\nNo rejection remarks "
                    + "are available."
            );
        }

        if ("REJECTED".equals(status)) {

            message.append(
                    "\n\nYou can contact your trainer "
                    + "or administrator for clarification."
            );
        }

        return message.toString();
    }

    // =========================================
    // Filtered and general leave history
    // =========================================

    private String historyMessage(
            Map<?, ?> data,
            List<?> applications,
            String filterDescription,
            boolean filtered
    ) {

        long total = data.get("totalApplications")
                instanceof Number number
                ? number.longValue()
                : applications.size();

        StringBuilder message =
                new StringBuilder();

        if (filtered) {

            message.append("I found **")
                    .append(total)
                    .append("** matching leave application")
                    .append(total == 1 ? "" : "s")
                    .append(" for ")
                    .append(filterDescription)
                    .append(".");

        } else {

            message.append("You have submitted **")
                    .append(total)
                    .append("** leave application")
                    .append(total == 1 ? "." : "s.");
        }

        int displayed = 0;

        for (Object item : applications) {

            if (!(item instanceof Map<?, ?> application)) {

                continue;
            }

            displayed++;

            message.append("\n\n**Application ")
                    .append(displayed)
                    .append(" - ")
                    .append(
                            formatEnum(statusOf(application))
                    )
                    .append("**");

            appendApplicationDetails(
                    message,
                    application
            );
        }

        if (Boolean.TRUE.equals(data.get("hasMore"))) {

            message.append("\n\nShowing ")
                    .append(displayed)
                    .append(" of ")
                    .append(total)
                    .append(" matching applications. ")
                    .append(
                            "Visit your Leave page "
                            + "for the complete history."
                    );
        }

        if (filtered && total > 1) {

            message.append(
                    "\n\nMultiple applications match "
                    + "your request. Specify the exact "
                    + "leave date or check the Leave page "
                    + "to identify a particular application."
            );
        }

        return message.toString();
    }

    // =========================================
    // Filter description
    // =========================================

    private String buildFilterDescription(
            Map<?, ?> data
    ) {

        Object from = data.get("filterFromDate");
        Object to = data.get("filterToDate");
        Object status = data.get("filterStatus");

        StringBuilder description =
                new StringBuilder();

        if (from != null && to != null) {

            if (from.equals(to)) {

                description.append(
                        formatDate(from)
                );

            } else {

                description.append(
                        formatDate(from)
                ).append(" to ")
                 .append(formatDate(to));
            }
        }

        if (status != null) {

            if (!description.isEmpty()) {

                description.append(" with status ");
            }

            description.append(
                    formatEnum(status)
            );
        }

        return description.isEmpty()
                ? "your requested criteria"
                : description.toString();
    }

    // =========================================
    // Shared application details
    // =========================================

    private void appendApplicationDetails(
            StringBuilder message,
            Map<?, ?> application
    ) {

        message.append("\n- **Leave period:** ")
                .append(
                        applicationPeriod(application)
                );

        Object type =
                application.get("leaveType");

        if (type != null) {

            message.append("\n- **Leave type:** ")
                    .append(formatEnum(type));
        }

        Object days =
                application.get("requestedLeaveDays");

        if (days != null) {

            message.append(
                    "\n- **Requested leave days:** "
            ).append(days);
        }

        message.append("\n- **Status:** ")
                .append(
                        formatEnum(statusOf(application))
                );
    }

    private String applicationPeriod(
            Map<?, ?> application
    ) {

        Object from = application.get("fromDate");
        Object to = application.get("toDate");

        if (from == null || to == null) {

            return "Not available";
        }

        if (from.equals(to)) {

            return formatDate(from);
        }

        return formatDate(from)
                + " to "
                + formatDate(to);
    }

    // =========================================
    // Formatting helpers
    // =========================================

    private String statusOf(
            Map<?, ?> application
    ) {

        Object status = application.get("status");

        return status == null
                ? "UNKNOWN"
                : status.toString()
                        .toUpperCase(Locale.ROOT);
    }

    private String formatDate(Object value) {

        if (value == null) {

            return "Not available";
        }

        try {

            return LocalDate.parse(value.toString())
                    .format(DATE_FORMAT);

        } catch (RuntimeException exception) {

            return "Date unavailable";
        }
    }

    private String formatTimestamp(Object value) {

        if (value == null) {

            return "Timestamp unavailable";
        }

        try {

            Instant timestamp =
                    value instanceof Instant instant
                            ? instant
                            : Instant.parse(
                                    value.toString()
                            );

            var timezone =
                    settingsReader.getTimezone();

            return timestamp
                    .atZone(timezone)
                    .format(TIME_FORMAT)
                    + " (" + timezone.getId() + ")";

        } catch (RuntimeException exception) {

            return "Timestamp unavailable";
        }
    }

    private String formatEnum(Object value) {

        if (value == null) {

            return "Not available";
        }

        String text = value.toString()
                .replace('_', ' ')
                .toLowerCase(Locale.ROOT);

        if (text.isBlank()) {

            return "Not available";
        }

        return Character.toUpperCase(text.charAt(0))
                + text.substring(1);
    }

    private static boolean containsAny(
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

    private static boolean startsWithAny(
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
