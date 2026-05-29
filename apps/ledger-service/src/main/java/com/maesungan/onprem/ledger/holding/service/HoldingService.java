package com.maesungan.onprem.ledger.holding.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.account.repository.AccountRepository;
import com.maesungan.onprem.ledger.holding.dto.HoldingDetailResponse;
import com.maesungan.onprem.ledger.holding.dto.HoldingListResponse;
import com.maesungan.onprem.ledger.holding.dto.HoldingSummaryResponse;
import com.maesungan.onprem.ledger.holding.dto.PurchaseHistoryResponse;
import com.maesungan.onprem.ledger.holding.entity.Holding;
import com.maesungan.onprem.ledger.holding.repository.HoldingRepository;
import com.maesungan.onprem.ledger.transaction.entity.AccountTransaction;
import com.maesungan.onprem.ledger.transaction.entity.TransactionType;
import com.maesungan.onprem.ledger.transaction.repository.AccountTransactionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HoldingService {

    private final AccountRepository accountRepository;
    private final HoldingRepository holdingRepository;
    private final AccountTransactionRepository accountTransactionRepository;

    public HoldingService(
            AccountRepository accountRepository,
            HoldingRepository holdingRepository,
            AccountTransactionRepository accountTransactionRepository
    ) {
        this.accountRepository = accountRepository;
        this.holdingRepository = holdingRepository;
        this.accountTransactionRepository = accountTransactionRepository;
    }

    public HoldingListResponse getHoldings(Long accountId) {
        validateAccountExists(accountId);

        List<HoldingSummaryResponse> holdings = holdingRepository
                .findByAccountIdAndQuantityGreaterThanOrderByStockCodeAsc(accountId, 0L)
                .stream()
                .map(this::toSummaryResponse)
                .toList();

        return new HoldingListResponse(accountId, holdings.size(), holdings);
    }

    public HoldingDetailResponse getHoldingDetail(Long accountId, String stockCode) {
        validateAccountExists(accountId);

        Holding holding = holdingRepository.findByAccountIdAndStockCodeAndQuantityGreaterThan(accountId, stockCode, 0L)
                .orElseThrow(() -> new BusinessException(ErrorCode.HOLDING_NOT_FOUND));

        List<PurchaseHistoryResponse> purchaseHistory = accountTransactionRepository
                .findByAccountIdAndStockCodeAndTypeOrderByCreatedAtDesc(
                        accountId,
                        stockCode,
                        TransactionType.BUY
                )
                .stream()
                .map(this::toPurchaseHistoryResponse)
                .toList();

        return new HoldingDetailResponse(
                holding.getAccountId(),
                holding.getStockCode(),
                holding.getStockName(),
                holding.getQuantity(),
                holding.getAveragePrice(),
                holding.getTotalBuyAmount(),
                holding.getRealizedPnl(),
                purchaseHistory
        );
    }

    private void validateAccountExists(Long accountId) {
        if (!accountRepository.existsById(accountId)) {
            throw new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND);
        }
    }

    private HoldingSummaryResponse toSummaryResponse(Holding holding) {
        return new HoldingSummaryResponse(
                holding.getStockCode(),
                holding.getStockName(),
                holding.getQuantity(),
                holding.getAveragePrice(),
                holding.getTotalBuyAmount()
        );
    }

    private PurchaseHistoryResponse toPurchaseHistoryResponse(AccountTransaction transaction) {
        return new PurchaseHistoryResponse(
                transaction.getId(),
                transaction.getPrice(),
                transaction.getQuantity(),
                transaction.getCreatedAt()
        );
    }
}
