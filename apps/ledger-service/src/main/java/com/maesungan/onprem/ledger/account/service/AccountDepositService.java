package com.maesungan.onprem.ledger.account.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.dto.AccountDepositRequest;
import com.maesungan.onprem.ledger.account.dto.AccountDepositResponse;
import com.maesungan.onprem.ledger.account.entity.Account;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.repository.AccountTransactionRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountDepositService {

    private final AccountRepository accountRepository;
    private final AccountBalanceRepository accountBalanceRepository;
    private final AccountTransactionRepository accountTransactionRepository;

    public AccountDepositService(
            AccountRepository accountRepository,
            AccountBalanceRepository accountBalanceRepository,
            AccountTransactionRepository accountTransactionRepository
    ) {
        this.accountRepository = accountRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.accountTransactionRepository = accountTransactionRepository;
    }

    @Transactional
    public AccountDepositResponse deposit(Long accountId, AccountDepositRequest request) {
        if (request.amount() == null || request.amount() <= 0) {
            throw new BusinessException(ErrorCode.INVALID_DEPOSIT_AMOUNT);
        }

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
        AccountBalance accountBalance = accountBalanceRepository.findByAccountIdForUpdate(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_BALANCE_NOT_FOUND));

        LocalDateTime processedAt = LocalDateTime.now();
        Long beforeCash = accountBalance.getCashBalance();
        Long beforeAvailableCash = accountBalance.getAvailableCash();

        accountBalance.deposit(request.amount(), processedAt);

        AccountTransaction transaction = AccountTransaction.deposit(
                account,
                request.amount(),
                accountBalance.getCashBalance(),
                beforeCash,
                beforeAvailableCash,
                accountBalance.getAvailableCash(),
                request.description(),
                processedAt
        );
        AccountTransaction savedTransaction = accountTransactionRepository.save(transaction);

        return new AccountDepositResponse(
                accountId,
                request.amount(),
                accountBalance.getCashBalance(),
                savedTransaction.getId(),
                savedTransaction.getCreatedAt()
        );
    }
}
