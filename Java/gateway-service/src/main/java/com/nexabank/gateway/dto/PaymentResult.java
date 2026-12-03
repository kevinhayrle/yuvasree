package com.nexabank.gateway.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentResult(String status, String message, Long transactionId, BigDecimal balance) {

    public static PaymentResult success(String message, Long transactionId, BigDecimal balance) {
        return new PaymentResult("SUCCESS", message, transactionId, balance);
    }

    public static PaymentResult declined(String message) {
        return new PaymentResult("DECLINED", message, null, null);
    }
}
