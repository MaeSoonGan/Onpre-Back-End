package com.maesungan.onprem.ledger.transaction.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.transaction.dto.AccountTransactionListResponse;
import com.maesungan.onprem.ledger.transaction.dto.AccountTransactionResponse;
import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import com.maesungan.onprem.ledger.transaction.repository.AccountTransactionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class AccountTransactionQueryService {

    private final AccountRepository accountRepository;
    private final AccountTransactionRepository accountTransactionRepository;

    public AccountTransactionQueryService(
            AccountRepository accountRepository,
            AccountTransactionRepository accountTransactionRepository
    ) {
        this.accountRepository = accountRepository;
        this.accountTransactionRepository = accountTransactionRepository;
    }

    public AccountTransactionListResponse getTransactions(
            Long accountId,
            LocalDate startDate,
            LocalDate endDate,
            String stockCode,
            TransactionType type,
            int page,
            int size
    ) {
        validateSearchCondition(startDate, endDate, page, size);
        validateAccountExists(accountId);

        LocalDateTime startDateTime = startDate == null ? null : startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate == null ? null : endDate.plusDays(1).atStartOfDay();
        String normalizedStockCode = StringUtils.hasText(stockCode) ? stockCode : null;
        Pageable pageable = PageRequest.of(page - 1, size);

        Page<AccountTransaction> transactions = accountTransactionRepository.findTransactions(
                accountId,
                startDateTime,
                endDateTime,
                normalizedStockCode,
                type,
                pageable
        );

        return new AccountTransactionListResponse(
                accountId,
                transactions.getTotalElements(),
                page,
                size,
                transactions.stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    private void validateAccountExists(Long accountId) {
        if (!accountRepository.existsById(accountId)) {
            throw new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND);
        }
    }

    private void validateSearchCondition(LocalDate startDate, LocalDate endDate, int page, int size) {
        if (page < 1 || size < 1 || (startDate != null && endDate != null && startDate.isAfter(endDate))) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    private AccountTransactionResponse toResponse(AccountTransaction transaction) {
        return new AccountTransactionResponse(
                transaction.getId(),
                transaction.getType().name(),
                transaction.getStockCode(),
                transaction.getStockName(),
                transaction.getPrice(),
                transaction.getQuantity(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getCreatedAt()
        );
    }
}
