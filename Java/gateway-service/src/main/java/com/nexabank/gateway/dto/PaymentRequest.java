package com.nexabank.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nexabank.gateway.util.CardMask;

import java.math.BigDecimal;

/** The JSON body of POST /transaction. */
public record PaymentRequest(@JsonProperty("card_number") String cardNumber,
                                 String pin,
                                 BigDecimal amount,
                                 String type) {

    /** toString is overridden so the PIN and full card number can never end up in a log line. */
    @Override
    public String toString() {
        return "PaymentRequest[card=" + CardMask.mask(cardNumber) + ", type=" + type + ", amount=" + amount + "]";
    }
}
