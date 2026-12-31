package com.calibo.attendance.chatbot.tools;

import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.ForbiddenException;

import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Component
public class ChatbotToolRegistry {

    private final AuthorizationService authorizationService;

    public ChatbotToolRegistry(
            AuthorizationService authorizationService
    ) {
        this.authorizationService = authorizationService;
    }

    public record ToolDefinition(
            ChatbotToolName name,
            String description,
            String argument
    ) {}

    private static final List<ToolDefinition> TOOLS = List.of(
            new ToolDefinition(ChatbotToolName.GET_LEARNER_DETAILS, "Monthly attendance and leave by exact name or code.", "question"),
            new ToolDefinition(ChatbotToolName.GET_LEAVE_ROSTER, "Leave records and distinct applicants in your authorized scope.", "question"),
            new ToolDefinition(ChatbotToolName.GET_DAILY_REPORT, "Current daily academy or assigned batch report.", null),
            new ToolDefinition(ChatbotToolName.GET_MONTHLY_REPORT, "Current monthly academy or assigned batch report.", null),
            new ToolDefinition(ChatbotToolName.GET_MY_REPORT, "Your current monthly personal report.", null),

            new ToolDefinition(
                    ChatbotToolName.SEARCH_PLATFORM_KNOWLEDGE,
                    "Search platform documentation and business rules.",
                    "question"
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_AVAILABLE_MODULES,
                    "List modules available to the current role.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_MODULE_KNOWLEDGE,
                    "Retrieve documentation for a specific module.",
                    "moduleName"
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_LATEST_PLATFORM_UPDATES,
                    "Retrieve published platform updates.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_MODULE_UPDATES,
                    "Retrieve published updates for a module.",
                    "moduleName"
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_MY_RECENT_CHANGES,
                    "Retrieve recorded personal account changes.",
                    "days"
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_ACADEMY_RECENT_CHANGES,
                    "Retrieve recorded academy-wide activities.",
                    "days"
            ),

            new ToolDefinition(ChatbotToolName.GET_APPLICABLE_POLICIES, "Retrieve current applicable attendance and leave settings.", null),
            new ToolDefinition(ChatbotToolName.GET_ASSIGNED_LEARNERS, "Retrieve today's assigned learner rosters.", null),
            new ToolDefinition(ChatbotToolName.GET_MY_CALENDAR, "Retrieve your current month calendar.", null),
            new ToolDefinition(ChatbotToolName.GET_UPCOMING_HOLIDAYS, "Retrieve applicable holiday entries and dates. Defaults to 30 days.", "question"),
            new ToolDefinition(ChatbotToolName.GET_MY_PROFILE, "Retrieve your own profile.", null),
            new ToolDefinition(ChatbotToolName.GET_MY_ATTENDANCE_HISTORY, "Retrieve your current month attendance records.", null),
            new ToolDefinition(ChatbotToolName.GET_MY_TRAINERS, "Retrieve current trainers for your assigned batch.", null),

            new ToolDefinition(
                    ChatbotToolName.GET_MY_DASHBOARD,
                    "Retrieve current role-based dashboard statistics.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY,
                    "Retrieve personal attendance percentage and summary for the dashboard reporting period.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_TODAY_ATTENDANCE,
                    "Retrieve today's personal attendance summary.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_MY_LEAVE_BALANCE,
                    "Retrieve approved and pending personal leave totals for the dashboard reporting period.",
                    null
            ),

            new ToolDefinition(
                ChatbotToolName.GET_MY_LEAVE_APPLICATIONS,
                "Retrieve the authenticated learner's leave applications, "
                + "including date-specific searches, historical records, "
                + "status filters, leave duration and reviewer remarks.",
                "question"
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_MY_BATCHES,
                    "Retrieve batches assigned to the current user.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_MY_NOTIFICATIONS,
                    "Retrieve personal notification and unread counts.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_ACADEMY_OVERVIEW,
                    "Retrieve academy-wide user, batch and attendance statistics.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_UNASSIGNED_LEARNERS,
                    "Retrieve the number of unassigned learners.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_UNASSIGNED_TRAINERS,
                    "Retrieve the number of unassigned trainers.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_SCOPED_LEAVE_COUNT,
                    "Count leave applications by status within authorized scope.",
                    null
            ),

            new ToolDefinition(
                    ChatbotToolName.GET_PENDING_LEAVE_APPLICATIONS,
                    "Retrieve pending leave application counts within the current role's authorized scope.",
                    null
            )
    );

