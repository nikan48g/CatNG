# CatNG Windows — Android UI port design

Date: 2027-01-01
Status: Draft for approval
Scope: `platform/windows` (desktop app). The Android app in `platform/android` is the visual source of truth and is not modified by this project.

## Intent and why

CatNG for Windows currently runs the ZedSecure desktop UI (Bento / Pixel / Old / Glass / Noir,
57k lines of UI) on top of the ZedSecure engine layer. CatNG for Android 1.4.0 has its own
reworked UI (the CatNG Bento UI, its five designs, setup flow, connect controls, config editors
and settings pages). The two apps do not look or behave the same.

The goal is that **CatNG for Windows shows the Android app's UI, one-to-one**: the same screens,
same designs, same palettes, same setup, same menus, same options, same strings, same config
creation/editing forms for every protocol. Only the engine underneath stays Windows-native
(Aether, the four UAC engines, Thefeed, the four DNS engines, Xray, sing-box, Tor, OpenConnect,
SSH, IKEv2 and the desktop tunnelling / system proxy / tray).

## Goals

- Every screen reachable in CatNG Android's mobile UI exists on Windows with the same layout,
  components, labels, menu items, ordering and options: Home (Bento, Pixel, Classic, Liquid Glass,
  Noir), Configs list and groups, top bar, drawer, add/import menus, dialogs, Settings (all pages,
  Bento settings, setup replay, Block ads, language, design, palette, theme, AMOLED, dynamic
  colour, connect control), Setup flow, all config editors (VLESS, VMess, Shadowsocks, Trojan,
  SOCKS, HTTP, WireGuard, Hysteria2, MASQUE, Custom config, Aether, Aether keys, UAC,
  DNS engines, Proxy chain, Group, Subscription edit/settings, Routing edit/settings, DNS
  resolvers, User assets, Thefeed, Backup, Logcat, About/Credits, Check update, Scanner, Per-app
  proxy).
- Same design system values as Android: palettes, tonal generation, Glass/Noir/Pixel/Classic
  recipes, shapes, typography (Vazirmatn), icons and strings (all 14 Android languages, RTL
  included).
- Same behaviour for the shared features: connect/disconnect, connect styles, server testing,
  subscription update, sort/delete/group, import from clipboard/file/QR image/URL, export/share
  QR, backup/restore, region detection and routing presets, ad blocking.
- Windows keeps working end to end: the ported UI drives the existing Windows engines and
  desktop services.
- Phone-shaped window stays the same size as today (420 × 860 dp, grows to available height),
  matching the Android portrait layout.

## Non-goals

- Changing the Android app (`platform/android`) or releasing an Android build for this work.
- Android TV UI (`ui/tv`), Tasker/shortcut integration (`ui/shortcut`), widgets and the Android
  share-target activity.
- Keeping ZedSecure's `shared` UI as a user-visible second design. After parity is signed off it
  is removed from the user paths (and then from the build).
- Redesigning anything: this is a port, not a new look.

## Anti-goals

- "Looks similar" restyling of the ZedSecure screens.
- Changing Android wording/ordering to suit the desktop.
- Dropping Windows engines or services that exist today.

## Constraints

- Android UI is GPL-3.0 (v2rayNG by 2dust, PattNG by patterniha, CatNG Android). Windows is
  AGPL-3.0 (ZedSecure by CluvexStudio). Combining GPL-3.0 code into the AGPL-3.0 project is
  allowed; the combined work stays AGPL-3.0 and every ported file keeps its origin notice.
  Credits in `docs/CREDITS.md`, `docs/THIRD_PARTY.md`, `platform/windows/NOTICE` and
  `platform/windows/third-party/` are updated.
- No ZedSecure branded assets are copied. Icons and fonts come from CatNG Android's resources
  (Vazirmatn and Montserrat are OFL).
- Windows builds with the existing toolchain: Gradle 9.9.4, JDK 17, Compose Multiplatform 1.12.1
  + Material3 Multiplatform 1.12.0-alpha03 (both already express the Material3 Expressive APIs
  the Android UI uses).
- Windows remains one application (`platform/windows`, `:shared` + `:desktop`).

## Approaches considered

