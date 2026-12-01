package com.example.isw.ichandler.route;

import com.example.isw.contract.runmanager.RunRequest;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.apache.camel.ExchangePattern;
import org.apache.camel.LoggingLevel;
import org.apache.camel.model.dataformat.JsonLibrary;

/**
 * Topics 1, 2, 4, 5, 8, 11, 12, 24 — IC Handler request pipeline.
 * <p>
 * Why: Receives Run Manager JSON, validates, translates and publishes IC
 * Service JSON. Uses asynchronous InOnly messaging and preserves the business
 * ID in the payload.
 */
@Component
@Profile("!manager-only & !service-only & !route-test")
public class InstrumentRequestRoute extends RouteBuilder {
    @Override
    public void configure() {
        // Never automatically replay instrument operations; broker failure policy is
        // separate.
        errorHandler(defaultErrorHandler().maximumRedeliveries(0));

        from("{{lab.request.in}}")
                // Stable route ID for logs, management and AdviceWith tests.
                .routeId("instrument-request-route")
                // One-way messaging; the reply is an independent broker message.
                .setExchangePattern(ExchangePattern.InOnly)
                // Normalize incoming byte[] or other body types before validating JSON.
                .convertBodyTo(String.class)
                // Print the raw incoming JSON at debug level before validation and processing.
                .log(LoggingLevel.DEBUG, "Incoming IC request [${exchangeId}]: ${body}")
                // Check incoming JSON schema before deserialization.
                .to("json-validator:schemas/run-request.json")
                // Jackson converts the JSON into a typed record for the mapper.
                .unmarshal().json(JsonLibrary.Jackson, RunRequest.class)
                // Processor accesses Camel-specific metadata on the Exchange.
                .process(e -> {
                    RunRequest request = e.getMessage().getBody(RunRequest.class);
                    // Local processing state: this property does not travel through RabbitMQ.
                    e.setProperty("requestId", request.requestId());
                    // Message metadata for content-based routing inside this route.
                    e.getMessage().setHeader("operation", request.operation());
                })
                // Select logging branch by operation; both continue to the same translator.
                .choice()
                .when(header("operation").isEqualTo("START_RUN")).log("Run command ${exchangeProperty.requestId}")
                .otherwise().log("Instrument command ${exchangeProperty.requestId}")
                .end()
                // Invoke the stateless Message Translator; its return value replaces the body.
                .bean("contractMapper", "toIc")
                // Convert destination DTO back into JSON.
                .marshal().json(JsonLibrary.Jackson)
                .convertBodyTo(String.class)
                // Validate the translated destination contract before sending.
                .to("json-validator:schemas/ic-request.json")
                // Remove inbound broker headers; do not leak original routing metadata.
                .removeHeaders("*")
                // Mark the outgoing payload as JSON.
                .setHeader("Content-Type", constant("application/json"))
                .log("IC Handler command: ${body}")
                // Resolve the configured channel (SEDA or RabbitMQ) and publish.
                .to("{{lab.command.out}}").id("publish-ic-command");
    }
}
