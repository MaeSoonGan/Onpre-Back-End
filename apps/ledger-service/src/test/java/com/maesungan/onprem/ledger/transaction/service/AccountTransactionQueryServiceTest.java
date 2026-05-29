package com.maesungan.onprem.ledger.transaction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.transaction.dto.AccountTransactionListResponse;
import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import com.maesungan.onprem.ledger.transaction.repository.AccountTransactionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AccountTransactionQueryServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountTransactionRepository accountTransactionRepository;

    private AccountTransactionQueryService accountTransactionQueryService;

    @BeforeEach
    void setUp() {
        accountTransactionQueryService = new AccountTransactionQueryService(
                accountRepository,
                accountTransactionRepository
        );
    }

    @Test
    void getTransactionsReturnsFilteredTransactions() {
        Long accountId = 1001L;
        LocalDate startDate = LocalDate.of(2026, 5, 1);
        LocalDate endDate = LocalDate.of(2026, 5, 28);
        AccountTransaction transaction = transaction(
                9010L,
                TransactionType.BUY,
                "005930",
                "삼성전자",
                71_000L,
                50L,
                3_550_000L,
                6_450_000L,
                LocalDateTime.of(2026, 5, 20, 10, 30)
        );

        given(accountRepository.existsById(accountId)).willReturn(true);
        given(accountTransactionRepository.findTransactions(
                accountId,
                startDate.atStartOfDay(),
                endDate.plusDays(1).atStartOfDay(),
                "005930",
                TransactionType.BUY,
                PageRequest.of(0, 20)
        )).willReturn(new PageImpl<>(List.of(transaction), PageRequest.of(0, 20), 1));

        AccountTransactionListResponse response = accountTransactionQueryService.getTransactions(
                accountId,
                startDate,
                endDate,
                "005930",
                TransactionType.BUY,
                1,
                20
        );

        assertThat(response.accountId()).isEqualTo(accountId);
        assertThat(response.totalCount()).isEqualTo(1);
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.transactions()).hasSize(1);
        assertThat(response.transactions().get(0).transactionId()).isEqualTo(9010L);
        assertThat(response.transactions().get(0).type()).isEqualTo("BUY");
        assertThat(response.transactions().get(0).stockCode()).isEqualTo("005930");
        assertThat(response.transactions().get(0).amount()).isEqualTo(3_550_000L);
    }

    @Test
    void getTransactionsThrowsWhenAccountNotFound() {
        Long accountId = 9999L;
        given(accountRepository.existsById(accountId)).willReturn(false);

        assertThatThrownBy(() -> accountTransactionQueryService.getTransactions(
                accountId,
                null,
                null,
                null,
                null,
                1,
                20
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void getTransactionsThrowsWhenDateRangeIsInvalid() {
        assertThatThrownBy(() -> accountTransactionQueryService.getTransactions(
                1001L,
                LocalDate.of(2026, 5, 28),
                LocalDate.of(2026, 5, 1),
                null,
                null,
                1,
                20
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }

    private AccountTransaction transaction(
            Long id,
            TransactionType type,
            String stockCode,
            String stockName,
            Long price,
            Long quantity,
            Long amount,
            Long balanceAfter,
            LocalDateTime createdAt
    ) {
        try {
            var constructor = AccountTransaction.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            AccountTransaction transaction = constructor.newInstance();
            ReflectionTestUtils.setField(transaction, "id", id);
            ReflectionTestUtils.setField(transaction, "type", type);
            ReflectionTestUtils.setField(transaction, "stockCode", stockCode);
            ReflectionTestUtils.setField(transaction, "stockName", stockName);
            ReflectionTestUtils.setField(transaction, "price", price);
            ReflectionTestUtils.setField(transaction, "quantity", quantity);
            ReflectionTestUtils.setField(transaction, "amount", amount);
            ReflectionTestUtils.setField(transaction, "balanceAfter", balanceAfter);
            ReflectionTestUtils.setField(transaction, "createdAt", createdAt);
            return transaction;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
