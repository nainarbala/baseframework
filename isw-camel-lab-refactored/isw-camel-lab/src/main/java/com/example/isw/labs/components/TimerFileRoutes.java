package com.example.isw.labs.components;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topic 10 — polling and scheduled endpoints.
 * <p>Why: Timer emits harmless heartbeat events; File polls a local inbox, uses a changed-file lock and moves processed files.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class TimerFileRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // Timer emits an Exchange roughly every 30 seconds; no hardware query occurs.
        from("timer:heartbeat?period=30000&delay=30000").routeId("lab-timer")
            .log("Lab heartbeat; no hardware call");
        // Poll a local inbox; changed read lock waits for file stability, then move on success.
        from("file:lab-data/inbox?move=.processed&readLock=changed&initialDelay=1000&delay=1000")
            .routeId("lab-file").convertBodyTo(String.class).to("direct:audit");
    }
}
