package com.example.isw.labs.exchange;

import org.apache.camel.ExchangePattern;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Topic 7 — synchronous request/reply with ExchangePattern.InOut.
 * <p>Why: Demonstrates a caller waiting for a service route to replace the
 * request body with a reply. This is an isolated lab and does not operate an instrument.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class InOutDemoRoutes extends RouteBuilder {
    @Override
    public void configure() {
        from("direct:inout-demo")
            .routeId("lab-inout-demo")
            .setExchangePattern(ExchangePattern.InOut)
            .to("direct:inout-service")
            .log("Synchronous reply: ${body}");

        from("direct:inout-service")
            .routeId("lab-inout-service")
            .process(exchange -> {
                String sku = exchange.getMessage().getBody(String.class);
                exchange.getMessage().setBody(Map.of(
                    "sku", sku,
                    "available", true,
                    "source", "demo-inventory"
                ));
            });
    }
}
