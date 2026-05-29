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

The first implementation should validate the header presence and bearer token format. Actual service token or JWT verification can be connected after the platform authentication contract is finalized.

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
| 400 | `COMMON_400` | 잘못된 요청입니다. |
| 401 | `COMMON_401` | 인증에 실패했습니다. |
| 404 | `COMMON_404` | 요청한 리소스를 찾을 수 없습니다. |
| 500 | `COMMON_500` | 서버 내부 오류가 발생했습니다. |

Domain-specific errors can add service-level codes such as `ORDER_404` while preserving the same failure envelope.
