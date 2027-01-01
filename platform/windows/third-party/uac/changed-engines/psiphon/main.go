// uac-psiphon: the Psiphon library of the Android app as a Windows program.
//
// It calls MobileLibrary/psi, the same Go package that is inside the AAR, so start, stop, the server
// list import and every config key take the same path as on the phone. Only what the Android Java
// class asked the phone for (network, DNS servers) is asked from Windows here, in network.go.
//
// Input:  -config and -serverList name two files in the working folder. Both are deleted once read.
//         Standard input takes the commands "stop" and "reconnect", one per line. When it closes,
//         the app is gone and the program ends too.
// Output: one Psiphon notice (JSON) per line. Lines that start with '@' are from this program:
//         @started, @failed <text>, @stopped, @info <text>, @waiting, @online.
//
// psiphon-tunnel-core is Copyright (c) Psiphon Inc., GPL-3.0; so is this program.

package main

import (
	"bufio"
	"flag"
	"fmt"
	"os"
	"strings"
	"sync"
	"time"

	"github.com/Psiphon-Labs/psiphon-tunnel-core/MobileLibrary/psi"
)

const stopLimit = 8 * time.Second

const (
	exitStopped     = 0
	exitStartFailed = 1
	exitStopHung    = 3
)

type output struct {
	mutex sync.Mutex
}

func (o *output) line(text string) {
	text = strings.NewReplacer("\r", " ", "\n", " ").Replace(text)
	o.mutex.Lock()
	defer o.mutex.Unlock()
	_, _ = os.Stdout.WriteString(text + "\n")
}

type once struct {
	sync.Once
	channel chan struct{}
}

func newOnce() *once { return &once{channel: make(chan struct{})} }

func (o *once) signal() { o.Do(func() { close(o.channel) }) }

func readAndDelete(name string) (string, error) {
	content, err := os.ReadFile(name)
	if err != nil {
		return "", err
	}
	if err := os.Remove(name); err != nil {
		return "", err
	}
	return string(content), nil
}

func readCommands(stop *once) {
	scanner := bufio.NewScanner(os.Stdin)
	for scanner.Scan() {
		switch strings.TrimSpace(scanner.Text()) {
		case "stop":
			stop.signal()
		case "reconnect":
			psi.ReconnectTunnel()
		}
	}
	stop.signal()
}

func main() {
	configName := flag.String("config", "", "configuration file, deleted once read")
	serverListName := flag.String("serverList", "", "server entry list file, deleted once read")
	version := flag.Bool("version", false, "print build information and exit")
	flag.Parse()

	if *version {
		fmt.Println(psi.GetBuildInfo())
		return
	}

	out := &output{}
	stop := newOnce()
	go readCommands(stop)
	go func() {
		<-stop.channel
		time.Sleep(stopLimit)
		os.Exit(exitStopHung)
	}()

	fail := func(err error) {
		out.line("@failed " + err.Error())
		os.Exit(exitStartFailed)
	}
	config, err := readAndDelete(*configName)
	if err != nil {
		fail(err)
	}
	serverList := ""
	if *serverListName != "" {
		serverList, err = readAndDelete(*serverListName)
		if err != nil {
			fail(err)
		}
	}

	host := &provider{out: out, exiting: newOnce()}
	err = psi.Start(
		config,
		serverList,
		"",
		host,
		bound != nil,
		false,        // no IPv6 synthesizer, as on Android
		bound != nil)
	if err != nil {
		fail(err)
	}
	out.line("@started")

	go host.watchNetwork(stop.channel)

	select {
	case <-stop.channel:
	case <-host.exiting.channel:
		stop.signal()
	}
	psi.Stop()
	out.line("@stopped")
	os.Exit(exitStopped)
}
