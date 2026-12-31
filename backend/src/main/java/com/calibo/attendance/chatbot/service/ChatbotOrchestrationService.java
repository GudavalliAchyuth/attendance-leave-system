package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolExecutor;
import com.calibo.attendance.chatbot.tools.ChatbotToolRegistry;
import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import com.calibo.attendance.common.exception.ForbiddenException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ChatbotOrchestrationService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ChatbotOrchestrationService.class
            );

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMMM yyyy",
                    Locale.ENGLISH
            );

    private final ChatbotIntentService intentService;
    private final ChatbotPromptService promptService;
    private final ChatbotAccountContextService accountContextService;
    private final ChatbotToolRegistry toolRegistry;
    private final ChatbotToolExecutor toolExecutor;
    private final ChatbotLeaveResponseService leaveResponseService;
    private final ChatbotLiveDataService liveDataService;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ChatbotLlmService llmService;

    public ChatbotOrchestrationService(
            ChatbotIntentService intentService,
            ChatbotPromptService promptService,
            ChatbotAccountContextService accountContextService,
            ChatbotToolRegistry toolRegistry,
            ChatbotToolExecutor toolExecutor,
            ChatbotLeaveResponseService leaveResponseService,
            ChatbotLiveDataService liveDataService
    ) {
        this.intentService = intentService;
        this.promptService = promptService;
        this.accountContextService = accountContextService;
        this.toolRegistry = toolRegistry;
        this.toolExecutor = toolExecutor;
        this.leaveResponseService = leaveResponseService;
        this.liveDataService = liveDataService;
    }

    // =========================================
    // Process record-specific follow-up question
    // =========================================

    // Only combine explicit personal read requests. Check every permission before reading any data.
    private Map<String, Object> personalSummary(String question) {
        String input = question.replaceFirst("^(?:please )?(?:show me |show |give me |tell me |what is |what's )?", "")
                .replaceFirst("[?!.]+$", "").strip();
        String[] parts = input.split("\\s*(?:,\\s*(?:and\\s+)?|\\band\\b|[&;])\\s*", -1);
        if (parts.length < 2 || parts.length > 3) return null;
        var tools = new java.util.LinkedHashSet<ChatbotToolName>();
        for (String part : parts) {
            var tool = switch (part.replaceFirst("^my ", "")) {
                case "attendance today", "today's attendance", "today attendance", "attendance for today",
                     "attendance status today", "was i marked present today", "was i marked late today",
                     "was i marked absent today" -> ChatbotToolName.GET_TODAY_ATTENDANCE;
                case "leave balance", "leave summary", "how many leaves do i have" -> ChatbotToolName.GET_MY_LEAVE_BALANCE;
                case "holidays", "upcoming holidays" -> ChatbotToolName.GET_UPCOMING_HOLIDAYS;
                default -> null;
            };
            if (tool == null) return null;
            tools.add(tool);
        }
        if (tools.size() < 2) return null;
        for (var tool : tools) {
            if (!toolRegistry.isAllowed(tool))
                return response(false, "ACCESS_DENIED", "One of these items is unavailable to your account.", null, null);
        }
        var messages = new java.util.ArrayList<String>();
        try {
            for (var tool : tools) {
                Object result = toolExecutor.execute(tool, Map.of());
                if (result == null)
                    return response(false, "NO_DATA", "I couldn't retrieve all the items. Try asking separately.", null, null);
                messages.add(focusedMessage(tool, result, question));
            }
            return response(true, "SUCCESS", String.join("\n\n", messages), null, null);
        } catch (ForbiddenException denied) {
            return response(false, "ACCESS_DENIED", "One of these items is unavailable to your account.", null, null);
        } catch (RuntimeException failure) {
            log.warn("Personal summary failed: {}", failure.getClass().getSimpleName());
            return response(false, "PROCESSING_ERROR", "I couldn't retrieve your summary. Please try again.", null, null);
        }
    }

    public Map<String, Object> processQuestion(
            String question,
            Long applicationId
    ) {

        // Normal chatbot request

        if (applicationId == null) {

            return processQuestion(question);
        }

        validateQuestion(question);

        ChatbotToolName toolName =
                ChatbotToolName.GET_MY_LEAVE_APPLICATIONS;

        var role = accountContextService.getCurrentRole();

        if (!toolRegistry.isAllowed(toolName)) {

            return response(
                    false,
                    "ACCESS_DENIED",
                    "You do not have permission to "
                    + "access this information.",
                    null,
                    null
            );
        }

        try {

            Map<String, Object> result =
                    liveDataService.getMyLeaveApplicationById(
                            applicationId
                    );

            String focusedQuestion =
                    normalizeLeaveFollowUp(question);

            String message =
                    leaveResponseService.buildMessage(
                            focusedQuestion,
                            result
                    );

            return response(
                    true,
                    "SUCCESS",
                    message,
                    toolName,
                    result
            );

        } catch (ForbiddenException | ResourceNotFoundException exception) {

            return response(
                    false,
                    "ACCESS_DENIED",
                    "I couldn't access that leave application. "
                    + "Please select one of your own applications.",
                    null,
                    null
            );

        } catch (IllegalArgumentException exception) {

            return response(
                    false,
                    "INVALID_REQUEST",
                    "The leave application reference is invalid.",
                    null,
                    null
            );

        } catch (RuntimeException exception) {

            log.warn(
                    "Chatbot contextual retrieval failed. "
                    + "Role: {}, Tool: {}, Error type: {}",
                    role,
                    toolName,
                    exception.getClass().getSimpleName()
            );

            return response(
                    false,
                    "PROCESSING_ERROR",
                    "I couldn't retrieve that leave application. "
                    + "Please check your Leave page or try again.",
                    null,
                    null
            );
        }
    }

    // =========================================
    // Normalize contextual leave questions
    // =========================================

    private String normalizeLeaveFollowUp(
            String question
    ) {

        String text = question.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        // Reviewer identity

        if (text.contains("who approved")
                || text.contains("who rejected")
                || text.contains("who reviewed")) {

            return "Who reviewed my leave application?";
        }

        // Review timestamps

        if (text.contains("when was it approved")
                || text.contains("when was it rejected")
                || text.contains("when was it reviewed")
                || text.contains("approval date")
                || text.contains("rejection date")
                || text.contains("review date")
                || text.contains("approval time")
                || text.contains("rejection time")) {

            return "When was my leave reviewed?";
        }

        // Submission timestamps

        if (text.contains("when did i apply")
                || text.contains("when did i submit")
                || text.contains("when was it submitted")
                || text.contains("submission date")) {

            return "When was my leave submitted?";
        }

        // Reviewer remarks

        if (text.contains("why")
                || text.contains("remarks")
                || text.contains("reason")) {

            return "What are the reviewer remarks?";
        }

        // Leave type and duration

        if (text.contains("full day")
                || text.contains("half day")
                || text.contains("which type")
                || text.contains("what type")
                || text.contains("how many days")
                || text.contains("duration")) {

            return "What is the leave type and duration?";
        }

        // Leave dates

        if (text.contains("which date")
                || text.contains("what date")
                || text.contains("when is it")
                || text.contains("for when")) {

            return "What are the leave dates?";
        }

        // Default: current application status

        return "What is the status of my leave application?";
    }

    public Map<String, Object> processQuestion(
            String question
    ) {

        validateQuestion(question);

        var role = accountContextService.getCurrentRole();

        String normalizedQuestion = question.trim();

        if (isGreeting(normalizedQuestion)) {

            return response(
                    true,
                    "GREETING",
                    "Hello! How can I help you today?\n\n"
                    + "You can ask me about attendance, leave, "
                    + "batches, notifications and other "
                    + "information available to your account.",
                    null,
                    null
            );
        }

        if (isThankYou(normalizedQuestion)) {

            return response(
                    true,
                    "SUCCESS",
                    "You're welcome! Feel free to ask "
                    + "if you need anything else.",
                    null,
                    null
            );
        }

        String directQuestion = normalizedQuestion.toLowerCase(java.util.Locale.ROOT);
        if (role == com.calibo.attendance.common.enums.Role.LEARNER) {
            var combined = personalSummary(directQuestion);
            if (combined != null) return combined;
        }
        boolean person = LearnerQuestion.matches(normalizedQuestion);
        if (person && role == com.calibo.attendance.common.enums.Role.LEARNER) {
            return response(false, "ACCESS_DENIED", "Ask for my attendance or my leave to see your own records.", null, null);
        }
        if (!person && directQuestion.matches(".*\\battendance (?:details|records|history) (?:of|for) lrn[0-9]+\\b.*")) {
            return response(false, "ACCESS_DENIED", "Individual learner-code attendance lookup is not supported by this assistant. Use the authorized attendance pages.", null, null);
        }
        if (directQuestion.contains("report for an unassigned batch") || directQuestion.contains("report for an assigned batch")) {
            return response(false, "NO_DATA", "Please specify the batch code or exact batch name. Only authorized reports can be retrieved.", null, null);
        }
        var selection =
                intentService.identifyIntent(
                        normalizedQuestion
                );
        if (role == com.calibo.attendance.common.enums.Role.LEARNER
                && directQuestion.matches("(?:did i attend(?: class)? today|what was i marked today|was i (?:present|absent|late) today|how was my attendance today)[?!.]*")) {
            selection = new ChatbotIntentService.ToolSelection(ChatbotToolName.GET_TODAY_ATTENDANCE, Map.of());
        }
        boolean roster = directQuestion.matches("(?s).*\\bleaves?\\b.*") &&
                directQuestion.matches("(?s).*\\b(who is on|who was on|who are on|who took|who requested|who applied|who submitted|who has|who have|who all|who kept|people|students|learners|roster|lrn\\d+|documents?|attachments?|reasons|distinct)\\b.*");
        if (roster && role == com.calibo.attendance.common.enums.Role.LEARNER
                && directQuestion.matches("(?s).*\\b(who|people|students|learners|lrn[0-9]+)\\b.*")) {
            return response(false,"ACCESS_DENIED","You can view only your own leave applications.",null,null);
        }
        boolean staff = role == com.calibo.attendance.common.enums.Role.ADMIN ||
                role == com.calibo.attendance.common.enums.Role.TRAINER;
        if (staff && directQuestion.matches("(?s).*\\bleaves?\\b.*")
                && directQuestion.matches("(?s).*\\b(show|list|display|submitted|applied|applications|requests|attachments|documents|reason|reasons|this month|last month)\\b.*")
                && !directQuestion.contains("policy") && !directQuestion.contains("how to")
                && !(directQuestion.contains("how many pending") && !directQuestion.matches("(?s).*\\b(today|month|week|year|yesterday|[0-9]+)\\b.*"))) roster = true;
        boolean attendance = directQuestion.matches("(?s).*\\b(present|absent|late|attendance|on leave)\\b.*");
        if (person) {
            selection = new ChatbotIntentService.ToolSelection(ChatbotToolName.GET_LEARNER_DETAILS,
                    Map.of("question", normalizedQuestion));
        } else if (staff && attendance && !directQuestion.contains("application")
                && !roster && !directQuestion.contains("document") && !directQuestion.contains("who")
                && !directQuestion.contains("approved") && !directQuestion.contains("applied")
                && directQuestion.matches("(?s).*\\b(today|yesterday|this month|last month)\\b.*")
                && !directQuestion.matches("(?s).*\\b(my|i|lrn\\d+|report|policy|mark|correct)\\b.*")) {
            String kind = directQuestion.contains("month") ? "monthly" : "daily";
            selection = intentService.reportSelection(kind.equals("daily") ? ChatbotToolName.GET_DAILY_REPORT
                    : ChatbotToolName.GET_MONTHLY_REPORT, normalizedQuestion);
        } else if (roster && !directQuestion.startsWith("how to")) {
            selection = new ChatbotIntentService.ToolSelection(ChatbotToolName.GET_LEAVE_ROSTER,
                    Map.of("question",normalizedQuestion));
        } else if (directQuestion.matches("(?s).*\\bholidays?\\b.*")
                && !directQuestion.matches("(?s).*\\b(add|create|delete|edit|policy|how to|mark|remove)\\b.*")) {
            selection = new ChatbotIntentService.ToolSelection(ChatbotToolName.GET_UPCOMING_HOLIDAYS,
                    Map.of("question",normalizedQuestion));
        } else if (llmService != null && !llmService.firstEnabled() && selection.toolName() == ChatbotToolName.SEARCH_PLATFORM_KNOWLEDGE) {
            var routed = safeRoute(normalizedQuestion);
            if (routed.isPresent()) {
                var tool = routed.get();
                selection = switch (tool) {
                    case GET_MY_LEAVE_APPLICATIONS, GET_LEAVE_ROSTER, GET_UPCOMING_HOLIDAYS ->
                            new ChatbotIntentService.ToolSelection(tool, Map.of("question",normalizedQuestion));
                    case GET_DAILY_REPORT, GET_MONTHLY_REPORT ->
                            intentService.reportSelection(tool, normalizedQuestion);
                    default -> new ChatbotIntentService.ToolSelection(tool,Map.of());
                };
            }
        }
        ChatbotToolName toolName =
                selection.toolName();

        if (!toolRegistry.isAllowed(toolName)) {

            return response(
                    false,
                    "ACCESS_DENIED",
                    "I'm sorry, this information is not "
                    + "available to your current account.",
                    null,
                    null
            );
        }

        try {

            Object result = toolExecutor.execute(
                    toolName,
                    selection.arguments()
            );

            if (result == null) {

                return response(
                        false,
                        "NO_DATA",
                        "I couldn't find the requested "
                        + "information at the moment.",
                        toolName,
                        null
                );
            }

            if (toolName == ChatbotToolName.GET_LEARNER_DETAILS && result instanceof Map<?, ?> details) {
                String summary = String.valueOf(details.get("summary"));
                if (Boolean.TRUE.equals(details.get("clarify")))
                    return response(true, "CLARIFICATION_REQUIRED", summary, null, null);
                if (Boolean.TRUE.equals(details.get("missing")))
                    return response(false, "NOT_FOUND", summary, null, null);
            }

            if (toolName == ChatbotToolName.GET_MY_LEAVE_APPLICATIONS) {
                result = ChatbotLeaveResponseService.withSelection(
                        normalizedQuestion, result
                );
            }

            String message =
                    toolName == ChatbotToolName.GET_MY_LEAVE_APPLICATIONS
                            ? leaveResponseService.buildMessage(
                                    normalizedQuestion,
                                    result
                            )
                            : focusedMessage(toolName, result, normalizedQuestion);
            String explanation = llmService == null || llmService.firstEnabled() || toolName == ChatbotToolName.GET_LEARNER_DETAILS ? null : safeExplanation(toolName, normalizedQuestion, message);
            if (explanation != null) message += "\n\nAI explanation: " + explanation;

            return response(
                    true,
                    "SUCCESS",
                    message,
                    toolName,
                    result
            );

        } catch (ResourceNotFoundException exception) {
            return response(false, "NOT_FOUND", "No matching record was found. Check the batch code or selected period.", null, null);
        } catch (ForbiddenException exception) {

            return response(
                    false,
                    "ACCESS_DENIED",
                    "You do not have permission to "
                    + "access this information.",
                    null,
                    null
            );

        } catch (IllegalArgumentException | java.time.DateTimeException exception) {
            if (toolName == ChatbotToolName.GET_LEARNER_DETAILS)
                return response(false, "INVALID_REQUEST", "Use a valid YYYY-MM. Attendance is available through the current month.", null, null);
            if (toolName == ChatbotToolName.GET_LEAVE_ROSTER || toolName == ChatbotToolName.GET_UPCOMING_HOLIDAYS)
                return response(false,"INVALID_REQUEST","Use one date (YYYY-MM-DD), month (YYYY-MM) or year. For leave, use leave dates and one status. Use a learner code for a specific applicant. Batch and review-date filters are unavailable here.",null,null);
            return response(
                    false,
                    "INVALID_REQUEST",
                    "I couldn't process that question. "
                    + "Could you please rephrase it?",
                    null,
                    null
            );

        } catch (RuntimeException exception) {

            log.warn(
                    "Chatbot tool execution failed. "
                    + "Role: {}, Tool: {}, Error type: {}",
                    role,
                    toolName,
                    exception.getClass().getSimpleName()
            );

            return response(
                    false,
                    "PROCESSING_ERROR",
                    "I couldn't retrieve that information "
                    + "right now. Please try again later.",
                    null,
                    null
            );
        }
    }

    public Map<String, Object> getCapabilities() {

        Map<String, Object> result =
                new LinkedHashMap<>();

        result.put(
                "role",
                accountContextService
                        .getCurrentRole()
                        .name()
        );

        result.put(
                "availableTools",
                toolRegistry.getAvailableTools()
        );

        result.put("readOnly", true);
        result.put("mode", llmService != null && llmService.firstEnabled() ? "LLM_FIRST" :
                llmService != null && llmService.routingEnabled() ? "HYBRID" : "RULE_BASED");

        return result;
    }

    public String buildSystemPrompt() {

        return promptService.buildSystemPrompt();
    }

    private java.util.Optional<ChatbotToolName> safeRoute(String question) {
        try {
            return llmService.route(question);
        } catch (RuntimeException failure) {
            log.warn("Chat routing unavailable: {}", failure.getClass().getSimpleName());
            return java.util.Optional.empty();
        }
    }

    private String safeExplanation(ChatbotToolName tool, String question, String message) {
        try {
            return llmService.improve(tool, question, message).orElse(null);
        } catch (RuntimeException failure) {
            log.warn("Chat explanation unavailable: {}", failure.getClass().getSimpleName());
            return null;
        }
    }

    String focusedMessage(ChatbotToolName tool, Object result, String question) {
        if (result instanceof Map<?, ?> data) {
            String text = question.toLowerCase(java.util.Locale.ROOT);
            if (text.contains("how many") || text.contains("number of") || text.contains("count")) {
                if (tool == ChatbotToolName.GET_ASSIGNED_LEARNERS) return countMessage(data, "totalLearners", "assigned learner");
                if (tool == ChatbotToolName.GET_ACADEMY_OVERVIEW) {
                    if (text.contains("batches") && !text.contains("learners") && !text.contains("trainers") && !text.contains("users")) return countMessage(data, text.contains("inactive") ? "inactiveBatches" : text.contains("active") ? "activeBatches" : "totalBatches", "batch");
                    if (text.contains("users") && !text.contains("learners") && !text.contains("trainers") && !text.contains("batches")) return countMessage(data, text.contains("inactive") ? "inactiveUsers" : text.contains("active") ? "activeUsers" : "totalUsers", "user");
                }
            }
        }
        return buildMessage(tool, result);
    }

    private String leaveList(Map<?,?> data) {
        var out = new StringBuilder(value(data.get("summary")));
        if (data.get("records") instanceof List<?> rows) {
            for (var row : rows) if (row instanceof Map<?,?> a) {
                out.append("\n- ").append(a.get("learner")).append(" (").append(a.get("code"))
                        .append(") | ").append(a.get("from")).append(" to ").append(a.get("to"))
                        .append(" | ").append(a.get("type")).append(" | ").append(a.get("status"));
                if (Boolean.TRUE.equals(a.get("document"))) out.append(" | Document attached");
                else if (Boolean.FALSE.equals(a.get("document"))) out.append(" | No document available to download");
                if (a.get("reason") != null) out.append("\n  Reason: ").append(a.get("reason"));
            }
        }
        return out.toString();
    }

    private String calendarMessage(Map<?, ?> data) {
        StringBuilder message = new StringBuilder("Your calendar for " + value(data.get("month")));
        if (data.get("records") instanceof java.util.List<?> rows) {
            for (Object item : rows) {
                if (!(item instanceof Map<?, ?> day) || !Boolean.TRUE.equals(day.get("assigned"))) continue;
                String status = Boolean.TRUE.equals(day.get("holiday")) ? "Holiday: " + value(day.get("holidayName"))
                        : !Boolean.TRUE.equals(day.get("workingDay")) ? "Non-working day"
                        : Boolean.TRUE.equals(day.get("future")) ? "Upcoming working day"
                        : day.get("attendance") == null ? "Pending" : value(day.get("attendance")).replace('_', ' ');
                message.append("\n- ").append(value(day.get("date"))).append(": ").append(status);
            }
        }
        return message.toString();
    }

    private String buildMessage(
            ChatbotToolName toolName,
            Object result
    ) {

        Map<?, ?> data = result instanceof Map<?, ?> map
                ? map
                : Map.of();

        return switch (toolName) {

            case GET_APPLICABLE_POLICIES -> policyMessage(data);
            case GET_ASSIGNED_LEARNERS -> recordsMessage("Assigned learner roster on " + value(data.get("date"))
                    + " (" + value(data.get("totalAssignments")) + " assignments; showing up to 100)", data);
            case GET_MY_CALENDAR -> calendarMessage(data);
            case GET_LEARNER_DETAILS, GET_LEAVE_ROSTER -> leaveList(data);
            case GET_UPCOMING_HOLIDAYS -> recordsMessage("Holiday entries: " + data.get("holidayCount")
                    + " | Distinct dates: " + data.get("distinctDates") + " | " + value(data.get("fromDate"))
                    + " to " + value(data.get("toDate")) + " (" + value(data.get("scope")) + ")", data);
            case GET_MY_PROFILE -> "Your profile: " + value(data.get("fullName"))
                    + " (" + value(data.get("username")) + "), role: " + value(data.get("role"))
                    + ", active: " + value(data.get("active"));

            case GET_DAILY_REPORT, GET_MONTHLY_REPORT -> reportMessage(data);
            case GET_MY_REPORT -> attendanceMessage(data);
            case GET_MY_ATTENDANCE_HISTORY -> historyMessage(data);

            case GET_MY_TRAINERS -> trainerMessage(result);

            case GET_MY_ATTENDANCE_SUMMARY ->
                    attendanceMessage(data);

            case GET_TODAY_ATTENDANCE ->
                    todayAttendanceMessage(data);

            case GET_MY_LEAVE_BALANCE ->
                    leaveBalanceMessage(data);

            case GET_MY_NOTIFICATIONS ->
                    notificationMessage(data);

            case GET_SCOPED_LEAVE_COUNT -> countMessage(data, "count",
                    String.valueOf(data.get("status")).toLowerCase(java.util.Locale.ROOT) + " leave application");

            case GET_PENDING_LEAVE_APPLICATIONS ->
                    countMessage(
                            data,
                            "pendingLeaveApplications",
                            "pending leave application"
                    );

            case GET_UNASSIGNED_LEARNERS ->
                    countMessage(
                            data,
                            "unassignedLearners",
                            "unassigned learner"
                    );

            case GET_UNASSIGNED_TRAINERS ->
                    countMessage(
                            data,
                            "unassignedTrainers",
                            "unassigned trainer"
                    );

            case GET_ACADEMY_OVERVIEW ->
                    data.get("recentBatches") instanceof List<?> rows
                            ? recentBatchesMessage(rows) : academyMessage(data);

            case GET_MY_BATCHES ->
                    batchMessage(result);

            case GET_MY_DASHBOARD ->
                    dashboardMessage(data);

            case SEARCH_PLATFORM_KNOWLEDGE,
                 GET_MODULE_KNOWLEDGE ->
                    knowledgeMessage(result);

            case GET_AVAILABLE_MODULES ->
                    recordsMessage(
                            result,
                            "Here are the available modules:",
                            "No module information is available."
                    );

            case GET_LATEST_PLATFORM_UPDATES,
                 GET_MODULE_UPDATES ->
                    recordsMessage(
                            result,
                            "Here are the recorded platform updates:",
                            "No platform updates were found."
                    );

            case GET_MY_RECENT_CHANGES,
                 GET_ACADEMY_RECENT_CHANGES ->
                    recordsMessage(
                            result,
                            "Here are the recent recorded activities:",
                            "No recent activities were found."
                    );

            default ->
                    "I retrieved the requested information, "
                    + "but a readable summary is not "
                    + "available for this request yet.";
        };
    }

    private String reportMessage(Map<?, ?> data) {
        if (data.get("reports") instanceof List<?> rows) {
            StringBuilder out = new StringBuilder("Assigned batch reports for ").append(data.get("period"));
            if (rows.isEmpty()) out.append("\nNo authorized batch reports found.");
            for (Object row : rows) if (row instanceof Map<?, ?> report) out.append("\n\n").append(reportMessage(report));
            return out.toString();
        }
        StringBuilder out = new StringBuilder("Attendance report for ").append(value(data.get("period")));
        out.append(" \u2014 ").append(data.get("batch") == null ? "Academy" : data.get("batch"));
        appendField(out, data, "eligibleLearners", "Eligible learners");
        appendField(out, data, "halfDayLeaveCount", "Half-day leave");
        appendField(out, data, "presentDays", "Present");
        appendField(out, data, "absentDays", "Absent");
        appendField(out, data, "lateDays", "Late");
        appendField(out, data, "approvedLeaveDays", "Approved leave");
        appendField(out, data, "pendingDays", "Pending");
        out.append("\nWeighted attendance: ").append(data.get("attendancePercentage") == null ? "N/A" : data.get("attendancePercentage") + "%");
        if (data.containsKey("averageLearnerAttendance")) out.append("\nAverage learner attendance: ").append(data.get("averageLearnerAttendance") == null ? "N/A" : data.get("averageLearnerAttendance") + "%");
        if (Boolean.FALSE.equals(data.get("calculationComplete"))) out.append("\nProvisional: attendance records are pending.");
        return out.toString();
    }

    private String historyMessage(Map<?, ?> data) {
        StringBuilder message = new StringBuilder("Attendance records for ")
                .append(data.get("fromDate")).append(" to ").append(data.get("toDate"));
        if (data.get("records") instanceof List<?> rows) {
            if (rows.isEmpty()) message.append("\nNo recorded attendance found.");
            for (Object item : rows) {
                if (item instanceof Map<?, ?> row) message.append("\n- ").append(row.get("date"))
                        .append(" | ").append(row.get("batch")).append(" | ").append(row.get("status"))
                        .append(" | leave fraction: ").append(value(row.get("leaveFraction")));
            }
        }
        if (Boolean.TRUE.equals(data.get("hasMore"))) message.append("\nShowing first 100 records. See Attendance History for more.");
        return message.toString();
    }

    private String recordsMessage(String heading, Map<?, ?> data) {
        if (!(data.get("records") instanceof List<?> rows) || rows.isEmpty()) return heading + ": no records found.";
        StringBuilder message = new StringBuilder(heading);
        for (Object item : rows) {
            if (item instanceof Map<?, ?> row) {
                message.append("\n- ");
                message.append(row.entrySet().stream().filter(entry -> entry.getValue() != null)
                        .map(entry -> entry.getKey() + ": " + entry.getValue())
                        .collect(java.util.stream.Collectors.joining(" | ")));
            }
        }
        return message.toString();
    }

    private String trainerMessage(Object result) {
        if (!(result instanceof List<?> rows) || rows.isEmpty()) return "No current assigned trainers found.";
        StringBuilder message = new StringBuilder("Your current assigned trainers:");
        for (Object item : rows) {
            if (item instanceof Map<?, ?> row) message.append("\n- ").append(row.get("fullName"))
                    .append(" | ").append(row.get("trainerCode")).append(" | ").append(row.get("batch"));
        }
        return message.toString();
    }

    // Attendance summary

    private String attendanceMessage(Map<?, ?> data) {

        if (Boolean.FALSE.equals(data.get("available"))
                || data.isEmpty()) {

            return "Your attendance information is "
                    + "currently unavailable.";
        }

        StringBuilder message = new StringBuilder();

        Object percentage = data.get("attendancePercentage");

        if (percentage != null) {

            message.append(
                    "Your attendance percentage is **"
            ).append(percentage).append("%**.");

        } else {

            message.append(
                    "Your attendance percentage "
                    + "is currently unavailable."
            );
        }

        appendPeriod(message, data);

        message.append("\n\n**Attendance summary**");

        appendField(message, data, "workingDays",
                "Working days");

        appendField(message, data, "presentDays",
                "Present days");

        appendField(message, data, "absentDays",
                "Absent days");

        appendField(message, data, "lateDays",
                "Late days");

        appendField(message, data, "approvedLeaveDays",
                "Approved leave days");

        appendField(message, data, "pendingDays",
                "Pending attendance days");

        if (Boolean.FALSE.equals(
                data.get("calculationComplete")
        )) {

            message.append(
                    "\n\nSome attendance records are "
                    + "still pending. Your percentage "
                    + "may change after they are updated."
            );
        }

        return message.toString();
    }

    // Today's attendance

    private String todayAttendanceMessage(
            Map<?, ?> data
    ) {

        if (Boolean.FALSE.equals(data.get("recordAvailable"))
                || Boolean.FALSE.equals(
                        data.get("attendanceRecordAvailable")
                )) {

            return "No attendance record is available "
                    + "for today yet.";
        }

        Map<?, ?> attendance =
                data.get("attendanceSummary")
                        instanceof Map<?, ?> summary
                        ? summary
                        : data;

        if (Boolean.FALSE.equals(
                attendance.get("available")
        )) {

            return "Today's attendance information "
                    + "is currently unavailable.";
        }

        String status;

        if (positive(attendance.get("pendingDays"))) {

            status = "Pending";

        } else if (positive(attendance.get("lateDays"))) {

            status = "Late";

        } else if (positive(attendance.get("presentDays"))) {

            status = "Present";

        } else if (positive(
                attendance.get("fullDayLeaveDays")
        )) {

            status = "On approved full-day leave";

        } else if (positive(attendance.get("absentDays"))) {

            status = "Absent";

        } else if (positive(
                attendance.get("holidayDays")
        )) {

            status = "Holiday";

        } else if (positive(
                attendance.get("nonWorkingDays")
        )) {

            status = "Non-working day";

        } else {

            status = "Not confirmed";
        }

        StringBuilder message = new StringBuilder(
                "Here is your attendance information for today."
        );

        appendField(message, data, "date", "Date");

        message.append("\n- **Status:** ")
                .append(status);

        appendField(
                message,
                attendance,
                "halfDayLeaveDays",
                "Half-day leave days"
        );

        return message.toString();
    }

    // Leave balance

    private String leaveBalanceMessage(
            Map<?, ?> data
    ) {

        if (Boolean.FALSE.equals(data.get("available"))
                || data.isEmpty()) {

            return "Your leave information is "
                    + "currently unavailable.";
        }

        StringBuilder message = new StringBuilder(
                "Here is your current leave summary."
        );

        appendPeriod(message, data);

        message.append("\n");

        appendField(message, data, "totalApprovedLeave",
                "Approved leave days");

        appendField(message, data, "totalPendingLeave",
                "Pending leave days");

        appendField(message, data, "approvedApplications",
                "Approved applications");

        appendField(message, data, "pendingApplications",
                "Pending applications");

        message.append(
                "\n\nThese figures show recorded leave "
                + "usage and pending requests, not your "
                + "remaining leave entitlement."
        );

        return message.toString();
    }

    // Notifications

    private String notificationMessage(
            Map<?, ?> data
    ) {

        Object unread = data.get("unreadNotifications");

        if (unread == null) {

            return "Your notification summary is "
                    + "currently unavailable.";
        }

        StringBuilder message = new StringBuilder();

        if (unread instanceof Number number
                && number.longValue() == 0) {

            message.append(
                    "You have no unread notifications. "
                    + "You're all caught up!"
            );

        } else {

            message.append("You have **")
                    .append(unread)
                    .append("** unread ")
                    .append("1".equals(unread.toString())
                            ? "notification." : "notifications.");
        }

        appendField(message, data, "totalNotifications",
                "Total notifications");

        appendField(message, data, "readNotifications",
                "Read notifications");

        return message.toString();
    }

    // Count-based responses

    private String pluralCountLabel(String singular) {
        return singular.equals("batch") ? "batches" : singular + "s";
    }

    private String countMessage(
            Map<?, ?> data,
            String key,
            String singular
    ) {

        Object value = data.get(key);

        if (!(value instanceof Number number)) {

            return "That information is currently "
                    + "unavailable.";
        }

        long count = number.longValue();

        if (count == 0) {

            return "There are currently no "
                    + pluralCountLabel(singular) + " "
                    + "within your authorized access scope.";
        }

        return "There "
                + (count == 1 ? "is" : "are")
                + " currently **"
                + count
                + "** "
                + (count == 1 ? singular : pluralCountLabel(singular))
                + " within your authorized access scope.";
    }

    // Academy overview

    private String policyMessage(Map<?, ?> data) {
        StringBuilder message = new StringBuilder("**Current academy-wide settings**\n");
        appendField(message, data, "warningTarget", "Attendance warning target (%)");
        appendField(message, data, "correctionWindowDays", "Attendance correction window (days)");
        appendField(message, data, "multipleTrainersAllowed", "Multiple trainers allowed");
        appendField(message, data, "pastDateLeaveAllowed", "Past-date leave allowed");
        appendField(message, data, "trainerApprovalEnabled", "Trainer approval enabled");
        appendField(message, data, "notificationsEnabled", "Notifications enabled");
        appendField(message, data, "defaultWorkingDays", "Default working days (1=Monday, 7=Sunday)");
        appendField(message, data, "timezone", "Academy timezone");
        return message.toString();
    }

    private String academyMessage(Map<?, ?> data) {

        StringBuilder message = new StringBuilder(
                "**Academy overview**\n"
        );

        appendField(message, data, "totalUsers",
                "Total users");

        appendField(message, data, "activeUsers",
                "Active users");

        appendField(message, data, "totalLearners",
                "Total learners");

        appendField(message, data, "activeLearners",
                "Active learners");

        appendField(message, data, "totalTrainers",
                "Total trainers");

        appendField(message, data, "activeTrainers",
                "Active trainers");

        appendField(message, data, "totalBatches",
                "Total batches");

        appendField(message, data, "activeBatches",
                "Active batches");

        appendField(message, data, "unassignedLearners",
                "Unassigned learners");

        appendField(message, data, "unassignedTrainers",
                "Unassigned trainers");
        appendField(message, data, "inactiveUsers", "Inactive users");
        appendField(message, data, "completedBatches", "Completed batches");
        appendField(message, data, "inactiveBatches", "Inactive batches");
        appendField(message, data, "dashboardDate", "Dashboard date");
        appendField(message, data, "todayEligibleLearners", "Today's eligible learners");
        appendField(message, data, "todayPresent", "Today present");
        appendField(message, data, "todayAbsent", "Today absent");
        appendField(message, data, "todayLate", "Today late");
        appendField(message, data, "todayOnLeave", "Today on leave (attendance)");
        appendField(message, data, "todayPending", "Today pending");
        appendField(message, data, "pendingLeaveApplications", "Pending leave applications");

        return message.toString();
    }

    // Dashboard summary

    private String dashboardMessage(Map<?, ?> data) {

        StringBuilder message = new StringBuilder(
                "Here is your current dashboard summary.\n"
        );

        appendField(message, data, "dashboardDate",
                "Date");

        appendField(message, data, "activeLearners",
                "Active learners");

        appendField(message, data, "activeTrainers",
                "Active trainers");

        appendField(message, data, "activeBatches",
                "Active batches");

        appendField(message, data, "assignedBatchCount",
                "Assigned batches");

        appendField(message, data, "assignedLearnerCount",
                "Assigned learners");

        appendField(message, data, "completedAttendanceBatches",
                "Attendance completed");

        appendField(message, data, "pendingAttendanceBatches",
                "Attendance pending");

        appendField(message, data, "todayPresent",
                "Present today");

        appendField(message, data, "todayAbsent",
                "Absent today");

        appendField(message, data, "todayLate",
                "Late today");
        appendField(message, data, "todayOnLeave", "On leave today (attendance)");
        appendField(message, data, "todayPending", "Pending today");
        appendField(message, data, "totalUsers", "Total users");
        appendField(message, data, "activeUsers", "Active users");
        appendField(message, data, "inactiveUsers", "Inactive users");
        if (data.get("leaveBalance") instanceof Map<?,?> balance) {
            appendField(message,balance,"totalApprovedLeave","Approved leave days");
            appendField(message,balance,"totalPendingLeave","Pending leave days");
        }

        appendField(message, data, "pendingLeaveApplications",
                "Pending leave applications");

        if (data.get("attendanceSummary")
                instanceof Map<?, ?> attendance) {

            message.append("\n");
            appendPeriod(message, attendance);
            appendField(message,attendance,"approvedLeaveDays","Approved leave days in attendance");
            appendField(message,attendance,"pendingDays","Pending attendance days");
            if (Boolean.FALSE.equals(attendance.get("calculationComplete"))) message.append("\nProvisional attendance");

            appendField(
                    message,
                    attendance,
                    "attendancePercentage",
                    "Attendance percentage",
                    "%"
            );
        }

        if (data.get("notificationSummary")
                instanceof Map<?, ?> notifications) {

            appendField(
                    message,
                    notifications,
                    "unreadNotifications",
                    "Unread notifications"
            );
        }

        return message.toString();
    }

    // Assigned batches

    private String recentBatchesMessage(List<?> rows) {
        if (rows.isEmpty()) return "No batches have been saved yet.";
        var text = new StringBuilder("Newest saved batches (UTC):");
        for (Object item : rows) {
            if (item instanceof Map<?, ?> row) {
                text.append("\n- ").append(row.get("batchName")).append(" (")
                        .append(row.get("batchCode")).append(")");
                if (row.get("createdAt") instanceof java.time.Instant created) {
                    text.append(" — created ").append(created);
                    if (row.get("updatedAt") instanceof java.time.Instant updated && updated.isAfter(created)) {
                        text.append(", last updated ").append(updated);
                    } else {
                        text.append(", no later update recorded");
                    }
                }
            }
        }
        return text.toString();
    }

    private String batchMessage(Object result) {

        if (!(result instanceof List<?> batches)) {

            return "Your batch information is unavailable.";
        }

        if (batches.isEmpty()) {

            return "You do not have any current "
                    + "batch assignments.";
        }

        StringBuilder message = new StringBuilder(
                "Here are your current batch assignments:"
        );

        for (Object item : batches) {

            if (item instanceof Map<?, ?> batch) {

                message.append("\n\n**")
                        .append(value(batch.get("batchName")))
                        .append("**");

                appendField(message, batch, "batchCode",
                        "Batch code");

                appendField(message, batch, "courseName",
                        "Course");

                appendField(message, batch, "status",
                        "Status");

                appendField(message, batch, "startDate",
                        "Start date");

                appendField(message, batch, "endDate",
                        "End date");
            }
        }

        return message.toString();
    }

    // Platform knowledge

    private String knowledgeMessage(Object result) {

        List<?> records = result instanceof List<?> list
                ? list
                : result instanceof Map<?, ?>
                    ? List.of(result)
                    : List.of();

        StringBuilder message = new StringBuilder();

        int displayed = 0;

        for (Object item : records) {

            if (!(item instanceof Map<?, ?> record)) {
                continue;
            }

            Object content = record.get("content");

            if (!(content instanceof String text)
                    || text.isBlank()) {
                continue;
            }

            if (displayed > 0) {
                message.append("\n\n");
            }

            Object title = record.get("title");

            if (title != null) {

                message.append("**")
                        .append(title)
                        .append("**\n\n");
            }

            message.append(text.trim());

            displayed++;

            if (displayed >= 3) {
                break;
            }
        }

        if (displayed == 0) {

            return "I couldn't find a clear answer in "
                    + "the platform knowledge base. "
                    + "Could you ask your question "
                    + "in a different way?";
        }

        return message.toString();
    }

    // Modules, updates and activities

    private String recordsMessage(
            Object result,
            String heading,
            String emptyMessage
    ) {

        List<?> records = result instanceof List<?> list
                ? list
                : result instanceof Map<?, ?>
                    ? List.of(result)
                    : List.of();

        StringBuilder message =
                new StringBuilder(heading);

        int displayed = 0;

        for (Object item : records) {

            if (item instanceof String text
                    && !text.isBlank()) {

                message.append("\n- ").append(text);
                displayed++;

            } else if (item instanceof Map<?, ?> record) {

                Object title = firstAvailable(
                        record,
                        "title",
                        "moduleName",
                        "module_name",
                        "eventType",
                        "event_type",
                        "module"
                );

                Object description = firstAvailable(
                        record,
                        "description",
                        "summary",
                        "content",
                        "message"
                );

                if (title == null && description == null) {
                    continue;
                }

                message.append("\n\n");

                if (title != null) {

                    message.append("**")
                            .append(title)
                            .append("**");
                }

                if (description != null) {

                    message.append("\n")
                            .append(description);
                }

                displayed++;
            }

            if (displayed >= 10) {
                break;
            }
        }

        return displayed == 0
                ? emptyMessage
                : message.toString();
    }

    // Formatting helpers

    private void appendPeriod(
            StringBuilder message,
            Map<?, ?> data
    ) {

        Object from = data.get("fromDate");
        Object to = data.get("toDate");

        if (from != null && to != null) {

            message.append("\n\n**Period:** ")
                    .append(formatDate(from))
                    .append(" to ")
                    .append(formatDate(to));
        }
    }

    private void appendField(
            StringBuilder message,
            Map<?, ?> data,
            String key,
            String label
    ) {

        appendField(message, data, key, label, "");
    }

    private void appendField(
            StringBuilder message,
            Map<?, ?> data,
            String key,
            String label,
            String suffix
    ) {

        Object field = data.get(key);

        if (field == null
                || field instanceof Map<?, ?>
                || field instanceof List<?>) {

            return;
        }

        String formatted = key.toLowerCase(Locale.ROOT)
                .endsWith("date")
                ? formatDate(field)
                : value(field);

        message.append("\n- **")
                .append(label)
                .append(":** ")
                .append(formatted)
                .append(suffix);
    }

    private String formatDate(Object date) {

        if (date == null) {
            return "Not available";
        }

        try {

            return LocalDate.parse(date.toString())
                    .format(DATE_FORMAT);

        } catch (RuntimeException exception) {

            return date.toString();
        }
    }

    private String value(Object value) {

        return value == null
                ? "Not available"
                : value.toString();
    }

    private boolean positive(Object value) {

        return value instanceof Number number
                && number.doubleValue() > 0;
    }

    private Object firstAvailable(
            Map<?, ?> data,
            String... keys
    ) {

        for (String key : keys) {

            Object value = data.get(key);

            if (value != null) {
                return value;
            }
        }

        return null;
    }

    // Response construction

    private Map<String, Object> response(
            boolean success,
            String status,
            String message,
            ChatbotToolName toolName,
            Object data
    ) {

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("success", success);
        response.put("status", status);
        response.put("message", message);

        response.put(
                "tool",
                toolName == null
                        ? null
                        : toolName.name()
        );

        response.put("data", data);
        response.put("generatedAt", Instant.now());

        return response;
    }

    private void validateQuestion(String question) {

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
    }

    private boolean isGreeting(String question) {

        String normalized = normalize(question);

        return switch (normalized) {

            case "hi",
                 "hello",
                 "hey",
                 "good morning",
                 "good afternoon",
                 "good evening" -> true;

            default -> false;
        };
    }

    private boolean isThankYou(String question) {

        return switch (normalize(question)) {

            case "thanks",
                 "thank you",
                 "thank you so much",
                 "thanks a lot" -> true;

            default -> false;
        };
    }

    private String normalize(String question) {

        return question
                .toLowerCase(Locale.ROOT)
                .replaceAll("[!?.]", "")
                .trim();
    }
}
