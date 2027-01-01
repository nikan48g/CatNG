//go:build windows

package main

import (
	"context"
	"errors"
	"fmt"
	"io"
	"math/bits"
	"net"
	"net/netip"
	"os"
	"strconv"
	"strings"
	"sync"
	"syscall"
	"time"
	"unsafe"
)

const ipUnicastIf = 31

const (
	ipv6V6Only       = 27
	soProtocolInfo   = 0x2005
	protocolInfoSize = 628
	familyOffset     = 76
)

var errNoAdapter = errors.New("tunnel mode without a network adapter: connection refused")

type underlay struct {
	index   uint32
	ip4     netip.Addr
	ip6     netip.Addr
	servers []netip.AddrPort
	public  []netip.AddrPort

	memoryLock sync.Mutex
	memory     map[string]dnsMemory
	dialServer func(ctx context.Context, network string, server netip.AddrPort) (net.Conn, error)
}

var bound = underlayFrom(os.LookupEnv)

func init() {
	if bound != nil {
		net.DefaultResolver = bound.resolver()
	}
}

func underlayFrom(lookup func(string) (string, bool)) *underlay {
	text, ok := lookup("UAC_BIND_INDEX")
	if !ok {
		return nil
	}
	u := &underlay{}
	u.dialServer = u.connectServer
	index, err := strconv.ParseUint(text, 10, 32)
	if err != nil || index == 0 {
		return u
	}
	u.index = uint32(index)
	address := func(name string) netip.Addr {
		value, _ := lookup(name)
		parsed, _ := netip.ParseAddr(strings.TrimSpace(value))
		return parsed.Unmap()
	}
	if a := address("UAC_BIND_IP4"); a.Is4() {
		u.ip4 = a
	}
	if a := address("UAC_BIND_IP6"); a.Is6() {
		u.ip6 = a
	}
	list, _ := lookup("UAC_BIND_DNS")
	for _, entry := range strings.Split(list, ",") {
		server, err := netip.ParseAddr(strings.TrimSpace(entry))
		if err != nil {
			continue
		}
		server = server.Unmap()
		if server.IsLoopback() || (server.Is4() && u.ip4.IsValid()) || (server.Is6() && u.ip6.IsValid()) {
			u.servers = append(u.servers, netip.AddrPortFrom(server, 53))
		}
	}
	names := []string{"8.8.8.8:53", "1.1.1.1:53", "9.9.9.9:53"}
	if !u.ip4.IsValid() {
		names = []string{"[2001:4860:4860::8888]:53", "[2606:4700:4700::1111]:53", "[2620:fe::fe]:53"}
	}
	for _, name := range names {
		u.public = append(u.public, netip.MustParseAddrPort(name))
	}
	return u
}

func isLocal(address netip.Addr) bool {
	address = address.Unmap()
	return address.IsLoopback() || address.IsPrivate() || address.IsLinkLocalUnicast() || address.IsUnspecified()
}

func (u *underlay) source(destination netip.Addr) (netip.Addr, error) {
	if isLocal(destination) {
		return netip.Addr{}, nil
	}
	if u.index == 0 {
		return netip.Addr{}, errNoAdapter
	}
	own := u.ip4
	if destination.Unmap().Is6() {
		own = u.ip6
	}
	if !own.IsValid() {
		return netip.Addr{}, fmt.Errorf("the network adapter has no address to reach %s", destination)
	}
	return own, nil
}

func (u *underlay) bindSocket(fd uintptr) error {
	if u.index == 0 {
		return errNoAdapter
	}
	socket := syscall.Handle(fd)
	var info [protocolInfoSize]byte
	size := int32(len(info))
	if err := syscall.Getsockopt(socket, syscall.SOL_SOCKET, soProtocolInfo, &info[0], &size); err != nil {
		return os.NewSyscallError("getsockopt SO_PROTOCOL_INFO", err)
	}
	family := *(*int32)(unsafe.Pointer(&info[familyOffset]))

	bind4 := func() error {
		return os.NewSyscallError("setsockopt IP_UNICAST_IF",
			syscall.SetsockoptInt(socket, syscall.IPPROTO_IP, ipUnicastIf, int(int32(swap(u.index)))))
	}
	switch family {
	case syscall.AF_INET:
		if !u.ip4.IsValid() {
			return errors.New("the network adapter has no IPv4 address")
		}
		return bind4()
	case syscall.AF_INET6:
		only6, err := syscall.GetsockoptInt(socket, syscall.IPPROTO_IPV6, ipv6V6Only)
		if err != nil {
			return os.NewSyscallError("getsockopt IPV6_V6ONLY", err)
		}
		if only6&0xff != 0 && !u.ip6.IsValid() {
			return errors.New("the network adapter has no IPv6 address")
		}
		if err := syscall.SetsockoptInt(socket, syscall.IPPROTO_IPV6, ipUnicastIf, int(u.index)); err != nil {
			return os.NewSyscallError("setsockopt IPV6_UNICAST_IF", err)
		}
		if only6&0xff != 0 {
			return nil
		}
		return bind4()
	}
	return fmt.Errorf("socket of address family %d", family)
}

