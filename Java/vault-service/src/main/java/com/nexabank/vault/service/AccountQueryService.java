package com.nexabank.vault.service;

import com.nexabank.vault.dto.AccountOverview;
import com.nexabank.vault.dto.LedgerEntry;
import com.nexabank.vault.model.BankCard;
import com.nexabank.vault.repo.BankCardRepository;
import com.nexabank.vault.repo.LedgerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Read-only lookups used by the web UI (via Gateway). */
@Service
public class AccountQueryService {

    private final BankCardRepository cards;
    private final LedgerRepository ledger;
    private final CipherService crypto;

    public AccountQueryService(BankCardRepository cards, LedgerRepository ledger, CipherService crypto) {
        this.cards = cards;
        this.ledger = ledger;
        this.crypto = crypto;
    }

    @Transactional(readOnly = true)
    public List<LedgerEntry> allTransactions() {
        return ledger.findAllByOrderByIdDesc().stream().map(LedgerEntry::from).toList();
    }

    @Transactional(readOnly = true)
    public AccountOverview summary(String cardNumber) {
        if (cardNumber == null || cardNumber.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "card_number is required");
        }
        String hash = crypto.cardLookupHash(cardNumber);
        BankCard card = cards.findByCardNumberHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid card"));
        List<LedgerEntry> txns = ledger.findByCardHashOrderByIdDesc(hash).stream().map(LedgerEntry::from).toList();
        return new AccountOverview(card.getCardHolder(), card.getMaskedNumber(), card.getBalance(), txns);
    }
}
