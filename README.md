# 🤝 MaeSoonGan Back-End

## ✍️ 프로젝트 한 줄 소개

`MaeSoonGan Back-End`는 AWS와 온프레미스 환경을 Kafka 이벤트 기반으로 연동하여 회원, 계좌, 대회, 주문, 체결, 원장 데이터를 처리하는 모의투자 서비스 백엔드입니다.

온프레미스 백엔드는 실제 체결 엔진과 원장 시스템을 담당하며, AWS에서 발생한 회원가입, 대회 생성, 대회 참가, 주문 요청 이벤트를 수신해 온프레미스 DB에 반영하고 처리 결과를 다시 Kafka 이벤트로 AWS에 전달합니다.

---

## 🛫 레포지토리 개요

이 레포지토리는 온프레미스 환경에서 실행되는 백엔드 서비스들을 관리하는 멀티 모듈 Gradle 프로젝트입니다.

주요 서비스는 다음과 같습니다.

| 서비스                |     포트 | 역할                                    |
| ------------------ | -----: | ------------------------------------- |
| `member-service`   | `8083` | 회원 정보 저장, 비밀번호 해싱, 회원가입 후 기본 계좌 생성 요청 |
| `ledger-service`   | `8082` | 계좌, 잔고, 보유 종목, 거래 내역, 대회 계좌, 원장 반영    |
| `execution-engine` | `8081` | 주문 수신, 주문 정정 / 취소, 체결 처리, 체결 결과 발행    |

---

## 🔄 전체 흐름

1. AWS에서 회원가입 요청 발생
2. `member-service`가 회원 정보를 온프레미스 DB에 저장
3. `member-service`가 `ledger-service`에 기본 모의투자 계좌 생성을 요청
4. `ledger-service`가 `contestId=0` 기본 계좌 생성
5. AWS에서 대회 생성 / 수정 / 삭제 이벤트 발행
6. `ledger-service`가 대회 정보를 온프레미스 DB에 동기화
7. AWS에서 대회 참가 확정 이벤트 발행
8. `ledger-service`가 대회 전용 계좌 생성
9. AWS에서 주문 요청 / 정정 / 취소 이벤트 발행
10. `execution-engine`이 주문을 저장하고 체결 처리
11. `execution-engine`이 체결 결과 또는 주문 취소 결과를 Kafka로 발행
12. `ledger-service`가 체결 결과를 받아 원장, 잔고, 보유 종목, 거래 내역에 반영
13. AWS는 온프레미스에서 발행한 결과 이벤트를 받아 프론트 화면에 반영

---

## 🛠️ 주요 기능

### 1. 회원 관리

`member-service`는 AWS에서 전달받은 회원 정보를 온프레미스 DB에 저장합니다.

주요 기능은 다음과 같습니다.

* 회원가입
* 로그인 검증
* 아이디 찾기
* 비밀번호 변경
* 비밀번호 초기화
* 회원 탈퇴
* 회원 정보 수정
* 비밀번호 BCrypt 해싱 저장
* 회원가입 후 기본 계좌 생성 요청
* 회원 처리 결과 Kafka 이벤트 발행

비밀번호는 평문으로 저장하지 않고 `password_hash` 컬럼에 해시 값으로 저장합니다.

---

### 2. 계좌 및 원장 관리

`ledger-service`는 계좌와 잔고를 관리합니다.

주요 기능은 다음과 같습니다.

* 기본 모의투자 계좌 생성
* 대회 전용 계좌 생성
* 회원별 / 대회별 계좌 조회
* 계좌 잔고 조회
* 입금 처리
* 보유 종목 조회
* 거래 내역 조회
* 수익률 조회
* 체결 결과 원장 반영
* EOD 배치
* 원장 정합성 점검

계좌는 `memberId + contestId` 조합으로 구분합니다.

| 구분               | 설명         |
| ---------------- | ---------- |
| `contestId = 0`  | 기본 모의투자 계좌 |
| `contestId >= 1` | 대회 전용 계좌   |

