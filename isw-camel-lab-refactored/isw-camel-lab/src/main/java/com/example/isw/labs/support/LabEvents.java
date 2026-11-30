package com.example.isw.labs.support;

import org.springframework.stereotype.Service;
import java.util.ArrayDeque;
import java.util.List;
import java.time.Instant;

/**
 * Topics 20, 23 — thread-safe, bounded event log for the practice UI.
 * <p>Why: Multiple asynchronous routes write audit/dashboard events. A synchronized deque protects writes and snapshots; the limit prevents unbounded memory growth.
 */
@Service
public class LabEvents {
    private final ArrayDeque<String> events = new ArrayDeque<>();
    // Guard both deque size and mutation with one lock.
    private synchronized void add(String prefix, Object body) {
        // Bound memory use for long practice sessions.
        if (events.size() >= 200) events.removeFirst();
        events.addLast(Instant.now() + " " + prefix + ": " + body);
    }
    public void audit(Object body) { add("AUDIT", body); }
    public void dashboard(Object body) { add("DASHBOARD", body); }
    // Copy while holding the lock so callers never iterate over the mutable deque.
    public synchronized List<String> snapshot() { return List.copyOf(events); }
}
