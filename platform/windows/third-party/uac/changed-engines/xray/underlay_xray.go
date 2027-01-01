//go:build windows

package main

import (
	"context"
	"errors"
	gonet "net"
	"net/netip"
	"time"

	"github.com/xtls/xray-core/common/net"
	"github.com/xtls/xray-core/transport/internet"
)

const underlayDialLimit = 16 * time.Second

func init() {
	if bound != nil {
		internet.UseAlternativeSystemDialer(&underlayDialer{underlay: bound, inner: &internet.DefaultSystemDialer{}})
	}
}

type underlayDialer struct {
	underlay *underlay
	inner    internet.SystemDialer
}

func (d *underlayDialer) DestIpAddress() net.IP { return nil }

func (d *underlayDialer) Dial(ctx context.Context, _ net.Address, destination net.Destination, sockopt *internet.SocketConfig) (net.Conn, error) {
	ctx, cancel := context.WithTimeout(ctx, underlayDialLimit)
	defer cancel()
	addresses, err := d.addresses(ctx, destination.Address)
	if err != nil {
		return nil, err
	}
	lastErr := errors.New("no address for " + destination.Address.String())
	for i, address := range addresses {
		conn, err := d.dialOne(ctx, len(addresses)-i, address, destination, sockopt)
		if err == nil {
			return conn, nil
		}
		lastErr = err
	}
	return nil, lastErr
}

func (d *underlayDialer) addresses(ctx context.Context, address net.Address) ([]netip.Addr, error) {
	if !address.Family().IsDomain() {
		ip, ok := netip.AddrFromSlice(address.IP())
		if !ok {
			return nil, errors.New("unreadable address " + address.String())
		}
		return []netip.Addr{ip.Unmap()}, nil
	}
	found, err := gonet.DefaultResolver.LookupNetIP(ctx, "ip", address.Domain())
	if err != nil {
		return nil, err
	}
	var first, second []netip.Addr
	for _, ip := range found {
		if ip = ip.Unmap(); ip.Is4() {
			first = append(first, ip)
		} else {
			second = append(second, ip)
		}
	}
	return append(first, second...), nil
}

func (d *underlayDialer) dialOne(ctx context.Context, left int, address netip.Addr, destination net.Destination, sockopt *internet.SocketConfig) (net.Conn, error) {
	source, err := d.underlay.source(address)
	if err != nil {
		return nil, err
	}
	if deadline, ok := ctx.Deadline(); ok && left > 1 {
		var cancel context.CancelFunc
		ctx, cancel = context.WithTimeout(ctx, time.Until(deadline)/time.Duration(left))
		defer cancel()
	}
	destination.Address = net.IPAddress(address.AsSlice())
	if source.IsValid() {
		return d.inner.Dial(ctx, net.IPAddress(source.AsSlice()), destination, sockopt)
	}
	conn, err := d.inner.Dial(ctx, nil, destination, sockopt)
	if err != nil {
		return nil, err
	}
	if packets, ok := conn.(*internet.PacketConnWrapper); ok {
		packets.PacketConn = localPackets{packets.PacketConn}
	}
	return conn, nil
}

type localPackets struct{ net.PacketConn }

func (c localPackets) WriteTo(content []byte, destination net.Addr) (int, error) {
	if address, ok := destination.(*net.UDPAddr); ok && isLocal(address.AddrPort().Addr()) {
		return c.PacketConn.WriteTo(content, destination)
	}
	return 0, errors.New("socket for local destinations only")
}
