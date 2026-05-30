package com.maesungan.onprem.ledger.execution.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.maesungan.onprem.event.ExecutionConfirmedEvent;
import com.maesungan.onprem.event.execution.ExecutionResultEvent;
import com.maesungan.onprem.event.order.OrderStatus;
import com.maesungan.onprem.event.order.OrderType;
import com.maesungan.onprem.ledger.account.entity.Account;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.event.publisher.ExecutionConfirmedEventPublisher;
import com.maesungan.onprem.ledger.execution.entity.ExecutionEntity;
import com.maesungan.onprem.ledger.execution.repository.ExecutionRepository;
import com.maesungan.onprem.ledger.holding.entity.Holding;
import com.maesungan.onprem.ledger.holding.repository.HoldingRepository;
import com.maesungan.onprem.ledger.order.entity.LedgerOrderStatus;
import com.maesungan.onprem.ledger.order.entity.OrderEntity;
import com.maesungan.onprem.ledger.order.entity.OrderPriceType;
import com.maesungan.onprem.ledger.order.entity.OrderSide;
import com.maesungan.onprem.ledger.order.entity.OrderStatusHistory;
import com.maesungan.onprem.ledger.order.repository.OrderRepository;
import com.maesungan.onprem.ledger.order.repository.OrderStatusHistoryRepository;
import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.ReferenceType;
import com.maesungan.onprem.ledger.transaction.repository.AccountTransactionRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ExecutionResultLedgerServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountBalanceRepository accountBalanceRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ExecutionRepository executionRepository;

    @Mock
    private HoldingRepository holdingRepository;

    @Mock
    private AccountTransactionRepository accountTransactionRepository;

    @Mock
    private OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Mock
    private ExecutionConfirmedEventPublisher executionConfirmedEventPublisher;

    private ExecutionResultLedgerService service;

    @BeforeEach
    void setUp() {
        service = new ExecutionResultLedgerService(
                accountRepository,
                accountBalanceRepository,
                orderRepository,
                executionRepository,
                holdingRepository,
                accountTransactionRepository,
                orderStatusHistoryRepository,
                executionConfirmedEventPublisher
        );
    }

    @Test
    void reflectBuyExecutionResultUpdatesLedgerAndPublishesConfirmedEvent() {
        ExecutionResultEvent event = buyEvent();
        Account account = account(1001L, 11L, 0L);
        AccountBalance accountBalance = accountBalance(1001L, 10_000_000L);
        OrderEntity order = order(5001L, 1001L, 11L, 0L, 1L, 10L);

        given(accountTransactionRepository.existsByReferenceTypeAndReferenceId(
                ReferenceType.EXECUTION,
                event.executionId()
        )).willReturn(false);
        given(accountRepository.findById(1001L)).willReturn(Optional.of(account));
        given(accountBalanceRepository.findByAccountIdForUpdate(1001L)).willReturn(Optional.of(accountBalance));
        given(orderRepository.findByIdForUpdate(5001L)).willReturn(Optional.of(order));
        given(executionRepository.existsById(8001L)).willReturn(false);
        given(holdingRepository.findByAccountIdAndStockCode(1001L, "005930")).willReturn(Optional.empty());
        given(holdingRepository.save(any(Holding.class))).willAnswer(invocation -> invocation.getArgument(0));
        given(executionConfirmedEventPublisher.publish(any(ExecutionConfirmedEvent.class)))
                .willReturn(CompletableFuture.completedFuture(null));

        service.reflectExecutionResult(event);

        then(executionRepository).should().save(any(ExecutionEntity.class));
        then(accountTransactionRepository).should().save(any(AccountTransaction.class));
        then(orderStatusHistoryRepository).should().save(any(OrderStatusHistory.class));
        then(executionConfirmedEventPublisher).should().publish(any(ExecutionConfirmedEvent.class));
    }

    @Test
    void reflectExecutionResultSkipsWhenExecutionTransactionAlreadyExists() {
        ExecutionResultEvent event = buyEvent();
        given(accountTransactionRepository.existsByReferenceTypeAndReferenceId(
                ReferenceType.EXECUTION,
                event.executionId()
        )).willReturn(true);

        service.reflectExecutionResult(event);

        then(executionRepository).should(never()).save(any());
        then(executionConfirmedEventPublisher).should(never()).publish(any());
    }

    private ExecutionResultEvent buyEvent() {
        return new ExecutionResultEvent(
                8001L,
                5001L,
                1001L,
                "005930",
                "Samsung Electronics",
                OrderType.BUY,
                72_000L,
                6L,
                432_000L,
                4L,
                OrderStatus.PARTIAL_FILLED,
                LocalDateTime.of(2026, 5, 28, 10, 16, 2)
        );
    }

    private Account account(Long accountId, Long memberId, Long contestId) {
        try {
            var constructor = Account.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            Account account = constructor.newInstance();
            ReflectionTestUtils.setField(account, "id", accountId);
            ReflectionTestUtils.setField(account, "memberId", memberId);
            ReflectionTestUtils.setField(account, "contestId", contestId);
            return account;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private AccountBalance accountBalance(Long accountId, Long cashBalance) {
        try {
            var constructor = AccountBalance.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AccountBalance accountBalance = constructor.newInstance();
            ReflectionTestUtils.setField(accountBalance, "accountId", accountId);
            ReflectionTestUtils.setField(accountBalance, "cashBalance", cashBalance);
            ReflectionTestUtils.setField(accountBalance, "availableCash", cashBalance);
            ReflectionTestUtils.setField(accountBalance, "stockEvaluationAmount", 0L);
            ReflectionTestUtils.setField(accountBalance, "totalAsset", cashBalance);
            ReflectionTestUtils.setField(accountBalance, "realizedPnl", 0L);
            ReflectionTestUtils.setField(accountBalance, "unrealizedPnl", 0L);
            ReflectionTestUtils.setField(accountBalance, "profitAmount", 0L);
            ReflectionTestUtils.setField(accountBalance, "profitRate", BigDecimal.ZERO);
            return accountBalance;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private OrderEntity order(
            Long orderId,
            Long accountId,
            Long memberId,
            Long contestId,
            Long stockId,
            Long orderQuantity
    ) {
        try {
            var constructor = OrderEntity.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            OrderEntity order = constructor.newInstance();
            ReflectionTestUtils.setField(order, "id", orderId);
            ReflectionTestUtils.setField(order, "accountId", accountId);
            ReflectionTestUtils.setField(order, "memberId", memberId);
            ReflectionTestUtils.setField(order, "contestId", contestId);
            ReflectionTestUtils.setField(order, "stockId", stockId);
            ReflectionTestUtils.setField(order, "stockCode", "005930");
            ReflectionTestUtils.setField(order, "stockName", "Samsung Electronics");
            ReflectionTestUtils.setField(order, "side", OrderSide.BUY);
            ReflectionTestUtils.setField(order, "priceType", OrderPriceType.LIMIT);
            ReflectionTestUtils.setField(order, "orderPrice", 72_000L);
            ReflectionTestUtils.setField(order, "orderQuantity", orderQuantity);
            ReflectionTestUtils.setField(order, "executedQuantity", 0L);
            ReflectionTestUtils.setField(order, "canceledQuantity", 0L);
            ReflectionTestUtils.setField(order, "remainingQuantity", orderQuantity);
            ReflectionTestUtils.setField(order, "status", LedgerOrderStatus.ACCEPTED);
            ReflectionTestUtils.setField(order, "updatedAt", LocalDateTime.of(2026, 5, 28, 10, 15, 30));
            return order;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
