package com.calibo.attendance.chatbot.service;

import java.util.*;
import java.util.stream.Collectors;

/** Rank only the active entries already scoped to this account's role. */
final class ChatReference {
    private static final Set<String> STOP = Set.of("the", "and", "are", "your", "for", "that",
            "how", "what", "why", "when", "this", "have", "can", "get", "show", "please", "with");

    private static Set<String> words(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(w -> w.length() > 2 && !STOP.contains(w)).collect(Collectors.toSet());
    }

    static List<Map<String, Object>> select(List<Map<String, Object>> entries, String query) {
        if (entries.size() <= 4) return entries;
        var terms = words(query);
        record Ranked(Map<String, Object> entry, int score) {}
        var ranked = new ArrayList<Ranked>();
        for (var entry : entries) {
            var title = words(String.valueOf(entry.get("title")));
            var content = words(String.valueOf(entry.get("content")));
            title.retainAll(terms);
            content.retainAll(terms);
            ranked.add(new Ranked(entry, 4 * title.size() + content.size()));
        }
        return ranked.stream().sorted(Comparator.comparingInt(Ranked::score).reversed())
                .limit(4).map(Ranked::entry).toList();
    }
}
