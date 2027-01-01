<p align="center">
  <img src="docs/assets/icon.png" width="104" alt="CatNG">
</p>

<h1 align="center">CatNG</h1>

<p align="center">Every route, one calm Bento.</p>

<p align="center">
  <a href="https://github.com/nikan48g/CatNG/releases/latest"><img src="https://img.shields.io/github/v/release/nikan48g/CatNG?style=flat-square&color=C7F24E&labelColor=15170B&label=release" alt="Latest release"></a>
  <a href="https://github.com/nikan48g/CatNG/releases/latest"><img src="https://img.shields.io/github/downloads/nikan48g/CatNG/latest/total?style=flat-square&color=C7F24E&labelColor=15170B&label=downloads" alt="Downloads"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-C7F24E?style=flat-square&labelColor=15170B&logo=android&logoColor=C7F24E" alt="Android 10+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-C7F24E?style=flat-square&labelColor=15170B" alt="GPL-3.0"></a>
</p>

<p align="center"><b>English</b> · <a href="README.fa.md">فارسی</a></p>

## What is CatNG?

CatNG is a multi-protocol VPN and proxy client for Android built on **PattNG** and **v2rayNG**. It
ships with its native cores inside the APK, so nothing is downloaded when a tunnel starts: Xray for
the usual protocols, Aether for WARP/MASQUE/Tor/Psiphon, the UAC engines for Xray, Tor, PoW and
Direct, Psiphon and Lyrebird, and four DNS tunnel engines for networks that let little more than DNS
through. The interface is a Bento-tiled redesign: a calm Home with a core-aware scene, a configurable
floating dock, slide-to-connect, and a tiled Settings hub.

<p align="center">
  <img src="docs/assets/showcase.png" width="100%" alt="CatNG: Home, Configs, Settings and Credits in the Bento interface">
</p>

## Engines

| Engine | Carries |
|---|---|
| Xray | VLESS, VMess, Shadowsocks, SOCKS, HTTP, Trojan, WireGuard, Hysteria2 and custom JSON |
| Aether | WARP, MASQUE, Tor and Psiphon through the bundled Aether v2.5.2 core (AGPL-3.0) |
| UAC | Xray, Tor, PoW and Direct engine profiles from UAC SNI Spoofer (AGPL-3.0 + additional terms) |
| Psiphon / Lyrebird | Psiphon tunnel core and obfs4/meek pluggable transport (experimental) |
| DNS tunnels | MasterDNS, StormDNS, CottenDNS and Soar, with saved resolver lists |
| hev-socks5-tunnel | TUN → SOCKS5 bridge |
| Thefeed | Embedded feed reader with its own profiles, reader and sharing |

## Features

- **Bento Home:** a core-aware animated Canvas scene for Xray, Aether, UAC, DNS or idle; active
  profile card; session, total-data, download and upload tiles with live sparklines; fastest-pick
  rows; a status strip; and tap-to-test on the ping pill.
- **Configurable dock and Settings:** choose up to five dock tabs in Settings › Navigation
  (Home and Settings stay fixed); search the Settings tile hub, long-press to edit, drag to reorder,
  resize Small/Wide/Tall, hide tiles, add hidden tiles and reset.
- **Slide to connect:** one-hand drag or tap control on both Home and Configs, with connecting wave,
  haptics, RTL and reduced-motion support.
- **Configs and profiles:** subscription groups, proxy chains, policy groups, latency/TCPing tests,
  drag reorder, two-column layout, locate selected, search, QR / clipboard / file import.
- **Controls and routing:** per-app proxy, custom routing rules and presets, local DNS and FakeDNS,
  IPv6, Mux, Fragment, ECH, VPN / proxy / root modes and LAN sharing.
- **More tools:** saved resolver lists with UDP scanning and a DNS profile picker, local and WebDAV
  backup, Logcat, Tasker shortcuts, update check and Thefeed.
- **Look and languages:** Bento light, dark, follow-system and dynamic color; Vazirmatn
  typography; 13 locales including Persian RTL; Android TV interface.

> CatNG is experimental. A protocol or engine being listed does not guarantee connectivity, safety
> or permission to use a third-party service. See [third-party notices](docs/THIRD_PARTY.md).

## Download

