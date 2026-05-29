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

Pending order lookup should use `account_id`, `status`, and eventually `remain_quantity > 0`.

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

## Enums

### OrderType

- `BUY`: 매수
- `SELL`: 매도

### PriceType

- `MARKET`: 시장가
- `LIMIT`: 지정가

### OrderStatus

- `ACCEPTED`: 접수
- `FILLED`: 전량체결
- `PARTIAL_FILLED`: 부분체결
- `CANCELED`: 취소
- `REJECTED`: 거부

`ACCEPTED` and `PARTIAL_FILLED` are treated as pending states.
