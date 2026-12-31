package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
final class ChatMemory {
    record Key(long user, Role role, UUID conversation) {}
    record Turn(String question, List<ChatbotToolName> tools) {}
    private record History(Instant expires, List<Turn> turns) {}
    private final LinkedHashMap<Key, History> sessions = new LinkedHashMap<>(16, .75f, true);
    private final Clock clock;

    ChatMemory() { this(Clock.systemUTC()); }
    ChatMemory(Clock clock) { this.clock = clock; }

    synchronized List<Turn> read(Key key) {
        var history = sessions.get(key);
        if (history == null) return List.of();
        if (history.expires().isAfter(clock.instant())) return history.turns();
        sessions.remove(key);
        return List.of();
    }

    synchronized void clear(Key key) {
        sessions.remove(key);
    }

    synchronized void add(Key key, Turn turn) {
        if (key.conversation() == null) return;
        var turns = new ArrayList<>(read(key));
        turns.add(turn);
        if (turns.size() > 4) turns.removeFirst();
        sessions.put(key, new History(clock.instant().plusSeconds(900), List.copyOf(turns)));
        if (sessions.size() > 512) sessions.pollFirstEntry();
    }
}