회원가입이 완료되면 기본 계좌가 자동 생성되어야 하며, 대회 참가가 확정되면 해당 대회 전용 계좌가 생성됩니다.

---

### 3. 대회 정보 동기화

대회 정보의 원본은 AWS입니다.

AWS에서 대회 생성, 수정, 종료, 삭제가 발생하면 `contest.event` 토픽으로 이벤트를 발행하고, `ledger-service`가 이를 소비해 온프레미스 DB의 `contests` 테이블에 동기화합니다.

처리하는 이벤트 타입은 다음과 같습니다.

* `CONTEST_CREATED`
* `CONTEST_UPDATED`
* `CONTEST_CLOSED`
* `CONTEST_DELETED`

온프레미스에서는 대회를 직접 생성하지 않고 AWS에서 동기화된 복사본만 유지합니다.

---

### 4. 대회 참가 계좌 생성

AWS에서 대회 참가가 확정되면 `contest.participation.event` 토픽으로 이벤트를 발행합니다.

예시 payload는 다음과 같습니다.

```json
{
  "eventType": "CONTEST_PARTICIPATION_CONFIRMED",
  "requestId": "uuid",
  "status": "CONFIRMED",
  "memberId": 56,
  "userId": "testtest",
  "contestId": 10,
  "confirmedAt": "2026-06-14T16:01:00"
}
```

`ledger-service`는 해당 이벤트를 받아 대회 정보 검증 후 대회 전용 계좌를 생성하고, 생성 결과를 `account.event` 토픽으로 AWS에 전달합니다.

---

### 5. 주문 처리 및 체결

`execution-engine`은 AWS에서 발행한 주문 이벤트를 Kafka로 수신합니다.

사용하는 토픽은 다음과 같습니다.

| Topic           | 설명       |
| --------------- | -------- |
| `order.request` | 신규 주문 요청 |
| `order.modify`  | 주문 정정 요청 |
| `order.cancel`  | 주문 취소 요청 |

주문 처리 규칙은 다음과 같습니다.

* 주문 접수 가능 시간은 기본 `08:30 ~ 15:30`
* 체결 가능 시간은 기본 `09:00 ~ 15:30`
* 시장가 주문은 현재가 조회 후 즉시 체결
* 지정가 주문은 스케줄러가 현재가를 조회해 조건 만족 시 체결
* 매수 지정가 체결 조건: `orderPrice >= currentPrice`
* 매도 지정가 체결 조건: `orderPrice <= currentPrice`
* 미체결 주문은 장 마감 시 자동 취소 가능

---

### 6. 체결 결과 발행

`execution-engine`은 체결이 발생하면 `execution.result` 토픽으로 체결 결과를 발행합니다.

`ledger-service`는 이 이벤트를 소비해 다음 데이터를 반영합니다.

* 주문 상태
* 체결 내역
* 계좌 잔고
* 보유 종목
* 거래 내역
* 수익률 계산에 필요한 데이터

원장 반영이 완료되면 `ledger-service`는 `execution.confirmed` 이벤트를 발행합니다.

---

### 7. 주문 취소 결과 발행

주문 취소가 확정되면 `execution-engine`은 `order.cancel.result` 토픽으로 취소 결과를 발행합니다.

AWS는 이 이벤트를 받아 예약금을 반환하거나 주문 상태를 갱신할 수 있습니다.

예시 payload는 다음과 같습니다.

```json
{
  "eventType": "ORDER_CANCEL_CONFIRMED",
  "eventId": "order-cancel-confirmed:990018",
  "orderId": 990018,
  "accountId": 3020,
  "stockCode": "005930",
  "stockName": "삼성전자",
  "side": "BUY",
  "orderType": "LIMIT",
  "orderPrice": 336250,
  "orderQuantity": 3,
  "remainingQuantity": 0,
  "canceledQuantity": 2,
  "releasedAmount": 672500,
  "updatedDeposit": 9663500,
  "updatedAvailableBalance": 9663500,
  "status": "CANCELED",
  "reason": null,
  "confirmedAt": "2026-06-15T11:20:00"
}
```

