package com.maesungan.onprem.ledger.holding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.holding.dto.HoldingDetailResponse;
import com.maesungan.onprem.ledger.holding.dto.HoldingListResponse;
import com.maesungan.onprem.ledger.holding.entity.Holding;
import com.maesungan.onprem.ledger.holding.repository.HoldingRepository;
import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import com.maesungan.onprem.ledger.transaction.repository.AccountTransactionRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class HoldingServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private HoldingRepository holdingRepository;

    @Mock
    private AccountTransactionRepository accountTransactionRepository;

    private HoldingService holdingService;

    @BeforeEach
    void setUp() {
        holdingService = new HoldingService(accountRepository, holdingRepository, accountTransactionRepository);
    }

    @Test
    void getHoldingsReturnsHoldingList() {
        Long accountId = 1001L;
        given(accountRepository.existsById(accountId)).willReturn(true);
        given(holdingRepository.findByAccountIdAndQuantityGreaterThanOrderByStockCodeAsc(accountId, 0L))
                .willReturn(List.of(
                        holding(accountId, "000660", "SK하이닉스", 30L, 183_000L, 5_490_000L, 0L),
                        holding(accountId, "005930", "삼성전자", 100L, 71_500L, 7_150_000L, 350_000L)
                ));

        HoldingListResponse response = holdingService.getHoldings(accountId);

        assertThat(response.accountId()).isEqualTo(accountId);
        assertThat(response.totalCount()).isEqualTo(2);
        assertThat(response.holdings()).hasSize(2);
        assertThat(response.holdings().get(0).stockCode()).isEqualTo("000660");
        assertThat(response.holdings().get(1).stockCode()).isEqualTo("005930");
    }

    @Test
    void getHoldingDetailReturnsHoldingDetailWithPurchaseHistory() {
        Long accountId = 1001L;
        String stockCode = "005930";
        given(accountRepository.existsById(accountId)).willReturn(true);
        given(holdingRepository.findByAccountIdAndStockCodeAndQuantityGreaterThan(accountId, stockCode, 0L))
                .willReturn(Optional.of(holding(accountId, stockCode, "삼성전자", 100L, 71_500L, 7_150_000L, 350_000L)));
        given(accountTransactionRepository.findByAccountIdAndStockCodeAndTypeOrderByCreatedAtDesc(
                accountId,
                stockCode,
                TransactionType.BUY
        )).willReturn(List.of(
                transaction(9015L, 72_000L, 50L, LocalDateTime.of(2026, 5, 22, 14, 10)),
                transaction(9010L, 71_000L, 50L, LocalDateTime.of(2026, 5, 20, 10, 30))
        ));

        HoldingDetailResponse response = holdingService.getHoldingDetail(accountId, stockCode);

        assertThat(response.accountId()).isEqualTo(accountId);
        assertThat(response.stockCode()).isEqualTo(stockCode);
        assertThat(response.stockName()).isEqualTo("삼성전자");
        assertThat(response.quantity()).isEqualTo(100L);
        assertThat(response.averagePurchasePrice()).isEqualTo(71_500L);
        assertThat(response.totalPurchaseAmount()).isEqualTo(7_150_000L);
        assertThat(response.realizedPnl()).isEqualTo(350_000L);
        assertThat(response.purchaseHistory()).hasSize(2);
        assertThat(response.purchaseHistory().get(0).transactionId()).isEqualTo(9015L);
        assertThat(response.purchaseHistory().get(0).executedPrice()).isEqualTo(72_000L);
        assertThat(response.purchaseHistory().get(0).executedQuantity()).isEqualTo(50L);
    }

    @Test
    void getHoldingsThrowsWhenAccountNotFound() {
        Long accountId = 9999L;
        given(accountRepository.existsById(accountId)).willReturn(false);

        assertThatThrownBy(() -> holdingService.getHoldings(accountId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void getHoldingDetailThrowsWhenHoldingNotFound() {
        Long accountId = 1001L;
        String stockCode = "005930";
        given(accountRepository.existsById(accountId)).willReturn(true);
        given(holdingRepository.findByAccountIdAndStockCodeAndQuantityGreaterThan(accountId, stockCode, 0L))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> holdingService.getHoldingDetail(accountId, stockCode))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.HOLDING_NOT_FOUND);
    }

    private Holding holding(
            Long accountId,
            String stockCode,
            String stockName,
            Long quantity,
            Long averagePrice,
            Long totalBuyAmount,
            Long realizedPnl
    ) {
        try {
            var constructor = Holding.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            Holding holding = constructor.newInstance();
            ReflectionTestUtils.setField(holding, "accountId", accountId);
            ReflectionTestUtils.setField(holding, "stockCode", stockCode);
            ReflectionTestUtils.setField(holding, "stockName", stockName);
            ReflectionTestUtils.setField(holding, "quantity", quantity);
            ReflectionTestUtils.setField(holding, "averagePrice", averagePrice);
            ReflectionTestUtils.setField(holding, "totalBuyAmount", totalBuyAmount);
            ReflectionTestUtils.setField(holding, "realizedPnl", realizedPnl);
            return holding;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private AccountTransaction transaction(Long id, Long price, Long quantity, LocalDateTime createdAt) {
        try {
            var constructor = AccountTransaction.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AccountTransaction transaction = constructor.newInstance();
            ReflectionTestUtils.setField(transaction, "id", id);
            ReflectionTestUtils.setField(transaction, "price", price);
            ReflectionTestUtils.setField(transaction, "quantity", quantity);
            ReflectionTestUtils.setField(transaction, "createdAt", createdAt);
            return transaction;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
