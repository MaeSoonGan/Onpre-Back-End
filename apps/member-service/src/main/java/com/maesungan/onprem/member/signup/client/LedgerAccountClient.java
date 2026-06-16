package com.maesungan.onprem.member.signup.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class LedgerAccountClient {

    private static final Logger log = LoggerFactory.getLogger(LedgerAccountClient.class);

    private static final long BASIC_CONTEST_ID = 0L;

    private final RestClient restClient;
    private final String ledgerServiceBaseUrl;

    public LedgerAccountClient(
            RestClient.Builder restClientBuilder,
            @Value("${ledger.service.base-url:http://localhost:8082}") String ledgerServiceBaseUrl
    ) {
        this.ledgerServiceBaseUrl = ledgerServiceBaseUrl;
        this.restClient = restClientBuilder
                .baseUrl(ledgerServiceBaseUrl)
                .build();
    }

    public void createBasicAccount(Long memberId, String userId) {
        try {
            log.info("Requesting basic ledger account creation. memberId={}, userId={}, ledgerServiceBaseUrl={}", memberId, userId, ledgerServiceBaseUrl);
            restClient.post()
                    .uri("/api/accounts")
                    .body(new LedgerAccountCreateRequest(memberId, userId, BASIC_CONTEST_ID))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Created basic ledger account. memberId={}, userId={}", memberId, userId);
        } catch (HttpClientErrorException exception) {
            if (exception.getStatusCode() == HttpStatus.CONFLICT) {
                log.info("Basic ledger account already exists. memberId={}, userId={}", memberId, userId);
                return;
            }
            throw exception;
        } catch (RuntimeException exception) {
            log.error("Failed to create basic ledger account. memberId={}, userId={}, ledgerServiceBaseUrl={}", memberId, userId, ledgerServiceBaseUrl, exception);
            throw exception;
        }
    }
}
