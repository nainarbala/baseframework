package com.example.isw.contract.icservice;

/**
 * Topics 8, 11 — nested simulated operation result.
 * <p>Why: Contains the illustrative result code, message and reported instrument state.
 */
public record Result(int code, String message, String drawerStatus, String runStatus) {}