---

## 📚 기술 스택

* `Java 17`
* `Spring Boot 3.3.5`
* `Spring Web`
* `Spring Data JPA`
* `Spring Kafka`
* `Spring Validation`
* `Spring Security Crypto`
* `Spring Actuator`
* `Springdoc OpenAPI`
* `Gradle Multi Module`
* `MySQL`
* `Kafka`
* `Hibernate`
* `JUnit 5`
* `Spring Boot Test`
* `Spring Kafka Test`
* `Prometheus Metrics`
* `OpenTelemetry Java Agent`

---

## 📋 디렉터리 구조

```text
maesungan-platform/
├── apps/
│   ├── member-service/
│   │   └── 회원가입, 로그인 검증, 비밀번호 해싱, 회원 명령 처리
│   │
│   ├── ledger-service/
│   │   └── 계좌, 잔고, 보유 종목, 거래 내역, 대회 계좌, 원장 반영
│   │
│   └── execution-engine/
│       └── 주문 수신, 주문 정정 / 취소, 체결 처리, 체결 결과 발행
│
├── libs/
│   ├── common/
│   │   └── 공통 응답, 공통 예외, 에러 코드
│   │
│   └── event-contracts/
│       └── Kafka 토픽 상수, 이벤트 DTO
│
├── docs/
│   └── API 계약, 도메인 모델 문서
│
├── infra/
│   └── 인프라 관련 파일
│
├── build.gradle
├── settings.gradle
├── gradlew
├── gradlew.bat
└── .env.example
```

---

## 🔧 트러블슈팅

### 1. DB Dialect 오류

다음 오류가 발생할 수 있습니다.

```text
Unable to determine Dialect without JDBC metadata
```

주요 원인은 DB URL 환경변수가 제대로 주입되지 않은 경우입니다.

확인해야 할 값은 다음과 같습니다.

```properties
SPRING_DATASOURCE_URL=jdbc:mysql://10.6.10.11:6033/onprem_ledger?serverTimezone=Asia/Seoul&characterEncoding=UTF-8&useInformationSchema=true
SPRING_DATASOURCE_USERNAME=appuser
SPRING_DATASOURCE_PASSWORD=change_me
SPRING_DATASOURCE_DRIVER_CLASS_NAME=com.mysql.cj.jdbc.Driver
SPRING_JPA_DATABASE_PLATFORM=org.hibernate.dialect.MySQLDialect
SPRING_JPA_HIBERNATE_DDL_AUTO=none
SPRING_JPA_PROPERTIES_HIBERNATE_TEMP_USE_JDBC_METADATA_DEFAULTS=false
```

---

### 2. Kafka Consumer가 메시지를 받지 않는 경우

확인해야 할 항목은 다음과 같습니다.

* Kafka broker IP가 맞는지 확인
* Topic 이름이 맞는지 확인
* Consumer group id가 맞는지 확인
* Consumer auto startup 설정 확인
* 최신 jar가 배포되었는지 확인

`execution-engine`은 다음 값이 필요합니다.

```properties
EXECUTION_KAFKA_LISTENER_AUTO_STARTUP=true
KAFKA_BOOTSTRAP_SERVERS=10.4.10.33:9092
```

---

### 3. 회원가입 후 계좌가 생성되지 않는 경우

확인해야 할 항목은 다음과 같습니다.

* `member-service`가 최신 jar로 배포되었는지 확인
* `ledger-service`가 `8082` 포트로 실행 중인지 확인
* `member-service`의 `LEDGER_SERVICE_BASE_URL` 값이 맞는지 확인
* 서비스 간 인증 토큰이 필요한 경우 `SERVICE_AUTH_TOKEN` 값이 일치하는지 확인
* `member-service` 로그에 계좌 생성 요청 로그가 있는지 확인

