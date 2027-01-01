package main

import (
	"bufio"
	"context"
	"errors"
	"fmt"
	"io"
	"net"
	"strconv"
	"sync"
	"time"

	"github.com/getlantern/soar"
)

const (
	socksVersion = 5
	authNone     = 0x00
	authNoMatch  = 0xFF
	cmdConnect   = 0x01
	atypIPv4     = 0x01
	atypDomain   = 0x03
	atypIPv6     = 0x04
	replySuccess = 0x00
	replyGeneral = 0x01
	replyRefused = 0x05
	replyCmd     = 0x07
	replyAtyp    = 0x08
)

type dialer interface {
	DialContext(ctx context.Context, network, addr string) (net.Conn, error)
}

type socksServer struct {
	dialer      dialer
	dialTimeout time.Duration
}

func newSocksServer(client *soar.Client, dialTimeout time.Duration) *socksServer {
	return &socksServer{dialer: client, dialTimeout: dialTimeout}
}

func (s *socksServer) serve(conn net.Conn) {
	defer conn.Close()
	br := bufio.NewReader(conn)
	if err := s.handshake(br, conn); err != nil {
		return
	}
	dest, err := readRequest(br, conn)
	if err != nil {
		return
	}
	ctx, cancel := context.WithTimeout(context.Background(), s.dialTimeout)
	defer cancel()
	remote, err := s.dialer.DialContext(ctx, "tcp", dest)
	if err != nil {
		_ = writeReply(conn, replyRefused)
		return
	}
	defer remote.Close()
	if err := writeReply(conn, replySuccess); err != nil {
		return
	}
	// A buffered reader may hold bytes the client sent right after the SOCKS
	// request; deliver them to the tunnel before relaying the socket.
	var clientReader io.Reader = conn
	if br.Buffered() > 0 {
		clientReader = io.MultiReader(io.LimitReader(br, int64(br.Buffered())), conn)
	}
	relay(conn, clientReader, remote)
}

func (s *socksServer) handshake(br *bufio.Reader, conn net.Conn) error {
	version, err := br.ReadByte()
	if err != nil || version != socksVersion {
		return errors.New("not socks5")
	}
	count, err := br.ReadByte()
	if err != nil || count == 0 {
		return errors.New("empty methods")
	}
	methods := make([]byte, int(count))
	if _, err := io.ReadFull(br, methods); err != nil {
		return err
	}
	allowed := false
	for _, method := range methods {
		if method == authNone {
			allowed = true
			break
		}
	}
	if !allowed {
		_, _ = conn.Write([]byte{socksVersion, authNoMatch})
		return errors.New("no acceptable auth method")
	}
	_, err = conn.Write([]byte{socksVersion, authNone})
	return err
}

func readRequest(br *bufio.Reader, conn net.Conn) (string, error) {
	header := make([]byte, 4)
	if _, err := io.ReadFull(br, header); err != nil {
		return "", err
	}
	if header[0] != socksVersion || header[2] != 0 {
		_ = writeReply(conn, replyGeneral)
		return "", errors.New("bad request header")
	}
	if header[1] != cmdConnect {
		_ = writeReply(conn, replyCmd)
		return "", errors.New("unsupported command")
	}
	host, err := readAddress(br, header[3])
	if err != nil {
		_ = writeReply(conn, replyAtyp)
		return "", err
	}
	portBytes := make([]byte, 2)
	if _, err := io.ReadFull(br, portBytes); err != nil {
		return "", err
	}
	port := int(portBytes[0])<<8 | int(portBytes[1])
	if port == 0 {
		_ = writeReply(conn, replyGeneral)
		return "", errors.New("port zero")
	}
	return net.JoinHostPort(host, strconv.Itoa(port)), nil
}

func readAddress(br *bufio.Reader, atyp byte) (string, error) {
	switch atyp {
	case atypIPv4:
		raw := make([]byte, 4)
		if _, err := io.ReadFull(br, raw); err != nil {
			return "", err
		}
		return net.IP(raw).String(), nil
	case atypDomain:
		length, err := br.ReadByte()
		if err != nil {
			return "", err
		}
		if length == 0 {
			return "", errors.New("empty domain")
		}
		raw := make([]byte, int(length))
		if _, err := io.ReadFull(br, raw); err != nil {
			return "", err
		}
		return string(raw), nil
	case atypIPv6:
		raw := make([]byte, 16)
		if _, err := io.ReadFull(br, raw); err != nil {
			return "", err
		}
		return net.IP(raw).String(), nil
	default:
		return "", fmt.Errorf("unsupported address type %d", atyp)
	}
}

func writeReply(conn net.Conn, code byte) error {
	_, err := conn.Write([]byte{socksVersion, code, 0, atypIPv4, 0, 0, 0, 0, 0, 0})
	return err
}

// relay copies both directions, half-closing each destination where it supports
// CloseWrite (both *net.TCPConn and Soar's stream Conn do).
func relay(client net.Conn, clientReader io.Reader, tunnel net.Conn) {
	var wg sync.WaitGroup
	wg.Add(2)
	copyHalf := func(dst io.Writer, src io.Reader, dstConn net.Conn) {
		defer wg.Done()
		_, _ = io.Copy(dst, src)
		if cw, ok := dstConn.(interface{ CloseWrite() error }); ok {
			_ = cw.CloseWrite()
		} else {
			_ = dstConn.Close()
		}
	}
	go copyHalf(tunnel, clientReader, tunnel)
	go copyHalf(client, tunnel, client)
	wg.Wait()
}
