# Refactor verification

Performed in the authoring environment with JDK 21:

- Compiled all six contract records, ContractMapper and InstrumentSimulator.
- Ran a standalone assertion-based smoke test for correlation, drawer opening, rejection of start with an open drawer, close, start, duplicate cached result and conflicting request ID.
- Compared original and revised route definitions: all 38 original route IDs and 38 consumer endpoints remain; one new `lab-invalid-input` / `direct:invalid-input` was added.
- Checked Java package declarations against paths, internal Java imports against actual source files, JSON parsing, four JSON schemas, valid/invalid sample requests, POM XML, Compose YAML and Markdown source links.

Not performed: full Maven dependency resolution, JUnit suite, Spring Boot startup, actual broker or network exercises. Maven and Docker are unavailable here. The refactor is source intended for local execution, not a tested application binary. Run `mvn clean test` first in VS Code.