확인 명령어는 다음과 같습니다.

```bash
sudo journalctl -u member-service -n 200 --no-pager
sudo journalctl -u ledger-service -n 200 --no-pager
sudo ss -lntp | grep 8082
sudo ss -lntp | grep 8083
```

---

### 4. 서비스 jar가 잘못 배포된 경우

`ledger-service` 위치에 `member-service` jar가 올라가면 `ledger-service`가 떠 있는 것처럼 보여도 실제 로그에는 `MemberServiceApplication`이 찍힐 수 있습니다.

확인 명령어는 다음과 같습니다.

```bash
sudo ps -fp $(pgrep -f ledger-service.jar) -ww
sudo journalctl -u ledger-service -n 100 --no-pager
```

이 경우 올바른 서비스 jar를 다시 빌드해서 해당 서비스 경로에 재배포해야 합니다.

---

### 5. 주문이 들어갔는데 체결되지 않는 경우

확인해야 할 항목은 다음과 같습니다.

* `order.request` 토픽에 메시지가 들어갔는지 확인
* `execution-engine` consumer가 실행 중인지 확인
* `orders` 테이블에 주문이 저장되었는지 확인
* 현재가 서비스가 정상 응답하는지 확인
* 지정가 주문의 경우 현재가가 체결 조건을 만족하는지 확인
* 매칭 스케줄러가 켜져 있는지 확인

필요한 설정은 다음과 같습니다.

```properties
MARKET_REALTIME_ENABLED=true
MARKET_REALTIME_BASE_URL=http://10.14.110.239:8087
EXECUTION_MATCHING_SCHEDULER_ENABLED=true
```

---

### 6. 주문 취소 후 AWS 예약금이 반환되지 않는 경우

확인해야 할 항목은 다음과 같습니다.

* `execution-engine` 최신 jar 배포 여부
* `order.cancel` 이벤트 소비 여부
* `order.cancel.result` 이벤트 발행 여부
* AWS consumer가 `order.cancel.result` 토픽을 구독하는지 여부
* `account_balances` 테이블에 해당 계좌 잔고가 존재하는지 여부

---

### 7. OpenTelemetry `UNIMPLEMENTED` 로그

다음 로그는 OpenTelemetry Collector 설정과 관련된 문제일 수 있습니다.

```text
unknown service opentelemetry.proto.collector.metrics.v1.MetricsService
unknown service opentelemetry.proto.collector.logs.v1.LogsService
```

임시로 logs / metrics export를 끄려면 다음 값을 설정할 수 있습니다.

```properties
OTEL_LOGS_EXPORTER=none
OTEL_METRICS_EXPORTER=none
```

---

### 8. 서비스 배포 명령어 예시

`execution-engine` 배포 예시는 다음과 같습니다.

로컬 Windows 환경에서 jar를 빌드합니다.

```bash
gradlew.bat :apps:execution-engine:clean :apps:execution-engine:bootJar -x test
dir apps\execution-engine\build\libs
```

VM으로 jar 파일을 전송합니다.

```bash
scp apps\execution-engine\build\libs\execution-engine-0.0.1-SNAPSHOT.jar admin@10.4.10.11:/tmp/execution-engine.jar
```

VM 안에서 다음 명령어를 실행합니다.

```bash
sudo systemctl stop execution-engine
sudo cp /opt/maesoongan/execution-engine/execution-engine.jar /opt/maesoongan/execution-engine/execution-engine.jar.bak.$(date +%Y%m%d%H%M%S)
sudo cp /tmp/execution-engine.jar /opt/maesoongan/execution-engine/execution-engine.jar
sudo chown admin:admin /opt/maesoongan/execution-engine/execution-engine.jar
sudo systemctl restart execution-engine
sudo systemctl status execution-engine
sudo journalctl -u execution-engine -n 100 --no-pager
sudo ss -lntp | grep 8081
curl -v http://localhost:8081/actuator/health
```
