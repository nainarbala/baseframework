package com.example.isw.contract.runmanager;

import java.util.Map;

/**
 * Topics 5, 8, 11 — Run Manager input DTO.
 * <p>Why: Represents the source JSON contract; requestId is the business correlation key. A record makes the fields final, but the parameters map itself is not deeply immutable.
 */
public record RunRequest(String requestId, String instrumentId, String operation,
                         Map<String, Object> parameters) {}