    // =========================================
    // Common tools
    // =========================================

    private static final Set<ChatbotToolName> COMMON_TOOLS =
            Set.copyOf(EnumSet.of(
                    ChatbotToolName.GET_LEAVE_ROSTER,
                    ChatbotToolName.SEARCH_PLATFORM_KNOWLEDGE,
                    ChatbotToolName.GET_AVAILABLE_MODULES,
                    ChatbotToolName.GET_MODULE_KNOWLEDGE,
                    ChatbotToolName.GET_LATEST_PLATFORM_UPDATES,
                    ChatbotToolName.GET_MODULE_UPDATES,
                    ChatbotToolName.GET_MY_RECENT_CHANGES,
                    ChatbotToolName.GET_APPLICABLE_POLICIES,
                    ChatbotToolName.GET_UPCOMING_HOLIDAYS,
                    ChatbotToolName.GET_MY_PROFILE,
                    ChatbotToolName.GET_MY_DASHBOARD,
                    ChatbotToolName.GET_MY_NOTIFICATIONS,
                    ChatbotToolName.GET_PENDING_LEAVE_APPLICATIONS
            ));

    // =========================================
    // Admin tools
    // =========================================

    private static final Set<ChatbotToolName> ADMIN_TOOLS =
            Set.copyOf(EnumSet.of(
                    ChatbotToolName.GET_LEARNER_DETAILS,
                    ChatbotToolName.GET_SCOPED_LEAVE_COUNT,
                    ChatbotToolName.GET_DAILY_REPORT,
                    ChatbotToolName.GET_MONTHLY_REPORT,
                    ChatbotToolName.GET_ACADEMY_RECENT_CHANGES,
                    ChatbotToolName.GET_ACADEMY_OVERVIEW,
                    ChatbotToolName.GET_UNASSIGNED_LEARNERS,
                    ChatbotToolName.GET_UNASSIGNED_TRAINERS
            ));

    // =========================================
    // Trainer tools
    // =========================================

    private static final Set<ChatbotToolName> TRAINER_TOOLS =
            Set.copyOf(EnumSet.of(
                    ChatbotToolName.GET_LEARNER_DETAILS,
                    ChatbotToolName.GET_SCOPED_LEAVE_COUNT,
                    ChatbotToolName.GET_DAILY_REPORT,
                    ChatbotToolName.GET_MONTHLY_REPORT,
                    ChatbotToolName.GET_ASSIGNED_LEARNERS,
                    ChatbotToolName.GET_MY_BATCHES
            ));

    // =========================================
    // Learner tools
    // =========================================

    private static final Set<ChatbotToolName> LEARNER_TOOLS =
            Set.copyOf(EnumSet.of(
                    ChatbotToolName.GET_MY_REPORT,
                    ChatbotToolName.GET_MY_CALENDAR,
                    ChatbotToolName.GET_MY_ATTENDANCE_HISTORY,
                    ChatbotToolName.GET_MY_TRAINERS,
                    ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY,
                    ChatbotToolName.GET_TODAY_ATTENDANCE,
                    ChatbotToolName.GET_MY_LEAVE_BALANCE,
                    ChatbotToolName.GET_MY_LEAVE_APPLICATIONS,
                    ChatbotToolName.GET_MY_BATCHES
            ));

    // =========================================
    // Authorization
    // =========================================

    public boolean isAllowed(ChatbotToolName toolName) {

        if (toolName == null) {
            return false;
        }

        Role role = authorizationService
                .getCurrentUser()
                .role();

        if (role == null) {
            return false;
        }

        if (role != Role.ADMIN
                && role != Role.TRAINER
                && role != Role.LEARNER) {

            return false;
        }

        if (COMMON_TOOLS.contains(toolName)) {
            return true;
        }

        return switch (role) {

            case ADMIN ->
                    ADMIN_TOOLS.contains(toolName);

            case TRAINER ->
                    TRAINER_TOOLS.contains(toolName);

            case LEARNER ->
                    LEARNER_TOOLS.contains(toolName);

            default -> false;
        };
    }

    public void requireAllowed(ChatbotToolName toolName) {

        if (!isAllowed(toolName)) {

            throw new ForbiddenException(
                    "This assistant tool is unavailable "
                    + "or is not permitted for your role."
            );
        }
    }

    public List<ToolDefinition> getAvailableTools() {

        return TOOLS.stream()
                .filter(tool -> isAllowed(tool.name()))
                .toList();
    }
}