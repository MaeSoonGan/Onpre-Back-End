package com.maesungan.onprem.execution.market;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class MarketTimeConfig {

    @Bean
    public Clock marketClock(@Value("${execution.market.zone-id:Asia/Seoul}") String zoneId) {
        return Clock.system(ZoneId.of(zoneId));
    }
}
