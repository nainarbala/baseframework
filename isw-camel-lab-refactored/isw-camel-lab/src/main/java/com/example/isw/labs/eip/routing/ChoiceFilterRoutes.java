package com.example.isw.labs.eip.routing;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topic 12 — content-based router and message filter.
 * <p>Why: Choice selects one branch; filter only executes its block for matching events. Both use synthetic status strings, not physical commands.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class ChoiceFilterRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // Content-based router: choose exactly one branch based on message body.
        from("direct:choice").routeId("lab-choice")
            .choice().when(body().isEqualTo("ERROR")).setBody(constant("ALERT"))
            .otherwise().setBody(constant("NORMAL")).end();
        // Only ERROR executes the audit block; normal messages skip it.
        from("direct:filter").routeId("lab-filter")
            .filter(body().isEqualTo("ERROR")).to("direct:audit").end();
    }
}
