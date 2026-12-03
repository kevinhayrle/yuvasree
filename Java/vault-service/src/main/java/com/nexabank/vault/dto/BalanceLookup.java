package com.nexabank.vault.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record BalanceLookup(@JsonProperty("card_number") String cardNumber) {
    @Override
    public String toString() {
        return "BalanceLookup[card=****]";
    }
}
