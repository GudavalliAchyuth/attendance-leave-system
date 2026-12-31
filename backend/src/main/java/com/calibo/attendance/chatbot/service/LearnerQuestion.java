package com.calibo.attendance.chatbot.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;
import java.util.regex.Pattern;

record LearnerQuestion(String target, YearMonth month, boolean attendance, boolean leave, boolean reasons, String status) {
    private static final Pattern QUERY = Pattern.compile(
        "(?iu)^(?:(?:show|give|list|find|get)(?: me)? |what is (?:the )?)?"
        + "((?:monthly )?attendance(?: percentage| details| summary)?(?: and leave(?:s| applications| documents)?)?"
        + "|(?:(?:approved|rejected|pending|cancelled) )?leaves?(?: applications| documents| reasons| requests| history| attachments)?)"
        + " (?:for|of) (?:learner )?(.+?)(?: (?:in )?(this month|last month|[0-9]{4}-[0-9]{2}))?[?.!]*$");

    static boolean matches(String question) {
        var m = QUERY.matcher(question.strip().replaceAll("\\s+", " "));
        if (!m.matches()) return false;
        String target = m.group(2).toLowerCase(Locale.ROOT);
        return !target.matches("(?:today|tomorrow|yesterday|this month|last month|next month|this week|last week|my batch|all learners|all students|[0-9].*|batch[0-9]+)");
    }

    static LearnerQuestion parse(String question, LocalDate today) {
        var m = QUERY.matcher(question.strip().replaceAll("\\s+", " "));
        if (!m.matches()) throw new IllegalArgumentException();
        var month = YearMonth.from(today);
        if ("last month".equalsIgnoreCase(m.group(3))) month = month.minusMonths(1);
        else if (m.group(3)!=null && !"this month".equalsIgnoreCase(m.group(3))) month=YearMonth.parse(m.group(3));
        String what = m.group(1).toLowerCase(Locale.ROOT);
        boolean att = what.contains("attendance");
        if (month.getYear()<1 || (att && month.isAfter(YearMonth.from(today)))) throw new IllegalArgumentException();
        String status = what.split(" ")[0].toUpperCase(Locale.ROOT);
        if (!java.util.Set.of("APPROVED","REJECTED","PENDING","CANCELLED").contains(status)) status=null;
        return new LearnerQuestion(m.group(2),month,att,what.contains("leave"),what.contains("reasons"),status);
    }
}
