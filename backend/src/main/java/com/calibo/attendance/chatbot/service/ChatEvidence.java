package com.calibo.attendance.chatbot.service;

import java.util.*;
import java.util.regex.Pattern;

/** Reject unsupported model statements before sending a response to the UI. */
final class ChatEvidence {
    private static final Pattern COUNTS = Pattern.compile("Total (Users|Learners|Trainers|Batches): (\\d+)");

    static boolean agrees(String answer, Map<String, String> facts) {
        String text = answer.toLowerCase(Locale.ROOT);
        String roster = facts.getOrDefault("leave roster", "");
        boolean absent = roster.contains("No file attached");
        boolean present = roster.contains("File attached");
        if (absent != present) {
            boolean negative = text.matches("(?s).*\\b(no|without|not|missing|none|isn't|wasn't|hasn't)\\b.{0,50}\\b(files?|documents?|attached|attachments?)\\b.*")
                    || text.matches("(?s).*\\b(files?|documents?|attachments?)\\b.{0,15}\\b(isn't|not|missing|absent|unavailable)\\b.*");
            if (absent && (!negative || text.startsWith("yes") || text.contains("has an attached file"))) return false;
            if (present && (negative || !text.matches("(?s).*\\b(file|document|attached|attachment|download)\\b.*"))) return false;
        }
        String overview = facts.getOrDefault("academy overview", "");
        var counts = COUNTS.matcher(overview);
        if (counts.lookingAt()) {
            var expected = new LinkedHashSet<String>();
            counts.reset();
            while (counts.find()) expected.add(counts.group(2));
            if (expected.equals(Set.of("0"))) {
                return text.matches("(?s).*\\b(no|0|zero)\\b.*")
                        && !text.matches("(?s).*\\b[1-9]\\d*\\b.*")
                        && !text.contains("no information") && !text.contains("no data");
            }
        }
        return true;
    }
}
