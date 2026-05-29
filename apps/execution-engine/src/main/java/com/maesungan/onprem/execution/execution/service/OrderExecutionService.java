package com.maesungan.onprem.execution.execution.service;

import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import com.maesungan.onprem.execution.execution.domain.ExecutionEntity;
import com.maesungan.onprem.execution.execution.messaging.ExecutionResultPublisher;
import com.maesungan.onprem.execution.execution.repository.ExecutionRepository;
import com.maesungan.onprem.execution.market.MarketPrice;
import com.maesungan.onprem.execution.market.MarketPriceClient;
import com.maesungan.onprem.execution.market.MarketTimeService;
import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderStatus;
import com.maesungan.onprem.execution.order.domain.PriceType;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class OrderExecutionService {

    private static final Logger log = LoggerFactory.getLogger(OrderExecutionService.class);

    private static final String CURRENT_PRICE_UNAVAILABLE = "Current price is unavailable.";

    private final MarketPriceClient marketPriceClient;
    private final OrderRepository orderRepository;
    private final ExecutionRepository executionRepository;
    private final ExecutionResultPublisher executionResultPublisher;
    private final MarketTimeService marketTimeService;

    public OrderExecutionService(
            MarketPriceClient marketPriceClient,
            OrderRepository orderRepository,
            ExecutionRepository executionRepository,
            ExecutionResultPublisher executionResultPublisher,
            MarketTimeService marketTimeService
    ) {
        this.marketPriceClient = marketPriceClient;
        this.orderRepository = orderRepository;
        this.executionRepository = executionRepository;
        this.executionResultPublisher = executionResultPublisher;
        this.marketTimeService = marketTimeService;
    }

    public int matchLimitOrders(LocalDateTime matchedAt) {
        if (!marketTimeService.isTradingOpenAt(matchedAt)) {
            log.debug("Skipped limit order matching outside trading hours. matchedAt={}", matchedAt);
            return 0;
        }

        List<String> stockCodes = orderRepository.findPendingLimitStockCodes();
        if (stockCodes.isEmpty()) {
            return 0;
        }

        Map<String, MarketPrice> marketPrices = marketPriceClient.getCurrentPrices(stockCodes);
        int executionCount = 0;
        for (String stockCode : stockCodes) {
            MarketPrice marketPrice = marketPrices.get(stockCode);
            if (marketPrice == null) {
                log.debug("Skipped limit order matching because current price is unavailable. stockCode={}", stockCode);
                continue;
            }

            executionCount += executeLimitOrders(
                    orderRepository.findExecutableBuyLimitOrdersForUpdate(stockCode, marketPrice.currentPrice()),
                    marketPrice.currentPrice(),
                    matchedAt
            );
            executionCount += executeLimitOrders(
                    orderRepository.findExecutableSellLimitOrdersForUpdate(stockCode, marketPrice.currentPrice()),
                    marketPrice.currentPrice(),
                    matchedAt
            );
        }

        return executionCount;
    }

    public void executeMarketOrder(OrderEntity order, LocalDateTime executedAt) {
        if (order.getPriceType() != PriceType.MARKET) {
            throw new IllegalArgumentException("Only market orders can be executed immediately.");
        }
        if (!marketTimeService.isTradingOpenAt(executedAt)) {
            order.reject("Market is not open.", executedAt);
            orderRepository.save(order);
            log.info(
                    "Rejected market order outside trading hours. orderId={}, stockCode={}",
                    order.getOrderId(),
                    order.getStockCode()
            );
            return;
        }

        Optional<MarketPrice> marketPrice = marketPriceClient.getCurrentPrice(order.getStockCode());
        if (marketPrice.isEmpty()) {
            order.reject(CURRENT_PRICE_UNAVAILABLE, executedAt);
            orderRepository.save(order);
            log.info(
                    "Rejected market order because current price is unavailable. orderId={}, stockCode={}",
                    order.getOrderId(),
                    order.getStockCode()
            );
            return;
        }

        executeOrder(order, marketPrice.get().currentPrice(), order.getRemainingQuantity(), executedAt);
        log.info(
                "Executed market order. orderId={}, stockCode={}, executedPrice={}, executedQuantity={}",
                order.getOrderId(),
                order.getStockCode(),
                marketPrice.get().currentPrice(),
                order.getExecutedQuantity()
        );
    }

    private int executeLimitOrders(List<OrderEntity> orders, Long executedPrice, LocalDateTime executedAt) {
        int executionCount = 0;
        for (OrderEntity order : orders) {
            Long executedQuantity = order.getRemainingQuantity();
            executeOrder(order, executedPrice, executedQuantity, executedAt);
            executionCount++;
            log.info(
                    "Executed limit order. orderId={}, stockCode={}, executedPrice={}, executedQuantity={}",
                    order.getOrderId(),
                    order.getStockCode(),
                    executedPrice,
                    executedQuantity
            );
        }
        return executionCount;
    }

    private void executeOrder(
            OrderEntity order,
            Long executedPrice,
            Long executedQuantity,
            LocalDateTime executedAt
    ) {
        order.execute(executedQuantity, executedAt);

        ExecutionEntity execution = ExecutionEntity.fromExecutedOrder(
                order,
                executedPrice,
                executedQuantity,
                executedAt
        );
        ExecutionEntity savedExecution = executionRepository.saveAndFlush(execution);
        orderRepository.save(order);

        executionResultPublisher.publish(toExecutionResultEvent(savedExecution));
    }

    private ExecutionResultEvent toExecutionResultEvent(ExecutionEntity execution) {
        return new ExecutionResultEvent(
                execution.getExecutionId(),
                execution.getOrderId(),
                execution.getAccountId(),
                execution.getStockCode(),
                execution.getStockName(),
                com.maesungan.onprem.event.order.OrderType.valueOf(execution.getOrderType().name()),
                execution.getExecutedPrice(),
                execution.getExecutedQuantity(),
                execution.getExecutedAmount(),
                execution.getRemainingQuantityAfter(),
                toEventOrderStatus(execution.getOrderStatusAfter()),
                execution.getExecutedAt()
        );
    }

    private com.maesungan.onprem.event.order.OrderStatus toEventOrderStatus(OrderStatus orderStatus) {
        return switch (orderStatus) {
            case FILLED -> com.maesungan.onprem.event.order.OrderStatus.FILLED;
            case PARTIAL_FILLED, PARTIALLY_FILLED -> com.maesungan.onprem.event.order.OrderStatus.PARTIAL_FILLED;
            case CANCELED, PARTIALLY_CANCELED, EXPIRED -> com.maesungan.onprem.event.order.OrderStatus.CANCELED;
            case REJECTED -> com.maesungan.onprem.event.order.OrderStatus.REJECTED;
            case ACCEPTED, OPEN -> com.maesungan.onprem.event.order.OrderStatus.ACCEPTED;
        };
    }
}
