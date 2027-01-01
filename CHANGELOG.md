# Changelog

All notable changes to **CatNG** will be documented in this file.

## [Unreleased]

## [1.4.0] - 2027-01-01

### Added - Android setup, region routing and ZedSecure appearance

- Added a first-run setup flow (`ui/setup/SetupFlow.kt`, shown from `MainActivity` until finished)
  with steps adapted from ZedSecure: welcome and language (now including Español), country/region
  detection from SIM, mobile network, system language and an online lookup with a searchable
  country list, routing options (direct local traffic, **Block ads**, block QUIC, direct BitTorrent,
  proxy everything) with a live rule preview, appearance (design, theme, palette, dynamic color,
  AMOLED black and connect control) and a ready summary. Setup can be run again from Settings.
- Added region routing presets (`SetupManager.kt`, `SetupRouting`) ported from ZedSecure's
  `RoutingPresets.forRegion` for Iran, China, Russia and other countries, plus an in-place
  "Block ads" switch in Settings > Interface that adds or removes the
  `geosite:category-ads-all` rule without touching the rest of the routing list.
- Copied ZedSecure's Bento palette definitions and exact tonal/mono palette generation
  (`ZedBentoPalettes.kt`, using material-color-utilities) into CatNG Android: CatNG Emerald, Brand
  (Lime), Accent, Pastel, Vivid, Mono, Citrus, Matcha, Neon, Pistachio, Ocean, Sunset and Berry,
  with a palette picker in Settings and setup. Added AMOLED black and dynamic-color seeding.
- Added appearance designs modelled on ZedSecure's designs (`BentoDesigns.kt`): Bento, Pixel,
  Classic, Liquid Glass and Noir, with Glass and Noir colour values taken from ZedSecure's
  `GlassPalette`/`NoirPalette`, plus design-aware corner shapes.
- Added six Home connect controls (`BentoConnectStyles.kt`): the existing Slide bar plus Morph,
  Button, Rail, Hold and Tile, selectable in Settings and setup.
- Ported ZedSecure's visual recipes into the design layer: Glass rim lights, inner highlights, the
  Live glass wallpaper and capsule dock (`ZedDesignKit.kt`, `BentoComponents.kt`, `BentoDock.kt`),
  Noir's accent glow and sharp outlined panels, and design-aware card, dock and corner styling so
  switching Bento / Pixel / Classic / Liquid Glass / Noir restyles the whole app.
- Added dedicated Home screens for each design (`ZedHomeScreens.kt`): a Liquid Glass large-title
  layout with translucent modules, a Noir editorial layout with hairline rows and monospace numbers,
  a Material 3 Expressive Pixel layout with tonal hero and stat cells, and a Classic flat card layout.
- CatNG for Windows now ships alongside this release as `CatNG_1.4.0_windows-x64.zip`, built from
  the ZedSecure desktop base with CatNG's Aether, UAC, Thefeed and DNS engines.
- Added `values-es` strings for the new setup, routing, palette and connect strings so Spanish can
  be picked in the app language list.

### Added - CatNG for Windows

- Added the Windows x64 client in `platform/windows`, built from the ZedSecure desktop base
  (CluvexStudio, AGPL-3.0) with CatNG branding, icon, Bento interface, About links, a **Credits**
  tile board and CatNG's README/NOTICE/third-party notices.
- Added CatNG's four UAC engines to the desktop app: **UAC Xray** (patched Xray over a
  vless:// or trojan:// uplink), **UAC Tor** (patched Tor with WebTunnel/obfs4 bridges), **UAC PoW**
  and **UAC Direct** (bundled native cores run in-process as loopback SOCKS engines), with an
  editor, Add-server entries and import/export through CatNG links.
- Added CatNG's DNS tunnel engines to the desktop app: MasterDNS, **StormDNS**, **CottenDNS** and
  **Soar** with their TOML/JSON configs, resolver lists, engine editor, share links
  (`masterdns://`, `stormdns://`, `cottendns://`, `soar://`, WhiteDNS profile payloads) and
  desktop runners.
