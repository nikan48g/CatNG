package main

import (
	"encoding/base64"
	"errors"
	"strings"
)

// decodePublicKey reads the server's Ed25519 public key as standard base64 and
// returns it canonicalized. Padding is restored when it was omitted.
func decodePublicKey(text string) (string, error) {
	value := strings.TrimSpace(text)
	if value == "" {
		return "", errors.New("public key is required")
	}
	if padded := value + strings.Repeat("=", (4-len(value)%4)%4); len(value)%4 != 0 {
		value = padded
	}
	raw, err := base64.StdEncoding.DecodeString(value)
	if err != nil {
		return "", errors.New("public key must be base64")
	}
	if len(raw) != 32 {
		return "", errors.New("public key must decode to 32 bytes (Ed25519)")
	}
	return base64.StdEncoding.EncodeToString(raw), nil
}