1. **Port the Android UI into the Windows desktop module as a new frontend, reuse the Windows
   engine layer (chosen).** Copy the Android mobile/bento/setup UI files into `:desktop` under
   their original package names, drop the Android framework calls behind a small desktop
   platform layer, generate desktop resource accessors from Android's XMLs, and implement an
   adapter that turns Android-style UI state/actions into calls on the existing Windows engines.
   The ZedSecure UI stays in `:shared` until parity is signed off, then is removed.
   - Pro: literal one-to-one UI (same Compose code gives the same pixels); no risk to the
     shipped Android app; Windows engines are already complete and stay untouched.
   - Con: the ported code is a copy that must be re-synced by hand if Android UI changes later
     (mitigated by a per-file origin manifest and unchanged packages).
2. **Extract the Android UI into a shared KMP `commonMain` module used by both apps.**
   - Pro: single source of truth, future Android UI changes reach Windows automatically.
   - Con: requires moving ~25k lines of GPL UI plus resources out of the Android app, adding
     `expect/actual` platform seams and Compose Multiplatform to the Android build, and
     re-verifying a working release. Weeks of risky refactor before anything shows on Windows.
3. **Restyle the ZedSecure UI to imitate Android.** Rejected: cannot produce the same screens,
   menus and editor forms; this is exactly the "similar, not the same" result the request rules
   out.

## Where the code goes

All new code lives in the existing `:desktop` module so it can call `DesktopVpn`,
`DesktopUac`, `DesktopCatDns`, `DesktopAether`, `DesktopThefeed`, `TrayMenu`,
`WindowsUpdater`, `DesktopKeyValueStore`, `PrivateDirs`, etc. Without new Gradle modules.

```
platform/windows/desktop/src/main/kotlin/
  com/v2ray/ang/
    R.kt                      generated resource ids (string, plurals, drawable, font)
    enums/, dto/entities/     EConfigType, ProfileItem, SubscriptionItem, RulesetItem (Android schema)
    ui/res/                   stringResource(), painterResource(), pluralStringResource(), strings loader
    ui/bento/                 ported 1:1 from platform/android .../ui/bento (design tokens, components, dock, connect styles, ZedDesignKit, ZedBentoPalettes, BentoDesigns, BentoHomeModels …)
    ui/setup/                 ported SetupFlow (steps, RegionDetection, region list)
    ui/mobile/                ported UI: main (MainScreen, BentoHomeScreen, ZedHomeScreens, MainTopBar, MainDrawer, menus, dialogs), compose/*, settings/*, server/*, and every Activity converted to a screen
    ui/state/                 state models and screen state holders that mirror Android's vm/* contracts (MainUiState, MainStatus, SettingsUiState, ServerUiState, DnsEditorState …)
  dev/cluvex/zedsecure/desktop/catng/
    CatNgNav.kt               back stack / screen destinations / editor result passing
    CatNgPlatform.kt          desktop implementations of the platform calls Android UI makes
    CatNgBackend.kt           engine contract the UI calls (connect, status, ping, subscriptions, logs, update)
    DesktopCatNgBackend.kt    implementation on top of DesktopVpn / DesktopAether / DesktopUac / DesktopCatDns / DesktopThefeed / Xray core / DesktopGeoAssets / WindowsUpdater
    ProfileBridge.kt          ProfileItem ↔ Windows engine profiles per EConfigType
    CatNgStores.kt            JSON stores under %APPDATA%\CatNG\catng\ + one-time legacy migration
  dev/cluvex/zedsecure/desktop/Gui.kt   window/content host, switches to com.v2ray.ang.ui.CatNgRoot
platform/windows/desktop/src/main/resources/catng/
  strings/values*/strings.xml            copied from platform/android/app/src/main/res/values*/strings.xml (14 locales)
  drawable/                              bitmap drawables copied from Android; vector drawables compiled into ImageVectors
  font/                                  vazirmatn_*.ttf, montserrat_thin.ttf
```

Ported files keep their Android package, composable names and structure so later diffs against
Android stay readable. Every ported file gets a one-line header:
`// Ported from platform/android/.../<file> (GPL-3.0, CatNG Android) — see NOTICE`, and a
generated `platform/windows/desktop/PORTED-ANDROID-UI.md` lists source → port path.

## Decisions already made

### Screens, activities and navigation
- Every Android Activity in the mobile UI becomes a `@Composable` screen registered in
  `CatNgNav` (a simple back stack, no Android Intents). `BaseComponentActivity`,
  `HelperBaseComponentActivity` and `BaseServerActivity` are ported as composable hosts providing
  the same things they provide today: theme, ViewModel/state binding, edge-to-edge insets (no-op
  on desktop), back handling, and editor result return (`ProfileEditorResult`).
- Back = nav pop, triggered by the existing top-bar back arrows and the Escape key.
- Deep links (`UrlSchemeActivity`) are accepted as a command-line argument and via
  paste/import, landing on the same import flow.
