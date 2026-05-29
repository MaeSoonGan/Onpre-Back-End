# Event Contracts

Kafka 이벤트 계약을 공유하는 모듈입니다.

## Topics

| Topic | Direction | Description |
| --- | --- | --- |
| `order.request` | 채널계 -> 체결엔진 | 신규 매수/매도 주문 |
| `order.modify` | 채널계 -> 체결엔진 | 미체결 주문 가격/수량 정정 |
| `order.cancel` | 채널계 -> 체결엔진 | 미체결 주문 취소 |
| `execution.result` | 체결엔진 -> 원장시스템 | 체결 확정 결과 |

Topic names are defined in `com.maesungan.onprem.event.KafkaTopics`.

## Order Request

```json
{
  "orderId": 5001,
  "accountId": 1001,
  "stockCode": "005930",
  "stockName": "삼성전자",
  "orderType": "BUY",
  "priceType": "LIMIT",
  "orderPrice": 72000,
  "orderQuantity": 10,
  "requestedAt": "2026-05-28T10:15:30"
}
```

## Order Modify

```json
{
  "orderId": 5001,
  "accountId": 1001,
  "modifyType": "PRICE",
  "newPrice": 71500,
  "newQuantity": null,
  "requestedAt": "2026-05-28T10:20:00"
}
```

`modifyType`: `PRICE`, `QUANTITY`, `BOTH`

## Order Cancel

```json
{
  "orderId": 5001,
  "accountId": 1001,
  "requestedAt": "2026-05-28T10:25:00"
}
```

## Execution Result

```json
{
  "executionId": 8001,
  "orderId": 5001,
  "accountId": 1001,
  "stockCode": "005930",
  "stockName": "삼성전자",
  "orderType": "BUY",
  "executedPrice": 72000,
  "executedQuantity": 6,
  "executedAmount": 432000,
  "remainQuantity": 4,
  "orderStatus": "PARTIAL_FILLED",
  "executedAt": "2026-05-28T10:16:02"
}
```