- Added **Thefeed** to the desktop app: the bundled `thefeed-client` starts on loopback with the
  five default profiles seeded, and opens its reader/messenger in the system browser; a Settings
  page shows its status, data folder, start/stop and open actions.
- Bundled the CatNG Windows engines with pinned download/build scripts
  (`tools/get-catng-cores.sh`, `tools/build-catng-go-engines.sh`) and recorded their licences in
  `platform/windows/third-party/`, `platform/windows/NOTICE` and `docs/CREDITS.md`.

## [1.3.1] - 2027-01-01

### Fixed - In-place dock tabs and release signing

- Switching between dock tabs now reuses the existing screen instead of opening a new page: the
  destination activity is brought to the front with no transition animation and is not finished, so
  its scroll position, Settings detail page, search and other state stay as they were. Home and
  Configs keep their scroll positions across tab switches through Compose saveable state.
- Release APKs for 1.3.1 are built from the `release` variant and signed with the CatNG release key
  (credentials stay outside the repository in `platform/android/local.properties`, which is
  gitignored); debug builds keep using the debug key.

## [1.3.0] - 2027-01-01

### Added - Bento UI redesign

- Rebuilt the phone UI as a Bento-inspired tiled app: a calm Home with token-styled cards, a core-aware animated Canvas scene (X-ray room for Xray profiles, heaven gate for Aether, rotating vault rings for UAC, resolver-root constellation for DNS, quiet emblem when idle), session/data and live speed tiles with sparklines, fastest-pick rows and a status/error strip.
- Added a floating bottom dock shared by Home, Configs, Resolvers, Thefeed, Subscriptions, Routing, Per-app and Settings, with **Settings > Navigation** to choose and reorder up to five tabs (Home and Settings stay fixed), persisted across launches.
- Added `BentoSlideToConnect` on both Home and Configs (drag or tap to connect/disconnect, dashed connecting wave, haptics, RTL and reduced-motion support) and kept current-server testing on the Home ping pill and Configs status pill.
- Turned Settings into a searchable Bento tile hub with long-press edit mode (drag reorder, resize Small/Wide/Tall, hide, add hidden tiles sheet, reset) persisted locally, and split the six settings groups plus Navigation into in-activity detail pages with every existing preference binding, validator, root check and system-VPN action retained.
- Restyled Configs (group tabs, pager, server cards, add/more menus), Resolvers, Thefeed, Subscriptions, Routing, Per-app, config editors and shared form/settings rows with Bento surfaces, pills, rounded fields and tonal icon badges. All existing config types, editors, DNS options and `ResolverListPicker` are unchanged.
- Added new Bento strings to English and Persian only (other locales fall back to English); no new Gradle dependencies, no native code changes, and CatNG's GPL-3.0/PattNG/v2rayNG credits are untouched.
- Rebuilt the About credits as a Bento tile board whose tile size and color follow each contribution: CluvexStudio (Aether core and ZedSecure) leads with the full-width accent tile, followed by patterniha and PattNG, Thefeed, UAC and the DNS cores, then every previous credit (v2rayNG, Xray-core, AndroidLibXrayLite, Psiphon, hev-socks5-tunnel, CatNG soar-client, Vazirmatn, routing/GeoIP data and the rest). README and `docs/THIRD_PARTY.md` now carry the same special thanks and ZedSecure layout-inspiration note.
- Added a light-theme scrim on the Home core-scene card so white stage text stays readable on every scene; Light, Dark, Follow system and dynamic color modes were verified on the API 37 emulator.

### Added - UAC engines (Xray, Tor, PoW, Direct)

