package main

import (
	"bufio"
	"os"
	"path/filepath"
	"strings"
	"sync"
)

// fileCache persists resolvers that carried the tunnel, one per line.
type fileCache struct {
	path string
	mu   sync.Mutex
}

func (c *fileCache) Load() []string {
	if c == nil || c.path == "" {
		return nil
	}
	file, err := os.Open(c.path)
	if err != nil {
		return nil
	}
	defer file.Close()
	var out []string
	scanner := bufio.NewScanner(file)
	for scanner.Scan() {
		line := strings.TrimSpace(scanner.Text())
		if line != "" && !strings.HasPrefix(line, "#") {
			out = append(out, line)
		}
	}
	return out
}

func (c *fileCache) Store(resolvers []string) {
	if c == nil || c.path == "" {
		return
	}
	c.mu.Lock()
	defer c.mu.Unlock()
	dir := filepath.Dir(c.path)
	if dir != "" && dir != "." {
		_ = os.MkdirAll(dir, 0o700)
	}
	tmp, err := os.CreateTemp(dir, "soar-cache-*")
	if err != nil {
		return
	}
	name := tmp.Name()
	ok := false
	defer func() {
		tmp.Close()
		if !ok {
			_ = os.Remove(name)
		}
	}()
	_, err = tmp.WriteString("# CatNG Soar resolver cache\n" + strings.Join(resolvers, "\n") + "\n")
	if err != nil {
		return
	}
	if err := tmp.Close(); err != nil {
		return
	}
	if err := os.Rename(name, c.path); err != nil {
		return
	}
	ok = true
}
