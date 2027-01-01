//go:build windows

package main

import (
	"context"
	"io"
	"net"
	"net/netip"
	"os"
	"slices"
	"strconv"
	"strings"
	"sync/atomic"
	"syscall"
	"testing"
	"time"
)

func from(values map[string]string) *underlay {
	return underlayFrom(func(name string) (string, bool) {
		value, ok := values[name]
		return value, ok
	})
}

// upAdapter is a connected adapter of this PC with an IPv4 address. Nothing is sent through it.
func upAdapter(t *testing.T) (int, string) {
	adapters, err := net.Interfaces()
	if err != nil {
		t.Fatal(err)
	}
	for _, adapter := range adapters {
		if adapter.Flags&net.FlagUp == 0 || adapter.Flags&net.FlagLoopback != 0 {
			continue
		}
		addresses, _ := adapter.Addrs()
		for _, address := range addresses {
			if prefix, err := netip.ParsePrefix(address.String()); err == nil && prefix.Addr().Is4() && !prefix.Addr().IsLinkLocalUnicast() {
				return adapter.Index, prefix.Addr().String()
			}
		}
	}
	t.Skip("no connected adapter")
	return 0, ""
}

func TestNothingIsBoundWithoutTheVariables(t *testing.T) {
	if from(map[string]string{}) != nil {
		t.Fatal("an ordinary start must stay as it is")
	}
}

func TestUnreadableValuesRefuseInsteadOfGoingOutUnbound(t *testing.T) {
	for _, index := range []string{"none", "", "abc", "-1", "0"} {
		u := from(map[string]string{"UAC_BIND_INDEX": index, "UAC_BIND_IP4": "192.0.2.7", "UAC_BIND_DNS": "1.1.1.1"})
		if u == nil {
			t.Fatalf("index %q counts as not bound", index)
		}
		if _, err := u.source(netip.MustParseAddr("1.1.1.1")); err == nil {
			t.Fatalf("index %q gives a source", index)
		}
		if _, err := u.dialContext(context.Background(), "tcp", "1.1.1.1:443"); err == nil {
			t.Fatalf("index %q connects", index)
		}
	}
}

func TestSourceFollowsTheFamilyAndLeavesLocalDestinationsAlone(t *testing.T) {
	u := from(map[string]string{"UAC_BIND_INDEX": "12", "UAC_BIND_IP4": "192.0.2.7"})
	if got, err := u.source(netip.MustParseAddr("1.1.1.1")); err != nil || got.String() != "192.0.2.7" {
		t.Fatal(got, err)
	}
	if got, err := u.source(netip.MustParseAddr("::ffff:1.1.1.1")); err != nil || got.String() != "192.0.2.7" {
		t.Fatal(got, err)
	}
	if _, err := u.source(netip.MustParseAddr("2606:4700::1111")); err == nil {
		t.Fatal("no IPv6 on the adapter must refuse IPv6")
	}
	for _, local := range []string{"127.0.0.1", "127.9.9.9", "::1", "10.1.2.3", "172.16.0.1", "192.168.1.1", "169.254.1.1", "fe80::1", "fc00::1", "0.0.0.0"} {
		if got, err := u.source(netip.MustParseAddr(local)); err != nil || got.IsValid() {
			t.Fatal(local, got, err)
		}
	}
	// Not in the list of addresses that the tunnel leaves out.
	for _, public := range []string{"100.64.0.1", "172.32.0.1", "198.18.0.1", "224.0.0.251"} {
		if got, err := u.source(netip.MustParseAddr(public)); err != nil || !got.IsValid() {
			t.Fatal(public, got, err)
		}
	}
}

// openSocket makes a UDP socket that is never bound to a port, so the firewall has nothing to ask.
func openSocket(t *testing.T, family, only6 int) syscall.Handle {
	socket, err := syscall.Socket(family, syscall.SOCK_DGRAM, syscall.IPPROTO_UDP)
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { _ = syscall.Closesocket(socket) })
	if family == syscall.AF_INET6 {
		if err := syscall.SetsockoptInt(socket, syscall.IPPROTO_IPV6, ipv6V6Only, only6); err != nil {
			t.Fatal(err)
		}
	}
	return socket
}

