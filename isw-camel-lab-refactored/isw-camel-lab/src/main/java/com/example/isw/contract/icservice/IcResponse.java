package com.example.isw.contract.icservice;

/**
 * Topics 5, 11, 24 — IC Service response envelope.
 * <p>Why: Preserves correlationId across RabbitMQ and reports the executed command name and outcome.
 */
public record IcResponse(String correlationId, String deviceId, String commandName, Result result) {}
