package com.maesungan.onprem.execution.market;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class MarketTimeServiceTest {

    @Test
    void orderAcceptHoursAllowPreOpenWeekdayOrders() {
        MarketTimeService service = marketTimeService("2026-05-28T00:00:00Z", "");

        assertThat(service.isOrderAcceptableAt(LocalDateTime.of(2026, 5, 28, 8, 30))).isTrue();
        assertThat(service.isOrderAcceptableAt(LocalDateTime.of(2026, 5, 28, 15, 30))).isTrue();
        assertThat(service.isOrderAcceptableAt(LocalDateTime.of(2026, 5, 28, 15, 31))).isFalse();
    }

    @Test
    void tradingHoursStartAtNineAndEndAtFifteenThirty() {
        MarketTimeService service = marketTimeService("2026-05-28T00:00:00Z", "");

        assertThat(service.isTradingOpenAt(LocalDateTime.of(2026, 5, 28, 8, 59, 59))).isFalse();
        assertThat(service.isTradingOpenAt(LocalDateTime.of(2026, 5, 28, 9, 0))).isTrue();
        assertThat(service.isTradingOpenAt(LocalDateTime.of(2026, 5, 28, 15, 30))).isTrue();
        assertThat(service.isTradingOpenAt(LocalDateTime.of(2026, 5, 28, 15, 30, 1))).isFalse();
    }

    @Test
    void weekendsAndConfiguredHolidaysAreClosed() {
        MarketTimeService service = marketTimeService("2026-05-28T00:00:00Z", "2026-05-28");

        assertThat(service.isOrderAcceptableAt(LocalDateTime.of(2026, 5, 28, 10, 0))).isFalse();
        assertThat(service.isTradingOpenAt(LocalDateTime.of(2026, 5, 30, 10, 0))).isFalse();
    }

    @Test
    void nowUsesConfiguredClock() {
        MarketTimeService service = marketTimeService("2026-05-28T01:00:00Z", "");

        assertThat(service.now()).isEqualTo(LocalDateTime.of(2026, 5, 28, 10, 0));
        assertThat(service.isTradingOpenNow()).isTrue();
    }

    private MarketTimeService marketTimeService(String instant, String holidays) {
        Clock clock = Clock.fixed(Instant.parse(instant), ZoneId.of("Asia/Seoul"));
        return new MarketTimeService(
                clock,
                "08:30",
                "15:30",
                "09:00",
                "15:30",
                holidays
        );
    }
}
