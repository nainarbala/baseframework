# 25-topic practical course — ISW Camel Lab

Start with the local profile. Java classes are grouped by feature and learning topic under `src/main/java/com/example/isw/`. Open [the package guide](PACKAGE-GUIDE.md) for clickable source locations. Run one experiment at a time; use breakpoints (F9) and the debugger (F5). The playground is at `/`, the API examples are in `requests.http`. The queue and contract names are invented for this exercise.

## Main route diagram

```text
Run Manager JSON             IC Service JSON
  requestId                    correlationId
  instrumentId                 deviceId
  operation                    command.name
  parameters.drawerId         command.drawerNumber
        |                             ^
        v                             |
   json-validator -> unmarshal -> ContractMapper -> marshal -> json-validator
                         [ IC Handler Camel route ]
```

## Topics 1–9: core Camel

| # | Topic | Source / breakpoint | Experiment and expected result |
|---|---|---|---|
| 1 | Introduction | `InstrumentRequestRoute.configure` | Submit OPEN_DRAWER. Observe receive, transform, publish in logs. Camel is not the broker. |
| 2 | Internal architecture | `InstrumentRequestRoute` processor | Debug `e.getContext()`, `e.getMessage()`, `e.getExchangeId()`. Consumer → Exchange → processors → producer. |
| 3 | CamelContext lifecycle | `LabController.routes` | GET `/api/labs/routes`; examine route IDs and state. Stop application to observe graceful shutdown. Try context.getRouteController().stopRoute/startRoute on a harmless lab timer in your debugger or a new exercise, never a live command route. |
| 4 | RouteBuilder | `InstrumentRequestRoute`, `ChoiceFilterRoutes` | Set breakpoint in `configure()`, restart, then send two requests. Configure runs when routes are built, processors run on each message. |
| 5 | Exchange, Message, headers, properties | `ExchangeInspectionRoutes`, `InOutDemoRoutes` | POST `/api/labs/inspect` with `{"message":"hello"}`; inspect body/header/property/ID/thread. POST `/api/labs/inout-demo` with `{"sku":"PUMP-42"}` and receive a synchronous reply. |
| 6 | Components and endpoints | `application*.properties` | Compare `seda:request?...` and `spring-rabbitmq:isw.exchange?...` URI parts. Same DSL, distinct technology-specific endpoint. |
| 7 | Producers and Consumers | `ManagerRoutes`, `CommandController`, `InOutDemoRoutes` | Follow ProducerTemplate.sendBody, `from()` and `to()`. Main commands are InOnly. The isolated `inout-demo` waits for a reply. HTTP 202 is not hardware completion. |
| 8 | Processor vs Bean | `InstrumentRequestRoute`, `ContractMapper` | Step through `.process(e -> ...)` and mapper `toIc()`. Processor manipulates Exchange; ordinary Java mapper translates contract. |
| 9 | Spring Boot integration | `pom.xml`, `IswApplication`, `LabConfiguration` | Inspect injected CamelContext and ProducerTemplate, starters and Spring bean registry. |

## Topics 10–17: Enterprise Integration Patterns

```text
Direct:   caller thread -> direct:worker -> return
SEDA:     caller -> [in-memory queue] -> worker thread(s)
Rabbit:   app A -> broker exchange -> durable queue -> app B

Split:      [A,B,C] -> A | B | C
Aggregate:  A + B (same batchId) -> [A,B]
Multicast:  X -> audit + dashboard
Wire tap:   X -> main path, copy -> audit asynchronously
```

All endpoints below are `POST /api/labs/{name}` unless noted. Use the browser lab input, or `requests.http`. Check `/api/labs/events` after asynchronous exercises.

| # | Topic | Code | Practice |
|---|---|---|---|
| 10 | Direct, SEDA, Timer, File | `DirectSedaRoutes`, `TimerFileRoutes` | `direct-demo`: caller thread in output. `async-demo`: different worker in logs. Wait 30 sec for heartbeat. Create `lab-data/inbox/report.txt` with synthetic text; it is read and moved to `.processed` after success. |
| 11 | EIP / Message Translator | `ContractMapper`, `InstrumentRequestRoute` | Compare `samples/01-open-drawer.json` with the outgoing JSON logged by handler. Four schema files define contracts. |
| 12 | Choice and Filter | `ChoiceFilterRoutes` | `choice` with `{"message":"ERROR"}` returns ALERT; NORMAL for other values. `filter` with ERROR writes audit event; normal message does not. |
| 13 | Splitter, Aggregator, Multicast | `SplitAggregateMulticastRoutes` | `split`: three instrument IDs processed in parallel. `aggregate`: two messages share a batchId; event contains both. `multicast`: two sinks receive same body. |
| 14 | Wire Tap, Recipient List, toD | `DynamicRoutingRoutes` | `wiretap`: dashboard + async audit. `recipient`: two configured endpoints. `dynamic` with `{"target":"dashboard","message":"x"}` chooses approved endpoint; unknown target is rejected. |
| 15 | Exception handling | `ExceptionRoutes`, `DynamicRoutingRoutes`, `CommandController` | `invalid-input` intentionally throws an exception and returns `Rejected invalid lab input`; `dynamic` with an invalid target demonstrates the same policy. Send `samples/invalid.json` via `/api/commands` for HTTP 400. Try changing `.handled(true)` in lab and observe propagation. |
| 16 | Retry / Dead Letter Channel | `RetryRoutes`, `RabbitTopology` | `retry` fails intentionally; expect original attempt + 2 retries, then a DEAD LETTER audit event. In Rabbit mode inject malformed message into broker for actual DLQ. No retries on real command path. |
| 17 | REST integration | `RestDslRoutes`, `CommandController` | GET `/camel-api/ping` returns text from Camel REST DSL; `/api/commands` uses Spring MVC. Compare two HTTP entry styles. |

