package com.maesungan.onprem.execution.order.service;

import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import com.maesungan.onprem.execution.reference.domain.AccountReferenceEntity;
import com.maesungan.onprem.execution.reference.domain.StockReferenceEntity;
import com.maesungan.onprem.execution.reference.repository.AccountReferenceRepository;
import com.maesungan.onprem.execution.reference.repository.StockReferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class OrderEventProcessingService {

    private static final Logger log = LoggerFactory.getLogger(OrderEventProcessingService.class);

    private final OrderRepository orderRepository;
    private final AccountReferenceRepository accountReferenceRepository;
    private final StockReferenceRepository stockReferenceRepository;

    public OrderEventProcessingService(
            OrderRepository orderRepository,
            AccountReferenceRepository accountReferenceRepository,
            StockReferenceRepository stockReferenceRepository
    ) {
        this.orderRepository = orderRepository;
        this.accountReferenceRepository = accountReferenceRepository;
        this.stockReferenceRepository = stockReferenceRepository;
    }

    public void processOrderRequest(OrderRequestEvent event) {
        validateOrderRequest(event);

        if (orderRepository.existsById(event.orderId())) {
            log.info("Order request event is already processed. orderId={}", event.orderId());
            return;
        }

        AccountReferenceEntity account = accountReferenceRepository.findById(event.accountId())
                .orElseThrow(() -> new IllegalArgumentException("Account not found. accountId=" + event.accountId()));
        StockReferenceEntity stock = stockReferenceRepository.findByStockCode(event.stockCode())
                .orElseThrow(() -> new IllegalArgumentException("Stock not found. stockCode=" + event.stockCode()));

        OrderEntity order = OrderEntity.accept(
                event.orderId(),
                event.accountId(),
                account.getMemberId(),
                account.getContestId(),
                stock.getStockId(),
                event.stockCode(),
                event.stockName(),
                toDomainOrderType(event.orderType()),
                toDomainPriceType(event.priceType()),
                event.orderPrice(),
                event.orderQuantity(),
                event.requestedAt()
        );

        orderRepository.save(order);
        log.info(
                "Accepted order request event. orderId={}, accountId={}, stockCode={}",
                event.orderId(),
                event.accountId(),
                event.stockCode()
        );
    }

    public void processOrderModify(OrderModifyEvent event) {
        validateOrderModify(event);

        OrderEntity order = getOrderForUpdate(event.orderId(), event.accountId());
        Long newPrice = switch (event.modifyType()) {
            case PRICE, BOTH -> event.newPrice();
            case QUANTITY -> null;
        };
        Long newQuantity = switch (event.modifyType()) {
            case QUANTITY, BOTH -> event.newQuantity();
            case PRICE -> null;
        };

        order.modify(newPrice, newQuantity, event.requestedAt());
        orderRepository.save(order);

        log.info(
                "Modified order event. orderId={}, accountId={}, modifyType={}",
                event.orderId(),
                event.accountId(),
                event.modifyType()
        );
    }

    public void processOrderCancel(OrderCancelEvent event) {
        validateOrderCancel(event);

        OrderEntity order = getOrderForUpdate(event.orderId(), event.accountId());
        order.cancel(event.requestedAt());
        orderRepository.save(order);

        log.info(
                "Canceled order event. orderId={}, accountId={}",
                event.orderId(),
                event.accountId()
        );
    }

    private void validateOrderRequest(OrderRequestEvent event) {
        requireNotNull(event.orderId(), "orderId");
        requireNotNull(event.accountId(), "accountId");
        requireText(event.stockCode(), "stockCode");
        requireText(event.stockName(), "stockName");
        requireNotNull(event.orderType(), "orderType");
        requireNotNull(event.priceType(), "priceType");
        requirePositive(event.orderQuantity(), "orderQuantity");
        requireNotNull(event.requestedAt(), "requestedAt");

        if (event.priceType() == com.maesungan.onprem.event.order.PriceType.LIMIT) {
            requirePositive(event.orderPrice(), "orderPrice");
        }
    }

    private void validateOrderModify(OrderModifyEvent event) {
        requireNotNull(event.orderId(), "orderId");
        requireNotNull(event.accountId(), "accountId");
        requireNotNull(event.modifyType(), "modifyType");
        requireNotNull(event.requestedAt(), "requestedAt");

        switch (event.modifyType()) {
            case PRICE -> requirePositive(event.newPrice(), "newPrice");
            case QUANTITY -> requirePositive(event.newQuantity(), "newQuantity");
            case BOTH -> {
                requirePositive(event.newPrice(), "newPrice");
                requirePositive(event.newQuantity(), "newQuantity");
            }
        }
    }

    private void validateOrderCancel(OrderCancelEvent event) {
        requireNotNull(event.orderId(), "orderId");
        requireNotNull(event.accountId(), "accountId");
        requireNotNull(event.requestedAt(), "requestedAt");
    }

    private OrderEntity getOrderForUpdate(Long orderId, Long accountId) {
        return orderRepository.findByOrderIdAndAccountIdForUpdate(orderId, accountId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found or account mismatch. orderId=" + orderId + ", accountId=" + accountId));
    }

    private OrderType toDomainOrderType(com.maesungan.onprem.event.order.OrderType orderType) {
        return OrderType.valueOf(orderType.name());
    }

    private PriceType toDomainPriceType(com.maesungan.onprem.event.order.PriceType priceType) {
        return PriceType.valueOf(priceType.name());
    }

    private void requireNotNull(Object value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    private void requireText(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    private void requirePositive(Long value, String fieldName) {
        requireNotNull(value, fieldName);
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive.");
        }
    }
}