func TestSocketsCarryTheAdapter(t *testing.T) {
	index, address := upAdapter(t)
	u := from(map[string]string{"UAC_BIND_INDEX": strconv.Itoa(index), "UAC_BIND_IP4": address, "UAC_BIND_IP6": "2001:db8::7"})
	// Windows takes the IPv4 index in network order and gives it back in host order.
	carries := func(name string, socket syscall.Handle, level int) {
		t.Helper()
		if got, err := syscall.GetsockoptInt(socket, level, ipUnicastIf); err != nil || got != index {
			t.Fatal(name, "carries", got, err, "instead of", index)
		}
	}
	only4 := openSocket(t, syscall.AF_INET, 0)
	only6 := openSocket(t, syscall.AF_INET6, 1)
	both := openSocket(t, syscall.AF_INET6, 0)
	for _, socket := range []syscall.Handle{only4, only6, both} {
		if err := u.bindSocket(uintptr(socket)); err != nil {
			t.Fatal(err)
		}
	}
	carries("IPv4 socket", only4, syscall.IPPROTO_IP)
	carries("IPv6 socket", only6, syscall.IPPROTO_IPV6)
	carries("socket for both, IPv6", both, syscall.IPPROTO_IPV6)
	carries("socket for both, IPv4", both, syscall.IPPROTO_IP)
}

func TestSocketOfAMissingFamilyIsRefused(t *testing.T) {
	index, address := upAdapter(t)
	with4 := from(map[string]string{"UAC_BIND_INDEX": strconv.Itoa(index), "UAC_BIND_IP4": address})
	if with4.bindSocket(uintptr(openSocket(t, syscall.AF_INET6, 1))) == nil {
		t.Fatal("bound an IPv6 socket without IPv6")
	}
	with6 := from(map[string]string{"UAC_BIND_INDEX": strconv.Itoa(index), "UAC_BIND_IP6": "2001:db8::7"})
	if with6.bindSocket(uintptr(openSocket(t, syscall.AF_INET, 0))) == nil {
		t.Fatal("bound an IPv4 socket without IPv4")
	}
}
func TestLoopbackStillConnectsWhenBound(t *testing.T) {
	listener, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer listener.Close()
	for _, index := range []string{"none", "12"} {
		u := from(map[string]string{"UAC_BIND_INDEX": index, "UAC_BIND_IP4": "192.0.2.7"})
		conn, err := u.dialContext(context.Background(), "tcp", listener.Addr().String())
		if err != nil {
			t.Fatal(index, err)
		}
		conn.Close()
	}
}

func TestNoServerMeansNoAnswer(t *testing.T) {
	u := from(map[string]string{"UAC_BIND_INDEX": "12", "UAC_BIND_IP4": "192.0.2.7"})
	ctx, cancel := context.WithTimeout(context.Background(), 3*time.Second)
	defer cancel()
	u.public = nil
	if found, err := u.resolver().LookupHost(ctx, "example.com"); err == nil {
		t.Fatal(found)
	}
}

// fakeDNS answers over UDP and TCP on 127.0.0.1. No records and code -1 mean silence.
type fakeDNS struct {
	address netip.AddrPort
	asked   atomic.Int32
}

type fakeAnswer struct {
	code     int
	wait     time.Duration
	lifetime byte
	records  []string
}

