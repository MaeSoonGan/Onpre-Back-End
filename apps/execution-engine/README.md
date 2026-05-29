# Execution Engine

`apps/execution-engine` is an independent Spring Boot application for the execution engine.

It handles order event consumption, order state queries, execution history queries, simulated order matching, and execution result publishing.

## APIs

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/orders/{orderId}` | Query a single order status |
| `GET` | `/api/orders/pending?accountId={accountId}` | Query pending orders for an account |
| `GET` | `/api/executions/{orderId}` | Query execution history for an order |

API responses use the common envelope:

```json
{
  "success": true,
  "data": {}
}
```

## Kafka Topics

| Topic | Direction | Purpose |
| --- | --- | --- |
| `order.request` | channel -> execution-engine | New buy/sell order |
| `order.modify` | channel -> execution-engine | Pending order price/quantity modification |
| `order.cancel` | channel -> execution-engine | Pending order cancel request |
| `execution.result` | execution-engine -> ledger-service | Confirmed execution result |

Kafka listeners are disabled by default. Set `EXECUTION_KAFKA_LISTENER_AUTO_STARTUP=true` to consume real order events.

## Matching Policy

Market orders:

- Read the latest current price through the realtime market service REST API.
- Fill the full remaining quantity immediately at `currentPrice`.
- Reject the order when the market is closed or the current price is unavailable.

Limit orders:

- Matching runs through `LimitOrderMatchingScheduler`.
- The scheduler is disabled by default.
- BUY orders are executable when `orderPrice >= currentPrice`.
- SELL orders are executable when `orderPrice <= currentPrice`.
- BUY priority is high price first, then earlier `orderedAt`.
- SELL priority is low price first, then earlier `orderedAt`.

Execution records:

- `executions.id` uses the current MySQL `BIGINT AUTO_INCREMENT` schema.
- Each fill updates `orders.executed_quantity`, `orders.remaining_quantity`, `orders.status`, and creates one `executions` row.
- Each fill publishes `execution.result`.

## Market Hours

Defaults:

| Type | Time |
| --- | --- |
| Order accept hours | `08:30` to `15:30` |
| Trading hours | `09:00` to `15:30` |
| Time zone | `Asia/Seoul` |

Orders consumed outside order accept hours are saved as `REJECTED`.

Market orders and scheduled limit matching outside trading hours do not execute.

Pending limit orders can be auto-canceled at market close through `OrderAutoCancelScheduler`. The scheduler is disabled by default.

## Configuration

The app imports `.env` from:

- repository root: `.env`
- execution-engine working directory fallback: `../../.env`

Core values:

```env
EXECUTION_ENGINE_PORT=8081
EXECUTION_DB_URL=jdbc:mysql://<VM_IP>:3306/onprem_ledger?serverTimezone=Asia/Seoul&characterEncoding=UTF-8
EXECUTION_DB_USERNAME=<db-user>
EXECUTION_DB_PASSWORD=<db-password>

KAFKA_BOOTSTRAP_SERVERS=localhost:9092
EXECUTION_KAFKA_CONSUMER_GROUP_ID=maesoongan-group
EXECUTION_KAFKA_LISTENER_AUTO_STARTUP=false

SERVICE_AUTH_TOKEN=<service-token>
```

Realtime market service:

```env
MARKET_REALTIME_ENABLED=true
MARKET_REALTIME_BASE_URL=http://localhost:8087
MARKET_REALTIME_CONNECT_TIMEOUT=3s
MARKET_REALTIME_READ_TIMEOUT=3s
```

Matching and auto-cancel:

```env
EXECUTION_MATCHING_SCHEDULER_ENABLED=false
EXECUTION_MATCHING_FIXED_DELAY_MS=1000
EXECUTION_AUTO_CANCEL_SCHEDULER_ENABLED=false
EXECUTION_AUTO_CANCEL_CRON=0 30 15 * * MON-FRI
```

Market time:

```env
EXECUTION_MARKET_ZONE_ID=Asia/Seoul
EXECUTION_ORDER_ACCEPT_START=08:30
EXECUTION_ORDER_ACCEPT_END=15:30
EXECUTION_TRADING_START=09:00
EXECUTION_TRADING_END=15:30
EXECUTION_MARKET_HOLIDAYS=
```

`EXECUTION_MARKET_HOLIDAYS` is a comma-separated `yyyy-MM-dd` list.

## Run

From the repository root:

```powershell
.\gradlew.bat :apps:execution-engine:bootRun --no-daemon
```

Swagger:

```text
http://localhost:8081/swagger-ui/index.html
```

Swagger authentication:

1. Click `Authorize`.
2. Enter only the value of `SERVICE_AUTH_TOKEN`.
3. Do not type `Bearer`; Swagger adds it automatically.

For direct HTTP calls:

```http
Authorization: Bearer {SERVICE_AUTH_TOKEN}
```

## Realtime Price Contract

The execution engine calls the realtime market service:

```http
GET /api/market/price/{stockCode}
GET /api/market/prices?codes=005930,000660
```

The execution engine uses only:

- `stockCode`
- `currentPrice`

For single quote lookup, `404` is treated as current price unavailable.

For multi quote lookup, symbols in `notFound` are skipped for that matching loop.

## Verification

Default tests use mocks and Embedded Kafka:

```powershell
.\gradlew.bat :apps:execution-engine:test --no-daemon
.\gradlew.bat :apps:execution-engine:bootJar --no-daemon
```

Full repository test:

```powershell
.\gradlew.bat test --no-daemon
```

Real Kafka/MySQL verification is opt-in:

```powershell
.\gradlew.bat :apps:execution-engine:test --tests "com.maesungan.onprem.execution.order.messaging.OrderEventRealInfrastructureTest" "-Dexecution.real-infra-test=true" --no-daemon
```

Manual verification keeps the test order in MySQL:

```powershell
.\gradlew.bat :apps:execution-engine:test --tests "com.maesungan.onprem.execution.order.messaging.OrderEventManualPublishInfrastructureTest" "-Dexecution.manual-infra-test=true" "-Dexecution.manual-test-order-id=9100233210732" --no-daemon
```

## Out Of Scope

- Channel-service deposit restoration events for rejected or auto-canceled orders.
- Ledger-service consumption verification for `execution.result`.
- Replacing the local market-hours fallback with `GET /api/market/status`.

See also:

- `apps/execution-engine/docs/order-event-processing.md`
- `apps/execution-engine/docs/order-matching-engine.md`
