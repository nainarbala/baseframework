package com.example.isw.labs.rest;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topic 17 — Camel REST DSL.
 * <p>Why: Shows the alternative to Spring MVC using platform-http to expose a harmless GET endpoint.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class RestDslRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Use the embedded HTTP server through Camel platform-http.
        restConfiguration().component("platform-http");
        // Map HTTP GET to a direct route, rather than a Spring MVC controller.
        rest("/camel-api").get("/ping").produces("text/plain").to("direct:rest-ping");
        // Return harmless text as the HTTP response body.
        from("direct:rest-ping").routeId("lab-rest-ping").setBody(constant("Camel REST DSL is running"));
    }
}
