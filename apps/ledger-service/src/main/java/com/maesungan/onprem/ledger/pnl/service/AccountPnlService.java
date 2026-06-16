package com.maesungan.onprem.ledger.pnl.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.entity.AccountBalance;
import com.maesungan.onprem.ledger.account.repository.AccountBalanceRepository;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.holding.entity.Holding;
import com.maesungan.onprem.ledger.holding.repository.HoldingRepository;
import com.maesungan.onprem.ledger.pnl.dto.AccountPnlResponse;
import com.maesungan.onprem.ledger.pnl.dto.DailyPnlResponse;
import com.maesungan.onprem.ledger.pnl.dto.StockPnlResponse;
import com.maesungan.onprem.ledger.pnl.entity.AccountDailySnapshot;
import com.maesungan.onprem.ledger.pnl.repository.AccountDailySnapshotRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AccountPnlService {

    private static final int RATE_SCALE = 2;

    private final AccountRepository accountRepository;
    private final AccountBalanceRepository accountBalanceRepository;
    private final AccountDailySnapshotRepository accountDailySnapshotRepository;
    private final HoldingRepository holdingRepository;

    public AccountPnlService(
            AccountRepository accountRepository,
            AccountBalanceRepository accountBalanceRepository,
            AccountDailySnapshotRepository accountDailySnapshotRepository,
            HoldingRepository holdingRepository
    ) {
        this.accountRepository = accountRepository;
        this.accountBalanceRepository = accountBalanceRepository;
        this.accountDailySnapshotRepository = accountDailySnapshotRepository;
        this.holdingRepository = holdingRepository;
    }

    public AccountPnlResponse getPnl(Long accountId, LocalDate startDate, LocalDate endDate) {
        validateSearchCondition(startDate, endDate);
        validateAccountExists(accountId);

        AccountBalance accountBalance = accountBalanceRepository.findById(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_BALANCE_NOT_FOUND));
        List<AccountDailySnapshot> snapshots = accountDailySnapshotRepository.findSnapshots(accountId, startDate, endDate);

        Long currentAsset = accountBalance.getTotalAsset();
        Long initialAsset = snapshots.isEmpty() ? currentAsset : snapshots.get(0).getTotalAsset();
        Long totalPnl = accountBalance.getProfitAmount();
        BigDecimal totalPnlRate = calculateRate(currentAsset - initialAsset, initialAsset);

        List<DailyPnlResponse> dailyPnl = snapshots.stream()
                .map(this::toDailyPnlResponse)
                .toList();
        List<StockPnlResponse> stockPnl = holdingRepository
                .findByAccountIdAndQuantityGreaterThanOrderByStockCodeAsc(accountId, 0L)
                .stream()
                .map(this::toStockPnlResponse)
                .toList();

        return new AccountPnlResponse(
                accountId,
                initialAsset,
                currentAsset,
                totalPnl,
                totalPnlRate,
                accountBalance.getRealizedPnl(),
                accountBalance.getUnrealizedPnl(),
                dailyPnl,
                stockPnl
        );
    }

    private void validateAccountExists(Long accountId) {
        if (!accountRepository.existsById(accountId)) {
            throw new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND);
        }
    }

    private void validateSearchCondition(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }

    private DailyPnlResponse toDailyPnlResponse(AccountDailySnapshot snapshot) {
        return new DailyPnlResponse(
                snapshot.getSnapshotDate(),
                snapshot.getTotalAsset(),
                snapshot.getDailyReturnRate(),
                snapshot.getCumulativeReturnRate()
        );
    }

    private StockPnlResponse toStockPnlResponse(Holding holding) {
        return new StockPnlResponse(
                holding.getStockCode(),
                holding.getStockName(),
                holding.getRealizedPnl(),
                calculateRate(holding.getRealizedPnl(), holding.getTotalBuyAmount())
        );
    }

    private BigDecimal calculateRate(Long amount, Long baseAmount) {
        if (baseAmount == null || baseAmount == 0) {
            return BigDecimal.ZERO.setScale(RATE_SCALE, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(amount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(baseAmount), RATE_SCALE, RoundingMode.HALF_UP);
    }
}
