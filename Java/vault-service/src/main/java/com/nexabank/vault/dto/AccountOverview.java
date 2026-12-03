package com.nexabank.vault.dto;

import java.math.BigDecimal;
import java.util.List;

public record AccountOverview(String cardHolder, String maskedCard, BigDecimal balance,
                             List<LedgerEntry> transactions) {
}