- `MainActivity`'s tab/destination state, `BentoNavigator`, pending settings navigation and the
  Android pager/drawer behaviour are ported as-is.

### Platform seam (`CatNgPlatform`)
Ported UI calls a small interface instead of `android.*` / `androidx.activity.*`:
- `toast(text, kind)` → in-app Android-style toast overlay (same pill position/duration) and a
  tray notification for background events.
- clipboard read/write → AWT `Toolkit` clipboard.
- `openUrl` → `java.awt.Desktop.browse`; share → clipboard + Android-style share sheet choices.
- file pick/open/save → AWT `FileDialog`.
- QR image scan (`ScannerActivity` / `QRCodeScanContract`) → same screen, camera preview area
  replaced by "choose image" (file dialog) and paste; decoding with `zxing-core` on the JVM.
- QR generation (share dialog) → `zxing-core` JVM + the existing Android `QRCodeDialog` look.
- per-app list (`AppPickerActivity`) → existing `DesktopApps` discovery plus `.exe` file picker.
- elevation/VPN permission → existing `WindowsElevation` / `AdminPasswordDialog`, shown in
  Android's dialog style when a TUN/admin operation needs it.
- system follow-theme, locale/country, dynamic-colour seed → Windows registry / JNA
  (`AppsUseLightTheme`, user locale/region, accent colour). Dynamic colour seeds Material's
  tonal palette from the Windows accent; if unavailable it uses CatNG emerald like Android.
- Android notification rows map to the existing tray / Windows notification support; "connect
  on boot" maps to the existing Windows auto-start.
- Android-only screens outside the mobile UI (TV, Tasker/shortcut) are not ported.

