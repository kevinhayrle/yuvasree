package com.nexabank.vault.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "bank_cards")
public class BankCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The card number, AES-256-GCM encrypted (never stored in plain text). */
    @Column(nullable = false, length = 255)
    private String cardNumberEncrypted;

    /** HMAC-SHA256 of the card number: lets us find a card without decrypting every row. */
    @Column(nullable = false, unique = true, length = 64)
    private String cardNumberHash;

    @Column(nullable = false, length = 32)
    private String maskedNumber;

    @Column(nullable = false, length = 100)
    private String cardHolder;

    /** Random per-card salt used when hashing the PIN. */
    @Column(nullable = false, length = 64)
    private String pinSalt;

    /** SHA-256(salt + PIN). The plain PIN is never stored. */
    @Column(nullable = false, length = 64)
    private String pinHash;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CardState status;

    public Long getId() { return id; }
    public String getCardNumberEncrypted() { return cardNumberEncrypted; }
    public void setCardNumberEncrypted(String v) { this.cardNumberEncrypted = v; }
    public String getCardNumberHash() { return cardNumberHash; }
    public void setCardNumberHash(String v) { this.cardNumberHash = v; }
    public String getMaskedNumber() { return maskedNumber; }
    public void setMaskedNumber(String v) { this.maskedNumber = v; }
    public String getCardHolder() { return cardHolder; }
    public void setCardHolder(String v) { this.cardHolder = v; }
    public String getPinSalt() { return pinSalt; }
    public void setPinSalt(String v) { this.pinSalt = v; }
    public String getPinHash() { return pinHash; }
    public void setPinHash(String v) { this.pinHash = v; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal v) { this.balance = v; }
    public CardState getStatus() { return status; }
    public void setStatus(CardState v) { this.status = v; }
}
