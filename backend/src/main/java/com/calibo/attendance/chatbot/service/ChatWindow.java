package com.calibo.attendance.chatbot.service;

import java.time.*;
import java.util.Locale;
import java.util.regex.Pattern;

record ChatWindow(LocalDate start, LocalDate end) {
    static ChatWindow parse(String question, LocalDate today, boolean holiday) {
        String q = question.toLowerCase(Locale.ROOT);
        var named = Pattern.compile("\\b(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)(?: (\\d{4}))?\\b").matcher(q);
        if (named.find()) {
            String prefix = named.group(1).substring(0,3).toUpperCase(Locale.ROOT);
            Month month = java.util.Arrays.stream(Month.values()).filter(m->m.name().startsWith(prefix)).findFirst().orElseThrow();
            int year = named.group(2) == null ? today.getYear() : Integer.parseInt(named.group(2));
            q = named.replaceFirst(YearMonth.of(year,month).toString());
        }
        if (q.matches("(?s).*\\b(\\d{1,2}(st|nd|rd|th)?\\s+\\d{4}-\\d{2}|\\d{4}-\\d{2}\\s+\\d+|\\d+/\\d+|\\d{4}-\\d\\b).*"))
            throw new IllegalArgumentException();
        var dates = Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2}|\\d{4}-\\d{2}|\\d{4}|today|tomorrow|yesterday|(last|this|next) (month|week|year))\\b").matcher(q);
        if (!dates.find()) {
            if (q.matches("(?s).*\\b(jan\\w*|feb\\w*|mar\\w*|apr\\w*|may|jun\\w*|jul\\w*|aug\\w*|sep\\w*|oct\\w*|nov\\w*|dec\\w*|week|month|year|past|previous|\\d+)\\b.*"))
                throw new IllegalArgumentException();
            return holiday ? new ChatWindow(today,today.plusDays(29)) : new ChatWindow(null,null);
        }
        String s = dates.group();
        if (dates.find() || q.matches("(?s).*\\b(january|february|march|april|may|june|july|august|september|october|november|december)\\b.*"))
            throw new IllegalArgumentException();
        int shift = s.startsWith("last") || s.equals("yesterday") ? -1 :
                s.startsWith("next") || s.equals("tomorrow") ? 1 : 0;
        if (s.endsWith("year") || s.matches("\\d{4}")) {
            Year y = s.endsWith("year") ? Year.from(today).plusYears(shift) : Year.parse(s);
            return new ChatWindow(y.atDay(1), y.atMonth(12).atEndOfMonth());
        }
        if (s.endsWith("month") || s.matches("\\d{4}-\\d{2}")) {
            YearMonth m = s.endsWith("month") ? YearMonth.from(today).plusMonths(shift) : YearMonth.parse(s);
            return new ChatWindow(m.atDay(1),m.atEndOfMonth());
        }
        if (s.endsWith("week")) {
            var monday = today.with(DayOfWeek.MONDAY).plusWeeks(shift);
            return new ChatWindow(monday,monday.plusDays(6));
        }
        var day = s.contains("-") ? LocalDate.parse(s) : today.plusDays(shift);
        return new ChatWindow(day,day);
    }
    public String toString() { return start == null ? "all dates" : start + " through " + end; }
}
