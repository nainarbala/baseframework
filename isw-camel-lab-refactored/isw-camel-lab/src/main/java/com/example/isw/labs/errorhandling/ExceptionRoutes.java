package com.example.isw.labs.errorhandling;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topics 15, 16 — handled exceptions and dead-letter sink.
 * <p>Why: A standalone invalid-input lab shows onException without retry. The dead-letter sink receives synthetic messages exhausted by RetryRoutes.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class ExceptionRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // A harmless explicit failure demonstrates handled(true) without a hardware command.
        from("direct:invalid-input").routeId("lab-invalid-input")
            .process(e -> { throw new IllegalArgumentException("Synthetic invalid input"); });

        // RetryRoutes sends exhausted synthetic messages to this endpoint.
        from("direct:dead-letter").routeId("lab-dead-letter")
            .process(e -> e.getMessage().setBody("DEAD LETTER: " + e.getMessage().getBody()))
            .to("direct:audit");
    }
}
