package com.example.isw.integration;

import com.example.isw.contract.runmanager.RunRequest;
import com.example.isw.runmanager.store.RunStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.camel.ProducerTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import java.time.Duration;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LocalFlowTest {
    @Autowired ProducerTemplate template;
    @Autowired RunStore store;
    @Autowired ObjectMapper mapper;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Test void inOutDemoReturnsSynchronousReply() {
        Object result = template.requestBody("direct:inout-demo", "PUMP-42");
        assertInstanceOf(Map.class, result);
        Map<?, ?> reply = (Map<?, ?>) result;
        assertEquals("PUMP-42", reply.get("sku"));
        assertEquals(true, reply.get("available"));
        assertEquals("demo-inventory", reply.get("source"));
    }
    @Test void roundTripThroughFourAsyncQueues() throws Exception {
        // Use the same business ID across the four asynchronous SEDA queues.
        var req = new RunRequest("TEST-ROUNDTRIP","TEST-INST","OPEN_DRAWER",Map.of("drawerId",1));
        String json = mapper.writeValueAsString(req);
        template.requestBody("direct:validate-submit",json);
        assertTrue(store.register(req));
        template.sendBody("direct:submit",json);
        // Poll for eventual response; bounded timeout prevents a hanging test.
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (store.get(req.requestId()).response() == null && System.nanoTime() < deadline) Thread.sleep(50);
        var entry = store.get(req.requestId());
        assertNotNull(entry.response(), "No response arrived; inspect route logs");
        assertEquals("SUCCESS",entry.status());
        assertEquals("OPEN",entry.response().drawerStatus());
        assertFalse(store.register(req));
    }
    @Test void rejectsBadSchema() {
        assertThrows(Exception.class, () -> template.requestBody("direct:validate-submit","{\"operation\":\"START_RUN\"}"));
    }
    @Test void rollsBackBothTables() {
        // Cause failure after both SQL inserts to verify atomic rollback.
        var headers = Map.<String,Object>of("id","ROLLBACK-TEST","payload","sample","fail",true);
        assertThrows(Exception.class, () -> template.sendBodyAndHeaders("direct:outbox-tx","sample",headers));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM lab_commands WHERE id = ?", Integer.class, "ROLLBACK-TEST"));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM lab_outbox WHERE id = ?", Integer.class, "ROLLBACK-TEST"));
    }
}