func startDNS(t *testing.T, answer func(kind uint16) fakeAnswer) *fakeDNS {
	t.Helper()
	packets, err := net.ListenPacket("udp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	streams, err := net.Listen("tcp", packets.LocalAddr().String())
	if err != nil {
		t.Skip("the port is taken for TCP: ", err)
	}
	t.Cleanup(func() { packets.Close(); streams.Close() })
	server := &fakeDNS{address: netip.MustParseAddrPort(packets.LocalAddr().String())}
	reply := func(question []byte) []byte {
		server.asked.Add(1)
		_, kind, ok := dnsQuestion(question)
		if !ok {
			return nil
		}
		given := answer(kind)
		time.Sleep(given.wait)
		if given.code < 0 {
			return nil
		}
		out := append([]byte{}, question[:dnsNameEnd(question, 12)+4]...)
		out[2], out[3] = 0x81, 0x80|byte(given.code)
		out[7], out[11] = byte(len(given.records)), 0
		for _, record := range given.records {
			data := netip.MustParseAddr(record).AsSlice()
			out = append(out, 0xc0, 12, 0, byte(kind), 0, 1, 0, 0, 0, given.lifetime, 0, byte(len(data)))
			out = append(out, data...)
		}
		return out
	}
	go func() {
		for {
			buffer := make([]byte, 512)
			n, client, err := packets.ReadFrom(buffer)
			if err != nil {
				return
			}
			go func() {
				if out := reply(buffer[:n]); out != nil {
					_, _ = packets.WriteTo(out, client)
				}
			}()
		}
	}()
	go func() {
		for {
			conn, err := streams.Accept()
			if err != nil {
				return
			}
			go func() {
				defer conn.Close()
				var length [2]byte
				if _, err := io.ReadFull(conn, length[:]); err != nil {
					return
				}
				question := make([]byte, int(length[0])<<8|int(length[1]))
				if _, err := io.ReadFull(conn, question); err != nil {
					return
				}
				if out := reply(question); out != nil {
					_, _ = conn.Write(withLength(out))
				}
			}()
		}
	}()
	return server
}

func always(code int, records ...string) func(uint16) fakeAnswer {
	return func(kind uint16) fakeAnswer {
		given := fakeAnswer{code: code, lifetime: 60}
		for _, record := range records {
			if netip.MustParseAddr(record).Is4() == (kind == dnsA) {
				given.records = append(given.records, record)
			}
		}
		return given
	}
}

func asks(own, public []*fakeDNS) *underlay {
	u := from(map[string]string{"UAC_BIND_INDEX": "12", "UAC_BIND_IP4": "192.0.2.7"})
	u.public = nil
	for _, server := range own {
		u.servers = append(u.servers, server.address)
	}
	for _, server := range public {
		u.public = append(u.public, server.address)
	}
	return u
}

func look(t *testing.T, u *underlay, name string) ([]string, time.Duration) {
	t.Helper()
	ctx, cancel := context.WithTimeout(context.Background(), 8*time.Second)
	defer cancel()
	began := time.Now()
	found, err := u.resolver().LookupHost(ctx, name)
	if err != nil {
		t.Log(name, err)
	}
	return found, time.Since(began)
}

func TestTheAdaptersServerAnswersAloneOnAGoodLine(t *testing.T) {
	own := startDNS(t, always(0, "203.0.113.9", "2606:4700::9"))
	public := startDNS(t, always(0, "203.0.113.1"))
	found, _ := look(t, asks([]*fakeDNS{own}, []*fakeDNS{public}), "good.example.com")
	if !slices.Equal(found, []string{"203.0.113.9", "2606:4700::9"}) || public.asked.Load() != 0 {
		t.Fatal(found, public.asked.Load())
	}
}

// A name without an IPv6 address is ordinary and must not cost a second question.
func TestAMissingIPv6AddressIsNotDoubted(t *testing.T) {
	own := startDNS(t, always(0, "203.0.113.9"))
	public := startDNS(t, always(0, "203.0.113.1"))
	found, _ := look(t, asks([]*fakeDNS{own}, []*fakeDNS{public}), "four.example.com")
	if !slices.Equal(found, []string{"203.0.113.9"}) || public.asked.Load() != 0 {
		t.Fatal(found, public.asked.Load())
	}
}

func TestAFalseAnswerIsReplacedByAPublicServersAnswer(t *testing.T) {
	for _, lie := range []string{"10.10.34.35", "127.0.0.1", "0.0.0.0", "100.64.1.1", "198.18.0.9"} {
		own := startDNS(t, always(0, lie, "2001:4188:2:600:10:10:34:35"))
		lying := startDNS(t, always(0, lie, "::1"))
		honest := startDNS(t, always(0, "203.0.113.1", "2606:4700::1"))
		u := asks([]*fakeDNS{own}, []*fakeDNS{lying, honest})
		found, _ := look(t, u, "filtered.example.com")
		if !slices.Equal(found, []string{"203.0.113.1", "2606:4700::1"}) {
			t.Fatal(lie, found)
		}
		// The second question comes from the memory.
		before := honest.asked.Load() + own.asked.Load()
		if found, _ = look(t, u, "Filtered.example.com"); len(found) != 2 || honest.asked.Load()+own.asked.Load() != before {
			t.Fatal(found, "asked again")
		}
	}
}

func TestAMissingAnswerIsLookedForAtPublicServers(t *testing.T) {
	honest := startDNS(t, always(0, "203.0.113.1"))
	for name, own := range map[string][]*fakeDNS{
		"none":    nil,
		"nxname":  {startDNS(t, always(3))},
		"empty":   {startDNS(t, always(0))},
		"problem": {startDNS(t, always(2))},
		"silent":  {startDNS(t, always(-1))},
	} {
		found, took := look(t, asks(own, []*fakeDNS{honest}), name+".example.com")
		if !slices.Equal(found, []string{"203.0.113.1"}) || took > 2500*time.Millisecond {
			t.Fatal(name, found, took)
		}
	}
}

// Slower than the head start: the first question goes on and still wins against public servers that are blocked.
func TestASlowAnswerIsStillTaken(t *testing.T) {
	own := startDNS(t, func(kind uint16) fakeAnswer {
		given := always(0, "203.0.113.9")(kind)
		given.wait = 2200 * time.Millisecond
		return given
	})
	found, _ := look(t, asks([]*fakeDNS{own}, []*fakeDNS{startDNS(t, always(-1))}), "slow.example.com")
	if !slices.Equal(found, []string{"203.0.113.9"}) {
		t.Fatal(found)
	}
}

func TestACompanyNameKeepsItsPrivateAddress(t *testing.T) {
	own := startDNS(t, always(0, "10.1.2.3"))
	public := startDNS(t, always(3))
	if found, _ := look(t, asks([]*fakeDNS{own}, []*fakeDNS{public}), "files.example.com"); !slices.Equal(found, []string{"10.1.2.3"}) {
		t.Fatal(found)
	}
	before := public.asked.Load()
	if found, _ := look(t, asks([]*fakeDNS{own}, []*fakeDNS{public}), "printer.lan"); !slices.Equal(found, []string{"10.1.2.3"}) || public.asked.Load() != before {
		t.Fatal(found, "a name of the home network was sent out")
	}
}

func TestABrokenReplyIsNotReadPastItsEnd(t *testing.T) {
	question := []byte{1, 2, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0, 1, 'a', 2, 'b', 'c', 0, 0, 1, 0, 1}
	reply := append(append([]byte{}, question...), 0xc0, 12, 0, 1, 0, 1, 0, 0, 0, 60, 0, 4, 203, 0, 113, 9)
	reply[2], reply[7] = 0x81, 1
	if facts, err := readReply(question, reply); err != nil || facts.real != 1 || facts.lifetime != 60 {
		t.Fatal(facts, err)
	}
	for cut := range reply {
		if _, err := readReply(question, reply[:cut]); err == nil {
			t.Fatal("accepted", cut, "bytes")
		}
	}
}

// Asks the real line: UAC_NAMES_LIVE="index|ip4|dns,dns|name name name".
func TestLiveNames(t *testing.T) {
	part := strings.Split(os.Getenv("UAC_NAMES_LIVE"), "|")
	if len(part) != 4 {
		t.Skip("not asked for")
	}
	u := from(map[string]string{"UAC_BIND_INDEX": part[0], "UAC_BIND_IP4": part[1], "UAC_BIND_DNS": part[2]})
	for _, name := range strings.Fields(part[3]) {
		found, took := look(t, u, name)
		good := len(found) > 0
		for _, address := range found {
			good = good && isPublicAddress(netip.MustParseAddr(address))
		}
		t.Log(name, found, took.Milliseconds(), "ms")
		if !good {
			t.Error(name, "has no true address")
		}
	}
}
