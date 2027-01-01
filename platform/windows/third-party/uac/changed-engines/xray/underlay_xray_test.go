//go:build windows

// Run by build.ps1 inside Xray's main package. Nothing leaves this PC.

package main

import (
	"context"
	gonet "net"
	"testing"

	"github.com/xtls/xray-core/common/net"
	"github.com/xtls/xray-core/transport/internet"
)

type dialed struct{ source, destination string }

type recorder struct {
	calls []dialed
	fail  map[string]bool
}

func (r *recorder) DestIpAddress() net.IP { return nil }

func (r *recorder) Dial(_ context.Context, source net.Address, destination net.Destination, _ *internet.SocketConfig) (net.Conn, error) {
	text := ""
	if source != nil {
		text = source.String()
	}
	r.calls = append(r.calls, dialed{text, destination.Address.String()})
	if r.fail[destination.Address.String()] {
		return nil, gonet.ErrClosed
	}
	if destination.Network == net.Network_UDP {
		socket, err := gonet.ListenPacket("udp", "127.0.0.1:0")
		if err != nil {
			return nil, err
		}
		return &internet.PacketConnWrapper{PacketConn: socket, Dest: &net.UDPAddr{IP: destination.Address.IP(), Port: int(destination.Port)}}, nil
	}
	near, _ := gonet.Pipe()
	return near, nil
}

func dialerFor(index string, inner internet.SystemDialer) *underlayDialer {
	values := map[string]string{"UAC_BIND_INDEX": index, "UAC_BIND_IP4": "192.0.2.7"}
	return &underlayDialer{inner: inner, underlay: underlayFrom(func(name string) (string, bool) {
		value, ok := values[name]
		return value, ok
	})}
}

func TestOrdinaryStartKeepsXraysDialer(t *testing.T) {
	if bound != nil {
		t.Fatal("bound without the variables")
	}
}

func TestInternetStartsAtTheAdapter(t *testing.T) {
	inner := &recorder{}
	// The source of the configuration would lead elsewhere.
	conn, err := dialerFor("12", inner).Dial(context.Background(), net.ParseAddress("198.51.100.1"), net.TCPDestination(net.ParseAddress("1.1.1.1"), 443), nil)
	if err != nil {
		t.Fatal(err)
	}
	conn.Close()
	if len(inner.calls) != 1 || inner.calls[0] != (dialed{"192.0.2.7", "1.1.1.1"}) {
		t.Fatal(inner.calls)
	}
}

func TestLocalDestinationsStayUnbound(t *testing.T) {
	inner := &recorder{}
	for _, index := range []string{"12", "none"} {
		conn, err := dialerFor(index, inner).Dial(context.Background(), nil, net.TCPDestination(net.ParseAddress("127.0.0.1"), 9), nil)
		if err != nil {
			t.Fatal(err)
		}
		conn.Close()
	}
	for _, call := range inner.calls {
		if call != (dialed{"", "127.0.0.1"}) {
			t.Fatal(inner.calls)
		}
	}
}

func TestUnreachableDestinationsNeverGetASocket(t *testing.T) {
	inner := &recorder{}
	if _, err := dialerFor("12", inner).Dial(context.Background(), nil, net.TCPDestination(net.ParseAddress("2606:4700::1111"), 443), nil); err == nil {
		t.Fatal("IPv6 without IPv6")
	}
	if _, err := dialerFor("none", inner).Dial(context.Background(), nil, net.UDPDestination(net.ParseAddress("1.1.1.1"), 443), nil); err == nil {
		t.Fatal("no adapter")
	}
	if len(inner.calls) != 0 {
		t.Fatal(inner.calls)
	}
}

func TestUnboundUdpSocketCannotTurnToTheInternet(t *testing.T) {
	conn, err := dialerFor("12", &recorder{}).Dial(context.Background(), nil, net.UDPDestination(net.ParseAddress("127.0.0.1"), 9), nil)
	if err != nil {
		t.Fatal(err)
	}
	defer conn.Close()
	packets := conn.(*internet.PacketConnWrapper)
	if _, err := packets.WriteTo([]byte("x"), &net.UDPAddr{IP: net.IP{1, 1, 1, 1}, Port: 53}); err == nil {
		t.Fatal("sent to the internet")
	}
	if _, err := packets.Write([]byte("x")); err != nil {
		t.Fatal(err)
	}
}

func TestNameWithSeveralAddressesTriesTheNext(t *testing.T) {
	inner := &recorder{fail: map[string]bool{"127.0.0.1": true}}
	// Go answers this name from its own table or the hosts file, without a question to a server.
	_, _ = dialerFor("12", inner).Dial(context.Background(), nil, net.TCPDestination(net.DomainAddress("localhost"), 9), nil)
	if len(inner.calls) == 0 {
		t.Skip("localhost has no address here")
	}
	for _, call := range inner.calls {
		if call.destination == "localhost" {
			t.Fatal("the name itself reached the dialer")
		}
	}
}
