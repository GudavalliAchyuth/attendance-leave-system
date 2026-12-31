
package com.calibo.attendance.chatbot.tools;

import com.calibo.attendance.chatbot.service.ChatbotActivityService;
import com.calibo.attendance.chatbot.service.ChatbotKnowledgeService;
import com.calibo.attendance.chatbot.service.ChatbotLiveDataService;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;

@Service
public class ChatbotToolExecutor {

    private final ChatbotToolRegistry toolRegistry;
    private final ChatbotActivityService activityService;
    private final ChatbotKnowledgeService knowledgeService;
    private final ChatbotLiveDataService liveDataService;

    public ChatbotToolExecutor(
            ChatbotToolRegistry toolRegistry,
            ChatbotActivityService activityService,
            ChatbotKnowledgeService knowledgeService,
            ChatbotLiveDataService liveDataService
    ) {
        this.toolRegistry = toolRegistry;
        this.activityService = activityService;
        this.knowledgeService = knowledgeService;
        this.liveDataService = liveDataService;
    }

    public Object execute(
            ChatbotToolName toolName,
            Map<String, Object> arguments
    ) {

        toolRegistry.requireAllowed(toolName);

        Map<String, Object> args =
                arguments == null
                        ? Map.of()
                        : arguments;

        return switch (toolName) {

            // =================================
            // Platform knowledge
            // =================================

            case SEARCH_PLATFORM_KNOWLEDGE -> {

                requireOnly(args, "question");

                yield knowledgeService.search(
                        requiredText(args, "question", 500)
                );
            }

            case GET_AVAILABLE_MODULES -> {

                requireOnly(args);

                yield knowledgeService.getAvailableModules();
            }

            case GET_MODULE_KNOWLEDGE -> {

                requireOnly(args, "moduleName");

                yield knowledgeService.getModuleKnowledge(
                        requiredText(args, "moduleName", 80)
                );
            }

            // =================================
            // Platform updates
            // =================================

            case GET_LATEST_PLATFORM_UPDATES -> {

                requireOnly(args);

                yield activityService.getLatestPlatformUpdates();
            }

            case GET_MODULE_UPDATES -> {

                requireOnly(args, "moduleName");

                yield activityService.getModuleUpdates(
                        requiredText(args, "moduleName", 80)
                );
            }

            // =================================
            // Activity tracking
            // =================================

            case GET_MY_RECENT_CHANGES -> {

                requireOnly(args, "days");

                yield activityService.getMyRecentChanges(
                        readDays(args)
                );
            }

            case GET_ACADEMY_RECENT_CHANGES -> {

                requireOnly(args, "days");

                yield activityService.getAcademyRecentChanges(
                        readDays(args)
                );
            }

            // =================================
            // Live business data
            // =================================

            case GET_DAILY_REPORT -> { requireOnly(args, "period", "batchCode"); yield liveDataService.getDailyReport(args.containsKey("period") ? requiredText(args, "period", 20) : null, args.containsKey("batchCode") ? requiredText(args, "batchCode", 255) : null); }
            case GET_MONTHLY_REPORT -> { requireOnly(args, "period", "batchCode"); yield liveDataService.getMonthlyReport(args.containsKey("period") ? requiredText(args, "period", 20) : null, args.containsKey("batchCode") ? requiredText(args, "batchCode", 255) : null); }
            case GET_MY_REPORT -> { requireOnly(args, "period"); yield liveDataService.getMyReport(args.containsKey("period") ? requiredText(args, "period", 20) : null); }
            case GET_APPLICABLE_POLICIES -> { requireOnly(args); yield liveDataService.getApplicablePolicies(); }
            case GET_ASSIGNED_LEARNERS -> { requireOnly(args); yield liveDataService.getAssignedLearners(); }
            case GET_MY_CALENDAR -> { requireOnly(args); yield liveDataService.getMyCalendar(); }
            case GET_LEARNER_DETAILS -> {
                requireOnly(args, "question");
                yield liveDataService.learnerDetails(requiredText(args, "question", 500));
            }
            case GET_LEAVE_ROSTER -> {
                requireOnly(args, "question");
                yield liveDataService.leaveRoster(requiredText(args,"question",500));
            }
            case GET_UPCOMING_HOLIDAYS -> {
                requireOnly(args,"question");
                yield args.isEmpty() ? liveDataService.getUpcomingHolidays()
                        : liveDataService.holidays(requiredText(args,"question",500));
            }
            case GET_MY_PROFILE -> { requireOnly(args); yield liveDataService.getMyProfile(); }
            case GET_MY_ATTENDANCE_HISTORY -> { requireOnly(args); yield liveDataService.getMyAttendanceHistory(); }
            case GET_MY_TRAINERS -> { requireOnly(args); yield liveDataService.getMyTrainers(); }

            case GET_MY_DASHBOARD -> {

                requireOnly(args);

                yield liveDataService.getMyDashboard();
            }

            case GET_MY_ATTENDANCE_SUMMARY -> {

                requireOnly(args);

                yield liveDataService.getMyAttendanceSummary();
            }

            case GET_TODAY_ATTENDANCE -> {

                requireOnly(args);

                yield liveDataService.getTodayAttendance();
            }

            case GET_MY_LEAVE_BALANCE -> {

                requireOnly(args);

                yield liveDataService.getMyLeaveBalance();
            }

            case GET_MY_LEAVE_APPLICATIONS -> {

                requireOnly(args, "question");

                String question = args.containsKey("question")

                    ? requiredText(
                            args,
                            "question",
                            500
                    )

                    : null;

                yield liveDataService.getMyLeaveApplications(
                        question
                );
            }

            case GET_MY_BATCHES -> {

                requireOnly(args);

                yield liveDataService.getMyBatches();
            }

            case GET_MY_NOTIFICATIONS -> {

                requireOnly(args);

                yield liveDataService.getMyNotifications();
            }

            case GET_ACADEMY_OVERVIEW -> {
                requireOnly(args, "view");
                if (args.containsKey("view")) {
                    if (!"recentBatches".equals(args.get("view"))) {
                        throw new IllegalArgumentException("Unsupported academy view.");
                    }
                    yield liveDataService.getRecentBatches();
                }

                yield liveDataService.getAcademyOverview();
            }

            case GET_UNASSIGNED_LEARNERS -> {

                requireOnly(args);

                yield liveDataService.getUnassignedLearners();
            }

            case GET_UNASSIGNED_TRAINERS -> {

                requireOnly(args);

                yield liveDataService.getUnassignedTrainers();
            }

            case GET_SCOPED_LEAVE_COUNT -> {
                requireOnly(args, "status");
                yield liveDataService.getScopedLeaveCount(requiredText(args, "status", 20));
            }

            case GET_PENDING_LEAVE_APPLICATIONS -> {

                requireOnly(args);

                yield liveDataService.getPendingLeaveApplications();
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported assistant tool."
            );
        };
    }

