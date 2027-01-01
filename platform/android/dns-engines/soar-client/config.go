// CatNG's SOCKS5 client wrapper around the open-source Soar client library
// (github.com/getlantern/soar, Apache-2.0). It is an independent program: its
// configuration format, CLI and SOCKS server are written for CatNG.
package main

import (
	"encoding/json"
	"errors"
	"fmt"
	"net"
	"net/netip"
	"os"
	"path/filepath"
	"strings"
)

// Config is CatNG's JSON configuration for the wrapper.
type Config struct {
	Listen    string `json:"listen"`
	Zone      string `json:"zone"`
	PublicKey string `json:"publicKey"`
	Resolvers []string `json:"resolvers"`
	Discovery DiscoveryConfig `json:"discovery"`
	SafeQName int `json:"safeQName"`
	MaxQName int `json:"maxQName"`
	MaxAnswer int `json:"maxAnswer"`
	HoldMs int `json:"holdMs"`
	MaxInflight int `json:"maxInflight"`
	MaxPathWindow int `json:"maxPathWindow"`
	MaxStreams int `json:"maxStreams"`
	StreamWindowKiB int `json:"streamWindowKiB"`
	SendBufferKiB int `json:"sendBufferKiB"`
	SessionIdleSeconds int `json:"sessionIdleSeconds"`
	DialTimeoutSeconds int `json:"dialTimeoutSeconds"`
	TCP string `json:"tcp"`
}

// DiscoveryConfig carries resolver discovery settings.
type DiscoveryConfig struct {
	Enabled bool `json:"enabled"`
	Country string `json:"country"`
	Candidates []string `json:"candidates"`
	SampleRanges int `json:"sampleRanges"`
	Want int `json:"want"`
	Concurrency int `json:"concurrency"`
	PaceMs int `json:"paceMs"`
	CacheFile string `json:"cacheFile"`
}

func defaultConfig() Config {
	return Config{
		Listen: "127.0.0.1:10820",
		Resolvers: []string{},
		Discovery: DiscoveryConfig{Country: "", Candidates: []string{}, SampleRanges: 0, Want: 2, Concurrency: 2, PaceMs: 1000},
		SafeQName: 101,
		MaxQName: 253,
		MaxAnswer: 1232,
		HoldMs: 500,
		MaxInflight: 128,
		MaxPathWindow: 32,
		MaxStreams: 128,
		StreamWindowKiB: 256,
		SendBufferKiB: 64,
		SessionIdleSeconds: 90,
		DialTimeoutSeconds: 90,
		TCP: "auto",
	}
}

// loadConfig reads and normalizes a configuration file. Missing optional keys
// keep the defaults above.
func loadConfig(path string) (Config, error) {
	cfg := defaultConfig()
	data, err := os.ReadFile(path)
	if err != nil {
		return cfg, fmt.Errorf("read config: %w", err)
	}
	if err := json.Unmarshal(data, &cfg); err != nil {
		return cfg, fmt.Errorf("parse config: %w", err)
	}
	return cfg, nil
}

