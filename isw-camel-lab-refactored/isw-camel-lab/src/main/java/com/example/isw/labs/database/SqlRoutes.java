package com.example.isw.labs.database;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topic 19 — SQL component.
 * <p>Why: Shows parameterized insert and query with Spring Boot H2 DataSource; named parameters avoid concatenating untrusted SQL.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class SqlRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Insert using named parameters bound from message headers.
        from("direct:db-insert").routeId("lab-sql-insert")
            .to("sql:INSERT INTO lab_commands (id,payload) VALUES (:#id,:#payload)");
        // Query persisted rows for inspection in the UI.
        from("direct:db-list").routeId("lab-sql-list")
            .to("sql:SELECT id,payload FROM lab_commands ORDER BY id");
    }
}
