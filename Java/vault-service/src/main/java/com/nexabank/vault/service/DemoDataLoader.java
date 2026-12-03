package com.nexabank.vault.service;

import com.nexabank.vault.model.BankCard;
import com.nexabank.vault.model.CardState;
import com.nexabank.vault.repo.BankCardRepository;
import com.nexabank.vault.util.CardMask;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Seeds the in-memory database with demo cards every time the app starts. */
@Component
public class DemoDataLoader implements CommandLineRunner {

    private final BankCardRepository cards;
    private final CipherService crypto;

    public DemoDataLoader(BankCardRepository cards, CipherService crypto) {
        this.cards = cards;
        this.crypto = crypto;
    }

    @Override
    public void run(String... args) {
        seed("4111111111111111", "Aarav Sharma", "1234", "5000.00", CardState.ACTIVE);
        seed("4222222222222222", "Priya Nair", "4321", "1500.00", CardState.ACTIVE);
        seed("4333333333333333", "Blocked Customer", "1111", "100.00", CardState.BLOCKED);
    }

    private void seed(String number, String holder, String pin, String balance, CardState status) {
        BankCard card = new BankCard();
        card.setCardNumberEncrypted(crypto.encrypt(number));
        card.setCardNumberHash(crypto.cardLookupHash(number));
        card.setMaskedNumber(CardMask.mask(number));
        card.setCardHolder(holder);
        String salt = crypto.newSalt();
        card.setPinSalt(salt);
        card.setPinHash(crypto.hashPin(pin, salt));
        card.setBalance(new BigDecimal(balance));
        card.setStatus(status);
        cards.save(card);
    }
}