## Topics 18–24: integration and reliability

| # | Topic | Code | Practice |
|---|---|---|---|
| 18 | RabbitMQ, Kafka, JMS, ActiveMQ | `RabbitTopology`, `KafkaRoutes`, `JmsRoutes` | Run Rabbit profile, observe queues; optional external profile publishes Kafka topic `isw.telemetry` and JMS queue `isw.lab` on Artemis, then consumes to audit. JMS is an API, Artemis is a broker. |
| 19 | Database and SFTP | `SqlRoutes`, `SftpRoutes` | `db-insert` with `{"id":"DB-1","message":"report"}`, then `db-list`. External profile `sftp-demo` uploads a report (verify with `docker compose exec sftp ls -l /home/lab/upload`). |
| 20 | Threads and synchronization | `DirectSedaRoutes`, `SplitAggregateMulticastRoutes`, `InstrumentSimulator` | `split` and `async-demo`: compare thread names. Simulator has a synchronized method for all devices; inspect with concurrent requests. Stateless mapper is safe, shared fields are not. |
| 21 | Transactions and idempotency | `TransactionRoutes`, `LabConfiguration`, `IdempotentRoutes`, `RunStore`, `InstrumentSimulator` | `idempotent` twice with same demo ID; audit should occur only once. `outbox-tx` with `{"id":"TX-OK","message":"test"}` commits both tables; `{"id":"TX-FAIL","message":"test","fail":true}` rolls back both. Check `db-list` and `outbox-list`. |
| 22 | Unit test, MockEndpoint, AdviceWith | `src/test/java/...` | Run `mvn test`. In AdviceWith test, replace broker/in-memory consumer with direct, replace outgoing producer with mock. Assert JSON fields, not a substring. |
| 23 | Monitoring and performance | `LabController`, Actuator | GET `/actuator/health`, `/actuator/metrics`, `/api/labs/routes`; check Rabbit queue depth when enabled. Follow requestId through log messages. Compare processing time and operation completion time. |
| 24 | End-to-end project | All main classes | Execute OPEN → CLOSE → START → STOP; deliberately try START while open and OPEN while running. Repeat a request with same ID; see duplicate response. Change payload with same ID → 409. |

### Transaction and idempotency diagram

```text
SQL lab transaction
   INSERT lab_commands ---+
   INSERT lab_outbox -----+--> commit BOTH
   simulated failure --------> rollback BOTH

Command deduplication
   requestId -> RunStore -> only first request publishes
   correlationId -> InstrumentSimulator -> cached outcome on exact duplicate
```

Both stores are in memory (H2 for SQL), and command deduplication is not durable. A production outbox requires a durable database, a publisher/relay, retry policy and downstream idempotency. In distributed systems a Java synchronized block does not synchronize across JVMs. Hardware controls require the device's own interlocks and reconciliation.

### Bonus TCP lab

Start with `tcp` profile. POST `/api/labs/tcp-demo` with `{"message":"hello"}` → expected `Simulator echo: hello`. `TcpRoutes` uses Netty as server and client. TCP has no application-message boundaries; `textline=true` defines newline framing. The transport is unrelated to the main RabbitMQ flow and does not access a device.

## Topic 25: interview practice

| Question | Answer to verify in this project |
|---|---|
| Why Camel? | Integration DSL and reusable components; the handler translates between schemas and routes asynchronously. |
| Camel vs RabbitMQ? | Camel is integration runtime; RabbitMQ is a broker. |
| Component vs endpoint? | A component creates technology-specific endpoints, an endpoint is a concrete configured address. |
| `from()` vs `to()`? | Consumer receives exchanges; producer sends exchanges to destinations. |
| Exchange vs message? | Exchange contains processing metadata and message; message carries payload and headers. |
| Can Exchange properties cross RabbitMQ? | Not automatically. Use agreed JSON fields or mapped headers. |
| InOnly vs InOut? | InOnly returns without a business reply; use it for events/commands whose result arrives independently. InOut waits for a reply on the same exchange; use it for synchronous lookups or validation. Broker confirms are neither business responses nor hardware completion. Try POST `/api/labs/inout-demo` with `{"sku":"PUMP-42"}`. |
| How are different JSON contracts handled? | Validate source, deserialize DTO, stateless mapper, serialize, validate destination. |
| Direct vs SEDA? | Direct invokes routes synchronously by default; SEDA queues in JVM, non-durable. |
| How can a singleton bean be thread-safe? | No mutable per-request fields; immutable/local values; synchronize necessary shared state. |
| How to process multiple instruments? | Concurrency only for independent operations; sequence conflicting hardware commands per instrument. |
| What if IC Service executed but response was lost? | Outcome uncertain; reconcile, do not blindly resend. |
| What are Camel retry and broker retry? | Camel reattempts failed processor; broker/listener delivery attempts are separate. |
| What is DLQ? | Isolate rejected deliveries for investigation; Camel DLC and Rabbit DLX are different mechanisms. |
| Why idempotent consumer? | Suppress duplicate processing; memory repository alone is not production-safe. |
| Is publisher confirm exactly-once? | No; it confirms broker acceptance, not execution. |
| Why transactional outbox? | Atomically persist business change and event; relay later, duplicates still possible. |
| Can transactions undo hardware operations? | No; device actions are not database resources. |
| How do you test without hardware? | Pure Java simulator, AdviceWith, mock endpoints, separate broker integration test. |
| How do you debug a missing response? | Trace business correlation ID, queue bindings, consumer health, handler logs and instrument state. |

Official docs: https://camel.apache.org/components/4.18.x/ ; https://camel.apache.org/manual/advice-with.html ; https://www.rabbitmq.com/docs/reliability .
