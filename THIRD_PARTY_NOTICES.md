# CatNG Third-Party Notices and Compliance Notes

**Last reviewed:** 2027-01-01 (CatNG 1.2.0)

CatNG is free software licensed under the **GNU General Public License v3.0**
(`LICENSE`). This file records the licenses, exact upstream revisions, asset
provenance, and source offers for the components distributed in the CatNG Android
APK. Full license texts for the Maven/AndroidX libraries and bundled native/data
components are reproduced in
[`platform/android/app/src/main/assets/open_source_licenses.html`](platform/android/app/src/main/assets/open_source_licenses.html)
and also in [`platform/android/third-party/`](platform/android/third-party/).

CatNG is an independent project. References to third-party projects and names are for
attribution and interoperability only; CatNG is not affiliated with, sponsored by, or
endorsed by any of them unless explicitly stated otherwise.

## 1. CatNG and its upstream

| Component | Source | License |
| --- | --- | --- |
| CatNG 1.2.0 | this repository | GPL-3.0 |
| PattNG (base 2.4.6-P83, commit `96fece8d0383116edf6425c8fd300f4575c3a3d6`; 2.4.9-P86 upstream port, commit `7698fc97df33b90e891aa19c5bbc993fd6bf35b2`) | <https://github.com/patterniha/PattNG> | GPL-3.0 |
| v2rayNG | <https://github.com/2dust/v2rayNG> | GPL-3.0 |

The source for the distributed CatNG version is the `platform/android` tree of this
repository. The root `LICENSE` contains the full GPL-3.0 text. The app's own Kotlin
code, resources, routing templates, and adapted upstream files remain under GPL-3.0.
The APK bundles no Google Mobile Services, Firebase, RxJava, or proprietary ad/analytics
SDK; those entries in older stale license reports were removed when the license page
was rebuilt from the actual resolved runtime classpath.

## 2. Bundled native components

All native binaries are prebuilt artifacts distributed in
`platform/android/app/libs/` (or embedded in `libv2ray.aar`) for the supported ABIs
`arm64-v8a`, `armeabi-v7a`, and `x86_64`. No binary is downloaded at runtime.

| Component | Files | Exact source / version | License | License/notice location |
| --- | --- | --- | --- | --- |
| AndroidLibXrayLite (PattNG fork of 2dust/AndroidLibXrayLite) | `libv2ray.aar` → `libgojni.so` per ABI | Commit `ca3a0d624f3c2080f82af52d70cf58490557e754` (v26.12.15) — <https://github.com/patterniha/AndroidLibXrayLite> | LGPL-3.0 | `third-party/LGPL-3.0.txt`, `third-party/GPL-3.0.txt` |
| Xray-core | linked into `libgojni.so` | v26.12.15 — <https://github.com/XTLS/Xray-core> | MPL-2.0 | `third-party/MPL-2.0.txt` |
| Aether | `<abi>/libaether.so` | v2.5.2, commit `3834cfa5d74a01fee14f8bbd1c301f1663073e30` of the PattNG Aether submodule — <https://github.com/patterniha/Aether/tree/3834cfa5d74a01fee14f8bbd1c301f1663073e30> (upstream project: <https://github.com/CluvexStudio/Aether>) | AGPL-3.0-only | `third-party/AGPL-3.0.txt`, `third-party/aether/LICENSE.txt`, `third-party/aether/TRADEMARK.md`, `third-party/aether/THIRD-PARTY-NOTICES.txt` |
| Psiphon tunnel core (CluvexStudio fork) | `<abi>/libpsiphon-tunnel-core.so` | Commit `83aa73b9b982e7421e00117f5b0c5aceb5dda452` — <https://github.com/CluvexStudio/psiphon-tunnel-core> (upstream: <https://github.com/Psiphon-Labs/psiphon-tunnel-core>) | GPL-3.0 | `third-party/psiphon-tunnel-core/LICENSE.txt`, `third-party/psiphon-tunnel-core/THIRD-PARTY-NOTICES.txt`, `third-party/GPL-3.0.txt` |
| Lyrebird (obfs4/meek pluggable transport) | `<abi>/liblyrebird.so` | `gitlab.torproject.org/tpo/anti-censorship/pluggable-transports/lyrebird` at `fc105a03c0e0` (as pinned by the Aether/PattNG `pt-build.sh` script) | BSD-3-Clause (plus GPL-3.0 licensed files noted in its license archive) | `third-party/lyrebird/LICENSE.txt`, `third-party/lyrebird/LICENSE-GPL3.txt`, `third-party/lyrebird/THIRD-PARTY-NOTICES.txt` |
| hev-socks5-tunnel | `<abi>/libhev-socks5-tunnel.so`, `<abi>/libhevsockstun.so` | Commit `74a76b9eca60f34b72f333f8664d353a0c9adf20` (v2.21.0) — <https://github.com/heiher/hev-socks5-tunnel> | MIT | `third-party/hev-socks5-tunnel-LICENSE.txt`, full MIT text in `open_source_licenses.html` |

