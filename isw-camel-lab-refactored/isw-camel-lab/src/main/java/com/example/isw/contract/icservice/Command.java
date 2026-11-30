package com.example.isw.contract.icservice;

/**
 * Topics 8, 11 — nested IC Service command DTO.
 * <p>Why: Maps operation-specific inputs into the command names and fields expected by the simulated IC Service.
 */
public record Command(String name, Integer drawerNumber, String runId) {}