- Added a **UAC** category to the `+` → Add manually menu with four UAC engine profiles, each with `Remark *` and engine-specific settings:
  - **UAC Xray**: fetches/selects a real `vless://` or `trojan://` config from the UAC Free-Configs feed (or a user link) and runs it on the bundled Xray core.
  - **UAC Tor**: runs the bundled UAC `libtor.so` + `libwebtunnel.so` with UAC bridge and GeoIP assets, optional exit country/transport/custom bridges, on loopback SOCKS port `10821`.
  - **UAC PoW**: runs the bundled UAC Aether/WARP core `libuacaether.so` through a new CatNG JNI bridge with protocol, MASQUE transport, scan mode and HTTP/2 fragmentation settings.
  - **UAC Direct**: runs the bundled UAC Direct core `libDirect.so` through its JNI bridge with transport and scan-mode settings.
- Integrated the native UAC engines into the normal CatNG runtime: `UacCore`/`UacDependency`/`UacCoreManager`, loopback SOCKS outbound routing, VPN/proxy/root session start/stop/exit handling, warm-up and status reporting, policy-group conflict handling, and UAC-aware latency handling.
- Bundled UAC native libraries and Tor bridge/GeoIP assets for `arm64-v8a`, `armeabi-v7a` and `x86_64`; added UAC attribution to About, the README Credits/license table, `THIRD_PARTY_NOTICES.md`, and the rebuilt in-app `open_source_licenses.html` (including UAC AGPL-3.0, UAC Direct additional terms, quiche BSD-2-Clause, smoltcp 0BSD and UAC third-party notices).
- Updated `MainAddMenuTest` and added `UacProfileOptionsTest`; debug x86_64 verified on the API 37.1 emulator: UAC menu/editors, UAC Xray feed fetch/save/connect, UAC Tor process start/stop, UAC PoW identity provisioning/start, and UAC Direct identity provisioning/route validation/SOCKS start.

### Fixed - Licensing, privacy and data provenance

- Rebuilt `platform/android/app/src/main/assets/open_source_licenses.html` from the actual resolved runtime dependencies and bundled components, removing stale entries (Firebase, RxJava, Play Services, old Support Library, etc.). Added full GPL-3.0, AGPL-3.0, LGPL-3.0, MPL-2.0, Apache-2.0, BSD-3-Clause, OFL-1.1, CC BY-SA 4.0, MMKV, its third-party notices, and DNS/Thefeed notices. The app now lists 202 Apache-2.0 Maven artifacts plus `com.tencent:mmkv-static` (BSD-3-Clause) from `playstoreReleaseRuntimeClasspath`.
- Added `THIRD_PARTY_NOTICES.md` and `platform/android/third-party/` with exact source pins, full license texts, Aether AGPL-3.0 corresponding-source offer and Rust/third-party notices, Psiphon/Lyrebird notices, and the old Aug 2026 MIT release audit. The Aether About link now points at the exact bundled commit (`3834cfa5...`), with an explicit non-affiliation/non-endorsement statement.
- Added an independent CatNG privacy policy (`PRIVACY.md`) covering local data, network requests, Android `VpnService` traffic handling, permissions, backups and deletion; About now opens the CatNG policy instead of v2rayNG's `CR.md` (`AppConfig.APP_PRIVACY_POLICY`).
- Documented exact provenance and licenses for `geoip.dat`/`geosite.dat` (FDeghy/Iran-v2ray-rules snapshot with SHA-256; GPL-3.0 plus upstream data licenses) and `geoip-only-cn-private.dat` (exact Loyalsoldier/geoip release `202612111518`, CC BY-SA 4.0).
- Replaced the previously copied WhiteDNS `default_resolvers.txt` asset with CatNG's independently compiled public resolver seed list, and documented WhiteDNS's source-available/proprietary license and the interoperability-only import parser.

### Added - Thefeed

- Added a **Thefeed** section next to Subscriptions with its own profile list, separate from VPN/DNS profiles: add, edit, delete, pick the active profile, import a `thefeed://` link from the clipboard or a QR code, and share a profile as a link or QR code. First run ships Thefeed's five public default profiles and its resolver preset.
- Bundled Thefeed `v0.46.1` as `libthefeed_client.so` for `arm64-v8a`, `armeabi-v7a` and `x86_64`, started lazily as a loopback-only subprocess (`127.0.0.1`, per-launch random Basic-auth password, stale-process cleanup). Added the `ThefeedManager` API client and the full reader in a dark WebView (Feed, Mirror, Chat, Telegram, Resolvers, Settings) with back handling, file chooser, fullscreen video, crash recovery, media open/share/save, language sync and an optional app passcode.
- Added Thefeed attribution (MIT, Copyright 2026 Sarto) to About, `AppConfig.THEFEED_URL`, the open-source license notice and English/Persian strings.

