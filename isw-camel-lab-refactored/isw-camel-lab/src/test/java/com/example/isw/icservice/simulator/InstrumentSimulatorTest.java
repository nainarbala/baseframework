package com.example.isw.icservice.simulator;

import com.example.isw.ichandler.transform.ContractMapper;
import com.example.isw.contract.icservice.IcRequest;
import com.example.isw.contract.runmanager.RunRequest;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class InstrumentSimulatorTest {
    private final ContractMapper mapper = new ContractMapper();
    private final InstrumentSimulator simulator = new InstrumentSimulator();
    private IcRequest command(String id, String operation, Map<String,Object> params) {
        return mapper.toIc(new RunRequest(id,"INST-01",operation,params));
    }
    @Test void mapsContractsAndPreservesId() {
        var ic = command("A","OPEN_DRAWER",Map.of("drawerId",1));
        assertEquals("A",ic.correlationId());
        assertEquals("OpenDrawer",ic.command().name());
        assertEquals(1,ic.command().drawerNumber());
        assertEquals("OPEN_DRAWER",mapper.toRun(simulator.execute(ic)).operation());
    }
    @Test void enforcesStateAndDeduplicates() {
        // Create a simulated command without Camel or Spring.
        var open = command("A","OPEN_DRAWER",Map.of("drawerId",1));
        var first = simulator.execute(open);
        assertEquals("OPEN",first.result().drawerStatus());
        assertEquals(1,simulator.execute(command("B","START_RUN",Map.of("runId","R"))).result().code());
        simulator.execute(command("C","CLOSE_DRAWER",Map.of("drawerId",1)));
        assertEquals(0,simulator.execute(command("D","START_RUN",Map.of("runId","R"))).result().code());
        assertEquals(first,simulator.execute(open)); // cached historical result, no new drawer movement
        var state = simulator.execute(command("E","GET_STATUS",Map.of()));
        assertEquals("CLOSED",state.result().drawerStatus());
        assertEquals("RUNNING",state.result().runStatus());
        assertThrows(IllegalArgumentException.class, () -> simulator.execute(command("A","GET_STATUS",Map.of())));
    }
}
