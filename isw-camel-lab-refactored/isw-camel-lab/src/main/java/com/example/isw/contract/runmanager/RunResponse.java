package com.example.isw.contract.runmanager;

/**
 * Topics 5, 11, 24 — Run Manager output DTO.
 * <p>Why: Represents the translated instrument outcome and carries the original requestId for asynchronous matching.
 */
public record RunResponse(String requestId, String instrumentId, String operation,
                          String status, String message, String drawerStatus, String runStatus) {}