### Added - Resolver lists, WhiteDNS imports and Aether add menu

- Added a **Resolvers** (`ریزولور`) sidebar section styled like Subscriptions: it lists resolver lists with a `+` button that opens a **New Resolver** page with `Remark *`, `Resolver list`, a **Scan for resolvers** button and an Aether-style log panel. Scanning probes the listed resolvers over UDP and keeps the ones that answer (ordered by latency). Custom lists can be edited and deleted.
- The built-in **Default Resolver** list ships CatNG's own compiled public resolver seed list (`assets/default_resolvers.txt`); no WhiteDNS asset is copied or redistributed (see the licensing fixes above).
- DNS tunnel profiles (MasterDNS, StormDNS, CottenDNS, Soar) now have a **Resolver list** picker in their editor; it previews the chosen list and offers **New** to create and select a list without leaving the editor. Lists are stored separately and resolved when the profile runs, so updating a list updates every profile that uses it.
- Clipboard/QR import now accepts WhiteDNS's official profile links (`masterdns://`, `stormdns://`, `cottendns://`, `soar://` with a base64url `whitedns.profile` v1 JSON payload) for all four engines, mapping WhiteDNS's Cotten/CottenMax and Soar settings into CatNG's options. CatNG's compact links are still accepted as a fallback.
- Added an **Aether** category to the `+` → Add manually menu and moved the Aether profile option into it.

### Changed - PattNG 2.4.9-P86 upstream port

- Ported PattNG `2.4.9-P86` (`7698fc97`) on top of `2.4.6-P83`, keeping CatNG's identity, bundled native cores, DNS engine profiles, subscription semantics and redesign intact.
- Added Xray Mux support (TCP/UDP/QUIC concurrency, reuse and XUDP settings) and the matching Mux settings screen and strings; added `CoreOutboundBuilderMuxTest` coverage for generated Mux config.
- Replaced `blackhole` outbound generation with a `freedom` outbound plus a blocking routing rule, migrated the default configs and templates, and updated related routing tests.
- v2rayN imports now assign the destination subscription and preserve load-balancing strategy and unfinished outbound values; added compatible Base64 decoding/encoding utilities (`Base64Util` with tests) and stricter import URL/format validation.
- Aether editor and config updates: MASQUE SNI, fingerprint, padding, Psiphon countries, stale Gecko packet size clearing, and TCP/KCP header reset.
- Phone and TV fixes: QR imports survive activity recreation, QR scan memory limits, cached profile reuse across groups, process-scoped routing rules skip, app-specific routing exceptions, TV pending settings/service changes, TV outbound editor (D-pad, Batch 8), TV QR/about/updates/logcat/backup improvements, retry for missing Geo assets, certificate lookup guard, XHTTP extras filtering, displayed log retention, off-main-thread backup archive creation, WebDAV restore/save fixes, and certificate/asset preservation.
- Evaluated `1bb4906d` (default direct DNS `223.5.5.5` → `8.8.8.8`) separately: not adopted as-is because CatNG's defaults are already international (`DNS_PROXY = https://8.8.8.8/dns-query`, `DNS_VPN = 8.8.8.8`, `DNS_DIRECT = localhost`). Kept CatNG's existing dependency versions (`coreKtx 1.19.1`, `activity 1.13.0`, `coil 3.6.3`, ZXing `3.6.0`) because the upstream bumps are not available in the local Google Maven cache.

### Added - DNS tunnel profiles and `+` menu redesign

