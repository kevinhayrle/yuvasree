package com.nexabank.gateway.web;

import org.springframework.stereotype.Component;

import java.util.Map;

/** Which card belongs to which customer login (demo data, matches Vault's seed cards). */
@Component
public class CardOwnerRegistry {

    private static final Map<String, String> CARD_BY_USER = Map.of(
            "aarav", "4111111111111111",
            "priya", "4222222222222222");

    public String cardOf(String username) {
        String card = CARD_BY_USER.get(username);
        if (card == null) {
            throw new IllegalStateException("No card is linked to user " + username);
        }
        return card;
    }
}
