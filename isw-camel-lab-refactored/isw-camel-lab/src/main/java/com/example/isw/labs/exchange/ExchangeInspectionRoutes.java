package com.example.isw.labs.exchange;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topics 2, 5, 8 — inspect Exchange, Message and Processor.
 * <p>Why: Displays a body, header, property, Exchange ID and thread so you can see processing metadata at a breakpoint.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class ExchangeInspectionRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Reject bad exercise input without retry; only this lab builder uses this policy.
        onException(IllegalArgumentException.class)
            .maximumRedeliveries(0).handled(true)
            .setBody(constant("Rejected invalid lab input"));

        // Use ProducerTemplate to invoke this synchronous inspection route.
        from("direct:inspect").routeId("lab-inspect")
            .process(e -> {
                // Properties are local to this processing Exchange.
                e.setProperty("localOnly", "exchange property");
                // Headers describe the message and can be mapped by transport components.
                e.getMessage().setHeader("labHeader", "message header");
                // Return an inspection snapshot rather than mutating real instrument state.
                e.getMessage().setBody(java.util.Map.of("exchangeId", e.getExchangeId(),
                    "body", e.getMessage().getBody(String.class), "header", e.getMessage().getHeader("labHeader"),
                    "property", e.getProperty("localOnly"), "thread", Thread.currentThread().getName()));
            });
    }
}
