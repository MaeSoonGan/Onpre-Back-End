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