    // =========================================
    // Argument validation
    // =========================================

    private String requiredText(
            Map<String, Object> args,
            String key,
            int maxLength
    ) {

        Object value = args.get(key);

        if (!(value instanceof String text)
                || text.isBlank()) {

            throw new IllegalArgumentException(
                    key + " is required."
            );
        }

        String normalized = text.trim();

        if (normalized.length() > maxLength) {

            throw new IllegalArgumentException(
                    key + " cannot exceed "
                    + maxLength + " characters."
            );
        }

        return normalized;
    }

    private int readDays(Map<String, Object> args) {

        Object value = args.get("days");

        if (value == null) {
            return 7;
        }

        int days;

        try {

            days = Integer.parseInt(value.toString());

        } catch (NumberFormatException exception) {

            throw new IllegalArgumentException(
                    "Days must be a whole number."
            );
        }

        if (days < 1 || days > 90) {

            throw new IllegalArgumentException(
                    "Days must be between 1 and 90."
            );
        }

        return days;
    }

    private void requireOnly(
            Map<String, Object> args,
            String... allowedKeys
    ) {

        Set<String> allowed = Set.of(allowedKeys);

        if (!allowed.containsAll(args.keySet())) {

            throw new IllegalArgumentException(
                    "Unsupported assistant tool arguments."
            );
        }
    }
}
