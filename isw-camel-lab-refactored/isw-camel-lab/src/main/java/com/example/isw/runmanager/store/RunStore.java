package com.example.isw.runmanager.store;

import com.example.isw.contract.runmanager.RunRequest;
import com.example.isw.contract.runmanager.RunResponse;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Topics 20, 21, 24 — in-memory command lifecycle and correlation store.
 * <p>Why: ConcurrentHashMap provides atomic per-key operations across REST and consumer threads. Not durable or shared across JVMs; production needs persistent command records.
 */
@Service
public class RunStore {
    public record Entry(RunRequest request, String status, RunResponse response) {}
    // REST and Camel consumer threads share this map. Atomic map operations avoid check-then-act races.
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    public boolean register(RunRequest r) {
        // putIfAbsent registers only one winner for a given ID.
        Entry previous = entries.putIfAbsent(r.requestId(), new Entry(r, "PENDING", null));
        if (previous != null && !previous.request().equals(r)) throw new IllegalArgumentException("Request ID already used for different payload");
        return previous == null;
    }
    public void unknown(String id) {
        // Do not overwrite a response that may already have arrived.
        entries.computeIfPresent(id, (k, old) -> old.response() == null ? new Entry(old.request(), "UNKNOWN", null) : old);
    }
    public void complete(RunResponse response) {
        // Atomically verify instrument and operation before accepting a correlated result.
        entries.compute(response.requestId(), (id, old) -> {
            if (old == null || !old.request().instrumentId().equals(response.instrumentId()) ||
                    !old.request().operation().equals(response.operation()))
                throw new IllegalArgumentException("Unmatched response: " + id);
            if (old.response() != null && !old.response().equals(response))
                throw new IllegalArgumentException("Conflicting response: " + id);
            return new Entry(old.request(), response.status(), response);
        });
    }
    public Entry get(String id) { return entries.get(id); }
    public Collection<Entry> all() { return List.copyOf(entries.values()); }
}
