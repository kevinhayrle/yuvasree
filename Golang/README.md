# CardSwitch

A small Go service that mimics a card payment switch: it authorizes withdrawals and top-ups and tracks balances and history. Built on the standard library only, with all data held in memory (resets on restart). It also serves a browser console at the root URL.

## Quick start
```
go run .
```
Then open http://localhost:8080 for the console. Requires Go 1.22+.

## Project layout
| File | Purpose |
|------|---------|
| `main.go` | HTTP routes, handlers, logging, static file serving |
| `store.go` | Ledger (accounts, history, authorization logic) |
| `amount.go` | Cents type and safe amount parsing |
| `web/index.html` | Browser console (embedded into the binary) |
| `samples/` | Ready-made request bodies |
| `postman/` | Importable Postman collection |

## Demo cards
| Card | Owner | PIN | Funds | State |
|------|-------|-----|-------|-------|
| 4123456789012345 | John Doe | 1234 | 1000 | ACTIVE |
| 4999888877776666 | Jane Smith | 4321 | 50 | ACTIVE |
| 4555666677778888 | Blocked User | 1111 | 500 | BLOCKED |

## Endpoints
- `POST /api/transaction` – body: `cardNumber`, `pin`, `type` (`withdraw` or `topup`), `amount` (> 0).
- `GET /api/card/balance/{cardNumber}` – current balance.
- `GET /api/card/transactions/{cardNumber}` – history (`transactionId`, `cardNumber`, `type`, `amount`, `status`, `timestamp`).

Success: `{"status":"SUCCESS","respCode":"00","balance":800}`
Failure: `{"status":"FAILED","respCode":"06","message":"Invalid PIN"}`

## Response codes
| Code | Meaning | Origin |
|------|---------|--------|
| 00 | Success | assignment |
| 05 | Invalid card | assignment |
| 06 | Invalid PIN | assignment |
| 99 | Insufficient balance | assignment |
| 62 | Card blocked | added |
| 12 | Invalid transaction type | added |
| 13 | Invalid amount | added |
| 30 | Malformed request | added |

## Trying it out
**Console:** use the forms at http://localhost:8080.

**curl** (use `curl.exe` on PowerShell):
```
curl -X POST localhost:8080/api/transaction -H "Content-Type: application/json" -d @samples/withdraw-ok.json
curl -X POST localhost:8080/api/transaction -H "Content-Type: application/json" -d @samples/bad-pin.json
curl localhost:8080/api/card/balance/4123456789012345
```
**Postman:** import `postman/cardswitch.postman_collection.json`; the `host` variable defaults to `http://localhost:8080`.

## Design notes
- PINs are kept only as SHA-256 digests and never logged; the access log records method and path only.
- Money is stored as integer cents; exponents, >2 decimals and huge values are rejected (code 13).
- A single RW mutex guards the ledger, so concurrent requests are safe.
