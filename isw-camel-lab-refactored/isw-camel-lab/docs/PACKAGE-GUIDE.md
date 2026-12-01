# Package guide — ISW Camel Lab

The application is organized by **feature first**, with separate learning labs grouped by concept. This avoids duplicating working code into 25 numbered packages. The topic index below still gives every topic its own starting point. Open this Markdown file in VS Code using Ctrl+Shift+V, then click the Java links.

## Architecture and dependency direction

```text
com.example.isw (Spring Boot scanning root)
    |
    +-- runmanager [API -> route -> async channel; store tracks response]
    +-- ichandler  [request route -> mapper -> async channel; response route]
    +-- icservice  [route -> instrument simulator -> async channel]
    +-- contract   [Run Manager DTOs | IC Service DTOs]
    +-- config     [Spring bean registry | RabbitMQ topology]
    +-- labs       [isolated exercises and harmless event sinks]

Run Manager -> channel -> IC Handler -> channel -> IC Service
Run Manager <- channel <- IC Handler <- channel <- IC Service

Local channel = SEDA; rabbit profile = RabbitMQ.
Labs do NOT send real instrument commands.
```

## Source layout

```text
com/example/isw/
├── config/
│   ├── messaging/
│   │   └── RabbitTopology.java
│   └── LabConfiguration.java
├── contract/
│   ├── icservice/
│   │   ├── Command.java
│   │   ├── IcRequest.java
│   │   ├── IcResponse.java
│   │   └── Result.java
│   └── runmanager/
│       ├── RunRequest.java
│       └── RunResponse.java
├── ichandler/
│   ├── route/
│   │   ├── InstrumentRequestRoute.java
│   │   └── InstrumentResponseRoute.java
│   └── transform/
│       └── ContractMapper.java
├── icservice/
│   ├── route/
│   │   └── ServiceRoutes.java
│   └── simulator/
│       └── InstrumentSimulator.java
├── labs/
│   ├── api/
│   │   └── LabController.java
│   ├── components/
│   │   ├── DirectSedaRoutes.java
│   │   └── TimerFileRoutes.java
│   ├── database/
│   │   └── SqlRoutes.java
│   ├── eip/
│   │   ├── composition/
│   │   │   └── SplitAggregateMulticastRoutes.java
│   │   ├── dynamic/
│   │   │   └── DynamicRoutingRoutes.java
│   │   └── routing/
│   │       └── ChoiceFilterRoutes.java
│   ├── errorhandling/
│   │   ├── ExceptionRoutes.java
│   │   └── RetryRoutes.java
│   ├── exchange/
│   │   ├── ExchangeInspectionRoutes.java
│   │   └── InOutDemoRoutes.java
│   ├── filetransfer/
│   │   └── SftpRoutes.java
│   ├── messaging/
│   │   ├── JmsRoutes.java
│   │   └── KafkaRoutes.java
│   ├── reliability/
│   │   ├── IdempotentRoutes.java
│   │   └── TransactionRoutes.java
│   ├── rest/
│   │   └── RestDslRoutes.java
│   ├── support/
│   │   ├── AuditRoutes.java
│   │   └── LabEvents.java
│   └── tcp/
│       └── TcpRoutes.java
├── runmanager/
│   ├── api/
│   │   └── CommandController.java
│   ├── route/
│   │   └── ManagerRoutes.java
│   └── store/
│       └── RunStore.java
└── IswApplication.java
```

Each leaf package has `package-info.java` with its responsibility and topic numbers. Contract records are grouped by contract owner; keep validation schemas in `src/main/resources/schemas`. The root application remains in `com.example.isw` so Spring discovers all subpackages.

## Topic-to-source index

