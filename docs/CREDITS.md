# CatNG Credits and third-party components

This page carries the complete credit tables that used to live in the repository README, so every
previous credit stays available alongside the shorter main README. Exact source pins, license texts
and compliance notes are in [`../THIRD_PARTY_NOTICES.md`](../THIRD_PARTY_NOTICES.md),
[`THIRD_PARTY.md`](THIRD_PARTY.md), [`../platform/android/third-party/`](../platform/android/third-party/),
and the in-app open-source license page.

## Special thanks

- **[CluvexStudio](https://github.com/CluvexStudio)** — creator of the Aether core
  ([CluvexStudio/Aether](https://github.com/CluvexStudio/Aether)) and ZedSecure. CatNG Android's
  Bento layout started as an independent implementation inspired by ZedSecure, and several
  appearance files now carry code ported from ZedSecure (AGPL-3.0): the Bento palettes and tonal
  palette code in `ZedBentoPalettes.kt`, the Glass/Noir colour values in `BentoDesigns.kt`, and the
  setup flow, region routing presets and connect styles adapted from ZedSecure's onboarding and
  connect controls. CatNG for Windows in `platform/windows` is built from the open-source ZedSecure
  desktop base under AGPL-3.0 with CatNG's branding, engines and credits, and its source is
  published there.
- **[patterniha](https://github.com/patterniha)** — creator of
  [PattNG](https://github.com/patterniha/PattNG), the AndroidLibXrayLite fork and the pinned
  Aether submodule.
- **Sarto / [Thefeed](https://github.com/sartoopjj/thefeed)** — embedded feed reader client.
- **Floxu1** — [UAC SNI Spoofer](https://github.com/Floxu1/UAC-SNI-Spoofer-Android) and the UAC
  Xray/Tor/PoW/Direct engines.
- **DNS engine authors** — masterking32 (MasterDnsVPN), iampedii (StormDNS), WhiteDNS
  (CottenDns) and Lantern (Soar).

## Full inventory

### Core engines and native components

| Project / maintainer | Repository | Used for | License |
| --- | --- | --- | --- |
| PattNG — patterniha | <https://github.com/patterniha/PattNG> | Android base and engine (2.4.6-P83 + 2.4.9-P86 port) | GPL-3.0 |
| v2rayNG — 2dust | <https://github.com/2dust/v2rayNG> | Original Android client / upstream | GPL-3.0 |
| Xray-core — XTLS / Project X | <https://github.com/XTLS/Xray-core> | Proxy core (`v26.12.15`) | MPL-2.0 |
| AndroidLibXrayLite — patterniha fork (upstream 2dust) | <https://github.com/patterniha/AndroidLibXrayLite> · <https://github.com/2dust/AndroidLibXrayLite> | `libv2ray.aar` / `libgojni.so` AAR wrapper (`ca3a0d6`) | LGPL-3.0 |
| Aether — CluvexStudio (PattNG pinned submodule by patterniha) | <https://github.com/CluvexStudio/Aether> · <https://github.com/patterniha/Aether/tree/3834cfa5d74a01fee14f8bbd1c301f1663073e30> | WARP / MASQUE / Tor / Psiphon core (`v2.5.2`) | AGPL-3.0-only |
| Aether Rust crates and Rust standard library | <https://github.com/patterniha/Aether/blob/3834cfa5d74a01fee14f8bbd1c301f1663073e30/aether/Cargo.lock> | Complete Rust dependency inventory + full license texts preserved in [`aether/THIRD-PARTY-NOTICES.txt`](../platform/android/third-party/aether/THIRD-PARTY-NOTICES.txt) (300+ crates incl. tokio, reqwest, quiche, boring/BoringSSL, ring, boringtun, arti/tor-*, serde, quinn/h3, zstd, flate2) | Per-crate licenses (MIT/Apache-2.0/BSD/ISC/etc.) |
| UAC SNI Spoofer — Floxu1 (behroozuac) | <https://github.com/Floxu1/UAC-SNI-Spoofer-Android> (pinned `d87e25e2bf704a6173cdf589f2ea26874a2f2cad`) | UAC Xray/Tor/PoW/Direct engines: `libuacaether.so`, `libDirect.so`, `libtor.so`, `libwebtunnel.so`, bridges/GeoIP assets, JNI bridges, profile integration | AGPL-3.0-only + UAC Direct additional terms (AGPL 7(b)/7(c)); [`uac/`](../platform/android/third-party/uac/) notices |
| Cloudflare quiche | <https://github.com/cloudflare/quiche> | QUIC / HTTP/3 transport inside the UAC Aether and Direct cores | BSD-2-Clause |
| smoltcp | <https://github.com/smoltcp-rs/smoltcp> | TCP/IP stack inside the UAC Aether and Direct cores | 0BSD |
| Psiphon tunnel core — Psiphon Labs / CluvexStudio fork | <https://github.com/Psiphon-Labs/psiphon-tunnel-core> · <https://github.com/CluvexStudio/psiphon-tunnel-core> | Psiphon tunnel client (`83aa73b9`); Go module notices preserved in [`psiphon-tunnel-core/THIRD-PARTY-NOTICES.txt`](../platform/android/third-party/psiphon-tunnel-core/THIRD-PARTY-NOTICES.txt) | GPL-3.0 |
| Lyrebird — Tor Project | <https://gitlab.torproject.org/tpo/anti-censorship/pluggable-transports/lyrebird> | obfs4 / meek pluggable transport (`fc105a03c0e0`); Go module notices preserved in [`lyrebird/THIRD-PARTY-NOTICES.txt`](../platform/android/third-party/lyrebird/THIRD-PARTY-NOTICES.txt) | BSD-3-Clause (+ GPL-3.0 files) |
| hev-socks5-tunnel — heiher | <https://github.com/heiher/hev-socks5-tunnel> | TUN → SOCKS5 bridge (`v2.21.0`) | MIT |
| Thefeed — Sarto | <https://github.com/sartoopjj/thefeed> | Embeddable feed reader client (`v0.46.1`, `8c03ede2`) and its upstream Go/web dependencies | MIT (+ upstream dependency licenses) |
| MasterDnsVPN — Amin Mahmoudi (masterking32) | <https://github.com/masterking32/MasterDnsVPN> | DNS tunnel engine (`7198b45b`) | MIT |
| StormDNS — iampedii | <https://github.com/iampedii/StormDNS> | DNS tunnel engine (`74385bc9`) | MIT |
| CottenDns — WhiteDNS | <https://github.com/WhiteDNS/CottenDns> | DNS tunnel engine (`ac8e86ed`) | MIT (+ third-party notices) |
| Soar — Lantern | <https://github.com/getlantern/soar> | Go DNS tunnel client library (`8e947a77`) | Apache-2.0 |
| CatNG soar-client — CatNG contributors | this repository | CatNG's own SOCKS5 wrapper around Soar | GPL-3.0 |
| ZedSecure appearance code in CatNG Android - CluvexStudio | <https://github.com/CluvexStudio/ZedSecure> | Bento palettes and exact tonal/mono palette math (`ZedBentoPalettes.kt`), Glass/Noir colour values (`BentoDesigns.kt`), setup/region/routing and connect styles adapted from ZedSecure (`ui/setup/`, `SetupManager.kt`, `BentoConnectStyles.kt`); AGPL-3.0 parts remain AGPL-3.0 | AGPL-3.0 |
| ZedSecure - CluvexStudio | <https://github.com/CluvexStudio/ZedSecure> | CatNG for Windows desktop base (`platform/windows`, AGPL-3.0); modified for CatNG branding, engines and credits | AGPL-3.0 |
| UAC SNI Spoofer Windows engines - Floxu1 | <https://github.com/Floxu1/UAC-SNI-Spoofer-Android> (release `3.0.0`) | Windows `uac-xray.exe`, `uac-tor.exe`, `uac-pt.exe`, `aether.dll`/`aether_jni.dll` (PoW), `Direct.dll`/`direct_jni.dll` (Direct) for `platform/windows`; notices in [`platform/windows/third-party/uac/`](../platform/windows/third-party/uac/) | AGPL-3.0-only + UAC Direct additional terms |
| Aether Windows build - patterniha | <https://github.com/patterniha/Aether> (`v2.5.2`) | `aether.exe` for `platform/windows`; notices in [`platform/windows/third-party/aether/`](../platform/windows/third-party/aether/) | AGPL-3.0-only |
| Thefeed Windows client - Sarto | <https://github.com/sartoopjj/thefeed> (`v0.46.2`) | `thefeed-client.exe` and the profile seed for `platform/windows`; [`LICENSE`](../platform/windows/third-party/thefeed/LICENSE.txt) | MIT |
| MasterDnsVPN / StormDNS / CottenDns / Soar Windows builds | see above | Windows DNS tunnel clients in `platform/windows`; notices in [`platform/windows/third-party/dns-engines/`](../platform/windows/third-party/dns-engines/) | MIT / Apache-2.0 |
| WhiteDNS — Pedram Marandi | <https://github.com/WhiteDNS/WhiteDNS-Android> | Link-format interoperability only; **no code/assets bundled** | Source-available proprietary (not redistributed) |

### Fonts

| Project / maintainer | Repository | Used for | License |
| --- | --- | --- | --- |
| material-color-utilities / material-kolor - Google / MaterialKolor | <https://github.com/material-foundation/material-color-utilities> · <https://github.com/jordond/materialkolor> | Tonal palette math (HCT) for the ZedSecure-derived Bento palettes | Apache-2.0 |
| Vazirmatn — Saber Rastikerdar | <https://github.com/rastikerdar/vazirmatn> | Persian + Latin UI font (Regular/Medium/SemiBold/Bold) | SIL OFL 1.1 |
| Montserrat — Julieta Ula | <https://github.com/JulietaUla/Montserrat> | Montserrat Thin font resource | SIL OFL 1.1 |

### AndroidX, Kotlin and Maven libraries

All runtime artifacts in the table below are resolved from the actual `playstoreReleaseRuntimeClasspath`; the full artifact-by-artifact list (202 Apache-2.0 artifacts + MMKV BSD-3-Clause) and texts are in the in-app license page.

| Project / maintainer | Repository | Components used | License |
| --- | --- | --- | --- |
| AndroidX / Jetpack — Google and contributors | <https://github.com/androidx/androidx> | Core KTX, AppCompat, Activity, Fragment, Loader, ViewPager, DrawerLayout, CustomView, CursorAdapter, Interpolator, VersionedParcelable, Vectordrawable, Emoji2, ExifInterface, Autofill, ResourceInspection, App Startup, Tracing, Profile Installer, Window, Graphics/Shapes, Collection, Annotation, Arch Core, Concurrent Futures, Lifecycle, SavedState, Room, SQLite, NavigationEvent, PoolingContainer | Apache-2.0 |
| AndroidX Compose & TV — Google and contributors | <https://github.com/androidx/androidx> | Compose Animation, Foundation, Material Icons Core, Material Ripple, Material3, Runtime, UI (Geometry/Graphics/Text/Unit/Util), Tooling Preview, TV Material | Apache-2.0 |
| AndroidX CameraX — Google and contributors | <https://github.com/androidx/androidx> | Camera Core, Camera2, Camera2 Pipe, Compose, Lifecycle, Feature Combination Query, Viewfinder Compose/Core | Apache-2.0 |
| AndroidX WorkManager — Google and contributors | <https://github.com/androidx/androidx> | Work Runtime, Work KTX, Work Multiprocess | Apache-2.0 |
| AndroidX Test — Google and contributors | <https://github.com/androidx/androidx> | JUnit extension, Espresso Core (test only) | Apache-2.0 |
| Kotlin — JetBrains | <https://github.com/JetBrains/kotlin> | Kotlin stdlib (JVM/Android), stdlib-common, stdlib-jdk7/jdk8, Compose compiler plugin | Apache-2.0 |
| kotlinx.coroutines — JetBrains | <https://github.com/Kotlin/kotlinx.coroutines> | Coroutines core, Android, test | Apache-2.0 |
| kotlinx.serialization — JetBrains | <https://github.com/Kotlin/kotlinx.serialization> | Serialization core / runtime | Apache-2.0 |
| kotlinx.atomicfu — JetBrains | <https://github.com/Kotlin/kotlinx.atomicfu> | Atomicfu runtime / JVM | Apache-2.0 |
| Compose Multiplatform / androidx ports — JetBrains | <https://github.com/JetBrains/compose-multiplatform> · <https://github.com/JetBrains/compose-multiplatform-core> | `org.jetbrains.compose.*`, `org.jetbrains.androidx.lifecycle.*`, `org.jetbrains.androidx.savedstate.*` | Apache-2.0 |
| JetBrains Java Annotations — JetBrains | <https://github.com/JetBrains/java-annotations> | `org.jetbrains:annotations` | Apache-2.0 |
| Google Gson — Google | <https://github.com/google/gson> | JSON parsing / config storage | Apache-2.0 |
| OkHttp — Square | <https://github.com/square/okhttp> | HTTP client | Apache-2.0 |
| Okio — Square | <https://github.com/square/okio> | I/O streams for OkHttp | Apache-2.0 |
| MMKV — Tencent | <https://github.com/Tencent/MMKV> | Key-value storage (`mmkv-static`) | BSD-3-Clause (+ third-party notices) |
| Coil 3 — Coil contributors | <https://github.com/coil-kt/coil> | Async image loading (compose/core) | Apache-2.0 |
| ZXing — ZXing contributors | <https://github.com/zxing/zxing> | QR code decoding (`core`) | Apache-2.0 |
| Reorderable — Calvin Liang | <https://github.com/Calvin-LL/Reorderable> | Reorderable list support | Apache-2.0 |
| Accompanist — Google | <https://github.com/google/accompanist> | DrawablePainter | Apache-2.0 |
| Dagger — Google | <https://github.com/google/dagger> | Dependency injection runtime | Apache-2.0 |
| Guava ListenableFuture — Google | <https://github.com/google/guava> | Futures interoperability | Apache-2.0 |
| AutoValue Annotations — Google | <https://github.com/google/auto> | Compile-time annotation support | Apache-2.0 |
| Error Prone Annotations — Google | <https://github.com/google/error-prone> | Static-analysis annotations | Apache-2.0 |
| JSpecify — JSpecify | <https://github.com/jspecify/jspecify> | Nullness annotations | Apache-2.0 |
| javax.inject — JSR-330 | <https://github.com/javax-inject/javax-inject> | Dependency injection API | Apache-2.0 |
| Jakarta Inject API — Eclipse EE4J | <https://github.com/jakartaee/inject> | Dependency injection API | Apache-2.0 |
| JUnit — JUnit Team | <https://github.com/junit-team/junit-framework> | JUnit Jupiter / BOM / Platform launcher (test only) | EPL-2.0 |
| Mockito — Mockito contributors | <https://github.com/mockito/mockito> | JVM mocking (test only) | MIT |
| Mockito-Kotlin — Mockito-Kotlin contributors | <https://github.com/mockito/mockito-kotlin> | Kotlin Mockito helpers (test only) | MIT |

### Build, packaging and tooling

| Tool / maintainer | Repository | Used for | License |
| --- | --- | --- | --- |
| Android Gradle Plugin — Google / Android | <https://android.googlesource.com/platform/tools/base> | Android builds | Apache-2.0 |
| Gradle — Gradle, Inc. | <https://github.com/gradle/gradle> | Build system / wrapper | Apache-2.0 |
| Gradle License Plugin — Jared Burrows | <https://github.com/jaredsburrows/gradle-license-plugin> | License report generation | Apache-2.0 |
| Desugar JDK Libs — Google | <https://github.com/google/desugar_jdk_libs> | Java 17+ library desugaring | GPL-2.0 with Classpath Exception |
| Android SDK & NDK — Android Open Source Project / Google | <https://android.googlesource.com/platform/ndk> | Compile SDK, NDK strip/toolchain | Android SDK / NDK licenses |
| Go — Go contributors | <https://github.com/golang/go> | Builds DNS engine and Thefeed native executables | BSD-3-Clause |
| Rust & Cargo — Rust project | <https://github.com/rust-lang/rust> · <https://github.com/rust-lang/cargo> | Builds Aether runtime | MIT / Apache-2.0 |

### Bundled data, rules and upstream data sources

| Project / source | Repository or home page | Used for | License / attribution |
| --- | --- | --- | --- |
| FDeghy / Iran-v2ray-rules | <https://github.com/FDeghy/Iran-v2ray-rules> | `geoip.dat`, `geosite.dat` snapshot (2026-12-21; SHA-256 pinned in notices) | GPL-3.0 + upstream data licenses |
| Loyalsoldier / geoip | <https://github.com/Loyalsoldier/geoip> | `geoip-only-cn-private.dat` (release `202612111518`) | CC BY-SA 4.0 |
| Loyalsoldier / v2ray-rules-dat | <https://github.com/Loyalsoldier/v2ray-rules-dat> | GeoIP/Geosite update source and bundled data lineage | GPL-3.0 |
| v2fly / geoip | <https://github.com/v2fly/geoip> | GeoIP update source | CC BY-SA 4.0 / upstream |
| v2fly / domain-list-community | <https://github.com/v2fly/domain-list-community> | Geosite domain lists | MIT |
| runetfreedom / russia-v2ray-rules-dat | <https://github.com/runetfreedom/russia-v2ray-rules-dat> | GeoIP/Geosite update source | GPL-3.0 |
| gaoyifan / china-operator-ip | <https://github.com/gaoyifan/china-operator-ip> | CN BGP/operator IP ranges in `geoip-only-cn-private` data | MIT |
| 2dust / androidpackagenamelist | <https://github.com/2dust/androidpackagenamelist> | Per-app proxy package list asset | GPL-3.0 |
| MaxMind / GeoLite2 | <https://dev.maxmind.com/geoip/geolite2-free-geolocation-data> | Country IP data in GeoIP databases | CC BY-SA 4.0 |
| IP2Location / LITE | <https://lite.ip2location.com/ip2location-lite> | Country IP data in GeoIP databases | CC BY-SA 4.0 |
| ITO GOV | <https://eservices.ito.gov.ir/Page/IPListMessenger> | Iranian messenger IP ranges | Public government list |
| Arvan Cloud | <https://www.arvancloud.ir/en/dev/ips> | CDN IP ranges (`arvancloud`) | All rights reserved (public list) |
| Derak Cloud | <https://derak.cloud/> | CDN IP ranges (`derakcloud`) | All rights reserved (public list) |
| IranServer | <https://docs.iranserver.com/> | CDN IP ranges (`iranserver`) | All rights reserved (public list) |
| ParsPack | <https://parspack.com/cdnips.txt> | CDN IP ranges (`parspack`) | All rights reserved (public list) |
| Cloudflare | <https://www.cloudflare.com/ips> | CDN IP ranges (`cloudflare`) | All rights reserved (public list) |
| AWS CloudFront | <https://ip-ranges.amazonaws.com/ip-ranges.json> | CDN IP ranges (`cloudfront`) | All rights reserved (public list) |
| Fastly | <https://api.fastly.com/public-ip-list> | CDN IP ranges (`fastly`) | All rights reserved (public list) |
| G-Core | <https://api.gcore.com/cdn/public-ip-list> | CDN IP ranges (`gcore`) | All rights reserved (public list) |
| Akamai | <https://www.akamai.com> | CDN IP ranges (`akamai`) | All rights reserved (public list) |
| Edgio | <https://edg.io> | CDN IP ranges (`edgio`) | All rights reserved (public list) |
| Bunny.net | <https://bunny.net> | CDN IP ranges (`bunnycdn`) | All rights reserved (public list) |
| Netflix | <https://www.netflix.com> | IP ranges (`netflix`) | All rights reserved (public list) |
| Telegram | <https://core.telegram.org/resources/cidr.txt> | IP ranges (`telegram`) | All rights reserved (public list) |
| Tor Project | <https://check.torproject.org/torbulkexitlist> | Exit IP ranges (`tor`) | All rights reserved (public list) |
| URLhaus / abuse.ch | <https://urlhaus.abuse.ch> | Malware IP/domain list (`malware`) | CC0 |
| Phishing URL Blocklist / malware-filter | <https://gitlab.com/malware-filter/phishing-filter> | Phishing domains/IPs (`phishing`) | MIT |
| lord-alfred / ipranges | <https://github.com/lord-alfred/ipranges> | Other IP ranges | CC0 1.0 |
| Iran Hosted Domains — bootmortis / FDeghy fork | <https://github.com/bootmortis/iran-hosted-domains> · <https://github.com/FDeghy/iran-hosted-domains> | Geosite `ir` domains | MIT |
| PersianBlocker — waifucon | <https://github.com/PersianBlocker/PersianBlocker> | Persian ad/tracking domains | AGPL-3.0 |
| Hagezi DNS Blocklists | <https://github.com/hagezi/dns-blocklists> | Ad/tracking domains | All rights reserved (public list) |
| AdGuard DNS filter — AdGuard Team | <https://github.com/AdguardTeam/AdGuardSDNSFilter> | Ad domains | GPL-3.0 |
| NoCoin adblock list — hoshsadiq | <https://github.com/hoshsadiq/adblock-nocoin-list> | Cryptominer domains | MIT |
| Unified Hosts — StevenBlack | <https://github.com/StevenBlack/hosts> | Social/NSFW/ad domains | MIT |
| DynX-AntiBan-Domains — MrDevAnony | <https://github.com/MrDevAnony/DynX-AntiBan-Domains> | Sanctioned domains | MIT |
| ir-sanctioned-domain — filteryab | <https://github.com/filteryab/ir-sanctioned-domain> | Sanctioned domains | All rights reserved (public list) |
| Psiphon signed server list | <https://s3.amazonaws.com//psiphon/web/mjr4-p23r-puwl/server_list_compressed> | `psiphon_servers.dat` (published 2026-12-13) | Signed public list; Psiphon marks |
| CatNG public resolver seed list | this repository | `default_resolvers.txt` (independently compiled from public provider documentation) | GPL-3.0 |
| Translation contributors | `platform/android/app/src/main/assets/translators.json` | UI translations (13 locales) | See in-app Translators page |

### Aether Rust and native third-party notices

Aether embeds the Rust standard library and its Rust crates (including `tokio`, `reqwest`, `quiche`, `boring`/BoringSSL, `ring`, `boringtun`, `arti-client`/`tor-*`, `serde`, `quinn`/`h3`, `flate2`, `zstd`, `brotli-decompressor`, `snow`, and others). The complete generated list with versions, license expressions and full license texts is preserved in [`platform/android/third-party/aether/THIRD-PARTY-NOTICES.txt`](../platform/android/third-party/aether/THIRD-PARTY-NOTICES.txt) and in the in-app license page. Psiphon's and Lyrebird's Go module notices are preserved in [`platform/android/third-party/psiphon-tunnel-core/THIRD-PARTY-NOTICES.txt`](../platform/android/third-party/psiphon-tunnel-core/THIRD-PARTY-NOTICES.txt) and [`platform/android/third-party/lyrebird/THIRD-PARTY-NOTICES.txt`](../platform/android/third-party/lyrebird/THIRD-PARTY-NOTICES.txt). CottenDns third-party notices are in [`platform/android/dns-engines/licenses/CottenDns-THIRD_PARTY_NOTICES.md`](../platform/android/dns-engines/licenses/CottenDns-THIRD_PARTY_NOTICES.md). Thefeed's bundled client carries its own upstream Go/web dependencies; see the Thefeed repository and `THIRD_PARTY_NOTICES.md` for the full compliance notes.
