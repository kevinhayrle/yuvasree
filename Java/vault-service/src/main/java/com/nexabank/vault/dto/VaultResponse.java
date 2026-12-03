package com.nexabank.vault.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record VaultResponse(String status, String message, Long transactionId, BigDecimal balance) {

    public static VaultResponse success(String message, Long transactionId, BigDecimal balance) {
        return new VaultResponse("SUCCESS", message, transactionId, balance);
    }

    public static VaultResponse declined(String message, Long transactionId) {
        return new VaultResponse("DECLINED", message, transactionId, null);
    }
}
