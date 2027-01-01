package main

import (
	"bytes"
	"context"
	"encoding/base64"
	"encoding/json"
	"io"
	"net"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

func TestNormalizeConfig(t *testing.T) {
	key := base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{7}, 32))
	cfg := defaultConfig()
	cfg.Zone = "T.Example.COM."
	cfg.PublicKey = key
	cfg.Resolvers = []string{"8.8.8.8", "1.1.1.1:5353", "[2606:4700:4700::1111]:53", "8.8.8.8:53"}
	cfg.TCP = "AUTO"
	cfg, err := cfg.normalize()
	if err != nil {
		t.Fatalf("normalize: %v", err)
	}
	if cfg.Zone != "t.example.com" || cfg.TCP != "auto" || len(cfg.Resolvers) != 3 {
		t.Fatalf("unexpected normalized config: %+v", cfg)
	}
	if cfg.Resolvers[0] != "8.8.8.8:53" || cfg.Resolvers[2] != "[2606:4700:4700::1111]:53" {
		t.Fatalf("unexpected resolvers: %v", cfg.Resolvers)
	}
}

func TestNormalizeDefaultsAndRejects(t *testing.T) {
	base := defaultConfig()
	base.Listen = "127.0.0.1:10820"
	base.Zone = "t.example.com"
	base.PublicKey = base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{1}, 32))
	base.Discovery.Enabled = false
	if _, err := base.normalize(); err == nil || !strings.Contains(err.Error(), "resolver") {
		t.Fatalf("expected resolver error, got %v", err)
	}
	ok := base
	ok.Discovery.Enabled = true
	ok.Discovery.Country = "ir"
	ok.Discovery.Candidates = []string{"9.9.9.9"}
	normalized, err := ok.normalize()
	if err != nil {
		t.Fatalf("normalize: %v", err)
	}
	if normalized.Discovery.Country != "IR" || len(normalized.Discovery.Candidates) != 1 || normalized.Discovery.Candidates[0] != "9.9.9.9:53" {
		t.Fatalf("unexpected discovery normalization: %+v", normalized.Discovery)
	}
	if normalized.TCP != "auto" || normalized.SafeQName != 101 || normalized.MaxQName != 253 {
		t.Fatalf("defaults not applied: %+v", normalized)
	}

	bad := ok
	bad.Listen = "0.0.0.0:10820"
	if _, err := bad.normalize(); err == nil {
		t.Fatal("non-loopback listen accepted")
	}
	bad = ok
	bad.Zone = "bad..zone"
	if _, err := bad.normalize(); err == nil {
		t.Fatal("bad zone accepted")
	}
	bad = ok
	bad.PublicKey = base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{1}, 31))
	if _, err := bad.normalize(); err == nil {
		t.Fatal("short public key accepted")
	}
	bad = ok
	bad.MaxQName = 100
	if _, err := bad.normalize(); err == nil {
		t.Fatal("maxQName below range accepted")
	}
	bad = ok
	bad.Resolvers = []string{"not-an-ip"}
	if _, err := bad.normalize(); err == nil {
		t.Fatal("invalid resolver accepted")
	}
	bad = ok
	bad.TCP = "udp"
	if _, err := bad.normalize(); err == nil {
		t.Fatal("invalid tcp accepted")
	}
	bad = ok
	bad.Discovery.Country = "IRN"
	if _, err := bad.normalize(); err == nil {
		t.Fatal("invalid country accepted")
	}
}

func TestDecodePublicKeyRestoresPadding(t *testing.T) {
	raw := bytes.Repeat([]byte{9}, 32)
	encoded := base64.StdEncoding.EncodeToString(raw)
	unpadded := strings.TrimRight(encoded, "=")
	got, err := decodePublicKey(unpadded)
	if err != nil {
		t.Fatalf("decode: %v", err)
	}
	if got != encoded {
		t.Fatalf("want %q got %q", encoded, got)
	}
}

func TestLoadConfigFile(t *testing.T) {
	dir := t.TempDir()
	path := filepath.Join(dir, "soar.json")
	payload := map[string]any{
		"listen":    "127.0.0.1:10820",
		"zone":      "t.example.com",
		"publicKey": base64.StdEncoding.EncodeToString(bytes.Repeat([]byte{3}, 32)),
		"resolvers": []string{"8.8.8.8"},
		"discovery": map[string]any{"enabled": false, "cacheFile": filepath.Join(dir, "cache.txt")},
	}
	data, _ := json.Marshal(payload)
	if err := os.WriteFile(path, data, 0o600); err != nil {
		t.Fatal(err)
	}
	cfg, err := loadConfig(path)
	if err != nil {
		t.Fatalf("load: %v", err)
	}
	if cfg.MaxPathWindow != 32 || cfg.DialTimeoutSeconds != 90 || cfg.Discovery.Want != 2 {
		t.Fatalf("defaults missing: %+v", cfg)
	}
}