### Resources
- **Strings:** copy the 14 Android `values*/strings.xml` files verbatim. Generate
  `R.string.*` / `R.plurals.*` ids from the default file. A desktop `stringResource(id, args…)`
  picks the locale from the app language setting with Android's qualifier matching
  (`fa`, `es`, `zh-rCN`, `zh-rTW`, `pt-rBR`, `pt-rPT`, `bqi-rIR`, …), falls back to `values`
  for missing keys (Android's `values-es` is partial, same fallback), supports `%1$s`-style
  positional formatting and the two plurals. Recomposition follows the language flow.
- **Drawables:** every `R.drawable.*` referenced by ported UI/state code (currently 63, plus any
  used by ported models) is ported. Android vector XMLs are compiled to Compose `ImageVector`
  at port time and served by a `painterResource(R.drawable.x)` shim; bitmap drawables are copied.
  CatNG's existing branded icons stay the CatNG icons.
- **Fonts:** Vazirmatn (regular/medium/semibold/bold) and Montserrat thin are bundled and loaded
  by the ported `CatFontFamily`.
- **Desktop-only strings:** labels for desktop-only rows/screens (e.g. rendering mode, tray,
  auto-update, desktop engine forms) have no Android text. They live in a small separate default
  (English) strings file under the same loader; Persian is translated as well, and every other
  locale falls back to English for keys missing from the copied Android files. No new keys are
  added to the copied Android XMLs, so the 14 copied files stay byte-identical to Android.

### Design system, theme, setup
- `ui/bento`, `BentoTheme`, `ZedBentoPalettes`, `BentoDesigns`, `ZedDesignKit`,
  `BentoConnectStyles` and `Theme.kt` are ported verbatim apart from removing Android-only
  window/status-bar code and replacing dynamic colour with the Windows accent seed above.
- All 13 palettes, all 5 designs, AMOLED, light/dark/system theme, all connect controls, all
  Home layouts (Bento + dedicated Glass/Noir/Pixel/Classic screens) and the full Setup flow
  (Welcome/language, region detection + searchable flags, routing options with live preview,
  look, ready) are present exactly as on Android 1.4.0.
- Setup state is stored in the new `setup` store; first launch of the new frontend shows setup
  once (the same as a fresh Android install), and Settings has the same replay entry.

### Data, profiles and engines
- The UI's data model is Android's: `ProfileItem`, `EConfigType`, `SubscriptionItem`,
  `RulesetItem`, subscription and routing setting shapes, stored as JSON under
  `%APPDATA%\CatNG\catng\` (`profiles`, `subs`, `routing`, `settings`, `setup`, `asset-urls`,
  `servers-cache`, `thefeed`). Writes are atomic with a backup copy, like `DesktopKeyValueStore`.
  Settings keys match Android's names/semantics so the ported UI code needs no translation.
  Existing Windows preferences are carried over once on first run of the new frontend
  (language, theme mode, AMOLED, dynamic colour, routing/run mode, ports, DNS, block ads,
  per-app list, auto-start, update checks, log level and any other key with an Android
  counterpart). Desktop-only run-time values with no Android key (rendering mode, tray
  behaviour, close-to-tray, update channel) stay under `desktop.*` keys in the same `settings`
  store and are read/written by the ported Settings screens through the same state holder; the
  legacy ZedSecure `AppSettings` store is never written again after the migration and is kept
  as a backup.
- One-time migration on first run of the new frontend: supported ZedSecure profiles
  (`ConfigRepository`) are converted to `ProfileItem`s, and legacy subscriptions/rules where they
  map. Legacy files are left untouched as a backup. Unsupported legacy profiles stay listed as
  read-only legacy rows unless covered below.
- `ProfileBridge` converts a `ProfileItem` into what the Windows engine needs when connecting or
  testing:
  - VMESS / VLESS / TROJAN / SHADOWSOCKS / SOCKS / HTTP / WIREGUARD / HYSTERIA2 / MASQUE /
    CUSTOM → Windows `ServerConfig` / `VpnProfile` (Xray or sing-box JSON, custom JSON as-is).
  - AETHER, AETHER keys → `AetherProfile` + `DesktopAether`.
  - UAC_XRAY / UAC_TOR / UAC_POW / UAC_DIRECT → `UacProfile` + `DesktopUac`.
  - MASTERDNS / STORMDNS / COTTENDNS / SOAR → `CatDnsProfile` + `DesktopCatDns`.
  - POLICYGROUP / PROXYCHAIN / CUSTOM_OUTBOUND → Windows auto-select / proxy-chain / group
    equivalents.
  - Thefeed stays its Android screen and drives `DesktopThefeed`.
  - Fields with no counterpart in the Windows engine are validated as on Android and, when
    connecting, mapped to the nearest engine field; if a value cannot be represented the user
    gets an Android-style error toast naming the field. The bridge has a unit test per type.
- Desktop-only engines that Android's UI has no config type for (SSH, OpenConnect, IKEv2,
  standalone Psiphon, SNI spoof, raw sing-box JSON): they keep working. Their profiles are
  listed with the same Android row component and edited with the same form components inside an
  Android-style editor screen; creation is offered at the end of the existing Android "Add
  config" menu in an identically styled section. This is the single intentional menu addition.
- Windows run-time choices (TUN vs system proxy vs SOCKS, admin/elevation, rendering mode, tray,
  update checks, auto-update) stay and are reached through the matching Android-style Settings
  rows/screens. Windows-only rows use the same Settings components.

### Window and desktop integration
- Window: 420 × 860 dp portrait like today (fits available height, CatNG title bar and icon).
- Tray icon/menu, single instance, close-to-tray, Windows notifications, auto-update and
  elevation helper stay as they are; tray labels use the ported Android strings where an
  equivalent exists.
- The old ZedSecure Compose UI remains in `:shared` during M1–M4 behind a developer-only flag
  (`--legacy-ui`): an isolated comparison mode that reads the legacy store/engine state and
  never writes to the new stores, so testers can compare the two side by side without any
  dual-write machinery. It is removed from the build in M4 after parity sign-off.

## Milestones and exit criteria

**M1 — Foundation and shell.** Resource pipeline (strings 14 locales, drawables, fonts),
`R`/`stringResource`/`painterResource`, theme + bento design system + components + dock/connect
styles, nav host, platform seam, UI state models, `CatNgRoot` showing the ported Setup flow and
the main screen shell. Exit: desktop compiles; app launches into the Android setup look; language,
theme and design switches work; resource loader/icon/font unit tests pass; screenshots of setup
and the shell in every design.

**M2 — Home, Configs, Settings, engine connection.** Home screens for all designs + dedicated
Glass/Noir/Pixel/Classic home; config list, group tabs, top bar, drawer, add/import menus and
dialogs (non-editor); Settings pages + Bento settings + setup replay + Block ads + language;
stores + migration + `ProfileBridge`; connect/disconnect/status/traffic stats, test/ping,
sort/delete/group, subscription update, logs feed. Exit: import link → select → connect →
disconnect works through Windows engines; settings and setup persist; screenshot parity sheet
for home/configs/settings across designs.

**M3 — Config creation and editing.** All `ui/mobile/server/*` editors and their state
(models, DNS editor, exit nodes, presets, proxy-chain members, group, Aether, keys, UAC, DNS),
SubEdit/SubSetting, Routing edit/settings, DNS resolvers, User assets, Thefeed screens, custom
config, QR/share dialogs. Exit: every EConfigType can be created, edited, saved and deleted
with the same fields as Android; bridge tests per type; editor screenshot sheet matches.

**M4 — Remaining screens and desktop integration.** About/Credits, Backup, Check update,
Logcat, Scanner replacement, Per-app proxy, desktop-only engine screens, tray/update/TUN/system
proxy rows folded into Settings, legacy UI unreachable and removed. Exit: every Android mobile
screen reachable and matches; no old UI route; Windows smoke test (launch, connect, disconnect,
tray, update check) passes.

**M5 — Parity audit and release.** Side-by-side visual audit per screen and per design and for
en/fa/es; fix differences; full test pass; docs, credits and licence notices updated; Windows
version 1.5.0; build portable zip + checksums; GitHub release `v1.5.0` (Windows only; Android
stays 1.4.0). Exit: parity checklist signed off, release assets published and verified.

## Verification

- Unit tests ported with the code (routing presets/region rules, profile parsing helpers, setup
  detection, formatting), plus new tests: string loader (all 14 locales, missing-key fallback,
  format args, plurals), drawable/vector map coverage, `ProfileBridge` per EConfigType and per
  desktop-only engine, store round-trip + legacy migration, QR encode/decode, nav/back stack.
- Desktop screenshot harness (`:desktop` Compose UI test rendering at 420 × 860 for each design
  and screen with fixed fixtures) compared against Android emulator screenshots taken at the
  same dp size for the same fixtures; differences reviewed and fixed per milestone.
- `:desktop:compileKotlin`, `:desktop:test`, `:desktop:createDistributable`, launch
  `CatNG.exe`, capture screens; the portable zip is built and run from an extracted copy.
- Windows smoke: import a link, connect/disconnect with system proxy or TUN, tray menu, setup
  replay, language switch (fa/es/en), design switch.

## Licensing and credits

- Ported files carry their origin header; `platform/windows/NOTICE` and
  `platform/windows/third-party/` gain the GPL-3.0 notices for the ported Android UI (v2rayNG,
  PattNG, CatNG Android UI) and OFL notices for Vazirmatn/Montserrat; `docs/CREDITS.md`,
  `docs/THIRD_PARTY.md`, `CHANGELOG.md`, `README.md` and `README.fa.md` are updated in M5.
- Android's licence remains GPL-3.0; Windows remains AGPL-3.0.

## Pending sign-off questions (defaults proposed)

**Q1 — ZedSecure-only features that Android has no counterpart for** (AI assistant, live monitor,
DNS scanner/optimiser, Tor bridge manager, MTU optimisation, support/feedback screens).
Proposed default: they are not carried over into the new UI because Android has no such screens;
they disappear from user paths in M4 alongside the old UI. Everything the Windows engines
already do for engines Android also has (Aether, UAC, Thefeed, DNS tunnels, Xray, sing-box, Tor,
system proxy, TUN) stays. Alternative: each surviving feature needs a new Android-styled screen,
which adds screens outside the Android parity sheet.

**Q2 — Android-only settings/actions that Windows cannot perform** (e.g. root mode, "Open
Android VPN settings", append HTTP proxy (Android 10+), Android foreground-service notification
controls, Android network/per-app picker internals). Proposed default: every Android row stays
on screen in the same place with the same label; where a Windows behaviour exists
(elevation/TUN, Windows network settings, tray notifications, per-app `.exe` list) the row is
wired to it; where nothing can be performed the row stays enabled-looking and shows an
Android-style toast on tap saying it is not available on Windows. Alternative: hide those rows
(visual difference from Android) or show them disabled/dimmed.

**Q3 — Android screens outside the mobile UI**: Android TV, Tasker/shortcut
activities and the widget are out of scope (already listed as non-goals). No change needed
unless there is an objection.

## What is left to the builder

- Concrete file-by-file port order inside each milestone and the exact import/codemod edits per
  file (Android framework call → `CatNgPlatform`/nav/res shim).
- Text-resource loader internals (XML parsing, caching, locale matching) and how the language
  flow triggers recomposition.
- The `ProfileItem` JSON schema and the exact Windows engine field mappings, including the
  list of Android fields without a Windows counterpart and their error messages.
- Screenshot harness implementation and fixtures; Android emulator capture script.
- Which ZedSecure `:shared` UI files and dependencies are removed in M4.
- Test fixture servers/subscriptions used only for screenshots (no real credentials).
