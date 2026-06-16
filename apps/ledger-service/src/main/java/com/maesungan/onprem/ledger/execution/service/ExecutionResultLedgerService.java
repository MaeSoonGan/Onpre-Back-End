package com.maesungan.onprem.ledger.execution.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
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
import com.maesungan.onprem.ledger.order.entity.OrderSide;
import com.maesungan.onprem.ledger.order.entity.OrderStatusHistory;
import com.maesungan.onprem.ledger.order.repository.OrderRepository;
import com.maesungan.onprem.ledger.order.repository.OrderStatusHistoryRepository;
import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.ReferenceType;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import com.maesungan.onprem.ledger.transaction.repository.AccountTransactionRepository;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ExecutionResultLedgerService {

    private static final Logger log = LoggerFactory.getLogger(ExecutionResultLedgerService.class);

    private final AccountRepository accountRepository;
    private final AccountBalanceRepository accountBalanceRepository;
    private final OrderRepository orderRepository;
    private final ExecutionRepository executionRepository;
    private final HoldingRepository holdingRepository;
    private final AccountTransactionRepository accountTransactionRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final ExecutionConfirmedEventPublisher executionConfirmedEventPublisher;

    public ExecutionResultLedgerService(
            AccountRepository accountRepository,
            AccountBalanceRepository accountBalanceRepository,
            OrderRepository orderRepository,
            ExecutionRepository executionRepository,
            HoldingRepository holdingRepository,
            AccountTransactionRepository accountTransactionRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            ExecutionConfirmedEventPublisher executionConfirmedEventPublisher
    ) {
        this.accountRepository = accountRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.orderRepository = orderRepository;
        this.executionRepository = executionRepository;
        this.holdingRepository = holdingRepository;
        this.accountTransactionRepository = accountTransactionRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.executionConfirmedEventPublisher = executionConfirmedEventPublisher;
    }

    @Transactional
    public void reflectExecutionResult(ExecutionResultEvent event) {
        if (accountTransactionRepository.existsByReferenceTypeAndReferenceId(
                ReferenceType.EXECUTION,
                event.executionId()
        )) {
            log.info(
                    "Skipped already reflected execution result. executionId={}, orderId={}, accountId={}",
                    event.executionId(),
                    event.orderId(),
                    event.accountId()
            );
            return;
        }

        Account account = accountRepository.findById(event.accountId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
        AccountBalance accountBalance = accountBalanceRepository.findByAccountIdForUpdate(event.accountId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_BALANCE_NOT_FOUND));
        OrderEntity order = orderRepository.findByIdForUpdate(event.orderId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        LedgerOrderStatus beforeStatus = order.getStatus();
        Long beforeRemainingQuantity = order.getRemainingQuantity();
        Long beforeCash = accountBalance.getCashBalance();
        Long beforeAvailableCash = accountBalance.getAvailableCash();
        LedgerOrderStatus statusAfter = toLedgerOrderStatus(event.orderStatus());

        if (!executionRepository.existsById(event.executionId())) {
            executionRepository.save(toExecutionEntity(event, order, statusAfter));
        }

        order.reflectExecution(event.remainQuantity(), statusAfter, event.executedAt());

        Holding holding = reflectHoldingAndBalance(event, order, accountBalance);
        accountTransactionRepository.save(toAccountTransaction(
                event,
                account,
                order,
                accountBalance,
                beforeCash,
                beforeAvailableCash,
                holding
        ));
        orderStatusHistoryRepository.save(OrderStatusHistory.execution(
                order,
                beforeStatus,
                beforeRemainingQuantity,
                event.executedAt()
        ));

        publishConfirmedAfterCommit(toConfirmedEvent(event, accountBalance, holding));
        log.info(
                "Reflected execution result to ledger. executionId={}, orderId={}, accountId={}, stockCode={}, orderType={}, orderStatus={}, executedAmount={}, remainingQuantity={}",
                event.executionId(),
                event.orderId(),
                event.accountId(),
                event.stockCode(),
                event.orderType(),
                statusAfter,
                event.executedAmount(),
                event.remainQuantity()
        );
    }

    private void publishConfirmedAfterCommit(ExecutionConfirmedEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            executionConfirmedEventPublisher.publish(event);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                executionConfirmedEventPublisher.publish(event);
            }
        });
    }

    private Holding reflectHoldingAndBalance(
            ExecutionResultEvent event,
            OrderEntity order,
            AccountBalance accountBalance
    ) {
        if (event.orderType() == OrderType.BUY) {
            Optional<Holding> foundHolding = holdingRepository.findByAccountIdAndStockCode(
                    event.accountId(),
                    event.stockCode()
            );
            Holding holding = foundHolding.orElseGet(() -> Holding.buy(
                    event.accountId(),
                    order.getStockId(),
                    event.stockCode(),
                    event.stockName(),
                    event.executedPrice(),
                    event.executedQuantity(),
                    event.executedAt()
            ));
            if (foundHolding.isPresent()) {
                holding.applyBuy(event.executedPrice(), event.executedQuantity(), event.executedAt());
            }
            accountBalance.applyBuyExecution(event.executedAmount(), event.executedAt());
            return holdingRepository.save(holding);
        }

        Holding holding = holdingRepository.findByAccountIdAndStockCode(event.accountId(), event.stockCode())
                .orElseThrow(() -> new BusinessException(ErrorCode.HOLDING_NOT_FOUND));
        Long costBasisAmount = holding.getAveragePrice() * event.executedQuantity();
        try {
            Long realizedPnlAmount = holding.applySell(
                    event.executedPrice(),
                    event.executedQuantity(),
                    event.executedAt()
            );
            accountBalance.applySellExecution(
                    event.executedAmount(),
                    costBasisAmount,
                    realizedPnlAmount,
                    event.executedAt()
            );
            return holdingRepository.save(holding);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_HOLDING_QUANTITY);
        }
    }

    private AccountTransaction toAccountTransaction(
            ExecutionResultEvent event,
            Account account,
            OrderEntity order,
            AccountBalance accountBalance,
            Long beforeCash,
            Long beforeAvailableCash,
            Holding holding
    ) {
        Long beforeQuantity = event.orderType() == OrderType.BUY
                ? holding.getQuantity() - event.executedQuantity()
                : holding.getQuantity() + event.executedQuantity();

        return AccountTransaction.execution(
                account,
                toTransactionType(event.orderType()),
                order.getStockId(),
                event.stockCode(),
                event.stockName(),
                event.executedPrice(),
                event.executedQuantity(),
                event.executedAmount(),
                accountBalance.getCashBalance(),
                beforeCash,
                accountBalance.getCashBalance(),
                beforeAvailableCash,
                accountBalance.getAvailableCash(),
                beforeQuantity,
                holding.getQuantity(),
                event.executionId(),
                event.executedAt()
        );
    }

    private ExecutionEntity toExecutionEntity(
            ExecutionResultEvent event,
            OrderEntity order,
            LedgerOrderStatus statusAfter
    ) {
        return ExecutionEntity.from(
                event.executionId(),
                event.orderId(),
                event.accountId(),
                order.getMemberId(),
                order.getContestId(),
                order.getStockId(),
                event.stockCode(),
                event.stockName(),
                toOrderSide(event.orderType()),
                event.executedPrice(),
                event.executedQuantity(),
                event.executedAmount(),
                event.remainQuantity(),
                statusAfter,
                event.executedAt()
        );
    }

    private ExecutionConfirmedEvent toConfirmedEvent(
            ExecutionResultEvent event,
            AccountBalance accountBalance,
            Holding holding
    ) {
        return new ExecutionConfirmedEvent(
                event.executionId(),
                event.orderId(),
                event.accountId(),
                event.stockCode(),
                event.stockName(),
                event.orderType().name(),
                event.executedPrice(),
                event.executedQuantity(),
                event.executedAmount(),
                accountBalance.getCashBalance(),
                accountBalance.getAvailableCash(),
                holding.getQuantity(),
                holding.getAveragePrice(),
                event.executedAt()
        );
    }

    private TransactionType toTransactionType(OrderType orderType) {
        return orderType == OrderType.BUY ? TransactionType.BUY : TransactionType.SELL;
    }

    private OrderSide toOrderSide(OrderType orderType) {
        return orderType == OrderType.BUY ? OrderSide.BUY : OrderSide.SELL;
    }

    private LedgerOrderStatus toLedgerOrderStatus(OrderStatus orderStatus) {
        return switch (orderStatus) {
            case ACCEPTED -> LedgerOrderStatus.ACCEPTED;
            case FILLED -> LedgerOrderStatus.FILLED;
            case PARTIAL_FILLED -> LedgerOrderStatus.PARTIALLY_FILLED;
            case CANCELED -> LedgerOrderStatus.CANCELED;
            case REJECTED -> LedgerOrderStatus.REJECTED;
        };
    }
}
