<p align="center">
  <img src="../../docs/assets/icon.png" width="112" alt="CatNG">
</p>

<h1 align="center">CatNG for Windows</h1>

<p align="center">
  <a href="https://github.com/nikan48g/CatNG/releases/latest"><img src="https://img.shields.io/github/v/release/nikan48g/CatNG?style=flat-square&color=C7F24E&labelColor=15170B&label=release" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Windows%20x64-C7F24E?style=flat-square&labelColor=15170B" alt="Windows x64">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-AGPL--3.0-C7F24E?style=flat-square&labelColor=15170B" alt="AGPL-3.0"></a>
</p>

CatNG for Windows is the desktop client of CatNG, built from the open-source
[ZedSecure](https://github.com/CluvexStudio/ZedSecure) desktop base by CluvexStudio and extended
with the engines and credits of the CatNG Android app.

## Engines

| Engine | Carries |
|---|---|
| Xray | VLESS with Reality, Vision and XHTTP, VMess, Trojan, Shadowsocks, Hysteria2, WireGuard, AmneziaWG |
| sing-box | TUIC, Naive, AnyTLS, ShadowTLS, OpenVPN `.ovpn` files, and plain sing-box JSON |
| Aether | WARP, MASQUE, Tor and Psiphon through the bundled Aether v2.5.2 core (AGPL-3.0) |
| UAC Xray | A VLESS/Trojan uplink through the UAC patched Xray core |
| UAC Tor | Tor with WebTunnel and obfs4 bridges, its own exit-country and bridge settings |
| UAC PoW | WireGuard or MASQUE behind the proof-of-work gateway (bundled native core) |
| UAC Direct | MASQUE over HTTP/2 or HTTP/3-STUN (bundled native core) |
| Thefeed | The embedded feed reader and messenger over plain DNS (bundled client, opens in the browser) |
| DNS tunnels | DNSTT/VayDNS, MasterDNS, StormDNS, CottenDNS and Soar, over UDP, TCP, DoT or DoH |
| Psiphon | Psiphon's own network; no server of yours needed |
| Tor | obfs4, Snowflake and Conjure bridges |
| OpenConnect | Cisco AnyConnect and compatible gateways |
| SSH | on its own, or through any of the above |

The four UAC engines and the CatNG DNS engines are added to the **Add server** sheet under
"DNS engines (CatNG)" and "UAC engine (Xray, Tor, PoW, Direct)". CatNG DNS links
(`masterdns://`, `stormdns://`, `cottendns://`, `soar://`, including WhiteDNS's profile payloads)
can also be pasted from the clipboard. **Settings → Thefeed** starts the bundled Thefeed client and
opens its reader in your browser. **Settings → Credits** lists the people and projects behind the
app.

## Build

Prerequisites: JDK 17, Git Bash (or another bash with `curl` and `unzip`), and the Android SDK for
the shared module's configuration.

```sh
cd platform/windows

# 1. ZedSecure's own desktop cores (Xray, DNSTT/VayDNS, MasterDNS, Psiphon, Tor, openconnect, GEO files)
bash tools/get-cores.sh windows

# 2. CatNG's extra engines (Aether, UAC, Thefeed, CottenDNS)
bash tools/get-catng-cores.sh

# 3. StormDNS and soar-client (from source; needs Go 1.25+)
bash tools/build-catng-go-engines.sh

# 4. Compile and run
./gradlew :desktop:run

# 5. Portable app image and MSI installer
./gradlew :desktop:createDistributable
./gradlew :desktop:packageMsi
```

The scripts read `../android` for the bridge lists and the `soar-client` wrapper; pass
`CATNG_ANDROID_ROOT=/path/to/CatNG/platform/android` if your CatNG checkout lives elsewhere.
Binaries and the keystore stay out of git (`desktop/src/main/resources/bin/` and `*.keystore`,
`*.jks` are ignored).

The Gradle wrapper in this folder asks for Gradle 9.7.1; any Gradle 9.7+ / JDK 17 installation
also builds the desktop module.

## Platforms

This folder targets Windows x64. `desktop/src/main/resources/bin/linux` and `macos` are not
shipped for CatNG's extra engines; on those systems the extra engines report that they are not
bundled, while the ZedSecure cores keep working when their binaries are supplied.

## Credits

CatNG for Windows stands on:

- **CluvexStudio** — creator of [ZedSecure](https://github.com/CluvexStudio/ZedSecure), the desktop
  base, and the Aether core ([CluvexStudio/Aether](https://github.com/CluvexStudio/Aether)).
- **patterniha** — creator of [PattNG](https://github.com/patterniha/PattNG) and the pinned Aether
  build CatNG ships.
- **Sarto / Thefeed** ([sartoopjj/thefeed](https://github.com/sartoopjj/thefeed)) — the feed reader
  and messenger over DNS.
- **Floxu1** — [UAC SNI Spoofer](https://github.com/Floxu1/UAC-SNI-Spoofer-Android) and its Xray,
  Tor, PoW and Direct engines.
- **DNS engine authors** — masterking32 (MasterDnsVPN), iampedii (StormDNS), WhiteDNS (CottenDns)
  and Lantern (Soar).

And on Xray-core, sing-box, Psiphon, Tor, Lyrebird, hev-socks5-tunnel, zeptun, OpenConnect,
AmneziaWG, AndroidLibXrayLite, Vazirmatn, the routing and GeoIP data sources and the Kotlin,
Compose and AndroidX libraries. The full credit list is in [`../../docs/CREDITS.md`](../../docs/CREDITS.md);
the notices of the bundled engines are in [`third-party/`](third-party) and [`NOTICE`](NOTICE).

## Licence

CatNG for Windows is based on ZedSecure and is distributed under
[AGPL-3.0](LICENSE), like its base. The bundled engines keep their own licences (Aether AGPL-3.0,
UAC engines AGPL-3.0 with additional terms, Thefeed MIT, DNS engines MIT/Apache-2.0, Xray MPL-2.0,
sing-box/Psiphon GPL-3.0 and others); their texts are in [`third-party/`](third-party) and
[`NOTICE`](NOTICE). The source of this folder is published in the CatNG repository.
