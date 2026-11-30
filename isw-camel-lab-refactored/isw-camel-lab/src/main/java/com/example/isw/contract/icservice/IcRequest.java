package com.example.isw.contract.icservice;

/**
 * Topics 5, 11, 24 — IC Service command envelope.
 * <p>Why: Carries the business correlationId, deviceId and nested command in the destination schema.
 */
public record IcRequest(String correlationId, String deviceId, Command command) {}
