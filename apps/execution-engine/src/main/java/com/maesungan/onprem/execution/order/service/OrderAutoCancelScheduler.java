package com.maesungan.onprem.execution.order.service;

import com.maesungan.onprem.execution.market.MarketTimeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "execution.auto-cancel.scheduler",
        name = "enabled",
        havingValue = "true"
)
public class OrderAutoCancelScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderAutoCancelScheduler.class);

    private final OrderAutoCancelService orderAutoCancelService;
    private final MarketTimeService marketTimeService;

    public OrderAutoCancelScheduler(
            OrderAutoCancelService orderAutoCancelService,
            MarketTimeService marketTimeService
    ) {
        this.orderAutoCancelService = orderAutoCancelService;
        this.marketTimeService = marketTimeService;
    }

    @Scheduled(
            cron = "${execution.auto-cancel.scheduler.cron:0 30 15 * * MON-FRI}",
            zone = "${execution.market.zone-id:Asia/Seoul}"
    )
    public void cancelPendingOrders() {
        int canceledCount = orderAutoCancelService.cancelPendingOrders(marketTimeService.now());
        if (canceledCount > 0) {
            log.info("Completed scheduled pending order auto-cancel. canceledCount={}", canceledCount);
        }
    }
}
