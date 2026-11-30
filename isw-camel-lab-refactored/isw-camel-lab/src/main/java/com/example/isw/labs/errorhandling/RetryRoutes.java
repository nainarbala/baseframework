package com.example.isw.labs.errorhandling;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topic 16 — bounded retry and Dead Letter Channel.
 * <p>Why: Intentionally fails a synthetic message to demonstrate redelivery and a separate failure sink. Never use this policy for real instrument command replay.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class RetryRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Isolated harmless route; NEVER used by real command routes.
        // Route exhaustion to the synthetic dead-letter sink; independent from RabbitMQ DLX.
        errorHandler(deadLetterChannel("direct:dead-letter")
                // Preserve original input and allow two additional attempts after initial failure.
                .useOriginalMessage().maximumRedeliveries(2).redeliveryDelay(200)
                .onRedelivery(e -> System.out.println("Retrying synthetic telemetry")));
        // Force a deterministic failure so you can observe retry counts.
        from("direct:retry").routeId("lab-retry")
            .process(e -> { throw new IllegalStateException("Synthetic telemetry failure"); });
    }
}
