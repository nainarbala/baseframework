package com.example.isw.runmanager.api;

import com.example.isw.contract.runmanager.RunRequest;
import com.example.isw.runmanager.store.RunStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.camel.ProducerTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

/**
 * Topics 7, 17, 24 — HTTP entry point for the simulated Run Manager.
 * <p>Why: Accepts JSON, validates the source schema and registers a command before publishing. HTTP 202 acknowledges submission, not execution; GET polls the result.
 */
@RestController
@RequestMapping("/api/commands")
@Profile("!handler-only & !service-only & !route-test")
public class CommandController {
    private final RunStore store;
    private final ProducerTemplate producer;
    private final ObjectMapper mapper;
    public CommandController(RunStore store, ProducerTemplate producer, ObjectMapper mapper) {
        this.store = store; this.producer = producer; this.mapper = mapper;
    }
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> submit(@RequestBody String raw) {
        RunRequest r;
        try {
            // Synchronous validation: reject malformed JSON before it enters the asynchronous channel.
            producer.requestBody("direct:validate-submit", raw, String.class);
            r = mapper.readValue(raw, RunRequest.class);
        } catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", "Invalid request JSON/schema", "detail", String.valueOf(e.getMessage()))); }
        boolean fresh;
        // Reserve ID atomically; a duplicate payload should not publish again.
        try { fresh = store.register(r); }
        catch (IllegalArgumentException e) { return ResponseEntity.status(409).body(Map.of("error", e.getMessage())); }
        if (fresh) {
            // InOnly route dispatches the command; the response arrives on another route.
            try { producer.sendBody("direct:submit", raw); }
            catch (Exception e) {
                // A publish failure may have an uncertain outcome. Do not silently resend.
                store.unknown(r.requestId());
                return ResponseEntity.status(503).body(store.get(r.requestId()));
            }
        }
        return ResponseEntity.accepted().body(store.get(r.requestId()));
    }
    // Poll the recorded business result using the original request ID.
    @GetMapping("/{id}") public ResponseEntity<?> find(@PathVariable String id) {
        var entry = store.get(id);
        return entry == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(entry);
    }
    @GetMapping public Object all() { return store.all(); }
}
