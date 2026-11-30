package com.example.isw.labs.messaging;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.apache.camel.ExchangePattern;

/**
 * Topic 18 — Jakarta Messaging with ActiveMQ Artemis.
 * <p>Why: Uses a JMS queue for one-way messaging. JMS is the API and Artemis is the broker.
 */
@Component
@Profile("external & !manager-only & !handler-only & !service-only & !route-test")
public class JmsRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Publish to Artemis through JMS in one-way mode.
        from("direct:jms-demo").routeId("lab-jms-producer")
            .setExchangePattern(ExchangePattern.InOnly).to("jms:queue:isw.lab");
        // Receive from the queue and record a synthetic event.
        from("jms:queue:isw.lab").routeId("lab-jms-consumer").to("direct:audit");
    }
}
