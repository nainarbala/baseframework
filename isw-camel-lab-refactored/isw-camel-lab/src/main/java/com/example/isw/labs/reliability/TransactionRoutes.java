package com.example.isw.labs.reliability;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topic 21 — JDBC transaction and outbox persistence demonstration.
 * <p>Why: Writes a command and outbox row in one transaction, then optionally throws to show atomic rollback. This does not implement an outbox relay.
 */
@Component
@Profile("!manager-only & !handler-only & !service-only & !route-test")
public class TransactionRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Begin a database-only transaction for command plus outbox record.
        from("direct:outbox-tx").routeId("lab-outbox-transaction")
            // Resolve the Spring transaction policy registered in LabConfiguration.
            .transacted("labTx")
            .to("sql:INSERT INTO lab_commands (id,payload) VALUES (:#id,:#payload)")
            // Write the event in the same transaction as the command.
            .to("sql:INSERT INTO lab_outbox (id,payload) VALUES (:#id,:#payload)")
            .process(e -> {
                // Throw after both writes to demonstrate rollback of both rows.
                if (Boolean.TRUE.equals(e.getMessage().getHeader("fail", Boolean.class)))
                    throw new IllegalStateException("Intentional rollback");
            });
        // Inspect outbox rows; a publisher/relay is not implemented.
        from("direct:outbox-list").routeId("lab-outbox-list")
            .to("sql:SELECT id,payload FROM lab_outbox ORDER BY id");
    }
}
