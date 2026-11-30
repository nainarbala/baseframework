package com.example.isw.runmanager.route;

import com.example.isw.contract.runmanager.RunResponse;
import org.apache.camel.ExchangePattern;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topics 4, 6, 7, 24 — Run Manager messaging routes.
 * <p>Why: Separates request publication and response consumption because instrument operations finish asynchronously. Transport addresses come from properties so local SEDA and RabbitMQ use identical logic.
 */
@Component
@Profile("!handler-only & !service-only & !route-test")
public class ManagerRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // No automatic Camel replay of instrument commands.
        errorHandler(defaultErrorHandler().maximumRedeliveries(0));
        // Validate via Camel before HTTP submission is accepted.
        from("direct:validate-submit").routeId("run-manager-validation")
            .to("json-validator:schemas/run-request.json");
        // ProducerTemplate calls this internal endpoint; it is not a broker.
        from("direct:submit").routeId("run-manager-submit")
            // One-way publication; a separate result consumer receives the business reply.
            .setExchangePattern(ExchangePattern.InOnly)
            // Discard incoming transport metadata to avoid accidental routing overrides.
            .removeHeaders("*")
            .setHeader("Content-Type", constant("application/json"))
            .log("Run Manager request: ${body}")
            // Property resolves to SEDA locally or RabbitMQ in rabbit mode.
            .to("{{lab.request.out}}");
        // Asynchronous response consumer creates a separate processing Exchange.
        from("{{lab.result.in}}").routeId("run-manager-results")
            .setExchangePattern(ExchangePattern.InOnly)
            .convertBodyTo(String.class)
            .to("json-validator:schemas/run-response.json")
            .unmarshal().json(JsonLibrary.Jackson, RunResponse.class)
            // Match response to an existing request and update the command lifecycle.
            .bean("runStore", "complete");
    }
}
