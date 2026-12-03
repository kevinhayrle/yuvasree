package com.nexabank.vault.service;

import com.nexabank.vault.dto.VaultRequest;
import com.nexabank.vault.dto.VaultResponse;
import com.nexabank.vault.model.BankCard;
import com.nexabank.vault.model.CardState;
import com.nexabank.vault.model.LedgerRecord;
import com.nexabank.vault.repo.BankCardRepository;
import com.nexabank.vault.repo.LedgerRepository;
import com.nexabank.vault.util.CardMask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Service
public class TransactionProcessor {

    private static final Logger log = LoggerFactory.getLogger(TransactionProcessor.class);

    private final BankCardRepository cards;
    private final LedgerRepository ledger;
    private final CipherService crypto;

    public TransactionProcessor(BankCardRepository cards, LedgerRepository ledger, CipherService crypto) {
        this.cards = cards;
        this.ledger = ledger;
        this.crypto = crypto;
    }

    @Transactional
    public VaultResponse process(VaultRequest req) {
        // Vault re-checks its input: it must not blindly trust Gateway.
        if (req == null || isBlank(req.cardNumber()) || isBlank(req.pin()) || req.amount() == null || isBlank(req.type())) {
            return VaultResponse.declined("Invalid request", null);
        }
        String type = req.type();
        if (!type.equals("withdraw") && !type.equals("topup")) {
            return VaultResponse.declined("Invalid transaction type", null);
        }
        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) {
            return VaultResponse.declined("Invalid amount", null);
        }

        String hash = crypto.cardLookupHash(req.cardNumber());
        String masked = CardMask.mask(req.cardNumber());

        // 1. Does the card exist?
        Optional<BankCard> found = cards.findByHashForUpdate(hash);
        if (found.isEmpty()) {
            return decline(hash, masked, type, amount, "Invalid card");
        }
        BankCard card = found.get();

        // 2. Is the card usable?
        if (card.getStatus() == CardState.BLOCKED) {
            return decline(hash, masked, type, amount, "Card blocked");
        }

        // 3. Is the PIN right? (hash the typed PIN and compare with the stored hash)
        if (!crypto.pinMatches(req.pin(), card.getPinSalt(), card.getPinHash())) {
            return decline(hash, masked, type, amount, "Invalid PIN");
        }

        // 4. Move the money
        BigDecimal newBalance;
        String message;
        if (type.equals("withdraw")) {
            if (card.getBalance().compareTo(amount) < 0) {
                return decline(hash, masked, type, amount, "Insufficient balance");
            }
            newBalance = card.getBalance().subtract(amount);
            message = "Withdrawal successful";
        } else {
            newBalance = card.getBalance().add(amount);
            message = "Top-up successful";
        }
        card.setBalance(newBalance);
        cards.save(card);

        LedgerRecord saved = ledger.save(new LedgerRecord(hash, masked, type, amount, "SUCCESS", message, newBalance));
        log.info("Processed {} {} on card {}: SUCCESS", type, amount, masked);
        return VaultResponse.success(message, saved.getId(), newBalance);
    }

    private VaultResponse decline(String hash, String masked, String type, BigDecimal amount, String reason) {
        LedgerRecord saved = ledger.save(new LedgerRecord(hash, masked, type, amount, "DECLINED", reason, null));
        log.info("Processed {} {} on card {}: DECLINED ({})", type, amount, masked, reason);
        return VaultResponse.declined(reason, saved.getId());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
