# CatNG for Android

CatNG is a modern, black-themed fork of [PattNG](https://github.com/patterniha/PattNG) (itself a fork of [v2rayNG](https://github.com/2dust/v2rayNG)). It keeps PattNG's complete engine and features, bundles every native core inside the APK, and replaces the visual identity with a clean, modern near-black design: white typography, an emerald signal accent and no cat motifs.

- **Application ID:** `com.catng.app` (`com.catng.app.fdroid` for the F-Droid flavor)
- **Version:** `1.2.0` (versionCode base `3` → Play Store `4000003`; F-Droid codes are `5000000 + 100 * base + abi`, where `arm64-v8a=1`, `armeabi-v7a=2`, `x86_64=3`, so 1.2.0 uses `5000301`/`5000302`/`5000303`)
- **SDK:** min 29, target 37, compile 37.1 (`release(37) { minorApiLevel = 1 }`)
- **Language / UI:** Kotlin, Jetpack Compose (Material 3), Vazirmatn font (Latin + Persian), RTL-ready, phone + Android TV UIs

## What CatNG changes

### Design system

- **Palette:** near-black neutral surfaces `#09090B`, `#121214`, `#18181B`, `#27272A` (dark) and `#FAFAFA` / white cards (light), white / zinc typography, emerald signal accent `#4ADE80` (dark primary) / `#047857` (light primary), secondary tinted to the emerald family, amber tertiary, emerald ping and blue config-type labels. Gradient accents run `#4ADE80 → #10B981`. Scheme definitions live in `ui/mobile/compose/Theme.kt`; **the app opens in dark mode by default** (`DEFAULT_THEME_MODE = "2"`).
- **Typography:** bundled `Vazirmatn` (Regular, Medium, SemiBold, Bold) under `res/font/`, mapped through `CatTypography` so Persian and Latin text share one voice. `montserrat_thin.ttf` is retained with its SIL OFL 1.1 notice as well.
- **Shapes:** rounded modern corners (10 / 14 / 20 / 28 / 36 dp) via `CatShapes`.
- **Brand assets:** neutral "C" monogram icon with an emerald bolt (`ic_brand_mark_24dp`, vector adaptive + monochrome launcher layers, round icon and TV banner in `res/drawable/ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `ic_banner_foreground.xml`, `res/mipmap-anydpi/*.xml`); all old cat PNGs, the paw drawable and the paw background were removed.
- **Icons:** Material-style vector drawables throughout dropdown menus, share menus, routing pickers, asset/import menus and app pickers.
- **Material You:** dynamic color is **off by default** so the CatNG palette always shows (it can still be enabled in Settings → Dynamic color). `ThemeManager` persists the choice.
- **Status bar / window backgrounds** and notification accent colors match the palette.

### Thefeed, resolver lists and Aether menu

- **Thefeed:** new sidebar section with its own profiles and five public defaults, `thefeed://` link/QR import and share, active profile switching, resolver-bank merge prompt, optional app passcode and a dark WebView reader (Feed, Mirror, Chat, Telegram, Resolvers, Settings). `libthefeed_client.so` v0.46.1 is bundled per ABI and started as a loopback-only subprocess with a random per-launch Basic-auth password.
- **Resolver lists:** sidebar **Resolvers** section, saved lists, New Resolver page (`Remark *`, resolver list, scan button, log panel), UDP scanning with latency ordering, and a resolver-list picker in the DNS profile editors (with `New` and `Custom (inline)`). The built-in list is CatNG's own independently compiled seed list; no WhiteDNS asset is copied. Clipboard/QR import remains interoperable with WhiteDNS `whitedns.profile` v1 links for the four engines.
- **Add menu:** the `+` → Add manually menu includes **Aether**, **UAC** (UAC Xray/Tor/PoW/Direct) and **DNS** categories.
- **Privacy and notices:** independent `PRIVACY.md` at the repository root (the About screen opens the CatNG policy, not v2rayNG's), plus `THIRD_PARTY_NOTICES.md` and `third-party/` with AGPL source offer, Rust/Go notices, GeoIP provenance and the old-release audit.

### UAC engines (Xray, Tor, PoW, Direct)

CatNG adds a **UAC** category to `+` → Add manually with four profile types:

- **UAC Xray**: fetches a vless:// or trojan:// uplink from the UAC Free-Configs feed (or uses a link you paste) and runs it on the bundled CatNG Xray core.
- **UAC Tor**: runs the bundled UAC `libtor.so` + `libwebtunnel.so` with bundled UAC bridges/GeoIP assets and optional exit-country / custom bridge settings.
- **UAC PoW**: runs the bundled UAC Aether-based WARP/MASQUE core (`libuacaether.so`) through a small CatNG JNI bridge, with protocol, MASQUE transport, scan mode and HTTP/2 fragmentation options.
- **UAC Direct**: runs the bundled UAC Direct core (`libDirect.so`) through its JNI bridge with transport and scan-mode options.

Each profile requires `Remark *`, stores engine options in `ProfileItem.uacOptions`, runs on the loopback SOCKS port `10821` (except UAC Xray, which uses the main Xray core), and integrates with CatNG's VPN/proxy/root services. Native cores are pinned from UAC SNI Spoofer commit `d87e25e2bf704a6173cdf589f2ea26874a2f2cad`; licenses, additional terms and notices are in `third-party/uac/` and `THIRD_PARTY_NOTICES.md`.

### DNS tunnel engines (`dns-engines/`)

CatNG bundles four DNS tunnel engines and adds them as ordinary profile types:

- **MasterDNS** (`masterdns://`), **StormDNS** (`stormdns://`) and **CottenDNS** (`cottendns://`) are built unmodified from their MIT upstream `cmd/client` sources; CottenDNS exposes all upstream legacy/CottenMax options in its editor.
- **Soar** (`soar://`) runs CatNG's own `soar-client` wrapper around the Apache-2.0 Soar Go client library, exposing a local SOCKS5 proxy.

Build script and pinned upstream commits: [`dns-engines/README.md`](dns-engines/README.md). License notices: `dns-engines/licenses/` and `app/src/main/assets/open_source_licenses.html`. Engines are packaged as `jniLibs` per ABI and run as child processes listening on `127.0.0.1:10820`; Xray reaches them through an ordinary SOCKS outbound.

### Redesigned screens (Compose)

- `MainDrawer.kt` — neutral surface header with "C" monogram tile and version, thin group dividers and rounded icon-chip nav items; no Telegram or donation entries.
- `MainTopBar.kt` — clean title, search, add and overflow.
- `MainBottomBar.kt` — rounded track with a neutral idle / emerald active knob, play/stop icon and two-line auto-shrinking status message; tap opens the current-server test screen.
- `MainGroupTab.kt` — pill-style group tabs with translucent count badges, selected pill filled with `primary`; keeps `EqualOrNaturalTabsLayout`, tab bring-into-view and accessibility roles.
- `MainServerPager.kt` — rounded server cards (`18 dp`, `surfaceContainerLow`, selected card emerald-tinted + `primary` outline), bolt badge tinted by protocol family, subscription badge, tinted ping pill, and an empty state ("No servers yet" + neutral server tile, `empty_server_list`, `empty_server_list_hint`) plus `empty_search_result`.
- `MainDialogs.kt` — delete confirmations only.
- `MainScreen.kt` — flat near-black background behind the main scaffold.
- `ScannerActivity.kt` — full-bleed live camera edge-to-edge behind a dark scrim with a rounded-square cutout, thick white corner brackets, dotted halo, "Cancel" pill, centered "Scan Code" title, hint, ghost "Paste Link" pill (reads the clipboard and returns the link as scan result) and compact translucent torch/gallery buttons. CameraX + ZXing decoding is unchanged.

### Removed from upstream

- PattNG's donation page, author donation wallets, author Telegram ID and Telegram channel destination were removed from the app (`AppConfig.kt`, `MainContract.kt`, `MainViewModel.kt`, `MainActivity.kt`, `AboutViewModel.kt`, `MainDrawer.kt`); personal wallets/channels of PattNG's author are intentionally not part of CatNG. The open-source/attribution links in the About screen remain, and About now lists linked credits for PattNG, v2rayNG, Xray-core, AndroidLibXrayLite, Aether, Psiphon tunnel core, hev-socks5-tunnel, Vazirmatn, v2ray-rules-dat, Loyalsoldier/geoip, v2fly/geoip and v2fly/domain-list-community.
- Old PattNG logo drawable removed.

### Rebranding

- App name, notification channel, log file name, widget/launcher labels, shortcuts, arrays and F-Droid metadata now say **CatNG**, across all 13 bundled locales (`en`, `zh-rCN`, `zh-rTW`, `vi`, `ru`, `fa`, `ar`, `az`, `bn`, `bqi-rIR`, `pt-rBR`, `pt-rPT`, `ps`).
- `Utils.isXray()` matches `com.catng.app` (plus legacy v2rayNG/PattNG IDs).
- In-app update check and promotion links point at the CatNG GitHub repository (`AppConfig.APP_URL`, `AppConfig.APP_API_URL`).
- Kotlin namespace stays `com.v2ray.ang` (source compatibility with upstream); only `applicationId` changed.

### Platform compatibility

- **Android 16 / 17 16 KB page-size devices:** the bundled prebuilt `.so` files are ~4 KB aligned, so `<application android:pageSizeCompat="enabled">` is set in `AndroidManifest.xml`. On API 37.1 the app launches normally in compatibility mode with no "not compatible" dialog. Re-check this flag if the native libraries are ever rebuilt with 16 KB ELF alignment.
- `AndroidManifest.xml` declares `ACCESS_LOCAL_NETWORK` for Android 16+ local-network features.

## Bundled native cores

No core is downloaded at runtime; every supported ABI ships its own libraries in the APK.

| Component | File(s) in `app/libs/` | Source / version |
| --- | --- | --- |
| Xray core (VLESS, VMess, Shadowsocks, SOCKS, HTTP, Trojan, WireGuard, Hysteria2, custom JSON) | `libv2ray.aar` → `libgojni.so` per ABI | AndroidLibXrayLite `v26.12.15` (commit `ca3a0d624f3c2080f82af52d70cf58490557e754`, PattNG fork of 2dust/AndroidLibXrayLite), xray-core `v26.12.15` (MPL-2.0) |
| Aether (Cloudflare WARP / MASQUE) | `<abi>/libaether.so` | Aether `v2.5.2` (commit `3834cfa5d74a01fee14f8bbd1c301f1663073e30`; AGPL-3.0-only; exact source link in `THIRD_PARTY_NOTICES.md`) |
| Psiphon | `<abi>/libpsiphon-tunnel-core.so` | `CluvexStudio/psiphon-tunnel-core` commit `83aa73b9b982e7421e00117f5b0c5aceb5dda452` (GPL-3.0) |
| Lyrebird (obfs4 / meek) | `<abi>/liblyrebird.so` | Tor Project Lyrebird commit `fc105a03c0e0` (BSD-3-Clause; see Aether build script) |
| hev-socks5-tunnel (TUN → SOCKS5) | `<abi>/libhev-socks5-tunnel.so`, `<abi>/libhevsockstun.so` | `heiher/hev-socks5-tunnel` commit `74a76b9eca60f34b72f333f8664d353a0c9adf20` (v2.21.0, MIT) |

Additional bundled assets (`app/src/main/assets/`): `geoip.dat` and `geosite.dat` (FDeghy/Iran-v2ray-rules snapshot), `geoip-only-cn-private.dat` (exact Loyalsoldier/geoip release `202612111518`), `psiphon_servers.dat`/`psiphon_servers.stamp` (signed Psiphon list, published 2026-12-13), `default_resolvers.txt` (CatNG's own compiled public seed list), `open_source_licenses.html`, routing templates, `v2ray_config*.json`, translators list. Exact hashes and licenses are in `THIRD_PARTY_NOTICES.md`.

**Supported ABIs:** `arm64-v8a`, `armeabi-v7a`, `x86_64`. `x86` is not built because the PattNG release APK does not ship working Aether / Psiphon / Lyrebird libraries for it.

The native libraries are unmodified prebuilt artifacts from their upstream projects and remain under their respective licenses. Full texts and preserved third-party notices are in `third-party/` and `app/src/main/assets/open_source_licenses.html`; the Aether AGPL corresponding-source offer is in `THIRD_PARTY_NOTICES.md`. CatNG is not affiliated with or endorsed by the Aether project, CluvexStudio, Psiphon, or the Tor Project. The old August 2026 MIT-only snapshots are license-incompatible and must not be distributed; see the audit in `THIRD_PARTY_NOTICES.md`.

## Features kept from PattNG

- Xray profiles for VLESS, VMess, Shadowsocks, SOCKS, HTTP, Trojan, WireGuard, Hysteria2, custom JSON.
- Aether / Cloudflare WARP profiles and key registration, Psiphon profiles, MASQUE, ECH, fragment, mux, TLS options.
- Subscriptions: add/edit/delete/update, auto-update interval, subscription groups, remarks uniqueness, entry/exit proxies, filters, override address/port, insecure HTTP toggle, share links.
- Routing: custom routing rules and rule-sets, per-app proxy, domain sniffing, local DNS / fake DNS, IPv6, routing templates.
- Utilities: QR scan/import, clipboard import, share, real-delay / TCPing tests, Logcat viewer, backup/restore (local + WebDAV), in-app updates, Tasker shortcuts, phone & Android TV interfaces.
- 13 UI locales including Persian (`fa`, RTL) and per-app language selection.

## Build

Requirements: JDK 17+ (built with JDK 25), Android SDK with platform `android-37.1` (`platforms;android-37.1`), Gradle wrapper 9.9.x (downloaded automatically). NDK `27.2.12479018` is only needed if the Gradle `strip` step runs.

PowerShell:

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
Set-Location platform\android

# Unit tests (JVM) + debug APKs for all three ABIs
.\gradlew.bat :app:testPlaystoreDebugUnitTest :app:assemblePlaystoreDebug `
  "-PABI_FILTERS=arm64-v8a;armeabi-v7a;x86_64" --console=plain

# F-Droid flavor
.\gradlew.bat :app:assembleFdroidDebug `
  "-PABI_FILTERS=arm64-v8a;armeabi-v7a;x86_64" --console=plain
```

- `-PABI_FILTERS` accepts a `;`-separated subset, e.g. `-PABI_FILTERS=arm64-v8a` rebuilds only one split.
- `-PcatngVersion=1.2.1` overrides the version name (default `1.2.0`).
- Outputs: `app/build/outputs/apk/playstore/debug/CatNG_<version>_<abi>.apk` and `.../fdroid/debug/CatNG_fdroid_<version>_<abi>.apk`.

Measured on this machine (debug builds, 2026-12-21):

| APK | Size |
| --- | --- |
| `CatNG_1.0.0_arm64-v8a.apk` | 101,845,033 bytes (~97.1 MiB) |
| `CatNG_1.0.0_armeabi-v7a.apk` | 102,602,945 bytes (~97.9 MiB) |
| `CatNG_1.0.0_x86_64.apk` | 106,188,439 bytes (~101.3 MiB) |
| `CatNG_fdroid_1.0.0_arm64-v8a.apk` | 101,845,237 bytes (~97.1 MiB) |

The size comes from the fully bundled cores (mainly `libv2ray.aar` ~58 MiB and Psiphon ~20–22 MiB per ABI).

## Tests

- `:app:testPlaystoreDebugUnitTest` (CatNG 1.2.0 re-verified 2027-01-01): **1187 tests, 0 failures, 5 skipped** across 115 suites.
  - `RootProcessRunnerTest` (4 tests) drives `sh`, `sleep` and `head`; it is annotated `@EnabledOnOs(OS.LINUX, OS.MAC)` so it is skipped on Windows instead of failing with `CreateProcess error=2`. Run it on Linux/macOS for full root-runner coverage.
  - 1 further test is skipped by upstream design.
- Release build (`:app:assemblePlaystoreRelease`, R8 off) and F-Droid debug build were also compiled successfully.
- CatNG 1.2.0 debug x86_64 build was verified on an API 37.1 emulator: About shows the CatNG privacy-policy link and pinned Aether source summary, and the rebuilt open-source license dialog loads with the full notices.

## Verified on device

Verified on an Android 16 (API 37.1, 1080×2400, 420 dpi) x86_64 emulator:

- Launcher icon and app label, main screen in English (dark / light) and Persian RTL (dark / light).
- Drawer header with "C" monogram, nav items, no donation/Telegram entries.
- Connect / disconnect: VPN permission dialog → `CoreVpnService` foreground service starts → emerald knob + stop icon + two-line status; stopping returns to "Not connected".
- Subscription import over HTTP: added a subscription, fixed URL, tapped **Update subscription** → 5 profiles imported (2 VMess, VLESS, Trojan, Shadowsocks) into a new group; group tab bar shows `Default` + `Saffron Club (5)`; server cards render protocol labels, masked address and bolt badges in light and dark.
- QR scanner "Scan Code" screen verified in English and Persian (full-bleed preview, scrim cutout, bracket corners, dotted halo, Cancel / Paste Link pills, clipboard-empty toast, gallery button and torch toggle); About screen with linked credits in English and Persian; Settings in Persian dark / light; empty state, delete-confirmation dialog and snackbar.
- No 16 KB page-size compatibility dialog on API 37.1.

Note: the prebuilt Xray/Aether/etc. cores could not be tested against a real remote server from the emulator; end-to-end tunneling needs a real profile on a device.

## License & credits

CatNG is licensed under the **GNU General Public License v3.0** (see the repository root `LICENSE`). It is based on:

- [PattNG](https://github.com/patterniha/PattNG) by patterniha — GPL-3.0 (fork of v2rayNG)
- [v2rayNG](https://github.com/2dust/v2rayNG) by 2dust — GPL-3.0
- [AndroidLibXrayLite](https://github.com/patterniha/AndroidLibXrayLite) / [Xray-core](https://github.com/XTLS/Xray-core)
- [Aether](https://github.com/patterniha/Aether/tree/3834cfa5d74a01fee14f8bbd1c301f1663073e30) (v2.5.2, AGPL-3.0-only), [Psiphon tunnel core fork](https://github.com/CluvexStudio/psiphon-tunnel-core) / [Psiphon](https://psiphon.ca), [Lyrebird](https://gitlab.torproject.org/tpo/anti-censorship/pluggable-transports/lyrebird), [hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel) (heiher)
- [Thefeed](https://github.com/sartoopjj/thefeed) by Sarto — MIT
- [UAC SNI Spoofer](https://github.com/Floxu1/UAC-SNI-Spoofer-Android) by Floxu1 (behroozuac) — AGPL-3.0-only (UAC Xray, Tor, PoW and Direct engines)
- [Vazirmatn](https://github.com/rastikerdar/vazirmatn) font by Saber Rastikerdar and Montserrat Thin (SIL Open Font License 1.1)

Third-party licenses, exact GeoIP/Geosite provenance, the Aether AGPL source offer, Rust/Go third-party notices, the WhiteDNS asset-license note and the old MIT release audit are documented in [`../THIRD_PARTY_NOTICES.md`](../THIRD_PARTY_NOTICES.md) and reproduced in `app/src/main/assets/open_source_licenses.html`. The independent CatNG privacy policy is in [`../../PRIVACY.md`](../../PRIVACY.md).
