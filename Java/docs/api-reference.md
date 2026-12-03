# API Reference

All examples target the Gateway on `localhost:8080`. Body fields: `card_number`, `pin`, `amount`, `type` (`withdraw` | `topup`).

## POST /transaction

### 200 - approved
```bash
curl -X POST localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":100,"type":"withdraw"}'
# {"status":"SUCCESS","message":"Withdrawal successful","transactionId":1,"balance":4900.00}
```

```bash
curl -X POST localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":250.50,"type":"topup"}'
# {"status":"SUCCESS","message":"Top-up successful","transactionId":2,"balance":5150.50}
```

### 422 - declined
```bash
# invalid card
-d '{"card_number":"4999999999999999","pin":"1234","amount":10,"type":"withdraw"}'
# {"status":"DECLINED","message":"Invalid card","transactionId":3}

# invalid PIN
-d '{"card_number":"4111111111111111","pin":"0000","amount":10,"type":"withdraw"}'
# {"status":"DECLINED","message":"Invalid PIN","transactionId":4}

# insufficient balance
-d '{"card_number":"4111111111111111","pin":"1234","amount":999999,"type":"withdraw"}'
# {"status":"DECLINED","message":"Insufficient balance","transactionId":5}

# blocked card
-d '{"card_number":"4333333333333333","pin":"1111","amount":10,"type":"withdraw"}'
# {"status":"DECLINED","message":"Card blocked","transactionId":6}

# unsupported range (never reaches the Vault, so no transactionId)
-d '{"card_number":"5111111111111111","pin":"1234","amount":10,"type":"withdraw"}'
# {"status":"DECLINED","message":"Card range not supported"}
```

### 400 - validation errors
| Input problem | `message` |
|---|---|
| Any of the four fields missing | `card_number, pin, amount and type are required` |
| `amount` is 0 or negative | `Amount must be greater than 0` |
| `type` is not `withdraw` / `topup` | `Type must be either 'withdraw' or 'topup'` |
| Body is not valid JSON / amount not numeric | `Malformed request body` |

### 503
Returned when the Vault cannot be reached: `Processing system unavailable, try again later`.

## Vault endpoints (internal, port 8081)

| Method | Path | Notes |
|---|---|---|
| POST | `/process` | Same body as above; always HTTP 200, inspect `status` |
| GET | `/transactions` | Full ledger, newest first (admin page) |
| POST | `/account/summary` | Body `{"card_number":"..."}`; balance + own ledger entries (customer page) |

```bash
curl -X POST localhost:8081/process -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":50,"type":"topup"}'
```

## Status code cheat sheet

| Code | Meaning |
|---|---|
| 200 | Approved |
| 400 | Request failed validation |
| 422 | Declined by Gateway rules or by the Vault |
| 503 | Vault unreachable |