func swap(index uint32) uint32 { return bits.ReverseBytes32(index) }

func (u *underlay) control(_, _ string, c syscall.RawConn) error {
	var bindErr error
	if err := c.Control(func(fd uintptr) { bindErr = u.bindSocket(fd) }); err != nil {
		return err
	}
	return bindErr
}

func (u *underlay) dialContext(ctx context.Context, network, address string) (net.Conn, error) {
	dialer := &net.Dialer{Control: func(network, resolved string, c syscall.RawConn) error {
		destination, err := netip.ParseAddrPort(resolved)
		if err != nil {
			return err
		}
		if isLocal(destination.Addr()) {
			return nil
		}
		return u.control(network, resolved, c)
	}}
	return dialer.DialContext(ctx, network, address)
}

func (u *underlay) connectServer(ctx context.Context, network string, server netip.AddrPort) (net.Conn, error) {
	dialer := &net.Dialer{}
	if !server.Addr().IsLoopback() {
		dialer.Control = u.control
	}
	return dialer.DialContext(ctx, network, server.String())
}

func (u *underlay) resolver() *net.Resolver {
	return &net.Resolver{
		PreferGo: true,
		Dial: func(ctx context.Context, _, _ string) (net.Conn, error) {
			if u.index == 0 {
				return nil, errNoAdapter
			}
			return &dnsConn{ctx: ctx, underlay: u}, nil
		},
	}
}

type dnsConn struct {
	net.Conn
	ctx      context.Context
	underlay *underlay
	question []byte
	reply    []byte
}

func (c *dnsConn) SetDeadline(time.Time) error { return nil }
func (c *dnsConn) Close() error                { return nil }

func (c *dnsConn) Write(data []byte) (int, error) {
	c.question = append(c.question, data...)
	return len(data), nil
}

func (c *dnsConn) Read(data []byte) (int, error) {
	if c.reply == nil {
		if len(c.question) < 2 {
			return 0, io.ErrUnexpectedEOF
		}
		reply, err := c.underlay.answer(c.ctx, c.question[2:])
		if err != nil {
			return 0, err
		}
		c.reply = withLength(reply)
	}
	if len(c.reply) == 0 {
		return 0, io.EOF
	}
	n := copy(data, c.reply)
	c.reply = c.reply[n:]
	return n, nil
}

func withLength(message []byte) []byte {
	return append([]byte{byte(len(message) >> 8), byte(len(message))}, message...)
}

const (
	dnsA    = 1
	dnsAAAA = 28

	dnsHeadStart = 1500 * time.Millisecond
	dnsLimit = 4800 * time.Millisecond

	dnsShortestMemory = time.Minute
	dnsLongestMemory  = 24 * time.Hour
	dnsMemorySize     = 500
)

type dnsMemory struct {
	reply []byte
	until time.Time
}

type dnsResult struct {
	reply []byte
	facts dnsFacts
	err   error
}

