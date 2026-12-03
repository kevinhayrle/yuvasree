# Design Notes

## 1. Why two services

| Concern | Gateway | Vault |
|---|---|---|
| Trust level | Faces the outside world | Internal only |
| Holds secrets? | No (never persists PINs or card numbers) | Yes (hashed PINs, encrypted cards) |
| Decides | Is the request well formed? Does the card range qualify? | Does the card exist, is it active, is the PIN right, is there enough money? |

The Vault re-validates its own input instead of trusting the Gateway.

## 2. Request lifecycle

1. Client sends `POST /transaction` (or a customer submits the top-up form, which reuses the same `PaymentRouter`).
2. `PaymentRouter` checks required fields, `amount > 0`, `type` in `{withdraw, topup}` -> otherwise **400**.
3. Card number must start with `4` -> otherwise **422** and the Vault is never called.
4. `VaultClient` calls `POST /process` (3 s connect / 5 s read timeout).
5. `TransactionProcessor` runs the checks in this order: card exists -> card not blocked -> PIN matches -> funds sufficient (withdrawals) -> update balance.
6. Every outcome, approved or declined, is written to the ledger as a `LedgerRecord`.
7. The Gateway maps `SUCCESS` to **200**, `DECLINED` to **422**, and a Vault outage to **503**.

## 3. Data protection

```
PIN          --SHA-256(salt:PIN)-->      pinHash      (verify only)
Card number  --AES-256-GCM-->            cardNumberEncrypted (recoverable)
Card number  --HMAC-SHA256-->            cardNumberHash      (lookup only)
Card number  --mask-->                   4111********1111    (display and logs)
```

Why three representations of a card number: encryption protects the value at rest, the HMAC allows an indexed lookup without decrypting, and the masked form is the only one that is ever displayed.

## 4. Portal

- Sign-in page, Super Admin console (counters + full ledger) and Customer dashboard (balance card, top-up form, own activity).
- Server-rendered with Thymeleaf; the only script is a tiny helper for quick-amount chips.
- Role checks are enforced in `WebSecurityConfig`, not in the templates.

## 5. Possible next steps

- Move portal users into the Vault database.
- Add service-to-service authentication between Gateway and Vault.
- Add PIN-attempt lockout and daily limits.
- Replace SHA-256 with a slow password hash (bcrypt/argon2) if PINs must survive a database leak.