// normalize validates cfg and returns canonical values.
func (cfg Config) normalize() (Config, error) {
	cfg.Listen = strings.TrimSpace(cfg.Listen)
	host, port, err := net.SplitHostPort(cfg.Listen)
	if err != nil {
		return cfg, fmt.Errorf("listen must be host:port: %w", err)
	}
	ip, err := netip.ParseAddr(host)
	if err != nil || !ip.IsLoopback() {
		return cfg, errors.New("listen host must be a loopback address")
	}
	portNum, err := parsePort(port)
	if err != nil {
		return cfg, fmt.Errorf("listen port: %w", err)
	}
	cfg.Listen = net.JoinHostPort(ip.String(), fmt.Sprint(portNum))

	zone := strings.TrimSuffix(strings.ToLower(strings.TrimSpace(cfg.Zone)), ".")
	if zone == "" {
		return cfg, errors.New("zone is required")
	}
	for i := 0; i < len(zone); i++ {
		if zone[i] < '!' || zone[i] > '~' {
			return cfg, errors.New("zone must be printable ASCII")
		}
	}
	if len(zone) > 253 {
		return cfg, errors.New("zone is too long")
	}
	for _, label := range strings.Split(zone, ".") {
		if label == "" || len(label) > 63 {
			return cfg, errors.New("zone has an empty or overlong label")
		}
	}
	cfg.Zone = zone

	key, err := decodePublicKey(cfg.PublicKey)
	if err != nil {
		return cfg, err
	}
	cfg.PublicKey = key

	resolvers := make([]string, 0, len(cfg.Resolvers))
	seen := map[string]bool{}
	for _, entry := range cfg.Resolvers {
		canonical, ok := canonicalResolver(entry)
		if !ok {
			return cfg, fmt.Errorf("invalid resolver %q (use an IP address with an optional port)", entry)
		}
		if !seen[canonical] {
			seen[canonical] = true
			resolvers = append(resolvers, canonical)
		}
	}
	cfg.Resolvers = resolvers

	cfg.TCP = strings.ToLower(strings.TrimSpace(cfg.TCP))
	if cfg.TCP == "" {
		cfg.TCP = "auto"
	}
	switch cfg.TCP {
	case "auto", "on", "only", "off":
	default:
		return cfg, fmt.Errorf("invalid tcp transport %q", cfg.TCP)
	}

	cfg.Discovery.Country = strings.ToUpper(strings.TrimSpace(cfg.Discovery.Country))
	if cfg.Discovery.Country != "" && !isCountryCode(cfg.Discovery.Country) {
		return cfg, errors.New("discovery country must be a two-letter country code or empty")
	}
	candidates := make([]string, 0, len(cfg.Discovery.Candidates))
	candidateSeen := map[string]bool{}
	for _, entry := range cfg.Discovery.Candidates {
		canonical, ok := canonicalResolver(entry)
		if !ok {
			return cfg, fmt.Errorf("invalid discovery candidate %q", entry)
		}
		if !candidateSeen[canonical] {
			candidateSeen[canonical] = true
			candidates = append(candidates, canonical)
		}
	}
	cfg.Discovery.Candidates = candidates
	cfg.Discovery.CacheFile = strings.TrimSpace(cfg.Discovery.CacheFile)

	checks := []struct {
		name string
		value int
		min int
		max int
	}{
		{"safeQName", cfg.SafeQName, 101, 253},
		{"maxQName", cfg.MaxQName, 101, 253},
		{"maxAnswer", cfg.MaxAnswer, 512, 1232},
		{"holdMs", cfg.HoldMs, 100, 1500},
		{"maxInflight", cfg.MaxInflight, 8, 1024},
		{"maxPathWindow", cfg.MaxPathWindow, 2, 128},
		{"maxStreams", cfg.MaxStreams, 8, 256},
		{"streamWindowKiB", cfg.StreamWindowKiB, 64, 1024},
		{"sendBufferKiB", cfg.SendBufferKiB, 32, 1024},
		{"sessionIdleSeconds", cfg.SessionIdleSeconds, 15, 110},
		{"dialTimeoutSeconds", cfg.DialTimeoutSeconds, 5, 120},
		{"discovery.sampleRanges", cfg.Discovery.SampleRanges, 0, 4096},
		{"discovery.want", cfg.Discovery.Want, 1, 32},
		{"discovery.concurrency", cfg.Discovery.Concurrency, 1, 16},
		{"discovery.paceMs", cfg.Discovery.PaceMs, 100, 5000},
	}
	for _, check := range checks {
		if check.value < check.min || check.value > check.max {
			return cfg, fmt.Errorf("%s must be %d..%d (got %d)", check.name, check.min, check.max, check.value)
		}
	}
	if cfg.MaxQName < cfg.SafeQName {
		return cfg, errors.New("maxQName must be at least safeQName")
	}
	if len(cfg.Resolvers) == 0 && !cfg.Discovery.Enabled {
		return cfg, errors.New("at least one resolver or resolver discovery is required")
	}
	if cfg.Discovery.CacheFile != "" {
		if dir := filepath.Dir(cfg.Discovery.CacheFile); dir != "" && dir != "." {
			if err := os.MkdirAll(dir, 0o700); err != nil {
				return cfg, fmt.Errorf("discovery cache directory: %w", err)
			}
		}
	}
	return cfg, nil
}

func parsePort(text string) (int, error) {
	if text == "" {
		return 0, errors.New("missing port")
	}
	n := 0
	for i := 0; i < len(text); i++ {
		if text[i] < '0' || text[i] > '9' {
			return 0, fmt.Errorf("not a number: %q", text)
		}
		n = n*10 + int(text[i]-'0')
		if n > 65535 {
			return 0, errors.New("out of range")
		}
	}
	if n < 1 {
		return 0, errors.New("out of range")
	}
	return n, nil
}

func isCountryCode(code string) bool {
	return len(code) == 2 && code[0] >= 'A' && code[0] <= 'Z' && code[1] >= 'A' && code[1] <= 'Z'
}

// canonicalResolver accepts "ip", "ip:port", "[ipv6]" and "[ipv6]:port" and
// returns "ip:port" with port 53 by default.
func canonicalResolver(entry string) (string, bool) {
	text := strings.TrimSpace(entry)
	if text == "" {
		return "", false
	}
	// Bare IPv6 (no brackets, no port).
	if addr, err := netip.ParseAddr(text); err == nil {
		return net.JoinHostPort(addr.String(), "53"), true
	}
	host, port, err := net.SplitHostPort(text)
	if err != nil {
		return "", false
	}
	addr, err := netip.ParseAddr(strings.Trim(host, "[]"))
	if err != nil {
		return "", false
	}
	portNum, err := parsePort(port)
	if err != nil {
		return "", false
	}
	return net.JoinHostPort(addr.String(), fmt.Sprint(portNum)), true
}
