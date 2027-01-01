#include <winsock2.h>
#include <ws2tcpip.h>
#include <stdlib.h>

#ifndef IP_UNICAST_IF
#define IP_UNICAST_IF 31
#endif
#ifndef IPV6_UNICAST_IF
#define IPV6_UNICAST_IF 31
#endif

// The addresses that the routes of the tunnel leave out.
static int is_local4(const unsigned char *a)
{
    return a[0] == 127 || a[0] == 10 || (a[0] == 172 && (a[1] & 0xf0) == 16)
        || (a[0] == 192 && a[1] == 168) || (a[0] == 169 && a[1] == 254)
        || (a[0] | a[1] | a[2] | a[3]) == 0;
}

static int is_local6(const struct in6_addr *a)
{
    return IN6_IS_ADDR_LOOPBACK(a) || IN6_IS_ADDR_UNSPECIFIED(a)
        || IN6_IS_ADDR_LINKLOCAL(a) || (a->s6_addr[0] & 0xfe) == 0xfc;
}

int underlay_bind(int fd, const struct sockaddr *dst)
{
    const char *text = getenv("UAC_BIND_INDEX");
    if (!text) {
        return 0;
    }
    const unsigned char *ip4 = NULL;
    if (dst->sa_family == AF_INET) {
        ip4 = (const unsigned char *)&((const struct sockaddr_in *)dst)->sin_addr;
    } else {
        const struct in6_addr *ip6 = &((const struct sockaddr_in6 *)dst)->sin6_addr;
        if (IN6_IS_ADDR_V4MAPPED(ip6)) {
            ip4 = ip6->s6_addr + 12;
        } else if (is_local6(ip6)) {
            return 0;
        }
    }
    if (ip4 && is_local4(ip4)) {
        return 0;
    }
    char *end;
    DWORD index = strtoul(text, &end, 10);
    if (!index || end == text || *end) {
        return -1; // "none", or a value nobody can read
    }
    const char *own = getenv(ip4 ? "UAC_BIND_IP4" : "UAC_BIND_IP6");
    if (!own || !*own) {
        return -1;
    }
    DWORD value = ip4 ? htonl(index) : index;
    return setsockopt(fd, ip4 ? IPPROTO_IP : IPPROTO_IPV6, ip4 ? IP_UNICAST_IF : IPV6_UNICAST_IF,
        (const char *)&value, sizeof(value)) ? -1 : 0;
}