| # | Topic | Click to open source | Practical experiment |
|---|---|---|---|
| 1 | Introduction | [InstrumentRequestRoute](../src/main/java/com/example/isw/ichandler/route/InstrumentRequestRoute.java) | OPEN_DRAWER through validation and mapping |
| 2 | Internal architecture | [InstrumentRequestRoute](../src/main/java/com/example/isw/ichandler/route/InstrumentRequestRoute.java), [ExchangeInspectionRoutes](../src/main/java/com/example/isw/labs/exchange/ExchangeInspectionRoutes.java) | Inspect Exchange and CamelContext at a processor breakpoint |
| 3 | CamelContext lifecycle | [LabController](../src/main/java/com/example/isw/labs/api/LabController.java) | GET /api/labs/routes; observe start/stop in logs |
| 4 | RouteBuilder | [InstrumentRequestRoute](../src/main/java/com/example/isw/ichandler/route/InstrumentRequestRoute.java), [InstrumentResponseRoute](../src/main/java/com/example/isw/ichandler/route/InstrumentResponseRoute.java) | Break in configure(), then send multiple requests |
| 5 | Exchange / Message | [ExchangeInspectionRoutes](../src/main/java/com/example/isw/labs/exchange/ExchangeInspectionRoutes.java), [InOutDemoRoutes](../src/main/java/com/example/isw/labs/exchange/InOutDemoRoutes.java) | POST /api/labs/inspect; POST /api/labs/inout-demo to wait for a synchronous reply |
| 6 | Components / endpoints | [RabbitTopology](../src/main/java/com/example/isw/config/messaging/RabbitTopology.java), [ManagerRoutes](../src/main/java/com/example/isw/runmanager/route/ManagerRoutes.java) | Compare local and rabbit endpoint properties |
| 7 | Producer / consumer | [CommandController](../src/main/java/com/example/isw/runmanager/api/CommandController.java), [ManagerRoutes](../src/main/java/com/example/isw/runmanager/route/ManagerRoutes.java), [InOutDemoRoutes](../src/main/java/com/example/isw/labs/exchange/InOutDemoRoutes.java) | Compare one-way command publishing with a synchronous reply |
| 8 | Processor / bean | [InstrumentRequestRoute](../src/main/java/com/example/isw/ichandler/route/InstrumentRequestRoute.java), [ContractMapper](../src/main/java/com/example/isw/ichandler/transform/ContractMapper.java) | Step through processor and plain Java mapper |
| 9 | Spring Boot | [IswApplication](../src/main/java/com/example/isw/IswApplication.java), [LabConfiguration](../src/main/java/com/example/isw/config/LabConfiguration.java) | Inspect bean registration and component scanning |
| 10 | Direct / SEDA / Timer / File | [DirectSedaRoutes](../src/main/java/com/example/isw/labs/components/DirectSedaRoutes.java), [TimerFileRoutes](../src/main/java/com/example/isw/labs/components/TimerFileRoutes.java) | direct-demo, async-demo, heartbeat, local inbox |
| 11 | EIP / Message Translator | [ContractMapper](../src/main/java/com/example/isw/ichandler/transform/ContractMapper.java), [InstrumentResponseRoute](../src/main/java/com/example/isw/ichandler/route/InstrumentResponseRoute.java) | Compare source and destination DTO and JSON |
| 12 | Choice / Filter | [ChoiceFilterRoutes](../src/main/java/com/example/isw/labs/eip/routing/ChoiceFilterRoutes.java) | choice and filter with ERROR / NORMAL |
| 13 | Split / Aggregate / Multicast | [SplitAggregateMulticastRoutes](../src/main/java/com/example/isw/labs/eip/composition/SplitAggregateMulticastRoutes.java) | split, aggregate, multicast and check events |
| 14 | Wire Tap / Recipient List / toD | [DynamicRoutingRoutes](../src/main/java/com/example/isw/labs/eip/dynamic/DynamicRoutingRoutes.java) | wiretap, recipient, dynamic with target dashboard |
| 15 | Exceptions | [ExceptionRoutes](../src/main/java/com/example/isw/labs/errorhandling/ExceptionRoutes.java), [DynamicRoutingRoutes](../src/main/java/com/example/isw/labs/eip/dynamic/DynamicRoutingRoutes.java) | invalid-input; change handled(true) and retry the lab |
| 16 | Retry / dead letter | [RetryRoutes](../src/main/java/com/example/isw/labs/errorhandling/RetryRoutes.java), [ExceptionRoutes](../src/main/java/com/example/isw/labs/errorhandling/ExceptionRoutes.java), [RabbitTopology](../src/main/java/com/example/isw/config/messaging/RabbitTopology.java) | retry; compare Camel failure sink with broker DLQ |
| 17 | REST | [RestDslRoutes](../src/main/java/com/example/isw/labs/rest/RestDslRoutes.java), [CommandController](../src/main/java/com/example/isw/runmanager/api/CommandController.java) | GET /camel-api/ping and POST /api/commands |
| 18 | RabbitMQ / Kafka / JMS | [RabbitTopology](../src/main/java/com/example/isw/config/messaging/RabbitTopology.java), [KafkaRoutes](../src/main/java/com/example/isw/labs/messaging/KafkaRoutes.java), [JmsRoutes](../src/main/java/com/example/isw/labs/messaging/JmsRoutes.java) | rabbit or external profile; inspect broker / events |
| 19 | SQL / SFTP | [SqlRoutes](../src/main/java/com/example/isw/labs/database/SqlRoutes.java), [SftpRoutes](../src/main/java/com/example/isw/labs/filetransfer/SftpRoutes.java) | db-insert, db-list; optional sftp-demo |
| 20 | Concurrency | [DirectSedaRoutes](../src/main/java/com/example/isw/labs/components/DirectSedaRoutes.java), [SplitAggregateMulticastRoutes](../src/main/java/com/example/isw/labs/eip/composition/SplitAggregateMulticastRoutes.java), [InstrumentSimulator](../src/main/java/com/example/isw/icservice/simulator/InstrumentSimulator.java) | Compare thread names and synchronized state updates |
| 21 | Transactions / idempotency | [TransactionRoutes](../src/main/java/com/example/isw/labs/reliability/TransactionRoutes.java), [IdempotentRoutes](../src/main/java/com/example/isw/labs/reliability/IdempotentRoutes.java), [RunStore](../src/main/java/com/example/isw/runmanager/store/RunStore.java) | Duplicate demoId; outbox-tx with fail=true |
| 22 | Testing | [InstrumentSimulatorTest](../src/test/java/com/example/isw/icservice/simulator/InstrumentSimulatorTest.java), [HandlerAdviceTest](../src/test/java/com/example/isw/ichandler/route/HandlerAdviceTest.java), [LocalFlowTest](../src/test/java/com/example/isw/integration/LocalFlowTest.java) | mvn clean test; inspect mocks and assertions |
| 23 | Monitoring | [LabController](../src/main/java/com/example/isw/labs/api/LabController.java), [LabEvents](../src/main/java/com/example/isw/labs/support/LabEvents.java) | /actuator/health, /actuator/metrics, /api/labs/events |
| 24 | Full project | [ManagerRoutes](../src/main/java/com/example/isw/runmanager/route/ManagerRoutes.java), [InstrumentRequestRoute](../src/main/java/com/example/isw/ichandler/route/InstrumentRequestRoute.java), [ServiceRoutes](../src/main/java/com/example/isw/icservice/route/ServiceRoutes.java), [InstrumentResponseRoute](../src/main/java/com/example/isw/ichandler/route/InstrumentResponseRoute.java) | OPEN, CLOSE, START, STOP; poll result |
| 25 | Interview scenarios | [Learning guide](LEARNING-GUIDE.md#topic-25-interview-practice) | See the 20 interview questions in the learning guide |
| Bonus | TCP / Netty | [TcpRoutes](../src/main/java/com/example/isw/labs/tcp/TcpRoutes.java) | tcp profile, tcp-demo echo |

## Follow one request in the debugger

1. Launch **ISW: local (no Docker)** from Run and Debug. Open the browser on http://localhost:8080 or `requests.http`.
2. Set breakpoints in `CommandController.submit`, the `.process` lambda in `InstrumentRequestRoute`, `ContractMapper.toIc`, `InstrumentSimulator.execute`, `ContractMapper.toRun`, and `RunStore.complete`.
3. Send a new OPEN_DRAWER request. Inspect the body type before and after Jackson unmarshalling, the local Exchange property, and the outgoing business correlation ID. Continue at each breakpoint (F5); a different consumer thread may handle the next message.
4. Compare `application.properties` with `application-rabbit.properties`. No Java route needs to change when the transport changes.
5. For isolated patterns, use the playground or POST `/api/labs/{name}`; inspect `/api/labs/events` when work is asynchronous.

## Why these boundaries?

- **API vs route vs state store:** HTTP acceptance, messaging and command state have different responsibilities.
- **Separate request and response route builders:** the asynchronous reply has its own processing lifecycle and is not the same Exchange.
- **DTOs vs mapper:** the contract classes model JSON, the mapper translates it, and routes orchestrate rather than own business logic.
- **Configuration vs behavior:** transport selection and broker topology can change without rewriting mapping code.
- **Independent labs:** retry, parallel processing and other experiments never invoke the instrument simulator command flow. The old lab-scoped invalid-input policy is retained per split builder.
- **Tests mirror features:** simulator test under `icservice/simulator`, handler AdviceWith test under `ichandler/route`, end-to-end test under `integration`.

## Scope and verification

This is the same single Maven project with optional role-specific JVMs, not a new multi-module production deployment. All contracts and hardware states are illustrative; LIS Handler is intentionally absent. The dependency versions, existing endpoint addresses, existing route IDs, REST requests, Docker configuration and VS Code launch profiles were retained. One new `invalid-input` route is provided for Topic 15. Full Maven/Spring Boot execution still requires your local environment; see README for verification limits.
