package main

import (
	"net"
	"net/netip"
	"strings"
	"sync"
	"time"
	"unsafe"

	"github.com/Psiphon-Labs/psiphon-tunnel-core/MobileLibrary/psi"
	"github.com/Psiphon-Labs/psiphon-tunnel-core/psiphon/common/networkid"
	"golang.org/x/sys/windows"
)

const networkPollInterval = 2 * time.Second

type provider struct {
	out     *output
	exiting *once

	waitingMutex sync.Mutex
	waiting      bool
}

func (p *provider) Notice(noticeJSON string) {
	p.out.line(noticeJSON)
	if strings.Contains(noticeJSON, `"noticeType":"Exiting"`) {
		p.exiting.signal()
	}
}

func (p *provider) HasNetworkConnectivity() int {
	online := localAddress() != ""
	p.waitingMutex.Lock()
	changed := p.waiting == online
	p.waiting = !online
	p.waitingMutex.Unlock()
	if changed && online {
		p.out.line("@online")
	} else if changed {
		p.out.line("@waiting")
	}
	if online {
		return 1
	}
	return 0
}

func (p *provider) GetNetworkID() string {
	adapter := ""
	if bound != nil {
		found, err := net.InterfaceByIndex(int(bound.index))
		if err != nil {
			return "UNKNOWN"
		}
		adapter = found.Name
	}
	id, err := networkid.Get(adapter)
	if err != nil {
		return "UNKNOWN"
	}
	return id
}

func (p *provider) IPv6Synthesize(IPv4Addr string) string { return IPv4Addr }

func (p *provider) HasIPv6Route() int {
	if bound != nil && bound.ip6.IsValid() {
		return 1
	}
	return 0
}

func (p *provider) BindToDevice(fileDescriptor int) (string, error) {
	return "adapter", bound.bindSocket(uintptr(fileDescriptor))
}

func (p *provider) OnAccessToken(_ string) {} // EnableDSLAccessTokenRegistration is not used

func (p *provider) GetDNSServersAsString() string {
	if bound == nil {
		return strings.Join(dnsServers(localAddress()), ",")
	}
	var servers []string
	for _, server := range bound.servers {
		if !server.Addr().IsLoopback() {
			servers = append(servers, server.Addr().String())
		}
	}
	return strings.Join(servers, ",")
}

func (p *provider) watchNetwork(done <-chan struct{}) {
	current := localAddress()
	previous := current
	ticker := time.NewTicker(networkPollInterval)
	defer ticker.Stop()
	for {
		select {
		case <-done:
			return
		case <-ticker.C:
		}
		address := localAddress()
		if address == previous && address != current {
			current = address
			if address == "" {
				p.out.line("@info NetworkMonitor: clear current active network")
			} else {
				p.out.line("@info NetworkMonitor: set current active network")
			}
			psi.NetworkChanged()
		}
		previous = address
	}
}

func localAddress() string {
	if bound != nil {
		return bound.presentAddress()
	}
	for _, target := range []string{"8.8.8.8:53", "[2001:4860:4860::8888]:53"} {
		conn, err := net.Dial("udp", target)
		if err != nil {
			continue
		}
		address, ok := conn.LocalAddr().(*net.UDPAddr)
		conn.Close()
		if ok && address.IP.IsGlobalUnicast() {
			return address.IP.String()
		}
	}
	return ""
}

func (u *underlay) presentAddress() string {
	adapter, err := net.InterfaceByIndex(int(u.index))
	if err != nil {
		return ""
	}
	addresses, err := adapter.Addrs()
	if err != nil {
		return ""
	}
	for _, own := range []netip.Addr{u.ip4, u.ip6} {
		for _, address := range addresses {
			if prefix, err := netip.ParsePrefix(address.String()); own.IsValid() && err == nil && prefix.Addr().Unmap() == own {
				return own.String()
			}
		}
	}
	return ""
}

func dnsServers(address string) []string {
	ip := net.ParseIP(address)
	if ip == nil {
		return nil
	}
	const flags = windows.GAA_FLAG_SKIP_ANYCAST | windows.GAA_FLAG_SKIP_MULTICAST
	size := uint32(16 * 1024)
	var buffer []byte
	for {
		buffer = make([]byte, size)
		err := windows.GetAdaptersAddresses(
			windows.AF_UNSPEC, flags, 0,
			(*windows.IpAdapterAddresses)(unsafe.Pointer(&buffer[0])), &size)
		if err == nil {
			break
		}
		if err != windows.ERROR_BUFFER_OVERFLOW || size <= uint32(len(buffer)) {
			return nil
		}
	}
	for adapter := (*windows.IpAdapterAddresses)(unsafe.Pointer(&buffer[0])); adapter != nil; adapter = adapter.Next {
		found := false
		for unicast := adapter.FirstUnicastAddress; unicast != nil; unicast = unicast.Next {
			found = found || unicast.Address.IP().Equal(ip)
		}
		if !found {
			continue
		}
		var servers []string
		for server := adapter.FirstDnsServerAddress; server != nil; server = server.Next {
			if parsed, ok := netip.AddrFromSlice(server.Address.IP()); ok && usableDNS(parsed.Unmap()) {
				servers = append(servers, parsed.Unmap().String())
			}
		}
		return servers
	}
	return nil
}

var siteLocal = netip.MustParsePrefix("fec0::/10")

func usableDNS(address netip.Addr) bool {
	return !address.IsUnspecified() && !address.IsMulticast() && !address.IsLinkLocalUnicast() &&
		!siteLocal.Contains(address)
}