- Redesigned the main `+` button and its menu: the button is now an emerald signal disc with a rounded dark plus, and it opens a level-switching dropdown with **Import** (`وارد کردن`: QR code, clipboard, local file) and **Add manually** (`افزودن دستی`: Proxy protocols, Structures, DNS), with a Back row on every submenu instead of nested menus. Other screens keep the plain add icon (`ic_add_plain_24dp`).
- Added four DNS tunnel engine profile types, selectable as normal configs: **MasterDNS**, **StormDNS**, **CottenDNS** and **Soar**, each with its own editor, required fields marked `*`, validation, share links and QR/clipboard/file/subscription import (`masterdns://`, `stormdns://`, `cottendns://`, `soar://`).
- Bundled static native engine executables for `arm64-v8a`, `armeabi-v7a` and `x86_64`: `libmasterdns_client.so`, `libstormdns_client.so`, `libcottendns_client.so` (built from the MIT upstream clients, aligned for 16 KiB page devices) and `libsoar_client.so` (CatNG's own SOCKS5 wrapper around the Apache-2.0 Soar client library). Sources, pinned commits, build script and license notices live in `platform/android/dns-engines/`.
- DNS profiles now behave like ordinary configs at runtime: they run through the daemon (`DnsCoreManager`), report connecting/running/stopped state, show engine logs in Logcat, connect over VPN / proxy-only / root services through Xray, work as policy-group members, routing targets/fallbacks and proxy-chain hops, can be latency-tested, backed up and restored. Engines listen on loopback port `10820`, which is checked and refused if taken before Xray starts.
- CottenDNS editor exposes the full upstream options: tunnel mode (`legacy` / `cottenmax`), config presets, resolver IP/transport/qname/query-type overrides, adaptive and hard rate limits, timing jitter, encrypted resolver TLS fields, and the CottenMax block (standby domains, hold/failover/window/inflight/session limits, FEC, padding, discovery and cache options) with engine validation rules. Soar editor exposes transport, explicit resolvers, discovery and all tunnel tunables.
- Added English and Persian strings for the new menu, DNS forms, errors and credits; About now links and credits MasterDnsVPN, StormDNS, CottenDns, Soar and CatNG `soar-client`, and `open_source_licenses.html` includes their notices.

### Verified - DNS profiles and `+` menu

- `:app:testPlaystoreDebugUnitTest`: 110 suites, 1146 tests, 0 failures, 5 skipped (4 POSIX-shell Windows skips and 1 upstream skip); includes `soar-client` Go tests for the wrapper's config, SOCKS5 relay and resolver cache.
- `:app:assemblePlaystoreDebug` and `:app:assembleFdroidDebug` build for `arm64-v8a`, `armeabi-v7a`, `x86_64` and universal splits; engine binaries are 16 KiB page aligned (`p_align 0x4000`).
- Emulator checks (API 37.1, x86_64): `+` icon/menu levels in English and Persian light/dark (Import, Add manually, Proxy protocols, Structures, DNS, Back rows), StormDNS/CottenDNS/Soar editors with required markers and validation, CottenMax section per tunnel mode, saving/editing/list rows, shared `soar://` link imported from clipboard, StormDNS connect showing engine logs and connecting state, Soar connect reaching connected and stopping cleanly, and About credits.

### Changed - Modern black redesign

- Replaced the cat-themed identity with a modern near-black design system: near-black / zinc surfaces, white typography, emerald signal accent (`#4ADE80` dark, `#047857` light), retinted secondary controls, amber tertiary, emerald ping and blue config-type labels. The app now opens in dark mode by default (`DEFAULT_THEME_MODE = "2"`).
- Removed every cat motif: paw background (`PawBackground.kt`), cat logo, paw drawables and badges, cat PNG launcher/banner assets and cat-specific strings. Launcher, monochrome and TV banner icons are rebuilt as vector resources (neutral "C" monogram + emerald bolt), and `TvMainDrawer.kt` uses the new mark.
- Rewrote the main chrome: neutral drawer header with monogram tile, clean top bar, emerald active connect bar, bolt-badged server cards, neutral empty state.
- Added leading vector icons to dropdown menus, share menus, import menus, routing pickers, asset/share dialogs and app/per-app pickers (`Menu.kt`, `Dialog.kt`, `MainImportMenu.kt` and the corresponding `*Activity.kt` files).
- Rebuilt the QR scanner UI (`ScannerActivity.kt`) to match the requested "Scan Code" layout: full-bleed CameraX preview edge-to-edge, dark scrim with rounded-square cutout, thick white corner brackets, dotted halo, translucent Cancel pill, centered title, hint, bottom "Paste Link" pill that returns clipboard text as the scan result (or toasts when empty), and compact translucent torch/gallery buttons. ZXing decoding is unchanged.
- Rebuilt About (`AboutActivity.kt`, `AboutViewModel.kt`, `AppConfig.kt`) with linked credits for PattNG, v2rayNG, Xray-core, AndroidLibXrayLite, Aether, Psiphon tunnel core, hev-socks5-tunnel, Vazirmatn, v2ray-rules-dat, Loyalsoldier/geoip, v2fly/geoip and v2fly/domain-list-community, and added English + Persian strings for all new labels.
- Updated `README.md` and `platform/android/README.md` to describe the modern black design.

### Changed

- Reset the repository: removed the previous implementation, releases, and tags.
- Started a clean project skeleton with `platform/android` and `platform/windows`.
- Relicensed the repository from MIT to GPL-3.0 to match its PattNG / v2rayNG lineage.

### Added - Android 1.0.0

- Added the Android client under `platform/android` (`com.catng.app`, version `1.0.0`, versionCode `4000001`, minSdk 29, target/compileSdk 37.1), based on PattNG `2.4.6-P83`.
- Bundled all native cores in the APK: Xray core `v26.12.15` via `libv2ray.aar` (AndroidLibXrayLite `ca3a0d6`), Aether, Psiphon (with bundled server list), Lyrebird and hev-socks5-tunnel, for `arm64-v8a`, `armeabi-v7a` and `x86_64` (APK splits). No core download at runtime.
- Added the CatNG design system: plum / tangerine / cream palette with light and dark schemes, Vazirmatn typography (Latin + Persian), rounded paw-like shapes, paw-pattern background, cat emblem and adaptive / monochrome launcher icons, matching notification colors. Material You dynamic color is off by default so the CatNG palette always shows (can be re-enabled in Settings).
- Redesigned the main screen: cat top bar, gradient drawer header, rounded bottom connect bar with gradient knob and two-line status message, pill group tabs with count badges, rounded server cards with protocol-tinted paw badges and ping pills, empty-state illustration and matching delete dialogs.
- Rebranded app name, strings (13 locales), shortcuts, log file, about links and the `${applicationId}`-based file provider authority to CatNG; update check and promotion links point to the CatNG releases.
- Removed PattNG's donation page, wallet addresses, author Telegram ID and Telegram channel from the app.
- Added `android:pageSizeCompat="enabled"` so the prebuilt 4 KB-aligned native libraries run on Android 16/17 16 KB page-size devices; verified on an API 37.1 emulator with no compatibility dialog.
- Added `RootProcessRunnerTest` OS guard so the Windows unit-test run skips the 4 POSIX-shell tests instead of failing.
- Updated `README.md`, `LICENSE` (GPL-3.0 with PattNG / v2rayNG attribution) and `platform/android/README.md`.

### Verified

- `:app:testPlaystoreDebugUnitTest`: 1092 tests, 0 failures, 5 skipped (4 POSIX-shell tests skipped on Windows, 1 upstream skip).
- Debug APKs built for `arm64-v8a` (~97.1 MiB), `armeabi-v7a` (~97.9 MiB) and `x86_64` (~101.3 MiB); F-Droid debug and Play Store release variants compile.
- Emulator checks (API 37.1, x86_64): light/dark themes, English and Persian RTL UI, drawer, settings, about, empty state, connect/disconnect with VPN service start, subscription import over HTTP with 5 profiles in a new group, group tabs and server cards.
