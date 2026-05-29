# Execution Engine API Contract

## Common Response

Successful responses use the following envelope.

```json
{
  "success": true,
  "data": {}
}
```

Failure responses use the following envelope.

```json
{
  "success": false,
  "error": {
    "code": "COMMON_400",
    "message": "잘못된 요청입니다."
  }
}
```

Null fields are omitted from the JSON response.

## Authentication

Execution engine APIs require the `Authorization` header.

```http
Authorization: Bearer {accessToken}
```

In local Swagger testing, click `Authorize` and enter only the value of `SERVICE_AUTH_TOKEN` from `.env`. Swagger adds the `Bearer` prefix automatically.

The current implementation validates the bearer token format. If `SERVICE_AUTH_TOKEN` is configured, the token must match that value.

## Time Format

Date-time values are returned as ISO-8601 local date-time strings.

```json
"2026-05-28T10:15:30"
```

## Money And Quantity Types

- Prices, quantities, and amounts are represented as numbers in API responses.
- Java implementation should use `Long` for KRW price and amount fields.
- Average execution price can start as `Long` while the business rule requires integer KRW average prices.

## Error Codes

| HTTP status | code | message |
| --- | --- | --- |
| 400 | `INVALID_REQUEST` | 잘못된 요청입니다. |
| 401 | `UNAUTHORIZED` | 인증에 실패했습니다. |
| 404 | `NOT_FOUND` | 요청한 리소스를 찾을 수 없습니다. |
| 404 | `ORDER_NOT_FOUND` | 존재하지 않는 주문 ID입니다. |
| 500 | `INTERNAL_SERVER_ERROR` | 서버 내부 오류가 발생했습니다. |

Domain-specific errors use the same failure envelope.
