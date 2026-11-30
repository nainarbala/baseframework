package com.example.isw;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Topic 9 — Spring Boot entry point.
 * <p>Why: Kept at the root package so Spring scans every feature package automatically. Do not move it into a subpackage without configuring component scanning.
 */
@SpringBootApplication
public class IswApplication {
    public static void main(String[] args) { SpringApplication.run(IswApplication.class, args); }
}
