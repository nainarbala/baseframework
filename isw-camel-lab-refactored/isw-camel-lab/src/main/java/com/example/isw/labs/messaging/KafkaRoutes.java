package com.example.isw.labs.messaging;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topic 18 — Kafka publish and consume.
 * <p>Why: Optional external profile sends synthetic telemetry to a topic and consumes it using a group ID.
 */
@Component
@Profile("external & !manager-only & !handler-only & !service-only & !route-test")
public class KafkaRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Publish synthetic telemetry to Kafka; broker address is configured externally.
        from("direct:kafka-demo").routeId("lab-kafka-producer")
            .to("kafka:isw.telemetry?brokers={{lab.kafka.brokers}}");
        // Consume using a group ID and record the event in the shared audit route.
        from("kafka:isw.telemetry?brokers={{lab.kafka.brokers}}&groupId=isw-lab&autoOffsetReset=earliest")
            .routeId("lab-kafka-consumer").to("direct:audit");
    }
}
