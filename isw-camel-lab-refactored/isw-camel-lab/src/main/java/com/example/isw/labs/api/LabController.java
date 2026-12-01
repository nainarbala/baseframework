package com.example.isw.labs.api;

import com.example.isw.labs.support.LabEvents;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/**
 * Topics 3, 7, 17, 23 — entry point for independent learning exercises.
 * <p>Why: Uses ProducerTemplate to invoke known direct endpoints and CamelContext to inspect routes. This controller is not part of the instrument command pipeline.
 */
@RestController
@RequestMapping("/api/labs")
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class LabController {
    private final ProducerTemplate template;
    private final CamelContext context;
    private final LabEvents events;
    public LabController(ProducerTemplate template, CamelContext context, LabEvents events) {
        this.template = template; this.context = context; this.events = events;
    }
    // CamelContext owns the route registry; inspect state without changing command routes.
    @GetMapping("/routes") public Object routes() {
        return context.getRoutes().stream().map(r -> Map.of("id", r.getRouteId(),
                "state", context.getRouteController().getRouteStatus(r.getRouteId()).toString())).toList();
    }
    // Read a snapshot of asynchronous lab events.
    @GetMapping("/events") public Object events() { return events.snapshot(); }
    @PostMapping("/{name}") public ResponseEntity<?> run(@PathVariable String name,
                    @RequestBody(required = false) Map<String, Object> input) {
        Map<String, Object> data = input == null ? Map.of() : input;
        String message = String.valueOf(data.getOrDefault("message", "synthetic telemetry"));
        try {
            // Allowlist exercises instead of accepting an arbitrary endpoint URI from HTTP.
            Object result = switch (name) {
                case "inspect", "direct-demo", "async-demo", "choice", "filter", "multicast", "wiretap", "recipient", "retry", "invalid-input" ->
                    template.requestBody("direct:" + name, message);
                case "inout-demo" -> template.requestBody("direct:inout-demo", String.valueOf(data.getOrDefault("sku", message)));
                case "split" -> template.requestBody("direct:split", List.of("INST-01", "INST-02", "INST-03"));
                case "aggregate" -> {
                    // Send two messages with the same correlation key for aggregation.
                    String batch = UUID.randomUUID().toString();
                    template.sendBodyAndHeader("direct:aggregate", "INST-01", "batchId", batch);
                    template.sendBodyAndHeader("direct:aggregate", "INST-02", "batchId", batch);
                    yield "Check events for aggregated result";
                }
                case "dynamic" -> template.requestBodyAndHeader("direct:dynamic", message, "target", String.valueOf(data.getOrDefault("target", "audit")));
                case "idempotent" -> template.requestBodyAndHeader("direct:idempotent", message, "demoId", String.valueOf(data.getOrDefault("id", "DEMO-1")));
                case "db-insert", "outbox-tx" -> {
                    // Bind named SQL parameters and optionally trigger rollback.
                    Map<String,Object> headers = new HashMap<>();
                    headers.put("id", String.valueOf(data.getOrDefault("id", UUID.randomUUID().toString())));
                    headers.put("payload", message);
                    headers.put("fail", Boolean.TRUE.equals(data.get("fail")));
                    template.sendBodyAndHeaders("direct:" + name, message, headers);
                    yield "Database transaction finished";
                }
                case "db-list", "outbox-list" -> template.requestBody("direct:" + name, "");
                case "tcp-demo", "kafka-demo", "jms-demo", "sftp-demo" -> {
                    String route = switch(name) { case "tcp-demo" -> "lab-tcp-client"; case "kafka-demo" -> "lab-kafka-producer";
                        case "jms-demo" -> "lab-jms-producer"; default -> "lab-sftp"; };
                    // Optional profile routes may not exist; return a useful error instead of waiting on an absent consumer.
                    if (context.getRoute(route) == null) throw new IllegalStateException("Enable tcp or external profile first");
                    if (name.equals("tcp-demo")) yield template.requestBody("direct:tcp-demo", message, String.class);
                    template.sendBody("direct:" + name, message);
                    yield "Sent; inspect destination or lab events";
                }
                default -> throw new IllegalArgumentException("Unknown lab: " + name);
            };
            return ResponseEntity.ok(Map.of("lab", name, "result", result == null ? "Done" : result));
        } catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", String.valueOf(e.getMessage()))); }
    }
}