### Aether AGPL-3.0 source offer and trademark notice

Aether is licensed under **AGPL-3.0-only** and is distributed in the CatNG APK as an
unmodified runtime binary built from the PattNG Aether submodule pinned to commit
`3834cfa5d74a01fee14f8bbd1c301f1663073e30` (Aether v2.5.2). CatNG does not modify
Aether's source. The complete corresponding source is available from:

- Repository: <https://github.com/patterniha/Aether/tree/3834cfa5d74a01fee14f8bbd1c301f1663073e30>
- Source archive: <https://github.com/patterniha/Aether/archive/3834cfa5d74a01fee14f8bbd1c301f1663073e30.tar.gz>
- Upstream project history: <https://github.com/CluvexStudio/Aether>

The full AGPL-3.0 text is distributed in this repository at
`platform/android/third-party/AGPL-3.0.txt` and is reproduced in the in-app
open-source license page. The Aether Rust/third-party notices (`THIRD-PARTY-NOTICES.txt`,
copied from the v2.5.2 release archive) are preserved at
`platform/android/third-party/aether/THIRD-PARTY-NOTICES.txt` and are also included in
the in-app license page. Those notices list the Rust standard library and the Rust
crates linked into Aether, together with each crate's license text. The Aether
trademark policy (`third-party/aether/TRADEMARK.md`) applies to the Aether name and
branding: CatNG uses the name only to identify the unmodified bundled runtime and does
not use Aether logos or branding or claim official status, sponsorship, or endorsement
by the Aether project or CluvexStudio.

Any requests concerning Aether source should be directed to the public source URLs
above; CatNG's corresponding source for its own app is this repository.

### Psiphon and Lyrebird

Psiphon tunnel core is distributed under GPL-3.0; its license and the third-party
notices for the Go modules and dependencies linked into the deterministic client are
preserved under `platform/android/third-party/psiphon-tunnel-core/`. Psiphon's name and
marks belong to Psiphon Inc.; CatNG is not affiliated with or endorsed by Psiphon.

Lyrebird's license files and notices are preserved under
`platform/android/third-party/lyrebird/`. The upstream build script used by
Aether/PattNG (`pt-build.sh`) pins commit `fc105a03c0e0`; the license files are taken
from the matching Aether v2.5.2 release archive.

### UAC SNI Spoofer engines (Floxu1 / behroozuac)

