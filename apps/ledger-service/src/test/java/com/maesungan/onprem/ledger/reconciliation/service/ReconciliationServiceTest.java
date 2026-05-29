package com.maesungan.onprem.ledger.reconciliation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.ledger.batch.eod.entity.EodBatchRun;
import com.maesungan.onprem.ledger.batch.eod.repository.EodBatchRunRepository;
import com.maesungan.onprem.ledger.reconciliation.dto.ReconciliationResponse;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreak;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreakStatus;
import com.maesungan.onprem.ledger.reconciliation.entity.ReconciliationBreakType;
import com.maesungan.onprem.ledger.reconciliation.repository.ReconciliationBreakRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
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
class ReconciliationServiceTest {

    @Mock
    private EntityManager entityManager;

    @Mock
    private ReconciliationBreakRepository reconciliationBreakRepository;

    @Mock
    private EodBatchRunRepository eodBatchRunRepository;

    private ReconciliationService reconciliationService;

    @BeforeEach
    void setUp() {
        reconciliationService = new ReconciliationService(
                entityManager,
                reconciliationBreakRepository,
                eodBatchRunRepository
        );
    }

    @Test
    void getReconciliationReturnsBreakSummary() {
        LocalDate targetDate = LocalDate.of(2026, 5, 29);
        ReconciliationBreak unresolvedBreak = breakItem(
                401L,
                targetDate,
                ReconciliationBreakStatus.UNRESOLVED
        );
        ReconciliationBreak resolvedBreak = breakItem(
                402L,
                targetDate,
                ReconciliationBreakStatus.RESOLVED
        );
        given(reconciliationBreakRepository.findByTargetDateOrderByDetectedAtDesc(targetDate))
                .willReturn(List.of(unresolvedBreak, resolvedBreak));

        ReconciliationResponse response = reconciliationService.getReconciliation(targetDate, null);

        assertThat(response.targetDate()).isEqualTo(targetDate);
        assertThat(response.totalBreakCount()).isEqualTo(2);
        assertThat(response.unresolvedCount()).isEqualTo(1);
        assertThat(response.resolvedCount()).isEqualTo(1);
        assertThat(response.breaks()).hasSize(2);
    }

    @Test
    void getReconciliationThrowsWhenResultNotFound() {
        LocalDate targetDate = LocalDate.of(2026, 5, 29);
        given(reconciliationBreakRepository.findByTargetDateOrderByDetectedAtDesc(targetDate))
                .willReturn(List.of());
        given(eodBatchRunRepository.findTopByTargetDateOrderByStartedAtDesc(targetDate))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> reconciliationService.getReconciliation(targetDate, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.RECONCILIATION_NOT_FOUND);
    }

    private ReconciliationBreak breakItem(
            Long id,
            LocalDate targetDate,
            ReconciliationBreakStatus status
    ) {
        try {
            var constructor = ReconciliationBreak.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            ReconciliationBreak reconciliationBreak = constructor.newInstance();
            ReflectionTestUtils.setField(reconciliationBreak, "id", id);
            ReflectionTestUtils.setField(reconciliationBreak, "targetDate", targetDate);
            ReflectionTestUtils.setField(reconciliationBreak, "type", ReconciliationBreakType.EXECUTION_COUNT_MISMATCH);
            ReflectionTestUtils.setField(reconciliationBreak, "description", "Execution count mismatch.");
            ReflectionTestUtils.setField(reconciliationBreak, "expectedValue", "10");
            ReflectionTestUtils.setField(reconciliationBreak, "actualValue", "9");
            ReflectionTestUtils.setField(reconciliationBreak, "status", status);
            ReflectionTestUtils.setField(reconciliationBreak, "detectedAt", LocalDateTime.of(2026, 5, 29, 15, 37));
            return reconciliationBreak;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
