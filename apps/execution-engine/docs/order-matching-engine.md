# Order Matching Engine

This document summarizes the matching behavior implemented in `feature/#14-order-matching-engine`.

## Order Intake

`order.request` is consumed from Kafka and stored in `orders`.

The order timestamp uses the event `requestedAt` value and is stored as `ordered_at`.

Before accepting the order, the execution engine checks local market time:

- `08:30` to `15:30`: order intake allowed.
- Outside this range, the order is stored as `REJECTED`.

## Market Orders

Market orders are executed immediately only during trading hours.

Flow:

1. Read current price from realtime market service through `MarketPriceClient`.
2. Execute full remaining quantity at `currentPrice`.
3. Insert one `executions` row.
4. Update order state to `FILLED`.
5. Publish `execution.result`.

Failure policy:

- If trading is closed, store the order as `REJECTED`.
- If current price is unavailable, store the order as `REJECTED`.

## Limit Orders

Limit orders remain pending until the matching scheduler finds executable orders.

Scheduler:

- Bean: `LimitOrderMatchingScheduler`
- Default: disabled
- Fixed delay: `EXECUTION_MATCHING_FIXED_DELAY_MS`, default `1000`

Matching condition:

| Side | Condition |
| --- | --- |
| BUY | `orderPrice >= currentPrice` |
| SELL | `orderPrice <= currentPrice` |

Priority:

| Side | Sort |
| --- | --- |
| BUY | `orderPrice desc`, `orderedAt asc`, `orderId asc` |
| SELL | `orderPrice asc`, `orderedAt asc`, `orderId asc` |

Current behavior fills the full remaining quantity of each executable order at the current price.

## Execution Result

Each fill creates an `ExecutionEntity` snapshot and publishes:

```json
{
  "executionId": 8001,
  "orderId": 5001,
  "accountId": 1001,
  "stockCode": "005930",
  "stockName": "Samsung Electronics",
  "orderType": "BUY",
  "executedPrice": 72000,
  "executedQuantity": 10,
  "executedAmount": 720000,
  "remainQuantity": 0,
  "orderStatus": "FILLED",
  "executedAt": "2026-05-28T10:16:02"
}
```

## Auto Cancel

Pending orders can be auto-canceled at market close.

Scheduler:

- Bean: `OrderAutoCancelScheduler`
- Default: disabled
- Cron: `EXECUTION_AUTO_CANCEL_CRON`, default `0 30 15 * * MON-FRI`

Status:

- No execution: `CANCELED`
- Partial execution: `PARTIALLY_CANCELED`

The event for channel-service deposit restoration is not implemented yet because the topic and payload contract are not defined.

## Realtime Market Service

The execution engine uses:

```http
GET /api/market/price/{stockCode}
GET /api/market/prices?codes=005930,000660
```

Only `stockCode` and `currentPrice` are required for matching.

`GET /api/market/status` is not called yet. Local market-hours configuration is used instead.
