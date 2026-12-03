package com.nexabank.vault.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.nexabank.vault.util.CardMask;

import java.math.BigDecimal;

public record VaultRequest(@JsonProperty("card_number") String cardNumber,
                             String pin,
                             BigDecimal amount,
                             String type) {

    /** toString is overridden so the PIN and full card number can never end up in a log line. */
    @Override
    public String toString() {
        return "VaultRequest[card=" + CardMask.mask(cardNumber) + ", type=" + type + ", amount=" + amount + "]";
    }
}
