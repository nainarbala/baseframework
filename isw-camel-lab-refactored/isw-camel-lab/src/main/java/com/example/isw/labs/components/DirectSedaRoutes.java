package com.example.isw.labs.components;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topics 10, 20 — synchronous versus asynchronous in-process routing.
 * <p>Why: Direct calls a consumer synchronously by default; SEDA uses a bounded in-memory queue with separate worker threads. Neither is a cross-JVM durable broker.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class DirectSedaRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // Compare the caller thread and worker thread; direct normally does not hand off to a queue.
        from("direct:direct-demo").routeId("lab-direct")
            .log("Direct caller ${threadName}").to("direct:worker");
        // Internal endpoint is invoked by the caller route.
        from("direct:worker").routeId("lab-worker")
            .transform(simple("Worker on ${threadName}: ${body}"));
        // SEDA queues independent telemetry and returns without waiting for worker completion.
        from("direct:async-demo").routeId("lab-async-submit")
            .to("seda:telemetry?size=100&waitForTaskToComplete=Never&blockWhenFull=true&offerTimeout=2000")
            .setBody(constant("Queued in memory"));
        // Three worker consumers execute independently; queue capacity limits backlog.
        from("seda:telemetry?size=100&concurrentConsumers=3").routeId("lab-async-worker")
            .log("Telemetry worker ${threadName}: ${body}").to("direct:audit");
    }
}
