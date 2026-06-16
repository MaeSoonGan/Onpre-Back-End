package com.maesungan.onprem.ledger.account.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.dto.AccountBalanceResponse;
import com.maesungan.onprem.ledger.account.entity.Account;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AccountBalanceService {

    private final AccountRepository accountRepository;
    private final AccountBalanceRepository accountBalanceRepository;

    public AccountBalanceService(
            AccountRepository accountRepository,
            AccountBalanceRepository accountBalanceRepository
    ) {
        this.accountRepository = accountRepository;
        this.accountBalanceRepository = accountBalanceRepository;
    }

    public AccountBalanceResponse getAccountBalance(Long accountId) {
        if (!accountRepository.existsById(accountId)) {
            throw new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND);
        }

        return getAccountBalanceByAccountId(accountId);
    }

    public AccountBalanceResponse getAccountBalance(Long memberId, Long contestId) {
        if (memberId == null || contestId == null || contestId < 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        Account account = accountRepository.findByMemberIdAndContestId(memberId, contestId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
        return getAccountBalanceByAccountId(account.getId());
    }

    private AccountBalanceResponse getAccountBalanceByAccountId(Long accountId) {
        AccountBalance accountBalance = accountBalanceRepository.findById(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_BALANCE_NOT_FOUND));

        return new AccountBalanceResponse(
                accountBalance.getAccountId(),
                accountBalance.getCashBalance(),
                accountBalance.getMarginUsed(),
                accountBalance.getAvailableCash(),
                accountBalance.getStockEvaluationAmount(),
                accountBalance.getTotalAsset(),
                accountBalance.getUpdatedAt()
        );
    }
}
