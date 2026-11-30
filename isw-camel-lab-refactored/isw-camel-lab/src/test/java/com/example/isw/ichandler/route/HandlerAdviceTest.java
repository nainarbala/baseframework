package com.example.isw.ichandler.route;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.builder.AdviceWith;
import org.apache.camel.component.mock.MockEndpoint;
import org.apache.camel.test.spring.junit5.CamelSpringBootTest;
import org.apache.camel.test.spring.junit5.UseAdviceWith;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import static org.junit.jupiter.api.Assertions.*;

@CamelSpringBootTest
@UseAdviceWith
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class HandlerAdviceTest {
    @Autowired CamelContext context;
    @Autowired ProducerTemplate template;
    @Autowired ObjectMapper mapper;
    @Test void validatesAndTransformsWithoutBroker() throws Exception {
        // Replace transport endpoints before startup; test the real handler route without a broker.
        AdviceWith.adviceWith(context,"instrument-request-route", a -> {
            a.replaceFromWith("direct:advice-input");
            a.weaveById("publish-ic-command").replace().to("mock:ic-service");
        });
        // Start only after AdviceWith has changed the route model.
        context.start();
        MockEndpoint mock = context.getEndpoint("mock:ic-service",MockEndpoint.class);
        mock.expectedMessageCount(1);
        template.sendBody("direct:advice-input", """
            {"requestId":"ADVICE-1","instrumentId":"INST-01","operation":"OPEN_DRAWER","parameters":{"drawerId":1}}
            """);
        // Verify the outgoing exchange reached the mock exactly once.
        mock.assertIsSatisfied();
        var json = mapper.readTree(mock.getExchanges().get(0).getMessage().getBody(String.class));
        assertEquals("ADVICE-1",json.get("correlationId").asText());
        assertEquals("OpenDrawer",json.at("/command/name").asText());
        assertEquals(1,json.at("/command/drawerNumber").asInt());
        assertFalse(json.has("requestId"));
    }
}
