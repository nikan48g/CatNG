<div align="center">

<img src="../branding/banner.svg" alt="CatNG — Multi-protocol VPN client" width="100%">

# CatNG

An experimental multi-protocol VPN client for Android, based on PattNG and v2rayNG.

[Persian README](../README.md) · [Android build guide](../platform/android/README.md) · [Roadmap](ROADMAP.md) · [Changelog](../CHANGELOG.md)

</div>

> Development status: experimental Android 1.0.0. The repository is currently private. No public release is available, Windows is not implemented, and end-to-end connectivity has not been verified for all cores and real-world networks.

## Features

- Xray profiles: VLESS, VMess, Shadowsocks, SOCKS, HTTP, Trojan, WireGuard, Hysteria2 and custom JSON.
- Bundled Aether (WARP / MASQUE), Psiphon, Lyrebird and hev-socks5-tunnel native components. Service permissions and interoperability are not guaranteed.
- MasterDNS, StormDNS, CottenDNS and Soar DNS tunnel profiles, including editors, validation, sharing, import, routing and policy-group integration.
- Subscriptions, proxy chains, policy groups, latency tests, QR / clipboard / file import.
- Per-app proxy, custom routing, local / fake DNS, IPv6, mux, fragment, ECH, VPN / proxy / root modes and LAN sharing.
- Local and WebDAV backup, Logcat, Tasker shortcuts, light / dark UI, Android TV interface and 13 locales including Persian RTL.
- Near-black visual identity, emerald accent and Vazirmatn typography.

## Platforms and builds

| Platform | Status |
| --- | --- |
| Android 10+ (API 29+) | Experimental; `arm64-v8a`, `armeabi-v7a`, `x86_64` |
| Android TV | Implemented UI; compatibility testing remains |
| Windows | Not implemented |

The [Android build guide](../platform/android/README.md) documents requirements, commands and historical test results. The [DNS engine guide](../platform/android/dns-engines/README.md) contains source pins and build instructions.

## Credits and license

CatNG is based on [PattNG](https://github.com/patterniha/PattNG), a fork of [v2rayNG](https://github.com/2dust/v2rayNG), under the [GNU GPL v3](../LICENSE) (or later as stated in the license notice). See [third-party credits and notices](THIRD_PARTY.md) for bundled components and unresolved provenance / release checks.

Report issues with reproduction steps, app version and device details; remove credentials, subscription URLs and private configuration from logs.
