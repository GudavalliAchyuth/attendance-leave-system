package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.DateTimeException;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ChatbotLeaveQueryService {

    private final SystemSettingsReader settingsReader;

    public ChatbotLeaveQueryService(
            SystemSettingsReader settingsReader
    ) {
        this.settingsReader = settingsReader;
    }

    private static final Pattern ISO_DATE =
            Pattern.compile(
                    "\\b(\\d{4})-(\\d{1,2})-(\\d{1,2})\\b"
            );

    private static final Pattern NUMERIC_DATE =
        Pattern.compile(
                "(?<![\\d/])"
                + "(\\d{1,2})/(\\d{1,2})"
                + "(?:/(\\d{4}))?"
                + "(?![\\d/])"
        );

    private static final Pattern TEXT_DATE =
            Pattern.compile(
                    "\\b(\\d{1,2})(?:st|nd|rd|th)?\\s+"
                    + "(january|february|march|april|may|"
                    + "june|july|august|september|october|"
                    + "november|december|jan|feb|mar|apr|"
                    + "jun|jul|aug|sep|sept|oct|nov|dec)"
                    + "(?:\\s+(\\d{4}))?\\b"
            );

    public record LeaveQuery(
            LocalDate fromDate,
            LocalDate toDate,
            LeaveStatus status,
            boolean inferredYear
    ) {

        public boolean hasDateFilter() {

            return fromDate != null && toDate != null;
        }

        public boolean hasFilters() {

            return hasDateFilter() || status != null;
        }
    }

    // =========================================
    // Parse natural leave query
    // =========================================

    public LeaveQuery parse(String question) {

        if (question == null || question.isBlank()) {

            return new LeaveQuery(
                    null, null, null, false
            );
        }

        String text = question
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();

        LocalDate today = settingsReader.today();

        LeaveStatus status = parseStatus(text);
        boolean reviewDateSearch = text.matches(
        "(?s).*\\b(approved|rejected|reviewed|submitted)"
        + "\\s+(on|during|last|this|next|today|"
        + "yesterday|tomorrow)\\b.*"
);

if (reviewDateSearch) {

    throw new IllegalArgumentException(
            "Please specify the date of the leave "
            + "itself. Searching by approval, rejection "
            + "or submission date is not supported yet."
    );
}

        try {

            Matcher iso = ISO_DATE.matcher(text);
            Matcher numeric = NUMERIC_DATE.matcher(text);
            Matcher named = TEXT_DATE.matcher(text);

            if (iso.find()) {

                LocalDate date = LocalDate.of(
                        Integer.parseInt(iso.group(1)),
                        Integer.parseInt(iso.group(2)),
                        Integer.parseInt(iso.group(3))
                );

                rejectMultipleDates(
                        text.substring(0, iso.start())
                        + " "
                        + text.substring(iso.end())
                );

                return singleDate(date, status, false);
            }

            if (numeric.find()) {

                boolean inferred =
                        numeric.group(3) == null;

                int year = inferred
                        ? today.getYear()
                        : Integer.parseInt(numeric.group(3));

                LocalDate date = LocalDate.of(
                        year,
                        Integer.parseInt(numeric.group(2)),
                        Integer.parseInt(numeric.group(1))
                );

                rejectMultipleDates(
                        text.substring(0, numeric.start())
                        + " "
                        + text.substring(numeric.end())
                );

                return singleDate(date, status, inferred);
            }

            if (named.find()) {

                boolean inferred =
                        named.group(3) == null;

                int year = inferred
                        ? today.getYear()
                        : Integer.parseInt(named.group(3));

                Month month = parseMonth(named.group(2));

                LocalDate date = LocalDate.of(
                        year,
                        month,
                        Integer.parseInt(named.group(1))
                );

                rejectMultipleDates(
                        text.substring(0, named.start())
                        + " "
                        + text.substring(named.end())
                );

                return singleDate(date, status, inferred);
            }

            rejectMultipleRelativeDates(text);

            if (hasPhrase(text, "tomorrow")) {

                return singleDate(
                        today.plusDays(1), status, false
                );
            }

            if (hasPhrase(text, "yesterday")) {

                return singleDate(
                        today.minusDays(1), status, false
                );
            }

            if (hasPhrase(text, "today")) {

                return singleDate(today, status, false);
            }

            LocalDate monday = today.with(
                    TemporalAdjusters.previousOrSame(
                            DayOfWeek.MONDAY
                    )
            );

            if (hasPhrase(text, "next week")) {

                LocalDate start = monday.plusWeeks(1);

                return new LeaveQuery(
                        start,
                        start.plusDays(6),
                        status,
                        false
                );
            }

            if (hasPhrase(text, "last week")) {

                LocalDate start = monday.minusWeeks(1);

                return new LeaveQuery(
                        start,
                        start.plusDays(6),
                        status,
                        false
                );
            }

            if (hasPhrase(text, "this week")) {

                return new LeaveQuery(
                        monday,
                        monday.plusDays(6),
                        status,
                        false
                );
            }

            if (hasPhrase(text, "next month")) {

                return monthQuery(
                        today.plusMonths(1), status
                );
            }

            if (hasPhrase(text, "last month")) {

                return monthQuery(
                        today.minusMonths(1), status
                );
            }

            if (hasPhrase(text, "this month")) {

                return monthQuery(today, status);
            }

            // Do not silently ignore unsupported dates.

            if (text.matches(
                    ".*\\b\\d{1,4}[/.-]\\d{1,2}.*"
            ) || text.matches(
                    ".*\\b(january|february|march|april|"
                    + "may|june|july|august|september|"
                    + "october|november|december)\\b.*"
            )) {

                throw new IllegalArgumentException(
                        "Please provide a complete leave date, "
                        + "such as 15 December 2026."
                );
            }

            return new LeaveQuery(
                    null, null, status, false
            );

        } catch (DateTimeException exception) {

            throw new IllegalArgumentException(
                    "The specified date is invalid. "
                    + "Please use a valid calendar date."
            );
        }
    }

    // =========================================
    // Status filters
    // =========================================

    private LeaveStatus parseStatus(String text) {

        // Status questions must not hide applications
        // whose actual status differs from the question.

        boolean listRequest = text.startsWith("show ")
                || text.startsWith("list ")
                || text.startsWith("display ")
                || text.startsWith("find ")
                || text.startsWith("get ")
                || text.startsWith("how many ")
                || text.startsWith("count ")
                || text.startsWith("number of ");

        if (!listRequest) {

            return null;
        }
        if (text.matches(
        "(?s).*\\b(not|except|excluding)\\b.*"
)) {

    throw new IllegalArgumentException(
            "Please request one explicit leave status, "
            + "such as Approved, Rejected, Pending "
            + "or Cancelled."
    );
}

text = text.replaceAll(
        "\\bcanceled\\b",
        "cancelled"
);

        LeaveStatus selected = null;

        for (LeaveStatus status : LeaveStatus.values()) {

            if (hasPhrase(
                    text,
                    status.name().toLowerCase(Locale.ROOT)
            )) {

                if (selected != null) {

                    throw new IllegalArgumentException(
                            "Please select one leave status "
                            + "at a time."
                    );
                }

                selected = status;
            }
        }

        return selected;
    }

    // =========================================
    // Date helpers
    // =========================================

    private LeaveQuery singleDate(
            LocalDate date,
            LeaveStatus status,
            boolean inferredYear
    ) {

        return new LeaveQuery(
                date,
                date,
                status,
                inferredYear
        );
    }

    private LeaveQuery monthQuery(
            LocalDate date,
            LeaveStatus status
    ) {

        LocalDate start = date.withDayOfMonth(1);

        LocalDate end = date.with(
                TemporalAdjusters.lastDayOfMonth()
        );

        return new LeaveQuery(
                start, end, status, false
        );
    }

    private Month parseMonth(String value) {

        String abbreviation = value
                .substring(0, 3)
                .toUpperCase(Locale.ROOT);

        for (Month month : Month.values()) {

            if (month.name().startsWith(abbreviation)) {

                return month;
            }
        }

        throw new IllegalArgumentException(
                "Invalid month."
        );
    }

    private void rejectMultipleDates(String text) {

        if (ISO_DATE.matcher(text).find()
                || NUMERIC_DATE.matcher(text).find()
                || TEXT_DATE.matcher(text).find()
                || relativeDateCount(text) > 0) {

            throw new IllegalArgumentException(
                    "Please specify one date or "
                    + "one calendar period at a time."
            );
        }
    }

    private void rejectMultipleRelativeDates(
            String text
    ) {

        if (relativeDateCount(text) > 1) {

            throw new IllegalArgumentException(
                    "Please specify one date or "
                    + "one calendar period at a time."
            );
        }
    }

    private int relativeDateCount(String text) {

        int count = 0;

        for (String phrase : new String[]{
                "today",
                "tomorrow",
                "yesterday",
                "this week",
                "next week",
                "last week",
                "this month",
                "next month",
                "last month"
        }) {

            if (hasPhrase(text, phrase)) {

                count++;
            }
        }

        return count;
    }

    private boolean hasPhrase(
            String text,
            String phrase
    ) {

        return Pattern.compile(
                "\\b" + Pattern.quote(phrase) + "\\b"
        ).matcher(text).find();
    }
}