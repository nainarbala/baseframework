package com.example.isw.icservice.route;

import com.example.isw.contract.icservice.IcRequest;
import com.example.isw.contract.icservice.IcResponse;
import org.apache.camel.ExchangePattern;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topics 7, 8, 24 — IC Service consumer and response publisher.
 * <p>Why: Deserializes the IC contract, invokes the simulated hardware adapter, and publishes a separate response. This is not the real device protocol.
 */
@Component
@Profile("!manager-only & !handler-only & !route-test")
public class ServiceRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Do not replay a physical operation merely because a response was lost.
        errorHandler(defaultErrorHandler().maximumRedeliveries(0));
        // Read the IC-specific channel, not the Run Manager source queue.
        from("{{lab.command.in}}")
            .routeId("ic-service-simulator")
            .setExchangePattern(ExchangePattern.InOnly)
            .convertBodyTo(String.class)
            // Validate destination contract again at the receiving service boundary.
            .to("json-validator:schemas/ic-request.json")
            // Deserialize JSON to the IC DTO before calling Java logic.
            .unmarshal().json(JsonLibrary.Jackson, IcRequest.class)
            // Invoke only the simulator; the returned IcResponse replaces the message body.
            .bean("instrumentSimulator", "execute")
            // Convert the returned DTO to JSON for transport.
            .marshal().json(JsonLibrary.Jackson)
            .convertBodyTo(String.class)
            // Verify response contract before publishing.
            .to("json-validator:schemas/ic-response.json")
            .removeHeaders("*")
            .setHeader("Content-Type", constant("application/json"))
            .log("IC Service simulator: ${body}")
            // Publish an independent response; do not rely on the original Exchange.
            .to("{{lab.response.out}}");
    }
}
