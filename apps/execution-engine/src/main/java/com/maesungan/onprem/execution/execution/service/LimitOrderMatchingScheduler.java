package com.maesungan.onprem.execution.execution.service;

import com.maesungan.onprem.execution.market.MarketTimeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "execution.matching.scheduler",
        name = "enabled",
        havingValue = "true"
)
public class LimitOrderMatchingScheduler {

    private static final Logger log = LoggerFactory.getLogger(LimitOrderMatchingScheduler.class);

    private final OrderExecutionService orderExecutionService;
    private final MarketTimeService marketTimeService;

    public LimitOrderMatchingScheduler(
            OrderExecutionService orderExecutionService,
            MarketTimeService marketTimeService
    ) {
        this.orderExecutionService = orderExecutionService;
        this.marketTimeService = marketTimeService;
    }

    @Scheduled(fixedDelayString = "${execution.matching.scheduler.fixed-delay-ms:1000}")
    public void matchLimitOrders() {
        int executionCount = orderExecutionService.matchLimitOrders(marketTimeService.now());
        if (executionCount > 0) {
            log.info("Completed scheduled limit order matching. executionCount={}", executionCount);
        }
    }
}