type fakeDialer struct {
	target string
	conn   net.Conn
	err    error
}

func (f *fakeDialer) DialContext(_ context.Context, network, addr string) (net.Conn, error) {
	f.target = network + " " + addr
	if f.err != nil {
		return nil, f.err
	}
	return f.conn, nil
}

func TestSocksConnectRelay(t *testing.T) {
	listener, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer listener.Close()
	clientSide, tunnelSide := net.Pipe()
	defer clientSide.Close()
	dialer := &fakeDialer{conn: tunnelSide}
	server := &socksServer{dialer: dialer, dialTimeout: time.Second}
	go func() {
		conn, err := listener.Accept()
		if err != nil {
			return
		}
		server.serve(conn)
	}()
	go func() {
		// Echo server inside the tunnel.
		buf := make([]byte, 128)
		for {
			n, err := clientSide.Read(buf)
			if n > 0 {
				_, _ = clientSide.Write(buf[:n])
			}
			if err != nil {
				return
			}
		}
	}()

	conn, err := net.Dial("tcp", listener.Addr().String())
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	_ = conn.SetDeadline(time.Now().Add(3 * time.Second))
	if _, err := conn.Write([]byte{5, 1, 0}); err != nil {
		t.Fatal(err)
	}
	reply := make([]byte, 2)
	if _, err := io.ReadFull(conn, reply); err != nil {
		t.Fatal(err)
	}
	if reply[0] != 5 || reply[1] != 0 {
		t.Fatalf("bad greeting reply %v", reply)
	}
	host := "example.com"
	req := []byte{5, 1, 0, 3, byte(len(host))}
	req = append(req, host...)
	req = append(req, 0x01, 0xBB) // 443
	if _, err := conn.Write(req); err != nil {
		t.Fatal(err)
	}
	head := make([]byte, 10)
	if _, err := io.ReadFull(conn, head); err != nil {
		t.Fatal(err)
	}
	if head[0] != 5 || head[1] != 0 {
		t.Fatalf("bad connect reply %v", head)
	}
	if dialer.target != "tcp example.com:443" {
		t.Fatalf("dialed %q", dialer.target)
	}
	if _, err := conn.Write([]byte("hello")); err != nil {
		t.Fatal(err)
	}
	echo := make([]byte, 5)
	if _, err := io.ReadFull(conn, echo); err != nil {
		t.Fatal(err)
	}
	if string(echo) != "hello" {
		t.Fatalf("echo %q", echo)
	}
}

func TestSocksRejectsUnsupportedAuthAndCommands(t *testing.T) {
	listener, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer listener.Close()
	server := &socksServer{dialer: &fakeDialer{err: io.EOF}, dialTimeout: time.Second}
	go func() {
		conn, err := listener.Accept()
		if err == nil {
			server.serve(conn)
		}
	}()
	conn, err := net.Dial("tcp", listener.Addr().String())
	if err != nil {
		t.Fatal(err)
	}
	_ = conn.SetDeadline(time.Now().Add(2 * time.Second))
	_, _ = conn.Write([]byte{5, 1, 2}) // username/password only
	reply := make([]byte, 2)
	if _, err := io.ReadFull(conn, reply); err != nil {
		t.Fatal(err)
	}
	if reply[1] != 0xFF {
		t.Fatalf("want no-acceptable reply, got %v", reply)
	}
	conn.Close()

	listener2, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer listener2.Close()
	go func() {
		conn, err := listener2.Accept()
		if err == nil {
			server.serve(conn)
		}
	}()
	conn2, err := net.Dial("tcp", listener2.Addr().String())
	if err != nil {
		t.Fatal(err)
	}
	defer conn2.Close()
	_ = conn2.SetDeadline(time.Now().Add(2 * time.Second))
	_, _ = conn2.Write([]byte{5, 1, 0})
	_, _ = io.ReadFull(conn2, reply)
	// BIND (0x02) is not supported.
	_, _ = conn2.Write([]byte{5, 2, 0, 1, 127, 0, 0, 1, 0, 80})
	head := make([]byte, 10)
	if _, err := io.ReadFull(conn2, head); err != nil {
		t.Fatal(err)
	}
	if head[1] != replyCmd {
		t.Fatalf("want command-not-supported, got %v", head)
	}
}

func TestFileCacheRoundTrip(t *testing.T) {
	path := filepath.Join(t.TempDir(), "sub", "cache.txt")
	cache := &fileCache{path: path}
	if got := cache.Load(); len(got) != 0 {
		t.Fatalf("empty cache load: %v", got)
	}
	cache.Store([]string{"8.8.8.8:53", "1.1.1.1:53"})
	got := cache.Load()
	if len(got) != 2 || got[0] != "8.8.8.8:53" || got[1] != "1.1.1.1:53" {
		t.Fatalf("cache load %v", got)
	}
}
