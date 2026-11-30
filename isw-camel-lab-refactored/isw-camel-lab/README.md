# ISW Camel Lab — hands-on integration training

A learning-only Java 21 / Spring Boot 3.5.15 / Apache Camel 4.18.3 LTS project based on the described Run Manager → IC Handler → IC Service flow. All instrument actions are simulated; no physical device, patient information or actual ISW code is included. LIS Handler is deliberately excluded until its contract is known.

## 0. Navigate the reorganized source

Start with [Package guide and topic index](docs/PACKAGE-GUIDE.md). Each Java package contains `package-info.java`; each class has a topic-numbered Javadoc explaining its purpose, and important DSL steps have inline comments. Use Ctrl+P to jump to any class or F12 to navigate to definitions. The application class stays at the root to preserve Spring component scanning.

## 1. Open in VS Code

1. Install JDK 21 and Maven 3.9+; verify `java -version` and `mvn -version` in a new terminal. Docker Desktop is optional for the first lab.
2. Extract the ZIP and open the **isw-camel-lab** folder (the folder containing `pom.xml`) in VS Code. Accept the recommended Java Extension Pack, Spring Boot Extension Pack and REST Client extensions.
3. In the integrated terminal, run `mvn clean test`. Maven needs internet access on its first run to download dependencies.
4. Launch the **ISW: local (no Docker)** configuration using Run and Debug, or execute:

```sh
mvn spring-boot:run
```

5. Open **http://localhost:8080/** in your browser. This is a built-in playground, not a separate frontend project. Select OPEN_DRAWER, send the JSON and poll for the result. Try START_RUN while the drawer is open; it should be rejected. Then CLOSE_DRAWER, wait for success, START_RUN and STOP_RUN. Generate a new request ID for each new operation. Reuse the exact same ID and payload to study duplicate handling.

Alternatively, open `requests.http` in VS Code and use Send Request above each request. From a shell, use:

```sh
curl -X POST http://localhost:8080/api/commands -H 'Content-Type: application/json' --data-binary @samples/01-open-drawer.json
curl http://localhost:8080/api/commands/REQ-001
```

On Windows PowerShell use `curl.exe` instead of `curl` if curl is an alias, or use the UI. `POST` returns HTTP 202 when accepted; poll `GET /api/commands/{id}` for the eventual result. Status may already be SUCCESS by the time you receive the 202. A PENDING or UNKNOWN result does not imply a failed hardware operation.

## 2. Architecture

```mermaid
sequenceDiagram
    actor User
    participant RM as Run Manager
    participant MQ as SEDA or RabbitMQ
    participant IH as IC Handler
    participant IC as IC Service simulator
    User->>RM: POST OPEN_DRAWER (Run JSON)
    RM->>MQ: run.request
    RM-->>User: HTTP 202
    MQ->>IH: Run Manager schema
    IH->>IH: Validate, unmarshal, map, marshal, validate
    IH->>MQ: ic.command (IC schema)
    MQ->>IC: IC Service command
    IC->>IC: Simulate instrument state transition
    IC->>MQ: ic.response
    MQ->>IH: IC response JSON
    IH->>IH: Translate response
    IH->>MQ: run.response
    MQ->>RM: Run Manager response JSON
    User->>RM: GET by requestId
    RM-->>User: SUCCESS / REJECTED / PENDING / UNKNOWN
```

The main application has three logical services, each with its own feature packages and separate route classes. The default mode uses four in-memory SEDA channels. Rabbit mode uses actual AMQP queues. Optional role profiles run the same JAR in three independent JVMs. The return path to Run Manager, names, schemas and safety rules are training assumptions, not a confirmed description of the real application.

**Important distinction:** SEDA is asynchronous but not a durable broker. Camel Exchange properties are local processing state and are not serialized into RabbitMQ. The JSON requestId/correlationId is the cross-service identifier.

## 3. Real RabbitMQ mode

Stop the local application first. With Docker running:

```sh
docker compose up -d rabbitmq
docker compose ps
mvn spring-boot:run -Dspring-boot.run.profiles=rabbit
```

In PowerShell quote `"-Dspring-boot.run.profiles=rabbit"` if Maven misinterprets the argument. Open http://localhost:15672 (lab / labpass). Queue/exchange bindings are declared by `RabbitTopology.java`. Open http://localhost:8080 and send commands again. The broker queues are:

| Routing key | Queue | Consumer |
|---|---|---|
| run.request | ic.handler.requests | IC Handler |
| ic.command | ic.service.commands | IC Service |
| ic.response | ic.handler.responses | IC Handler |
| run.response | run.manager.responses | Run Manager |
| failed (isw.dead exchange) | isw.failed | Inspect manually |