func (u *underlay) answer(ctx context.Context, question []byte) ([]byte, error) {
	name, kind, ok := dnsQuestion(question)
	if !ok {
		return nil, errors.New("unreadable DNS question")
	}
	key := fmt.Sprint(kind, " ", name)
	if reply := u.remembered(key, question); reply != nil {
		return reply, nil
	}
	ctx, cancel := context.WithTimeout(ctx, dnsLimit)
	defer cancel()
	checked := (kind == dnsA || kind == dnsAAAA) && isPublicName(name)
	own := u.askAll(ctx, "udp", u.servers, question, func(dnsFacts) bool { return true })
	headStart := time.NewTimer(dnsHeadStart)
	defer headStart.Stop()
	var public <-chan dnsResult
	var kept *dnsResult
	asked, failed := false, false
	askPublic := func() {
		if checked && !asked {
			asked = true
			public = u.askAll(ctx, "tcp", u.public, question, func(facts dnsFacts) bool { return facts.good(kind) })
		}
	}
	for kept == nil || !failed {
		select {
		case result := <-own:
			own = nil
			if !checked || (result.err == nil && result.facts.good(kind)) {
				return result.reply, result.err
			}
			kept = &result
			askPublic()
		case <-headStart.C:
			askPublic()
		case result := <-public:
			public = nil
			if result.err == nil {
				u.remember(key, result)
				return result.reply, nil
			}
			failed = true
		}
	}
	return kept.reply, kept.err
}

func (u *underlay) remembered(key string, question []byte) []byte {
	u.memoryLock.Lock()
	defer u.memoryLock.Unlock()
	known, ok := u.memory[key]
	if !ok || time.Now().After(known.until) {
		return nil
	}
	return append(append([]byte{}, question[:2]...), known.reply[2:]...)
}

func (u *underlay) remember(key string, result dnsResult) {
	lifetime := min(max(time.Duration(result.facts.lifetime)*time.Second, dnsShortestMemory), dnsLongestMemory)
	u.memoryLock.Lock()
	defer u.memoryLock.Unlock()
	if u.memory == nil || len(u.memory) >= dnsMemorySize {
		u.memory = map[string]dnsMemory{}
	}
	u.memory[key] = dnsMemory{reply: result.reply, until: time.Now().Add(lifetime)}
}

func (u *underlay) askAll(ctx context.Context, network string, servers []netip.AddrPort, question []byte, accept func(dnsFacts) bool) <-chan dnsResult {
	results := make(chan dnsResult, len(servers))
	for _, server := range servers {
		go func() { results <- u.askOne(ctx, network, server, question) }()
	}
	first := make(chan dnsResult, 1)
	go func() {
		failure := errors.New("the network adapter has no DNS server")
		for range servers {
			result := <-results
			if result.err == nil && accept(result.facts) {
				first <- result
				return
			}
			if failure = result.err; failure == nil {
				failure = errors.New("no usable DNS answer")
			}
		}
		first <- dnsResult{err: failure}
	}()
	return first
}

func (u *underlay) askOne(ctx context.Context, network string, server netip.AddrPort, question []byte) dnsResult {
	conn, err := u.dialServer(ctx, network, server)
	if err != nil {
		return dnsResult{err: err}
	}
	defer conn.Close()
	defer context.AfterFunc(ctx, func() { conn.Close() })()

	if network == "tcp" {
		var length [2]byte
		if _, err = conn.Write(withLength(question)); err == nil {
			_, err = io.ReadFull(conn, length[:])
		}
		if err != nil {
			return dnsResult{err: err}
		}
		reply := make([]byte, int(length[0])<<8|int(length[1]))
		if _, err = io.ReadFull(conn, reply); err != nil {
			return dnsResult{err: err}
		}
		facts, err := readReply(question, reply)
		return dnsResult{reply, facts, err}
	}

	buffer := make([]byte, 4096)
	for _, wait := range []time.Duration{time.Second, 1500 * time.Millisecond, dnsLimit} {
		if _, err = conn.Write(question); err != nil {
			return dnsResult{err: err}
		}
		_ = conn.SetReadDeadline(time.Now().Add(wait))
		for {
			n, err := conn.Read(buffer)
			if errors.Is(err, os.ErrDeadlineExceeded) {
				break
			}
			if err != nil {
				return dnsResult{err: err}
			}
			reply := append([]byte{}, buffer[:n]...)
			facts, err := readReply(question, reply)
			if err == errOtherReply {
				continue
			}
			if err == nil && facts.cut {
				return u.askOne(ctx, "tcp", server, question)
			}
			return dnsResult{reply, facts, err}
		}
	}
	return dnsResult{err: context.DeadlineExceeded}
}

type dnsFacts struct {
	exists     bool
	cut        bool
	real, fake int
	lifetime   uint32
}

func (f dnsFacts) good(kind uint16) bool {
	return f.exists && f.fake == 0 && (f.real > 0 || kind == dnsAAAA)
}

