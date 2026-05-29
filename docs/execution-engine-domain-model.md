# Execution Engine Domain Model

## Order

`OrderEntity` stores the current state of an order handled by the execution engine.

Expected table: `orders`

| Column | Java type | Nullable | Description |
| --- | --- | --- | --- |
| `id` | `Long` | N | 주문 ID |
| `account_id` | `Long` | N | 계좌 ID |
| `stock_code` | `String` | N | 종목코드 |
| `stock_name` | `String` | N | 종목명 |
| `side` | `OrderType` | N | `BUY`, `SELL` |
| `price_type` | `PriceType` | N | `MARKET`, `LIMIT` |
| `order_price` | `Long` | Y | 지정가 주문 가격. 시장가 주문은 null 허용 |
| `order_quantity` | `Long` | N | 주문 수량 |
| `executed_quantity` | `Long` | N | 누적 체결 수량 |
| `remaining_quantity` | `Long` | N | 미체결 잔량 |
| `status` | `OrderStatus` | N | 주문 상태 |
| `ordered_at` | `LocalDateTime` | N | 주문 시각 |
| `updated_at` | `LocalDateTime` | N | 최종 수정 시각 |

Pending order lookup should use `account_id`, `status`, and `remaining_quantity > 0`.

Repository query rule:

- Pending orders are `status in (ACCEPTED, OPEN, PARTIAL_FILLED, PARTIALLY_FILLED)` and `remaining_quantity > 0`.
- Pending order results are sorted by `ordered_at desc` so the newest pending order appears first.

## Execution

`ExecutionEntity` stores each execution event for an order.

Expected table: `executions`

| Column | Java type | Nullable | Description |
| --- | --- | --- | --- |
| `id` | `Long` | N | 체결 ID |
| `order_id` | `Long` | N | 주문 ID |
| `executed_price` | `Long` | N | 체결 가격 |
| `executed_quantity` | `Long` | N | 체결 수량 |
| `executed_amount` | `Long` | N | 체결 금액 |
| `executed_at` | `LocalDateTime` | N | 체결 시각 |

Execution history lookup should use `order_id` and sort by `executed_at` ascending.

Repository query rule:

- Execution history is queried by `order_id`.
- Execution history results are sorted by `executed_at asc` so partial fills appear in chronological order.
- The execution history service checks order existence first. A missing order returns `ORDER_NOT_FOUND`.

## Enums

### OrderType

- `BUY`: 매수
- `SELL`: 매도

### PriceType

- `MARKET`: 시장가
- `LIMIT`: 지정가

### OrderStatus

API response statuses follow the external API contract. The current DB contains a wider set of order states, so the application maps DB-native states to API-visible states.

| DB value | API response value | Meaning |
| --- | --- | --- |
| `ACCEPTED` | `ACCEPTED` | 접수 |
| `OPEN` | `ACCEPTED` | 대기 중 |
| `FILLED` | `FILLED` | 전량체결 |
| `PARTIAL_FILLED` | `PARTIAL_FILLED` | 부분체결 |
| `PARTIALLY_FILLED` | `PARTIAL_FILLED` | 부분체결 |
| `CANCELED` | `CANCELED` | 취소 |
| `PARTIALLY_CANCELED` | `CANCELED` | 부분취소 |
| `REJECTED` | `REJECTED` | 거부 |
| `EXPIRED` | `CANCELED` | 만료 |

`ACCEPTED`, `OPEN`, `PARTIAL_FILLED`, and `PARTIALLY_FILLED` are treated as pending states when `remaining_quantity > 0`.
