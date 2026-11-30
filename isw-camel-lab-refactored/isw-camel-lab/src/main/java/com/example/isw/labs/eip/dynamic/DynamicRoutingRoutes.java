package com.example.isw.labs.eip.dynamic;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.List;

/**
 * Topics 14, 15 — Wire Tap, Recipient List and toD.
 * <p>Why: Demonstrates asynchronous copies and dynamic destinations. An explicit allowlist prevents arbitrary endpoint selection; invalid targets produce a handled rejection.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class DynamicRoutingRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // Send an asynchronous shallow Exchange copy to audit while main flow goes to dashboard.
        from("direct:wiretap").routeId("lab-wiretap")
            .wireTap("direct:audit").to("direct:dashboard");
        // Recipient List supports a list of destination endpoints.
        from("direct:recipient").routeId("lab-recipient")
            .recipientList(constant("direct:audit,direct:dashboard"));
        // Validate the requested target before computing the endpoint URI.
        from("direct:dynamic").routeId("lab-dynamic")
            .process(e -> {
                String target = e.getMessage().getHeader("target", String.class);
                if (!List.of("audit", "dashboard").contains(target)) throw new IllegalArgumentException("Not an approved lab target");
            })
            // Evaluate URI for this Exchange; to() would use a fixed endpoint.
            .toD("direct:${header.target}");
    }
}
