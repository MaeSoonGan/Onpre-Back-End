package com.maesungan.onprem.execution.order.service;

import com.maesungan.onprem.event.order.OrderCancelEvent;
import com.maesungan.onprem.event.order.OrderCancelResultEvent;
import com.maesungan.onprem.event.order.OrderCancelResultStatus;
import com.maesungan.onprem.event.order.OrderCancelResultType;
import com.maesungan.onprem.event.order.OrderModifyEvent;
import com.maesungan.onprem.event.order.OrderRequestEvent;
import com.maesungan.onprem.execution.execution.service.OrderExecutionService;
import com.maesungan.onprem.execution.market.MarketTimeService;
import com.maesungan.onprem.execution.order.domain.OrderEntity;
import com.maesungan.onprem.execution.order.domain.OrderType;
import com.maesungan.onprem.execution.order.domain.PriceType;
import com.maesungan.onprem.execution.order.messaging.OrderCancelResultPublisher;
import com.maesungan.onprem.execution.order.repository.OrderRepository;
import com.maesungan.onprem.execution.reference.domain.AccountBalanceReferenceEntity;
import com.maesungan.onprem.execution.reference.domain.AccountReferenceEntity;
import com.maesungan.onprem.execution.reference.repository.AccountBalanceReferenceRepository;
import com.maesungan.onprem.execution.reference.domain.StockReferenceEntity;
import com.maesungan.onprem.execution.reference.repository.AccountReferenceRepository;
import com.maesungan.onprem.execution.reference.repository.StockReferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
@Transactional
public class OrderEventProcessingService {

    private static final Logger log = LoggerFactory.getLogger(OrderEventProcessingService.class);

    private final OrderRepository orderRepository;
    private final AccountReferenceRepository accountReferenceRepository;
    private final StockReferenceRepository stockReferenceRepository;
    private final OrderExecutionService orderExecutionService;
    private final MarketTimeService marketTimeService;
    private final AccountBalanceReferenceRepository accountBalanceReferenceRepository;
    private final OrderCancelResultPublisher orderCancelResultPublisher;

    public OrderEventProcessingService(
            OrderRepository orderRepository,
            AccountReferenceRepository accountReferenceRepository,
            StockReferenceRepository stockReferenceRepository,
            OrderExecutionService orderExecutionService,
            MarketTimeService marketTimeService,
            AccountBalanceReferenceRepository accountBalanceReferenceRepository,
            OrderCancelResultPublisher orderCancelResultPublisher
    ) {
        this.orderRepository = orderRepository;
        this.accountReferenceRepository = accountReferenceRepository;
        this.stockReferenceRepository = stockReferenceRepository;
        this.orderExecutionService = orderExecutionService;
        this.marketTimeService = marketTimeService;
        this.accountBalanceReferenceRepository = accountBalanceReferenceRepository;
        this.orderCancelResultPublisher = orderCancelResultPublisher;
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

        LocalDateTime processedAt = marketTimeService.now();
        if (!marketTimeService.isOrderAcceptableAt(processedAt)) {
            order.reject("Market is not accepting orders.", processedAt);
            orderRepository.save(order);
            log.info(
                    "Rejected order outside order accept hours. orderId={}, accountId={}, stockCode={}",
                    event.orderId(),
                    event.accountId(),
                    event.stockCode()
            );
            return;
        }

        orderRepository.save(order);
        if (order.getPriceType() == PriceType.MARKET) {
            orderExecutionService.executeMarketOrder(order, processedAt);
        }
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
        Long canceledQuantity = order.getRemainingQuantity();
        order.cancel(event.requestedAt());
        orderRepository.save(order);
        orderCancelResultPublisher.publish(toOrderCancelConfirmedEvent(order, canceledQuantity));

        log.info(
                "Canceled order event. orderId={}, accountId={}",
                event.orderId(),
                event.accountId()
        );
    }

    private OrderCancelResultEvent toOrderCancelConfirmedEvent(OrderEntity order, Long canceledQuantity) {
        Long releasedAmount = calculateReleasedAmount(order, canceledQuantity);
        AccountBalanceReferenceEntity accountBalance = accountBalanceReferenceRepository.findById(order.getAccountId())
                .orElseThrow(() -> new IllegalStateException(
                        "Account balance not found. accountId=" + order.getAccountId()));
        Long updatedDeposit = accountBalance.getCashBalance();
        Long updatedAvailableBalance = accountBalance.getAvailableCash() + releasedAmount;

        return new OrderCancelResultEvent(
                OrderCancelResultType.ORDER_CANCEL_CONFIRMED,
                "order-cancel-confirmed:" + order.getOrderId(),
                order.getOrderId(),
                order.getAccountId(),
                order.getStockCode(),
                order.getStockName(),
                toEventOrderType(order.getOrderType()),
                toEventPriceType(order.getPriceType()),
                order.getOrderPrice(),
                order.getOrderQuantity(),
                order.getRemainingQuantity(),
                canceledQuantity,
                releasedAmount,
                updatedDeposit,
                updatedAvailableBalance,
                OrderCancelResultStatus.CANCELED,
                null,
                order.getCanceledAt()
        );
    }

    private Long calculateReleasedAmount(OrderEntity order, Long canceledQuantity) {
        if (order.getOrderType() != OrderType.BUY || order.getPriceType() != PriceType.LIMIT || order.getOrderPrice() == null) {
            return 0L;
        }
        return order.getOrderPrice() * canceledQuantity;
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

    private com.maesungan.onprem.event.order.OrderType toEventOrderType(OrderType orderType) {
        return com.maesungan.onprem.event.order.OrderType.valueOf(orderType.name());
    }

    private com.maesungan.onprem.event.order.PriceType toEventPriceType(PriceType priceType) {
        return com.maesungan.onprem.event.order.PriceType.valueOf(priceType.name());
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
