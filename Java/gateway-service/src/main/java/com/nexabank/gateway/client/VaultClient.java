package com.nexabank.gateway.client;

import com.nexabank.gateway.dto.AccountOverview;
import com.nexabank.gateway.dto.PaymentResult;
import com.nexabank.gateway.dto.PaymentRequest;
import com.nexabank.gateway.dto.LedgerEntry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/** The only class that talks to Vault over HTTP. */
@Component
public class VaultClient {

    private final RestClient rest;

    public VaultClient(@Value("${vault.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.rest = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    /** Forwards a transaction to Vault's /process endpoint. */
    public PaymentResult process(PaymentRequest request) {
        try {
            PaymentResult response = rest.post()
                    .uri("/process")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(PaymentResult.class);
            if (response == null) {
                throw new VaultUnavailableException("Empty response from Vault", null);
            }
            return response;
        } catch (RestClientException e) {
            throw new VaultUnavailableException("Processing system (Vault) is unavailable", e);
        }
    }

    /** All transactions, for the Super Admin page. */
    public List<LedgerEntry> allTransactions() {
        try {
            List<LedgerEntry> list = rest.get()
                    .uri("/transactions")
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<LedgerEntry>>() {
                    });
            return list == null ? List.of() : list;
        } catch (RestClientException e) {
            throw new VaultUnavailableException("Could not load transactions from Vault", e);
        }
    }

    /** Balance and own transactions for one card, for the Customer page. */
    public AccountOverview summary(String cardNumber) {
        try {
            AccountOverview summary = rest.post()
                    .uri("/account/summary")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("card_number", cardNumber))
                    .retrieve()
                    .body(AccountOverview.class);
            if (summary == null) {
                throw new VaultUnavailableException("Empty response from Vault", null);
            }
            return summary;
        } catch (RestClientException e) {
            throw new VaultUnavailableException("Could not load account details from Vault", e);
        }
    }
}
