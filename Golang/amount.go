package main

import (
	"fmt"
	"strconv"
	"strings"
)

// Cents holds a monetary value as whole cents, avoiding float rounding issues.
type Cents int64

// MarshalJSON renders 80000 as 800 and 80050 as 800.50.
func (c Cents) MarshalJSON() ([]byte, error) {
	v := int64(c)
	if v%100 == 0 {
		return []byte(strconv.FormatInt(v/100, 10)), nil
	}
	return []byte(fmt.Sprintf("%d.%02d", v/100, v%100)), nil
}

const (
	maxWholeDigits       = 12
	balanceCeiling Cents = 1e17 // keeps sums safely inside int64
)

// toCents turns a JSON number literal into cents. Exponents, extra decimals
// and oversized values are refused.
func toCents(raw string) (Cents, bool) {
	negative := strings.HasPrefix(raw, "-")
	raw = strings.TrimPrefix(raw, "-")

	whole, frac, _ := strings.Cut(raw, ".")
	if whole == "" || len(whole) > maxWholeDigits || len(frac) > 2 {
		return 0, false
	}
	for _, r := range whole + frac {
		if r < '0' || r > '9' {
			return 0, false
		}
	}
	w, err := strconv.ParseInt(whole, 10, 64)
	if err != nil {
		return 0, false
	}
	frac += strings.Repeat("0", 2-len(frac))
	f, _ := strconv.ParseInt(frac, 10, 64)

	total := Cents(w*100 + f)
	if negative {
		total = -total
	}
	return total, true
}
