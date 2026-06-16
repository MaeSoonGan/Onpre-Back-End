package com.maesungan.onprem.ledger.contest.participation.service;

import com.maesungan.onprem.common.exception.BusinessException;
import com.maesungan.onprem.common.exception.ErrorCode;
import com.maesungan.onprem.event.contest.participation.ContestParticipationEvent;
import com.maesungan.onprem.event.contest.participation.ContestParticipationEventType;
import com.maesungan.onprem.event.contest.participation.ContestParticipationStatus;
import com.maesungan.onprem.ledger.account.dto.AccountCreateRequest;
import com.maesungan.onprem.ledger.account.dto.AccountResponse;
import com.maesungan.onprem.ledger.account.service.AccountCreateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ContestParticipationAccountService {

    private static final Logger log = LoggerFactory.getLogger(ContestParticipationAccountService.class);
    private static final long BASIC_CONTEST_ID = 0L;

    private final AccountCreateService accountCreateService;

    public ContestParticipationAccountService(AccountCreateService accountCreateService) {
        this.accountCreateService = accountCreateService;
    }

    public void createContestAccount(ContestParticipationEvent event) {
        validate(event);

        try {
            AccountResponse response = accountCreateService.createAccount(
                    new AccountCreateRequest(event.memberId(), event.userId(), event.contestId())
            );
            log.info(
                    "Created contest account from participation event. requestId={}, memberId={}, userId={}, contestId={}, accountId={}",
                    event.requestId(),
                    event.memberId(),
                    event.userId(),
                    event.contestId(),
                    response.accountId()
            );
        } catch (BusinessException exception) {
            if (exception.getErrorCode() == ErrorCode.ACCOUNT_ALREADY_EXISTS) {
                log.info(
                        "Contest account already exists for participation event. requestId={}, memberId={}, userId={}, contestId={}",
                        event.requestId(),
                        event.memberId(),
                        event.userId(),
                        event.contestId()
                );
                return;
            }
            throw exception;
        }
    }

    private void validate(ContestParticipationEvent event) {
        if (event == null
                || event.eventType() != ContestParticipationEventType.CONTEST_PARTICIPATION_CONFIRMED
                || event.status() != ContestParticipationStatus.CONFIRMED
                || event.memberId() == null
                || event.contestId() == null
                || event.contestId() <= BASIC_CONTEST_ID) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
    }
}
