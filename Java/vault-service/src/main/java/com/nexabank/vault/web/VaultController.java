package com.nexabank.vault.web;

import com.nexabank.vault.dto.*;
import com.nexabank.vault.service.TransactionProcessor;
import com.nexabank.vault.service.AccountQueryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class VaultController {

    private final TransactionProcessor processService;
    private final AccountQueryService queryService;

    public VaultController(TransactionProcessor processService, AccountQueryService queryService) {
        this.processService = processService;
        this.queryService = queryService;
    }

    /** Validates the card + PIN, checks the balance and processes a withdrawal / top-up. */
    @PostMapping("/process")
    public VaultResponse process(@RequestBody VaultRequest request) {
        return processService.process(request);
    }

    /** All transactions (used by the Super Admin page). */
    @GetMapping("/transactions")
    public List<LedgerEntry> transactions() {
        return queryService.allTransactions();
    }

    /** Balance + own transactions for one card (used by the Customer page). */
    @PostMapping("/account/summary")
    public AccountOverview summary(@RequestBody BalanceLookup request) {
        return queryService.summary(request.cardNumber());
    }
}
