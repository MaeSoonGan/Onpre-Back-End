# Order Event Processing

이번 이슈의 범위는 원장 시스템 실제 연동 전까지입니다.

## Topics

| Topic | Direction | Handler |
| --- | --- | --- |
| `order.request` | 채널계 -> 체결엔진 | 신규 주문 저장 |
| `order.modify` | 채널계 -> 체결엔진 | 미체결 주문 가격/수량 정정 |
| `order.cancel` | 채널계 -> 체결엔진 | 미체결 주문 취소 |
| `execution.result` | 체결엔진 -> 원장시스템 | 체결 결과 발행 기반 |

## Current Implementation Stage

- `order.request`, `order.modify`, `order.cancel` Kafka 리스너를 추가했다.
- 각 리스너는 `libs/event-contracts`의 이벤트 DTO로 역직렬화한 뒤 `OrderEventProcessingService`로 위임한다.
- `order.request`는 계좌/종목 참조 데이터를 조회해 `orders` 테이블에 `ACCEPTED` 상태로 저장한다.
- 중복 수신된 `order.request`는 `orderId` 기준으로 이미 저장된 경우 건너뛴다.
- `order.modify`는 미체결 주문의 가격/수량을 정정하고 `updated_at`을 갱신한다.
- `order.cancel`은 미체결 잔량을 취소 수량으로 옮기고 `remaining_quantity=0`, `canceled_at`, `updated_at`, 종료 상태를 갱신한다.
- `execution.result`를 원장 시스템이 소비할 수 있도록 Kafka 발행 publisher를 추가했다.
- 로컬 API 실행 시 Kafka 연결을 강제하지 않도록 `EXECUTION_KAFKA_LISTENER_AUTO_STARTUP=false`를 기본값으로 둔다.
- Embedded Kafka 통합 테스트로 주문 이벤트 수신과 체결 결과 발행을 검증한다.
- 실 인프라 테스트는 `-Dexecution.real-infra-test=true`를 명시한 경우에만 실행되며, 실제 Kafka와 MySQL에 테스트 주문을 생성한 뒤 정리한다.
- 수동 확인용 실 인프라 테스트는 `-Dexecution.manual-infra-test=true`와 `-Dexecution.manual-test-order-id={orderId}`를 명시해 실행하며, 테스트 주문을 삭제하지 않는다.

## DB Required Column Policy

현재 `order.request` 이벤트에는 `memberId`, `stockId`, `contestId`가 없다. 하지만 `orders` 테이블은 다음 컬럼을 `NOT NULL`로 요구한다.

| Column | Policy |
| --- | --- |
| `member_id` | `accounts.id = accountId`로 계좌를 조회해 `accounts.member_id` 사용 |
| `contest_id` | `accounts.id = accountId`로 계좌를 조회해 `accounts.contest_id` 사용 |
| `stock_id` | `stocks.stock_code = stockCode`로 종목을 조회해 `stocks.id` 사용 |
| `stock_name` | 이벤트의 `stockName`을 우선 사용하되, 종목 조회 결과와 다르면 후속 검증 정책 필요 |
| `executed_quantity` | 신규 주문 저장 시 `0` |
| `canceled_quantity` | 신규 주문 저장 시 `0` |
| `remaining_quantity` | 신규 주문 저장 시 `orderQuantity` |
| `status` | 신규 주문 저장 시 `ACCEPTED` |
| `ordered_at` | 이벤트의 `requestedAt` |
| `accepted_at` | 신규 주문 저장 시 `requestedAt` |

계좌 또는 종목을 찾을 수 없으면 주문은 저장하지 않고 Kafka 에러 핸들러가 재시도 후 실패 로그를 남긴다. 거부 주문 저장 여부와 `reject_reason` 기록 방식은 후속 단계에서 확정한다.

## Modify Rules

- `PRICE`: 가격만 정정한다.
- `QUANTITY`: 수량만 정정한다.
- `BOTH`: 가격과 수량을 모두 정정한다.
- 종료 상태 주문은 정정할 수 없다.
- 새 주문 수량은 이미 체결된 수량보다 커야 한다.
- 정정 후 미체결 잔량은 `newQuantity - executedQuantity - canceledQuantity`로 계산한다.

## Cancel Rules

- 종료 상태 주문은 취소할 수 없다.
- 미체결 잔량이 있는 주문만 취소할 수 있다.
- 취소 시 `canceled_quantity`, `remaining_quantity`, `status`, `canceled_at`, `updated_at`을 갱신한다.
- 체결 수량이 있는 주문을 취소하면 내부 상태는 `PARTIALLY_CANCELED`, 체결 수량이 없으면 `CANCELED`로 저장한다.

## Out Of Scope

- 원장 시스템의 `execution.result` 컨슈밍
- 체결 결과에 따른 원장 잔고 반영 검증
- Kafka 재처리/보상 정책의 운영 수준 설계
