# NexaBank Card Operations POC

A small two-service banking proof of concept built with Spring Boot 3 and Java 17.
A **Gateway** accepts payment requests and serves the web portal; a **Vault** owns the cards, PINs, balances and the ledger.

```
 browser / curl / Postman
          |
          v
 +-----------------------+   only cards starting with 4    +-----------------------+
 |  gateway-service      | ------------------------------> |  vault-service        |
 |  :8080                |        POST /process            |  :8081                |
 |  validate + route     | <------------------------------ |  verify + move money  |
 |  web portal (roles)   |                                 |  H2 in-memory ledger  |
 +-----------------------+                                 +-----------------------+
```

## At a glance

| | gateway-service | vault-service |
|---|---|---|
| Purpose | Public API, request validation, card-range routing, role-based portal | Card lookup, PIN check, balance update, ledger |
| Port | 8080 | 8081 |
| Endpoints | `POST /transaction`, portal pages | `POST /process`, `GET /transactions`, `POST /account/summary` |
| Tech | Spring Web, Security, Thymeleaf | Spring Web, Data JPA, H2 |

More detail lives in [`docs/design-notes.md`](docs/design-notes.md) and [`docs/api-reference.md`](docs/api-reference.md).

## Quick start

Requirements: JDK 17+ and Maven 3.9+.

```bash
# terminal 1 - start the Vault first
cd vault-service && mvn spring-boot:run

# terminal 2 - start the Gateway
cd gateway-service && mvn spring-boot:run
```

Then open <http://localhost:8080>.

Run the automated tests (neither test suite needs the other service running):

```bash
cd vault-service  && mvn test
cd gateway-service && mvn test
```

## Portal accounts

| Role | Username | Password | What the account can do |
|---|---|---|---|
| Super Admin | `superadmin` | `Admin#2026` | View the full ledger with approved/declined counters |
| Customer | `aarav` | `Aarav#2026` | See own balance and activity, top up card `4111...` |
| Customer | `priya` | `Priya#2026` | Same for card `4222...` |

After sign-in each role lands on its own page; opening the other role's page returns **403**.

## Seed data (recreated each time the Vault starts)

| Card | Holder | PIN | Balance | State |
|---|---|---|---|---|
| 4111111111111111 | Aarav Sharma | 1234 | 5000.00 | ACTIVE |
| 4222222222222222 | Priya Nair | 4321 | 1500.00 | ACTIVE |
| 4333333333333333 | Blocked Customer | 1111 | 100.00 | BLOCKED |

The database is in memory, so a Vault restart resets balances and the ledger.

## Try it

```bash
curl -s -X POST localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":100,"type":"withdraw"}'
```

| Scenario | HTTP | `message` |
|---|---|---|
| Valid withdrawal / top-up | 200 | `Withdrawal successful` / `Top-up successful` |
| Unknown card | 422 | `Invalid card` |
| Wrong PIN | 422 | `Invalid PIN` |
| Amount above balance | 422 | `Insufficient balance` |
| Blocked card | 422 | `Card blocked` |
| Card not starting with 4 | 422 | `Card range not supported` |
| Missing field / amount <= 0 / bad type | 400 | validation message |
| Vault offline | 503 | `Processing system unavailable, try again later` |

Ready-to-paste examples for every row are in [`docs/api-reference.md`](docs/api-reference.md).

## Requirement-to-test map

| Requirement | Where it is verified |
|---|---|
| Successful withdrawal and top-up | `VaultApiTest.successfulWithdrawalReducesBalance`, `successfulTopUpIncreasesBalance`, `PaymentApiTest.visaCardIsRoutedToVaultAndSuccessIsRelayed` |
| Invalid card | `VaultApiTest.invalidCardIsDeclined` |
| Invalid PIN | `VaultApiTest.invalidPinIsDeclinedAndBalanceUnchanged` |
| Insufficient balance | `VaultApiTest.insufficientBalanceIsDeclinedAndBalanceUnchanged` |
| Unsupported card range | `PaymentApiTest.cardNotStartingWithFourIsDeclinedWithoutCallingVault` |
| Input validation | `PaymentApiTest.missing*`, `zeroAmount*`, `negativeAmount*`, `unknownType*`, `nonNumericAmount*` |
| Admin sees everything | `PortalSecurityTest.superAdminSeesAllTransactions` |
| Customer sees own data and can top up | `PortalSecurityTest.customerSeesOwnBalanceAndTransactionsOnly`, `customerCanTopUp` |
| Role separation | `PortalSecurityTest.customerCannotOpenAdminPage`, `adminCannotOpenCustomerPage`, `anonymousUserIsSentToLogin` |
| PIN hashing and card encryption | `CipherServiceTest`, `VaultApiTest.pinsAndCardNumbersAreNeverStoredInPlainText` |

## Security summary

- **PINs** are stored as `SHA-256(salt:PIN)` with a random salt per card and compared in constant time. They are never stored or logged.
- **Card numbers** are stored with AES-256-GCM (fresh IV every time). A separate HMAC-SHA256 digest is used to find a card without decrypting rows.
- **Logging safety**: request objects override `toString()` and only masked cards (`4111********1111`) reach the logs.
- **Portal login**: Spring Security form login, BCrypt passwords, CSRF protection, URL rules per role.
- **Concurrency**: the card row is locked (`PESSIMISTIC_WRITE`) while a transaction is processed, so parallel withdrawals cannot overdraw a card.
- **Keys** are demo values in `vault-service/src/main/resources/application.properties`; override with `VAULT_AES_KEY` and `VAULT_HMAC_KEY`.

## Folder map

```
nexabank-poc/
├── README.md
├── docs/
│   ├── design-notes.md
│   └── api-reference.md
├── gateway-service/   com.nexabank.gateway
│   ├── web/           PaymentController, PortalController, CardOwnerRegistry
│   ├── service/       PaymentRouter
│   ├── client/        VaultClient, VaultUnavailableException
│   ├── config/        WebSecurityConfig
│   └── resources/     templates (signin, admin-dashboard, customer-dashboard), static css/js
└── vault-service/     com.nexabank.vault
    ├── web/           VaultController
    ├── service/       TransactionProcessor, AccountQueryService, CipherService, DemoDataLoader
    ├── repo/          BankCardRepository, LedgerRepository
    └── model/         BankCard, CardState, LedgerRecord
```

## Known limits (POC scope)

- Portal users and their card links are in memory (`WebSecurityConfig`, `CardOwnerRegistry`); a real system would use a database.
- The Vault endpoints are internal and unauthenticated here.
- Requests rejected by the Gateway (validation, unsupported range) never reach the Vault, so they appear only in the Gateway's masked console log, not in the admin ledger.
- No PIN-attempt lockout and no transaction limits.
