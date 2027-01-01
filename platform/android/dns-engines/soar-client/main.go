package main

import (
	"context"
	"encoding/base64"
	"errors"
	"flag"
	"fmt"
	"log/slog"
	"net"
	"os"
	"os/signal"
	"syscall"
	"time"

	"github.com/getlantern/soar"
)

const version = "1.0.0"

func main() {
	os.Exit(run(os.Args[1:]))
}

func run(args []string) int {
	fs := flag.NewFlagSet("soar-client", flag.ContinueOnError)
	fs.SetOutput(os.Stderr)
	configPath := fs.String("config", "", "path to the CatNG Soar client JSON configuration")
	check := fs.Bool("check", false, "validate the configuration and exit")
	showVersion := fs.Bool("version", false, "print version and exit")
	if err := fs.Parse(args); err != nil {
		return 2
	}
	if *showVersion {
		fmt.Printf("CatNG soar-client %s\n", version)
		return 0
	}
	if *configPath == "" {
		fmt.Fprintln(os.Stderr, "soar-client: --config is required")
		return 2
	}
	cfg, err := loadConfig(*configPath)
	if err != nil {
		fmt.Fprintf(os.Stderr, "soar-client: %v\n", err)
		return 1
	}
	cfg, err = cfg.normalize()
	if err != nil {
		fmt.Fprintf(os.Stderr, "soar-client: invalid configuration: %v\n", err)
		return 1
	}
	client, err := newSoarClient(cfg)
	if err != nil {
		fmt.Fprintf(os.Stderr, "soar-client: %v\n", err)
		return 1
	}
	if *check {
		_ = client.Close()
		fmt.Println("ok")
		return 0
	}
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()
	return serve(ctx, cfg, client)
}

func newSoarClient(cfg Config) (*soar.Client, error) {
	key, err := base64.StdEncoding.DecodeString(cfg.PublicKey)
	if err != nil || len(key) != 32 {
		return nil, errors.New("public key must be 32 bytes of base64")
	}
	logger := slog.New(slog.NewTextHandler(os.Stdout, &slog.HandlerOptions{Level: slog.LevelInfo}))
	discovery := soar.Discovery{
		Enabled:      cfg.Discovery.Enabled,
		Country:      cfg.Discovery.Country,
		Candidates:   cfg.Discovery.Candidates,
		SampleRanges: cfg.Discovery.SampleRanges,
		Want:         cfg.Discovery.Want,
		Concurrency:  cfg.Discovery.Concurrency,
		Pace:         time.Duration(cfg.Discovery.PaceMs) * time.Millisecond,
	}
	if cfg.Discovery.CacheFile != "" {
		discovery.Cache = &fileCache{path: cfg.Discovery.CacheFile}
	}
	client, err := soar.NewClient(soar.Config{
		Zone:          cfg.Zone,
		ServerKey:     key,
		Resolvers:     cfg.Resolvers,
		Discovery:     discovery,
		SafeQName:     cfg.SafeQName,
		MaxQName:      cfg.MaxQName,
		MaxAnswer:     cfg.MaxAnswer,
		Hold:          time.Duration(cfg.HoldMs) * time.Millisecond,
		MaxInflight:   cfg.MaxInflight,
		MaxPathWindow: cfg.MaxPathWindow,
		StreamWindow:  uint64(cfg.StreamWindowKiB) << 10,
		SendBuffer:    cfg.SendBufferKiB << 10,
		MaxStreams:    cfg.MaxStreams,
		SessionIdle:   time.Duration(cfg.SessionIdleSeconds) * time.Second,
		TCP:           cfg.TCP,
		Logger:        logger,
	})
	if err != nil {
		return nil, err
	}
	// Soar needs a session keyed to the server key; say so once, without the key.
	logger.Info("soar-client configured", "version", version, "zone", cfg.Zone, "resolvers", len(cfg.Resolvers),
		"discovery", cfg.Discovery.Enabled, "country", cfg.Discovery.Country, "tcp", cfg.TCP)
	return client, nil
}

func serve(ctx context.Context, cfg Config, client *soar.Client) int {
	listener, err := net.Listen("tcp", cfg.Listen)
	if err != nil {
		fmt.Fprintf(os.Stderr, "soar-client: listen %s: %v\n", cfg.Listen, err)
		_ = client.Close()
		return 1
	}
	fmt.Printf("soar-client: listening on %s\n", cfg.Listen)
	server := newSocksServer(client, time.Duration(cfg.DialTimeoutSeconds)*time.Second)
	go func() {
		<-ctx.Done()
		_ = listener.Close()
		_ = client.Close()
	}()
	for {
		conn, err := listener.Accept()
		if err != nil {
			if ctx.Err() != nil {
				fmt.Println("soar-client: stopping")
				return 0
			}
			fmt.Fprintf(os.Stderr, "soar-client: accept: %v\n", err)
			continue
		}
		go server.serve(conn)
	}
}
