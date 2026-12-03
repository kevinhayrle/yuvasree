package com.nexabank.vault.dto;

import com.nexabank.vault.model.LedgerRecord;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

public record LedgerEntry(Long id, String timestamp, String card, String type, BigDecimal amount,
                              String status, String message, BigDecimal balanceAfter) {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static LedgerEntry from(LedgerRecord t) {
        return new LedgerEntry(t.getId(), t.getCreatedAt().format(FORMAT), t.getMaskedCard(), t.getType(),
                t.getAmount(), t.getStatus(), t.getMessage(), t.getBalanceAfter());
    }
}