**Android 10+ (API 29+):** grab the APK for your device from
[Releases](https://github.com/nikan48g/CatNG/releases/latest):

| Device | APK |
|---|---|
| Most phones | `CatNG_1.4.0_arm64-v8a.apk` |
| Older 32-bit phones | `CatNG_1.4.0_armeabi-v7a.apk` |
| Emulators, Intel tablets and Chromebooks | `CatNG_1.4.0_x86_64.apk` |
| Any device | `CatNG_1.4.0_universal.apk` |

**Android TV:** the TV interface is included and needs compatibility testing.

**Windows 10/11 x64:** CatNG for Windows is built from the open-source ZedSecure desktop base by
CluvexStudio and carries CatNG's engines and branding: Xray, sing-box, Aether, the four UAC engines
(Xray, Tor, PoW, Direct), Thefeed, DNS tunnels (DNSTT/VayDNS, MasterDNS, StormDNS, CottenDNS and
Soar), Psiphon, Tor, OpenConnect, SSH and IKEv2. It lives in [`platform/windows`](platform/windows)
and is built with `./gradlew :desktop:createDistributable` (or `:desktop:packageMsi`) after the
core scripts there; see the [Windows build guide](platform/windows/README.md). The Windows app is
licensed under AGPL-3.0 like its base and its source is published in this repository.

## Building

```sh
# Android
cd platform/android
./gradlew :app:assemblePlaystoreDebug -PABI_FILTERS=arm64-v8a   # or armeabi-v7a; x86_64
./gradlew :app:testPlaystoreDebugUnitTest

# Windows (from platform/windows after the core scripts in its README)
./gradlew :desktop:compileKotlin
./gradlew :desktop:createDistributable
```

See the [Android build guide](platform/android/README.md) for requirements and commands, the
[DNS engine guide](platform/android/dns-engines/README.md) for the DNS cores, and the
[Windows build guide](platform/windows/README.md) for the desktop client. Exact source pins are in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

## Credits

**Special thanks** to [CluvexStudio](https://github.com/CluvexStudio) (creator of the Aether core
and ZedSecure), [patterniha](https://github.com/patterniha) (creator of PattNG and its Android
projects), Sarto / [Thefeed](https://github.com/sartoopjj/thefeed), Floxu1
([UAC SNI Spoofer](https://github.com/Floxu1/UAC-SNI-Spoofer-Android)), and the DNS engine authors:
masterking32 (MasterDnsVPN), iampedii (StormDNS), WhiteDNS (CottenDns) and Lantern (Soar).

CatNG stands on [PattNG](https://github.com/patterniha/PattNG), a fork of
[v2rayNG](https://github.com/2dust/v2rayNG), and also uses
[Xray-core](https://github.com/XTLS/Xray-core),
[AndroidLibXrayLite](https://github.com/patterniha/AndroidLibXrayLite),
[Aether](https://github.com/CluvexStudio/Aether),
[Psiphon](https://github.com/Psiphon-Labs/psiphon-tunnel-core),
[Lyrebird](https://gitlab.torproject.org/tpo/anti-censorship/pluggable-transports/lyrebird),
[hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel),
[Thefeed](https://github.com/sartoopjj/thefeed),
[MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN),
[StormDNS](https://github.com/iampedii/StormDNS),
[CottenDns](https://github.com/WhiteDNS/CottenDns),
[Soar](https://github.com/getlantern/soar),
[Vazirmatn](https://github.com/rastikerdar/vazirmatn), routing and GeoIP data sources, the
AndroidX / Kotlin / Compose libraries and material-color-utilities. CatNG's Bento layout is inspired
by ZedSecure by CluvexStudio; CatNG for Windows is built from ZedSecure's desktop base and CatNG
Android carries appearance code ported from ZedSecure under AGPL-3.0 (Bento palettes and tonal
palette code, Glass/Noir colours and the setup/routing/connect-style logic). No ZedSecure app icons
or brand assets are used.

<p align="center">
  <img src="docs/assets/credits.png" width="82%" alt="CatNG credits as Bento tiles in dark and light themes">
</p>

The complete credit tables and exact upstream sources are in
[`docs/CREDITS.md`](docs/CREDITS.md), [`docs/THIRD_PARTY.md`](docs/THIRD_PARTY.md) and
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md); license texts are in
[`platform/android/third-party/`](platform/android/third-party/) and the in-app open-source license
page.

## License

[GNU GPL v3.0](LICENSE) (or later as stated in the license notice). CatNG is an independent project
and is not affiliated with or endorsed by PattNG, v2rayNG or any upstream project or maintainer.
Bundled components keep their own licenses; see [Credits and notices](docs/CREDITS.md) and
[PRIVACY.md](PRIVACY.md).

