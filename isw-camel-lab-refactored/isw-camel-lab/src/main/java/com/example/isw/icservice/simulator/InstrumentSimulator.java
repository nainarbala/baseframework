package com.example.isw.icservice.simulator;

import com.example.isw.contract.icservice.IcRequest;
import com.example.isw.contract.icservice.IcResponse;
import com.example.isw.contract.icservice.Result;
import java.util.HashMap;
import java.util.Map;

/**
 * Topics 20, 21, 24 — simulated instrument state and duplicate detection.
 * <p>Why: Never connects to actual hardware. The synchronized method makes state changes and duplicate checks atomic in this JVM, at the cost of serializing all instruments. In-memory state is lost on restart.
 */
public class InstrumentSimulator {
    private record State(boolean open, boolean running) {}
    private record Executed(IcRequest command, IcResponse response) {}
    private final Map<String, State> devices = new HashMap<>();
    private final Map<String, Executed> executed = new HashMap<>();

    // The single monitor serializes all simulated commands in this JVM.
    public synchronized IcResponse execute(IcRequest request) {
        // Check duplicates before applying a simulated state transition.
        Executed previous = executed.get(request.correlationId());
        if (previous != null) {
            if (!previous.command().equals(request)) throw new IllegalArgumentException("Conflicting correlation ID");
            return previous.response(); // duplicate: return same outcome, do not execute again
        }
        // New virtual instruments start with a closed drawer and idle run.
        State state = devices.getOrDefault(request.deviceId(), new State(false, false));
        String name = request.command().name();
        int code = 0;
        String message;
        // Simulated state machine rejects incompatible commands; real interlocks belong to the device.
        switch (name) {
            case "OpenDrawer" -> {
                if (state.running()) { code = 1; message = "Drawer cannot open while run is active"; }
                else { state = new State(true, false); message = "Drawer open"; }
            }
            case "CloseDrawer" -> { state = new State(false, state.running()); message = "Drawer closed"; }
            case "StartRun" -> {
                if (state.open() || state.running()) { code = 1; message = "Run requires closed drawer and idle device"; }
                else { state = new State(false, true); message = "Run started"; }
            }
            case "StopRun" -> { state = new State(state.open(), false); message = "Run stopped"; }
            case "GetStatus" -> message = "Current simulated state";
            default -> { code = 1; message = "Unsupported command"; }
        }
        // Store state and cached response in memory under the same JVM monitor.
        devices.put(request.deviceId(), state);
        IcResponse response = new IcResponse(request.correlationId(), request.deviceId(), name,
                new Result(code, message, state.open() ? "OPEN" : "CLOSED", state.running() ? "RUNNING" : "IDLE"));
        // Cache the original historical response for exact duplicate commands.
        executed.put(request.correlationId(), new Executed(request, response));
        return response;
    }
}
