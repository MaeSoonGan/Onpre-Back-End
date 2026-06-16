# Maesungan On-Prem Backend

온프레미스 환경에서 운영되는 모의투자 원장 시스템과 체결엔진 시스템입니다.

AWS 백엔드는 사용자 요청을 받는 채널계 역할을 담당하며, 온프레미스 백엔드는 최종 주문, 체결, 잔고 확정 기준을 담당합니다.

## Project Structure

```text
maesungan-platform/
├── apps/
│   ├── execution-engine/
│   └── ledger-service/
├── libs/
│   ├── common/
│   └── event-contracts/
├── infra/
├── docs/
├── build.gradle
├── settings.gradle
├── .gitignore
├── .env.example
└── README.md
```

## Modules

### apps/execution-engine

체결엔진 VM에 배포되는 Spring Boot 앱입니다.

- Kafka 주문 이벤트 수신
- 주문 상태 관리
- 미체결 주문 관리
- 시장가/지정가 체결 처리
- 부분체결 처리
- 체결 결과 이벤트 발행

### apps/ledger-service

원장 VM에 배포되는 Spring Boot 앱입니다.

- 계좌 잔고 조회
- 입금 처리
- 보유종목 조회
- 거래내역 조회
- 체결 결과 원장 반영
- EOD 배치 및 대사 관리

### libs/common

여러 앱에서 공유하는 공통 코드 모듈입니다.

- 공통 응답
- 공통 예외
- 에러 코드
- 유틸리티

### libs/event-contracts

Kafka 이벤트 계약을 공유하는 모듈입니다.

- `order.request`
- `order.modify`
- `order.cancel`
- `execution.result`
- `execution.confirmed`

## Local Configuration

환경변수 샘플은 `.env.example`에 정의합니다.
실제 로컬 값은 `.env` 또는 IDE 실행 환경변수에 설정하고 Git에는 올리지 않습니다.

## Build

```bash
./gradlew :apps:execution-engine:bootJar
./gradlew :apps:ledger-service:bootJar
```

Windows PowerShell에서 Gradle Wrapper가 없는 경우 로컬 Gradle 설치 후 아래 명령을 사용할 수 있습니다.

```powershell
gradle :apps:execution-engine:bootJar
gradle :apps:ledger-service:bootJar
```