Each normal queue is bound to `isw.exchange`, with `isw.dead` configured for rejected deliveries. Publisher confirms mean broker acceptance, not hardware execution or guaranteed routing to a queue. The demo does not implement a mandatory-return reconciliation workflow. Spring Rabbit listener retry is configured for one total attempt; hardware routes use no Camel retry. For a broker DLQ exercise, publish malformed JSON directly to `isw.exchange` with `run.request` in the Rabbit management UI; inspect `isw.failed`. Invalid JSON submitted through HTTP is rejected earlier (400), not sent to the broker.

### Optional: three separate JVMs

Stop the all-in-one app, leave RabbitMQ running. Build once:

```sh
mvn clean package
```

Open three terminals, start handler, service and manager in that order:

```sh
java -jar target/isw-camel-lab-1.0.0.jar --spring.profiles.active=rabbit,handler-only --server.port=8081
```
```sh
java -jar target/isw-camel-lab-1.0.0.jar --spring.profiles.active=rabbit,service-only --server.port=8082
```
```sh
java -jar target/isw-camel-lab-1.0.0.jar --spring.profiles.active=rabbit,manager-only --server.port=8080
```

Equivalent VS Code launch configurations are included. Use the commands section of the browser on port 8080; the EIP lab API exists only in all-in-one mode. Do not run role-only profiles without `rabbit`: SEDA cannot communicate across JVMs. Do not run all-in-one Rabbit mode simultaneously with role-specific instances or you will create competing consumers. The simulator and manager state are in memory, so restart resets them; old broker deliveries can remain. Use a clean dedicated broker before a new exercise.

## 4. Other hands-on labs

The browser EIP panel and `requests.http` exercise the code in the focused packages under `labs` (routing, error handling, database, reliability, REST, and more). See [25-topic study guide](docs/LEARNING-GUIDE.md) for exact source locations, breakpoint suggestions, input, expected result and interview prompts.

Optional TCP (no Docker): stop previous app and start with `mvn spring-boot:run -Dspring-boot.run.profiles=tcp`; run `tcp-demo` from browser. Netty listens only on loopback port 19090 and echoes a text-line message. This is not an assumed actual IC Service protocol.

Optional Kafka, JMS (ActiveMQ Artemis) and SFTP: start the optional containers using `docker compose --profile external up -d`; wait for services to be ready; start the app with `mvn spring-boot:run -Dspring-boot.run.profiles=external`. The three services use local ports 9092, 61616 and 2222. Run `kafka-demo`, `jms-demo`, `sftp-demo` from the browser. Kafka/JMS consumers add received messages to the events list; SFTP uploads `lab-report.txt` into the disposable server's upload directory. See guide for individual checks. `external` and `rabbit` may be combined using comma-separated profiles. These integrations require downloadable images and open ports; they are not required for the core labs. SFTP host-key verification is disabled **only** for this disposable loopback server; use verified host keys in real systems.

Stop apps with Ctrl+C, then `docker compose --profile external down`. Only for this disposable broker, use `docker compose --profile external down -v` if you want to delete stored lab data. No commands should be pointed at production.

## 5. Tests and verification status

```sh
mvn clean test
mvn clean package
```

Included JUnit tests cover mapper, simulator state and duplicate behavior, a local SEDA round trip, schema rejection, transaction rollback, and AdviceWith/MockEndpoint output checks. The reorganized standalone Java contracts, mapper and simulator were compiled and exercised with JDK 21; schema/sample JSON, project XML, source paths, and preservation of original route IDs were statically checked. The full Maven build, JUnit suite, Spring application startup, and Docker/broker/network integration were **not** run here (Maven and Docker are unavailable and Maven Central DNS is blocked). This revision preserves the original dependency versions and launch modes. It adds one harmless `invalid-input` exception exercise and separates the route builders and DTOs; it does not change the actual instrument simulation or add real hardware access. This is source intended to run locally, not a prevalidated binary. Run the tests first and inspect the initial error if dependencies or runtime startup fail.

## 6. What is not production-ready

No real hardware, no real patient/result data, no LIS connection, no authentication beyond loopback demo credentials, no durable manager correlation or simulator deduplication, no distributed ordering or real safety interlocks, no guaranteed end-to-end exactly-once, no automated reconciliation or outbox relay. The H2 transaction lab writes command + outbox rows only; it does not publish those rows. Logs intentionally contain synthetic JSON. The sample is a training scaffold, not a hardware-control deployment.

Versions intentionally use the documented Camel 4.18.3 / Spring Boot 3.5.15 pairing (rather than the newer Camel 4.22 line, which uses Spring Boot 4). See https://camel.apache.org/releases/release-4.18.3/ and https://camel.apache.org/components/4.18.x/.
