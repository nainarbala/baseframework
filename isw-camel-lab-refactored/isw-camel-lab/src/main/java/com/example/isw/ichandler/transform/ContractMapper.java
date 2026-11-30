package com.example.isw.ichandler.transform;

import com.example.isw.contract.icservice.Command;
import com.example.isw.contract.icservice.IcRequest;
import com.example.isw.contract.icservice.IcResponse;
import com.example.isw.contract.icservice.Result;
import com.example.isw.contract.runmanager.RunRequest;
import com.example.isw.contract.runmanager.RunResponse;

/**
 * Topics 8, 11, 24 — Message Translator pattern.
 * <p>Why: A plain Java bean maps between the two JSON contracts via DTOs. Keeping it independent of Exchange makes it easy to unit test and safe to reuse across threads.
 */
public class ContractMapper {
    public IcRequest toIc(RunRequest r) {
        // Translate business operation codes into the destination contract names.
        String name = switch (r.operation()) {
            case "OPEN_DRAWER" -> "OpenDrawer";
            case "CLOSE_DRAWER" -> "CloseDrawer";
            case "START_RUN" -> "StartRun";
            case "STOP_RUN" -> "StopRun";
            case "GET_STATUS" -> "GetStatus";
            default -> throw new IllegalArgumentException("Unsupported operation");
        };
        // Only drawer operations carry a drawer number; schema checks required inputs first.
        Integer drawer = switch (r.operation()) {
            case "OPEN_DRAWER", "CLOSE_DRAWER" -> ((Number) r.parameters().get("drawerId")).intValue();
            default -> null;
        };
        // Only START_RUN requires a run identifier.
        String run = "START_RUN".equals(r.operation()) ? (String) r.parameters().get("runId") : null;
        // Preserve the business ID while renaming requestId/instrumentId for the IC schema.
        return new IcRequest(r.requestId(), r.instrumentId(), new Command(name, drawer, run));
    }
    public RunResponse toRun(IcResponse r) {
        // Reverse-map the IC command name back to the Run Manager operation.
        String operation = switch (r.commandName()) {
            case "OpenDrawer" -> "OPEN_DRAWER";
            case "CloseDrawer" -> "CLOSE_DRAWER";
            case "StartRun" -> "START_RUN";
            case "StopRun" -> "STOP_RUN";
            case "GetStatus" -> "GET_STATUS";
            default -> throw new IllegalArgumentException("Unsupported response command");
        };
        // Map simulated result code and reported state into the source service format.
        Result result = r.result();
        return new RunResponse(r.correlationId(), r.deviceId(), operation,
                result.code() == 0 ? "SUCCESS" : "REJECTED", result.message(),
                result.drawerStatus(), result.runStatus());
    }
}
