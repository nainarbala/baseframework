package com.example.isw.labs.reliability;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.apache.camel.Exchange;
import org.apache.camel.support.processor.idempotent.MemoryIdempotentRepository;

/**
 * Topic 21 — Idempotent Consumer EIP.
 * <p>Why: A bounded in-memory repository suppresses duplicate demo IDs. It is deliberately separate from the command simulator and cannot guarantee distributed exactly-once execution.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class IdempotentRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // Use an explicit demoId rather than a generated Exchange ID for duplicate detection.
        from("direct:idempotent").routeId("lab-idempotent")
            // Only first occurrence reaches audit; in-memory cache is bounded and lost on restart.
            .idempotentConsumer(header("demoId"), MemoryIdempotentRepository.memoryIdempotentRepository(1000))
            .to("direct:audit").end()
            // Return whether Camel marked this exchange as a duplicate.
            .process(e -> e.getMessage().setBody(Boolean.TRUE.equals(e.getProperty(Exchange.DUPLICATE_MESSAGE, Boolean.class)) ? "DUPLICATE" : "FIRST"));
    }
}