CatNG's **UAC** category implements four UAC engine profiles using upstream project
[Floxu1/UAC-SNI-Spoofer-Android](https://github.com/Floxu1/UAC-SNI-Spoofer-Android) at commit
`d87e25e2bf704a6173cdf589f2ea26874a2f2cad`:

- **UAC Xray**: resolves a `vless://` or `trojan://` uplink from UAC's Free-Configs feed (or a user link) and runs it on CatNG's existing Xray core. No extra native engine is used.
- **UAC Tor**: bundles `libtor.so` and `libwebtunnel.so` plus UAC's `tor/bridges-*.txt`, `tor/geoip.gz` and `tor/geoip6.gz` assets; CatNG generates a torrc and runs Tor on loopback SOCKS port `10821`.
- **UAC PoW**: bundles the UAC Aether/WARP Rust core as `libuacaether.so` (renamed to coexist with CatNG's Aether core) with CatNG's own JNI wrapper (`app/src/main/cpp/uacaether_jni.cpp`).
- **UAC Direct**: bundles `libDirect.so` and its JNI wrapper (`app/src/main/cpp/uacdirect_jni.cpp`) from UAC's `core/direct/android/jni.cpp`.

UAC code is licensed **AGPL-3.0-only**. The full text is in
`platform/android/third-party/uac/LICENSE.txt` and in the in-app license page. The UAC Direct
contributions carry additional terms under AGPL-3.0 sections 7(b) and 7(c) (preserve attribution,
identify origin truthfully, and mark modified versions); they are preserved verbatim in
`platform/android/third-party/uac/UAC-Direct-NOTICE.md` and reproduced in the in-app license page.
UAC's `THIRD_PARTY_NOTICES.md` is preserved in `platform/android/third-party/uac/THIRD_PARTY_NOTICES.md`;
it covers quiche (BSD-2-Clause), smoltcp (0BSD), Aether, Psiphon, hev-socks5-tunnel and related notices.
CatNG's integration wrappers, profile editors and Kotlin glue are GPL-3.0. CatNG is not affiliated
with or endorsed by Floxu1 or the UAC project. The full upstream source and the CatNG glue are
available at the public repositories above; exact pinned UAC source:
<https://github.com/Floxu1/UAC-SNI-Spoofer-Android/tree/d87e25e2bf704a6173cdf589f2ea26874a2f2cad>.

## 3. DNS tunnel engines and the CatNG `soar-client` wrapper

Built by `platform/android/dns-engines/build.ps1`; sources and notices are in
`platform/android/dns-engines/` and `platform/android/dns-engines/licenses/`.

| Native file | Upstream | License | Pinned commit |
| --- | --- | --- | --- |
| `libmasterdns_client.so` | <https://github.com/masterking32/MasterDnsVPN> | MIT | `7198b45b86c7def2e226e41bcca3eca8ca2ea502` |
| `libstormdns_client.so` | <https://github.com/iampedii/StormDNS> | MIT | `74385bc9854d4f4aab9cb7d78dc8c90de75860bd` |
| `libcottendns_client.so` | <https://github.com/WhiteDNS/CottenDns> | MIT (with third-party notices, including Apache-2.0 Soar-derived code) | `ac8e86ed83a5006ab320468daaebe759d9574da6` |
| `libsoar_client.so` | CatNG `soar-client` wrapper on <https://github.com/getlantern/soar> | GPL-3.0 (CatNG wrapper) + Apache-2.0 (Soar) | Soar `8e947a7733796954418fbc0027d6f81ea8ec71fb` |

The first three are built from their upstream `cmd/client` packages. CatNG's
`soar-client` wrapper is its own small SOCKS5 client program; it is not derived from
the WhiteDNS application or its proprietary components. CottenDns third-party notices
(including the Soar v0.2.3 / Apache-2.0 notice) are reproduced in the in-app license
page and in `dns-engines/licenses/CottenDns-THIRD_PARTY_NOTICES.md`.

## 4. Thefeed

| Component | Source | Version / commit | License |
| --- | --- | --- | --- |
| Thefeed embedded reader client (`libthefeed_client.so` per ABI) | <https://github.com/sartoopjj/thefeed> | v0.46.1, commit `8c03ede2c7c48a6fe08ff2dc68bf14e9b6c3e8b8` | MIT, Copyright (c) 2026 Sarto |

The full MIT text is in `platform/android/third-party/Thefeed-LICENSE.txt` and in the
in-app license page. The bundled client is launched only as a loopback subprocess with
per-launch Basic authentication; no Thefeed source was modified by CatNG apart from
the Android integration wrapper in `core/thefeed/`.

## 5. Fonts

| Font | Files | Source | License |
| --- | --- | --- | --- |
| Vazirmatn | `res/font/vazirmatn_regular.ttf`, `vazirmatn_medium.ttf`, `vazirmatn_semibold.ttf`, `vazirmatn_bold.ttf` | <https://github.com/rastikerdar/vazirmatn> | SIL Open Font License 1.1 |
| Montserrat Thin | `res/font/montserrat_thin.ttf` | <https://github.com/JulietaUla/Montserrat> | SIL Open Font License 1.1 |

Both OFL texts and copyright lines are reproduced in
`platform/android/third-party/OFL-1.1-Vazirmatn.txt` and
`platform/android/third-party/OFL-1.1-Montserrat.txt`, and in the in-app license page.

## 6. GeoIP / Geosite and other bundled data

### `geoip.dat` and `geosite.dat`

- **Bundled files:** `platform/android/app/src/main/assets/geoip.dat` (16,905,477 bytes, SHA-256 `2103e8e396e89a6d2befcb3284fffd0eeb3f20782296a2f139e272f44f2deb91`) and `geosite.dat` (13,136,642 bytes, SHA-256 `43b337da3b8d6b3551c85197fa800caa6b22ff41d53465a541321a3b7ec751d4`).
- **Provenance:** imported in CatNG's initial Android commit `782e04c9` on 2026-12-21 from the release-branch data of **FDeghy/Iran-v2ray-rules** (<https://github.com/FDeghy/Iran-v2ray-rules>). The content matches FDeghy's enhanced Iranian GeoIP/Geosite data (for example the `IRGFW-*` and `PARSPACK`/`IRANSERVER` categories in `geoip.dat`). The upstream `release` branch is force-updated and does not retain historical commits; therefore the exact distributed bytes are pinned by the sizes and SHA-256 hashes above. The project's own source code is GPL-3.0, and its data is generated from the upstream sources listed below.
- **Updates:** the app's optional Geo file source setting offers `FDeghy/Iran-v2ray-rules`, `Loyalsoldier/v2ray-rules-dat`, and `runetfreedom/russia-v2ray-rules-dat`; downloaded replacement files are subject to the selected upstream's license and notices.

FDeghy/Iran-v2ray-rules upstream source attribution (from its README):

| Data source | License / terms | Category |
| --- | --- | --- |
| GeoLite2 (MaxMind) | CC BY-SA 4.0 | Country IPs |
| IP2Location LITE | CC BY-SA 4.0 | Country IPs |
| ITO GOV messenger IP list | Not stated (public government list) | `ir` messenger IPs |
| Arvan Cloud, Derak Cloud, IranServer, ParsPack | All rights reserved (public IP range lists) | Their CDN categories |
| Cloudflare, CloudFront, Fastly, G-Core, Akamai, Edgio, Bunny.net | All rights reserved (public IP range lists) | CDN categories |
| Netflix, Telegram, Tor | All rights reserved (public lists) | `netflix`, `telegram`, `tor` |
| URLhaus (abuse.ch) | CC0 | `malware` |
| Phishing URL Blocklist (malware-filter) | MIT | `phishing` |
| IPRanges (lord-alfred) | CC0 1.0 | Other categories |
| Iran Hosted Domains (bootmortis/FDeghy fork) | MIT | GeoSite `ir` |
| PersianBlocker | AGPL-3.0 | Ads |
| Hagezi DNS Blocklists | All rights reserved | Ads |
| Loyalsoldier v2ray-rules-dat reject list | GPL-3.0 | `category-ads-all` |
| AdGuard DNS filter | GPL-3.0 | Ads |
| URLhaus / Phishing URL Blocklist | CC0 / MIT | Malware / phishing |
| NoCoin adblock list | MIT | Cryptominers |
| Unified Hosts (StevenBlack) | MIT | Social/NSFW |
| DynX-AntiBan-Domains | MIT | Sanctioned |
| ir-sanctioned-domain (filteryab) | All rights reserved | Sanctioned |
| v2fly/domain-list-community | MIT | Everything else |

The full CC BY-SA 4.0 text is in `platform/android/third-party/CC-BY-SA-4.0.txt` and
the in-app license page. Upstream terms that say “All rights reserved” are public
range/list notices; CatNG does not claim ownership of those upstream marks or data and
retains their attributions.

### `geoip-only-cn-private.dat`

- **Bundled file:** `platform/android/app/src/main/assets/geoip-only-cn-private.dat` (288,160 bytes, SHA-256 `e0c0f181e5ecea6e9d8cdf35ed555d30ee0da1d80502e5ee69c89c814d5b9da5`).
- **Provenance:** exact byte-for-byte match of asset `geoip-only-cn-private.dat` from **Loyalsoldier/geoip** release **`202612111518`** (<https://github.com/Loyalsoldier/geoip/releases/tag/202612111518>); the release's published SHA-256 matches the value above. It was imported in the same initial CatNG Android commit `782e04c9` (2026-12-21). The app can refresh it from `https://raw.githubusercontent.com/Loyalsoldier/geoip/release/geoip-only-cn-private.dat`.
- **License:** Loyalsoldier/geoip is licensed **CC BY-SA 4.0**. Its derived data includes MaxMind GeoLite2 (CC BY-SA 4.0), IP2Location LITE (CC BY-SA 4.0), and `gaoyifan/china-operator-ip` (MIT); attribution is retained here and in the license page.

### `psiphon_servers.dat` / `psiphon_servers.stamp`

Bundled `psiphon_servers.dat` (319,616 bytes) is the signed compressed server list
downloaded from Psiphon's official public endpoint
`https://s3.amazonaws.com//psiphon/web/mjr4-p23r-puwl/server_list_compressed`; the
stamp `1797164594` corresponds to `2026-12-13T12:23:14Z` (the list's published time).
It is not an open-source code component and is redistributed as the signed data file
required by the bundled Psiphon client. Psiphon is a trademark of Psiphon Inc.;
CatNG is not affiliated with or endorsed by Psiphon.

### `default_resolvers.txt`

The built-in resolver list is **CatNG's own independently compiled seed list** of
public DNS resolver addresses taken from public provider documentation (Google,
Cloudflare, Quad9, OpenDNS, AdGuard, CleanBrowsing, Control D, NextDNS, Mullvad,
Yandex, Comodo, Level3, Verisign, DNS.WATCH, FreeDNS, Hurricane Electric, Quad101,
AliDNS, DNSPod, Baidu, 114DNS, Shecan, Begzar, Electro). It is part of CatNG under
GPL-3.0 and contains no copied WhiteDNS asset. The app's resolver import parser is
interoperable with published WhiteDNS profile links, but no WhiteDNS source code,
assets, UI, branding, or resolver list is bundled.

### Other assets

Routing templates (`custom_routing_*`), `v2ray_config*.json`, `translators.json`, and
`proxy_package_name` are adapted from PattNG/v2rayNG and remain under GPL-3.0 except
where an upstream file states otherwise.

## 7. WhiteDNS license note

WhiteDNS's application repository is distributed under the **WhiteDNS
Source-Available Proprietary License** (view-only; no copying, redistribution,
repackaging, or use of its assets/configurations in another app without written
permission). CatNG therefore ships **no WhiteDNS code, UI, APK, or asset**. The DNS
profile editors and link parser implement interoperability with the public WhiteDNS
profile-link format; the earlier copied `default_resolvers.txt` was removed and
replaced with CatNG's own seed list as described above. CottenDns itself is a separate
MIT-licensed project at `WhiteDNS/CottenDns` and is included under its own MIT license.

## 8. Audit of the old MIT CatNG release (August 2026)

CatNG's early history (before the 2026-12-21 repository reset) is still present in the
local git object ancestry:

- Commit `3641d10c` (2026-08-20, tagged locally `v1.0.0`) published the initial CatNG
  code under the MIT License.
- Commit `b3e906eb` (2026-08-20, tagged locally `v1.5.0`, and followed by local tags
  `v1.5.1`–`v1.6.0`) added `app/libs/libv2ray.aar` (59,096,006 bytes) while the
  repository `LICENSE` was still MIT-only.
- `libv2ray.aar` contains AndroidLibXrayLite/Xray-core and related components under
  GPL/LGPL/MPL terms. An MIT-only license could not validly relicense those binaries
  or their derivative source. Those older releases were therefore license-incompatible.
- No GitHub Release assets or remote tags for these old versions were found during
  this audit. The local tags `v1.0.0` and `v1.5.0`–`v1.6.0` point to those old commits;
  they must not be pushed or redistributed. The current `dist/` APKs named 1.0.0/1.1.0
  were built after the repository reset and are not the August MIT snapshot, but old
  August artifacts should be removed from any distribution channel.
- Commit `4190190f` (2026-12-21) reset the repository and removed the old app and
  `libv2ray.aar`; commit `782e04c9` introduced the current GPL-3.0 Android codebase.
  If the old commits must also be removed from public history, a history rewrite and
  force-push would be required (not performed by this documentation change).

## 9. How to obtain source and full texts

- CatNG: this repository
- Aether source offer: see section 2 above (pinned commit `3834cfa5...`)
- Xray-core: <https://github.com/XTLS/Xray-core> (pin `v26.12.15`)
- AndroidLibXrayLite: <https://github.com/patterniha/AndroidLibXrayLite> (commit `ca3a0d624f3c2080f82af52d70cf58490557e754`)
- Psiphon fork: <https://github.com/CluvexStudio/psiphon-tunnel-core> (commit `83aa73b9b982e7421e00117f5b0c5aceb5dda452`)
- Thefeed: <https://github.com/sartoopjj/thefeed> (v0.46.1 / `8c03ede2c7c48a6fe08ff2dc68bf14e9b6c3e8b8`)
- UAC SNI Spoofer: <https://github.com/Floxu1/UAC-SNI-Spoofer-Android/tree/d87e25e2bf704a6173cdf589f2ea26874a2f2cad>
- Full Maven dependency list and all bundled license texts: `platform/android/app/src/main/assets/open_source_licenses.html`
- Machine-readable/standalone texts: `platform/android/third-party/`, `platform/android/dns-engines/licenses/`