var errOtherReply = errors.New("not the answer to this question")

func readReply(question, reply []byte) (facts dnsFacts, err error) {
	name, kind, _ := dnsQuestion(question)
	gotName, gotKind, ok := dnsQuestion(reply)
	if !ok || gotName != name || gotKind != kind || reply[0] != question[0] || reply[1] != question[1] || reply[2]&0x80 == 0 {
		return facts, errOtherReply
	}
	if code := reply[3] & 15; code != 0 && code != 3 {
		return facts, fmt.Errorf("the DNS server answered with code %d", code)
	}
	facts.exists = reply[3]&15 == 0
	facts.cut = reply[2]&2 != 0
	facts.lifetime = ^uint32(0)
	broken := errors.New("broken DNS answer")
	at := dnsNameEnd(reply, 12) + 4
	for count := int(reply[6])<<8 | int(reply[7]); count > 0 && !facts.cut; count-- {
		if at = dnsNameEnd(reply, at); at < 0 || at+10 > len(reply) {
			return facts, broken
		}
		head := reply[at : at+10]
		at += 10
		end := at + int(head[8])<<8 + int(head[9])
		if end > len(reply) {
			return facts, broken
		}
		facts.lifetime = min(facts.lifetime, uint32(head[4])<<24|uint32(head[5])<<16|uint32(head[6])<<8|uint32(head[7]))
		if address, ok := netip.AddrFromSlice(reply[at:end]); ok && uint16(head[0])<<8|uint16(head[1]) == kind {
			if isPublicAddress(address) {
				facts.real++
			} else {
				facts.fake++
			}
		}
		at = end
	}
	return facts, nil
}

func dnsQuestion(message []byte) (name string, kind uint16, ok bool) {
	if len(message) < 12 || message[4] != 0 || message[5] != 1 {
		return "", 0, false
	}
	end := dnsNameEnd(message, 12)
	if end < 0 || end+4 > len(message) {
		return "", 0, false
	}
	var labels []string
	for at := 12; message[at] != 0; at += int(message[at]) + 1 {
		if message[at] > 63 {
			return "", 0, false
		}
		labels = append(labels, string(message[at+1:at+1+int(message[at])]))
	}
	return strings.ToLower(strings.Join(labels, ".")), uint16(message[end])<<8 | uint16(message[end+1]), true
}

func dnsNameEnd(message []byte, at int) int {
	for at >= 0 && at < len(message) {
		length := int(message[at])
		switch {
		case length == 0:
			return at + 1
		case length >= 0xc0:
			return at + 2
		}
		at += length + 1
	}
	return -1
}

func isPublicName(name string) bool {
	for _, ending := range []string{"local", "localhost", "lan", "internal", "home.arpa"} {
		if strings.HasSuffix(name, "."+ending) {
			return false
		}
	}
	return strings.Contains(name, ".")
}

var notPublic = []netip.Prefix{
	netip.MustParsePrefix("0.0.0.0/8"), netip.MustParsePrefix("10.0.0.0/8"), netip.MustParsePrefix("100.64.0.0/10"),
	netip.MustParsePrefix("127.0.0.0/8"), netip.MustParsePrefix("169.254.0.0/16"), netip.MustParsePrefix("172.16.0.0/12"),
	netip.MustParsePrefix("192.168.0.0/16"), netip.MustParsePrefix("198.18.0.0/15"), netip.MustParsePrefix("224.0.0.0/3"),
}

var publicIPv6 = []netip.Prefix{netip.MustParsePrefix("2000::/3"), netip.MustParsePrefix("64:ff9b::/96")}

var filterIPv6 = netip.MustParsePrefix("2001:4188:2:600::/64")

func isPublicAddress(address netip.Addr) bool {
	address = address.Unmap()
	within := func(list []netip.Prefix) bool {
		for _, prefix := range list {
			if prefix.Contains(address) {
				return true
			}
		}
		return false
	}
	if address.Is4() {
		return !within(notPublic)
	}
	return within(publicIPv6) && !filterIPv6.Contains(address)
}

func underlayDialTimeout(network, address string, timeout time.Duration) (net.Conn, error) {
	if bound == nil {
		return net.DialTimeout(network, address, timeout)
	}
	ctx, cancel := context.WithTimeout(context.Background(), timeout)
	defer cancel()
	return bound.dialContext(ctx, network, address)
}
