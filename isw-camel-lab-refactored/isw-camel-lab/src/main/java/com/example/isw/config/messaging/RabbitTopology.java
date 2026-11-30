package com.example.isw.config.messaging;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Topics 6, 16, 18 — RabbitMQ topology configuration.
 * <p>Why: Declares the durable direct exchange, queues, bindings and dead-letter exchange once the rabbit profile is active. All role-specific JVMs declare the same topology.
 */
@Configuration
@Profile("rabbit")
public class RabbitTopology {
    @Bean public Declarables iswTopology() {
        // Direct exchange routes by exact routing-key match.
        DirectExchange exchange = new DirectExchange("isw.exchange", true, false);
        // Separate dead-letter exchange for rejected messages.
        DirectExchange dead = new DirectExchange("isw.dead", true, false);
        Queue deadQueue = QueueBuilder.durable("isw.failed").build();
        List<Declarable> all = new ArrayList<>(List.of(exchange, dead, deadQueue,
                BindingBuilder.bind(deadQueue).to(dead).with("failed")));
        // Four directional channels; each queue has its own consumer responsibility.
        String[][] links = {{"ic.handler.requests", "run.request"}, {"ic.service.commands", "ic.command"},
            {"ic.handler.responses", "ic.response"}, {"run.manager.responses", "run.response"}};
        for (String[] link : links) {
            // Durable queue retains broker metadata across restart; actual message durability also depends on publication settings.
            Queue queue = QueueBuilder.durable(link[0]).deadLetterExchange("isw.dead")
                    .deadLetterRoutingKey("failed").build();
            all.add(queue);
            all.add(BindingBuilder.bind(queue).to(exchange).with(link[1]));
        }
        return new Declarables(all);
    }
}
