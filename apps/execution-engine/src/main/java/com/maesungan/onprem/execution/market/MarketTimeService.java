package com.maesungan.onprem.execution.market;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MarketTimeService {

    private final Clock clock;
    private final LocalTime orderAcceptStart;
    private final LocalTime orderAcceptEnd;
    private final LocalTime tradingStart;
    private final LocalTime tradingEnd;
    private final Set<LocalDate> holidays;

    public MarketTimeService(
            Clock clock,
            @Value("${execution.market.order-accept-hours.start:08:30}") String orderAcceptStart,
            @Value("${execution.market.order-accept-hours.end:15:30}") String orderAcceptEnd,
            @Value("${execution.market.trading-hours.start:09:00}") String tradingStart,
            @Value("${execution.market.trading-hours.end:15:30}") String tradingEnd,
            @Value("${execution.market.holidays:}") String holidays
    ) {
        this.clock = clock;
        this.orderAcceptStart = LocalTime.parse(orderAcceptStart);
        this.orderAcceptEnd = LocalTime.parse(orderAcceptEnd);
        this.tradingStart = LocalTime.parse(tradingStart);
        this.tradingEnd = LocalTime.parse(tradingEnd);
        this.holidays = parseHolidays(holidays);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    public boolean isOrderAcceptableNow() {
        return isOrderAcceptableAt(now());
    }

    public boolean isTradingOpenNow() {
        return isTradingOpenAt(now());
    }

    public boolean isOrderAcceptableAt(LocalDateTime dateTime) {
        return isBusinessDay(dateTime.toLocalDate())
                && isBetweenInclusive(dateTime.toLocalTime(), orderAcceptStart, orderAcceptEnd);
    }

    public boolean isTradingOpenAt(LocalDateTime dateTime) {
        return isBusinessDay(dateTime.toLocalDate())
                && isBetweenInclusive(dateTime.toLocalTime(), tradingStart, tradingEnd);
    }

    private boolean isBusinessDay(LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek != DayOfWeek.SATURDAY
                && dayOfWeek != DayOfWeek.SUNDAY
                && !holidays.contains(date);
    }

    private boolean isBetweenInclusive(LocalTime time, LocalTime start, LocalTime end) {
        return !time.isBefore(start) && !time.isAfter(end);
    }

    private Set<LocalDate> parseHolidays(String value) {
        if (!StringUtils.hasText(value)) {
            return Set.of();
        }

        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(LocalDate::parse)
                .collect(Collectors.toUnmodifiableSet());
    }
}
