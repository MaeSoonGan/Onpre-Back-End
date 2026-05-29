# Execution Engine

체결엔진 Spring Boot 애플리케이션입니다. 주문 상태 조회, 미체결 주문 목록 조회, 체결 내역 조회 API를 제공합니다.

## APIs

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/orders/{orderId}` | 주문 상태 조회 |
| `GET` | `/api/orders/pending?accountId={accountId}` | 미체결 주문 목록 조회 |
| `GET` | `/api/executions/{orderId}` | 체결 내역 조회 |

All API responses use the common envelope:

```json
{
  "success": true,
  "data": {}
}
```

Failure responses:

```json
{
  "success": false,
  "error": {
    "code": "ORDER_NOT_FOUND",
    "message": "존재하지 않는 주문 ID입니다."
  }
}
```

## Configuration

The application imports `.env` from both locations:

- repository root: `.env`
- execution-engine working directory fallback: `../../.env`

Required values:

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

## Run

From the repository root:

```powershell
.\gradlew.bat :apps:execution-engine:bootRun --no-daemon
```

Default URL:

```text
http://localhost:8081
```

## Swagger

Open:

```text
http://localhost:8081/swagger-ui/index.html
```

Authentication:

1. Click `Authorize`.
2. Enter only the value of `SERVICE_AUTH_TOKEN`.
3. Do not type `Bearer`; Swagger adds it automatically.

For direct HTTP calls:

```http
Authorization: Bearer {SERVICE_AUTH_TOKEN}
```

## Sample Data

The current development DB contains sample data:

- `orders`: 150 rows
- `executions`: 73 rows

Useful sample calls:

```text
GET /api/orders/5001
GET /api/orders/pending?accountId=2009
GET /api/executions/5003
```

## Order Status Mapping

The DB currently contains some state values that differ from the external API contract. API responses normalize them as follows:

| DB value | API response value |
| --- | --- |
| `ACCEPTED` | `ACCEPTED` |
| `OPEN` | `ACCEPTED` |
| `FILLED` | `FILLED` |
| `PARTIAL_FILLED` | `PARTIAL_FILLED` |
| `PARTIALLY_FILLED` | `PARTIAL_FILLED` |
| `CANCELED` | `CANCELED` |
| `PARTIALLY_CANCELED` | `CANCELED` |
| `REJECTED` | `REJECTED` |
| `EXPIRED` | `CANCELED` |

Pending order lookup uses:

```text
status in (ACCEPTED, OPEN, PARTIAL_FILLED, PARTIALLY_FILLED)
and remaining_quantity > 0
```

## Kafka Event Processing

Kafka event contracts are defined in `libs/event-contracts`.

| Topic | Direction | Purpose |
| --- | --- | --- |
| `order.request` | channel -> execution-engine | 신규 주문 접수 |
| `order.modify` | channel -> execution-engine | 미체결 주문 정정 |
| `order.cancel` | channel -> execution-engine | 미체결 주문 취소 |
| `execution.result` | execution-engine -> ledger-service | 체결 확정 결과 발행 |

Implementation notes for this issue are kept in:

- `apps/execution-engine/docs/order-event-processing.md`

Kafka listeners are disabled by default for local API-only runs. Set `EXECUTION_KAFKA_LISTENER_AUTO_STARTUP=true` when consuming order events from Kafka.

### Kafka Verification

Default tests use Embedded Kafka and do not touch real infrastructure:

```powershell
.\gradlew.bat :apps:execution-engine:test --no-daemon
```

Real Kafka/MySQL verification is opt-in:

```powershell
.\gradlew.bat :apps:execution-engine:test --tests "com.maesungan.onprem.execution.order.messaging.OrderEventRealInfrastructureTest" "-Dexecution.real-infra-test=true" --no-daemon
```

Manual verification keeps the test order in MySQL so it can be inspected directly:

```powershell
.\gradlew.bat :apps:execution-engine:test --tests "com.maesungan.onprem.execution.order.messaging.OrderEventManualPublishInfrastructureTest" "-Dexecution.manual-infra-test=true" "-Dexecution.manual-test-order-id=9100233210732" --no-daemon
```

Manual verification query:

```sql
select
  id,
  account_id,
  stock_code,
  stock_name,
  side,
  price_type,
  order_price,
  order_quantity,
  executed_quantity,
  canceled_quantity,
  remaining_quantity,
  status,
  ordered_at,
  accepted_at,
  canceled_at,
  updated_at
from orders
where id = 9100233210732;
```

## Verification

Run before opening a merge request:

```powershell
.\gradlew.bat :apps:execution-engine:test --no-daemon
.\gradlew.bat :apps:execution-engine:bootJar --no-daemon
.\gradlew.bat test --no-daemon
```

## Reference Docs

Detailed design notes are kept in repository-level docs:

- `docs/execution-engine-api-contract.md`
- `docs/execution-engine-domain-model.md`
- `libs/event-contracts/README.md`
