package com.example.isw.ichandler.route;

import com.example.isw.contract.icservice.IcResponse;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.apache.camel.ExchangePattern;
import org.apache.camel.model.dataformat.JsonLibrary;

/**
 * Topics 4, 5, 8, 11, 24 — IC Handler response pipeline.
 * <p>Why: Consumes a new Exchange for the IC Service response, translates it to the Run Manager contract and publishes the result. Correlation survives via JSON, not local Exchange properties.
 */
@Component
@Profile("!manager-only & !service-only & !route-test")
public class InstrumentResponseRoute extends RouteBuilder {
    @Override
    public void configure() {
        // Never automatically replay instrument operations; broker failure policy is separate.
        errorHandler(defaultErrorHandler().maximumRedeliveries(0));

        from("{{lab.response.in}}")
            // Stable route ID for logs, management and AdviceWith tests.
            .routeId("instrument-response-route")
            // One-way messaging; the reply is an independent broker message.
            .setExchangePattern(ExchangePattern.InOnly)
            // Normalize incoming byte[] or other body types before validating JSON.
            .convertBodyTo(String.class)
            // Check incoming JSON schema before deserialization.
            .to("json-validator:schemas/ic-response.json")
            // Jackson converts the JSON into a typed record for the mapper.
            .unmarshal().json(JsonLibrary.Jackson, IcResponse.class)
            // Invoke the stateless Message Translator; its return value replaces the body.
            .bean("contractMapper", "toRun")
            // Convert destination DTO back into JSON.
            .marshal().json(JsonLibrary.Jackson)
            .convertBodyTo(String.class)
            // Validate the translated destination contract before sending.
            .to("json-validator:schemas/run-response.json")
            // Remove inbound broker headers; do not leak original routing metadata.
            .removeHeaders("*")
            // Mark the outgoing payload as JSON.
            .setHeader("Content-Type", constant("application/json"))
            .log("IC Handler response: ${body}")
            // Resolve the configured channel (SEDA or RabbitMQ) and publish.
            .to("{{lab.result.out}}");
    }
}
