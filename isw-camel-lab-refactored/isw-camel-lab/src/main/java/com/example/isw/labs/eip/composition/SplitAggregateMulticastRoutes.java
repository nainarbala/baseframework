package com.example.isw.labs.eip.composition;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.apache.camel.processor.aggregate.GroupedBodyAggregationStrategy;

/**
 * Topics 13, 20 — message composition and fan-out.
 * <p>Why: Split independent telemetry items, aggregate correlated status records and multicast to two local sinks. Parallel processing is intentionally limited to harmless data.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class SplitAggregateMulticastRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // Split a list into individual exchanges and process independent items in parallel.
        from("direct:split").routeId("lab-split")
            .split(body()).parallelProcessing().log("Split ${body} on ${threadName}")
            .to("direct:audit").end();
        // Combine messages with the same batchId into one group.
        from("direct:aggregate").routeId("lab-aggregate")
            .aggregate(header("batchId"), new GroupedBodyAggregationStrategy())
            // Complete when two arrive or after timeout; timeout can produce a partial group.
            .completionSize(2).completionTimeout(5000)
            .process(e -> e.getMessage().setBody("Aggregated: " + e.getMessage().getBody()))
            .to("direct:audit");
        // Send the same event to audit and dashboard destinations.
        from("direct:multicast").routeId("lab-multicast")
            .multicast().to("direct:audit", "direct:dashboard").end();
    }
}
