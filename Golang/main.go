package main

import (
	"embed"
	"encoding/json"
	"io/fs"
	"log"
	"net/http"
)

//go:embed web
var webFiles embed.FS

func respond(w http.ResponseWriter, code int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(code)
	json.NewEncoder(w).Encode(v)
}

type api struct{ ledger *Ledger }

func (a api) transact(w http.ResponseWriter, r *http.Request) {
	r.Body = http.MaxBytesReader(w, r.Body, 1<<20)
	var req TxRequest
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		respond(w, http.StatusBadRequest, reject("30", "Invalid request format"))
		return
	}
	respond(w, http.StatusOK, a.ledger.Apply(req))
}

func (a api) balance(w http.ResponseWriter, r *http.Request) {
	card := r.PathValue("cardNumber")
	b, ok := a.ledger.BalanceOf(card)
	if !ok {
		respond(w, http.StatusNotFound, reject("05", "Invalid card"))
		return
	}
	respond(w, http.StatusOK, map[string]any{"cardNumber": card, "balance": b})
}

func (a api) transactions(w http.ResponseWriter, r *http.Request) {
	card := r.PathValue("cardNumber")
	h, ok := a.ledger.HistoryOf(card)
	if !ok {
		respond(w, http.StatusNotFound, reject("05", "Invalid card"))
		return
	}
	respond(w, http.StatusOK, map[string]any{"cardNumber": card, "transactions": h})
}

// accessLog records method and path only; bodies (with PINs) are never logged.
func accessLog(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		log.Printf("%s %s", r.Method, r.URL.Path)
		next.ServeHTTP(w, r)
	})
}

func main() {
	a := api{ledger: NewLedger()}
	mux := http.NewServeMux()
	mux.HandleFunc("POST /api/transaction", a.transact)
	mux.HandleFunc("GET /api/card/balance/{cardNumber}", a.balance)
	mux.HandleFunc("GET /api/card/transactions/{cardNumber}", a.transactions)

	site, _ := fs.Sub(webFiles, "web")
	mux.Handle("GET /", http.FileServer(http.FS(site)))

	log.Println("CardSwitch running at http://localhost:8080")
	log.Fatal(http.ListenAndServe(":8080", accessLog(mux)))
}
