package main

import (
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"sync"
	"time"
)

type Account struct {
	Number  string
	Owner   string
	PinHash string
	Funds   Cents
	State   string
}

type Entry struct {
	ID        string    `json:"transactionId"`
	Card      string    `json:"cardNumber"`
	Kind      string    `json:"type"`
	Amount    Cents     `json:"amount"`
	Outcome   string    `json:"status"`
	Timestamp time.Time `json:"timestamp"`
}

type TxRequest struct {
	CardNumber string      `json:"cardNumber"`
	Pin        string      `json:"pin"`
	Type       string      `json:"type"`
	Amount     json.Number `json:"amount"`
}

type TxResult struct {
	Status   string `json:"status"`
	RespCode string `json:"respCode"`
	Balance  *Cents `json:"balance,omitempty"`
	Message  string `json:"message,omitempty"`
}

// Ledger is the in-memory data store; one RW mutex guards everything.
type Ledger struct {
	lock     sync.RWMutex
	accounts map[string]*Account
	history  map[string][]Entry
	counter  int
}

func digest(pin string) string {
	h := sha256.Sum256([]byte(pin))
	return hex.EncodeToString(h[:])
}

func NewLedger() *Ledger {
	l := &Ledger{accounts: map[string]*Account{}, history: map[string][]Entry{}}
	seed := []Account{
		{"4123456789012345", "John Doe", digest("1234"), 100000, "ACTIVE"},
		{"4999888877776666", "Jane Smith", digest("4321"), 5000, "ACTIVE"},
		{"4555666677778888", "Blocked User", digest("1111"), 50000, "BLOCKED"},
	}
	for i := range seed {
		l.accounts[seed[i].Number] = &seed[i]
	}
	return l
}

// log appends a history entry; caller must hold the write lock.
func (l *Ledger) log(card, kind string, amt Cents, outcome string) {
	l.counter++
	l.history[card] = append(l.history[card], Entry{
		ID: fmt.Sprintf("TXN%06d", l.counter), Card: card, Kind: kind,
		Amount: amt, Outcome: outcome, Timestamp: time.Now(),
	})
}

func reject(code, msg string) TxResult {
	return TxResult{Status: "FAILED", RespCode: code, Message: msg}
}

func (l *Ledger) Apply(r TxRequest) TxResult {
	l.lock.Lock()
	defer l.lock.Unlock()

	acc, found := l.accounts[r.CardNumber]
	if !found {
		return reject("05", "Invalid card")
	}
	if acc.State != "ACTIVE" {
		l.log(acc.Number, r.Type, 0, "FAILED")
		return reject("62", "Card is blocked")
	}
	amt, amtOK := toCents(r.Amount.String())
	if digest(r.Pin) != acc.PinHash {
		l.log(acc.Number, r.Type, amt, "FAILED")
		return reject("06", "Invalid PIN")
	}
	if r.Type != "withdraw" && r.Type != "topup" {
		l.log(acc.Number, r.Type, amt, "FAILED")
		return reject("12", "Invalid transaction type")
	}
	if !amtOK || amt <= 0 {
		l.log(acc.Number, r.Type, 0, "FAILED")
		return reject("13", "Invalid amount")
	}

	switch r.Type {
	case "withdraw":
		if acc.Funds < amt {
			l.log(acc.Number, r.Type, amt, "FAILED")
			return reject("99", "Insufficient balance")
		}
		acc.Funds -= amt
	default:
		if acc.Funds+amt > balanceCeiling {
			l.log(acc.Number, r.Type, 0, "FAILED")
			return reject("13", "Invalid amount")
		}
		acc.Funds += amt
	}

	l.log(acc.Number, r.Type, amt, "SUCCESS")
	bal := acc.Funds
	return TxResult{Status: "SUCCESS", RespCode: "00", Balance: &bal}
}

func (l *Ledger) BalanceOf(card string) (Cents, bool) {
	l.lock.RLock()
	defer l.lock.RUnlock()
	a, ok := l.accounts[card]
	if !ok {
		return 0, false
	}
	return a.Funds, true
}

func (l *Ledger) HistoryOf(card string) ([]Entry, bool) {
	l.lock.RLock()
	defer l.lock.RUnlock()
	if _, ok := l.accounts[card]; !ok {
		return nil, false
	}
	out := make([]Entry, len(l.history[card]))
	copy(out, l.history[card])
	return out, true
}
