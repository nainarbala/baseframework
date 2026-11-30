package com.example.isw.labs.support;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topics 13, 14, 23 — reusable demo destinations.
 * <p>Why: Audit and dashboard endpoints are shared by multiple labs; they record synthetic events for the browser without external infrastructure.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class AuditRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // Reusable event sink for synthetic audit messages.
        from("direct:audit").routeId("lab-audit")
            .bean("labEvents", "audit");
        // Separate sink shows that multicast/recipient list delivered to both targets.
        from("direct:dashboard").routeId("lab-dashboard")
            .bean("labEvents", "dashboard");
    }
}
