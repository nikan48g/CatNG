# Credits, licenses and source provenance

CatNG is a derivative of [PattNG](https://github.com/patterniha/PattNG), which is based on [v2rayNG](https://github.com/2dust/v2rayNG). Their contributors retain copyright in their work. CatNG's [root license](../LICENSE) states GPL version 3 or later for CatNG; bundled components remain subject to their own terms. The root license and upstream source copyright notices have not been replaced.

## Special thanks

- **[CluvexStudio](https://github.com/CluvexStudio)** — creator of the Aether core ([CluvexStudio/Aether](https://github.com/CluvexStudio/Aether)) and ZedSecure. CatNG's Bento layout is inspired by ZedSecure; CatNG for Windows is built from ZedSecure's desktop base, and CatNG Android carries appearance code ported from ZedSecure (Bento palettes and tonal palette code, Glass/Noir colours, setup/routing presets and connect styles) under AGPL-3.0. No ZedSecure app icons or brand assets are used.
- **[patterniha](https://github.com/patterniha)** — creator of [PattNG](https://github.com/patterniha/PattNG), the AndroidLibXrayLite fork and the pinned Aether submodule.
- **Sarto / [Thefeed](https://github.com/sartoopjj/thefeed)** — embedded feed reader client.
- **Floxu1** — [UAC SNI Spoofer](https://github.com/Floxu1/UAC-SNI-Spoofer-Android) and the UAC Xray/Tor/PoW/Direct engines.
- **DNS engine authors** — masterking32 (MasterDnsVPN), iampedii (StormDNS), WhiteDNS (CottenDns) and Lantern (Soar).

## App lineage

| Project | Source | License |
| --- | --- | --- |
| PattNG (patterniha and contributors) | [2.4.6-P83](https://github.com/patterniha/PattNG/tree/2.4.6-P83); [2.4.9-P86](https://github.com/patterniha/PattNG/tree/2.4.9-P86) source changes ported | GPL-3.0 |
| v2rayNG (2dust and contributors) | [Upstream repository](https://github.com/2dust/v2rayNG) | GPL-3.0 |
| CatNG | [Android source](../platform/android/) | [GPL v3 or later](../LICENSE) |

The [changelog](../CHANGELOG.md) records upstream changes and CatNG modifications. The P86 port retained the existing bundled native cores; do not assume every binary was rebuilt from P86.

## Bundled native components

The following references identify source repositories and revisions from existing project documentation or the upstream build configuration. A source reference is not evidence that an APK binary was reproduced from it. Exact binary-to-source correspondence remains a release check.

| Component | Source reference | License text |
| --- | --- | --- |
| AndroidLibXrayLite | [patterniha fork, ca3a0d6](https://github.com/patterniha/AndroidLibXrayLite/tree/ca3a0d624f3c2080f82af52d70cf58490557e754) | [LGPL-3.0](licenses/AndroidLibXrayLite-LICENSE.txt) |
| Xray-core | [patterniha fork, be084ade21cd](https://github.com/patterniha/xray-core/tree/be084ade21cd); [upstream](https://github.com/XTLS/Xray-core) | [MPL-2.0](licenses/Xray-core-LICENSE.txt) |
| Aether | [patterniha/Aether, 3834cfa](https://github.com/patterniha/Aether/tree/3834cfa5d74a01fee14f8bbd1c301f1663073e30) | [AGPL-3.0](licenses/Aether-LICENSE.txt); [trademark policy](https://github.com/patterniha/Aether/blob/3834cfa5d74a01fee14f8bbd1c301f1663073e30/TRADEMARK.md) |
| Psiphon tunnel core | [CluvexStudio fork, 83aa73b](https://github.com/CluvexStudio/psiphon-tunnel-core/tree/83aa73b9b982e7421e00117f5b0c5aceb5dda452) | [GPL-3.0](licenses/Psiphon-LICENSE.txt); service authorization separately required |
| Lyrebird | [Tor Project source](https://gitlab.torproject.org/tpo/anti-censorship/pluggable-transports/lyrebird) | BSD family; verify exact bundled revision and license text |
| hev-socks5-tunnel (hev) | [74a76b9](https://github.com/heiher/hev-socks5-tunnel/tree/74a76b9eca60f34b72f333f8664d353a0c9adf20) | [MIT](licenses/hev-socks5-tunnel-LICENSE.txt) |

License files in [licenses/](licenses/) are unmodified copies from the linked source revisions. They do not cover every transitive dependency. LGPL-3.0 incorporates GPL-3.0; full GNU GPL v3 text is also included in the root license.

## DNS tunnel engines

| Engine | Source pin | License |
| --- | --- | --- |
| MasterDNS | [MasterDnsVPN, 7198b45](https://github.com/masterking32/MasterDnsVPN/tree/7198b45b86c7def2e226e41bcca3eca8ca2ea502) | [MIT](../platform/android/dns-engines/licenses/MasterDnsVPN-LICENSE.txt) |
| StormDNS | [74385bc](https://github.com/iampedii/StormDNS/tree/74385bc9854d4f4aab9cb7d78dc8c90de75860bd) | [MIT](../platform/android/dns-engines/licenses/StormDNS-LICENSE.txt) |
| CottenDNS | [ac8e86e](https://github.com/WhiteDNS/CottenDns/tree/ac8e86ed83a5006ab320468daaebe759d9574da6) | [MIT](../platform/android/dns-engines/licenses/CottenDns-LICENSE.txt), [additional notices](../platform/android/dns-engines/licenses/CottenDns-THIRD_PARTY_NOTICES.md) |
| Soar | [getlantern/soar, 8e947a7](https://github.com/getlantern/soar/tree/8e947a7733796954418fbc0027d6f81ea8ec71fb) | [Apache-2.0](../platform/android/dns-engines/licenses/Soar-LICENSE.txt) |
| CatNG Soar wrapper | [soar-client](../platform/android/dns-engines/soar-client/) | GPL-3.0 (CatNG) |

Existing license texts and the [DNS build guide](../platform/android/dns-engines/README.md) remain in their original directory.

## Fonts, data and other libraries

- [Vazirmatn](https://github.com/rastikerdar/vazirmatn), Saber Rastikerdar and contributors — SIL Open Font License 1.1; verify the bundled font version and include its copyright and license.
- [Montserrat](https://github.com/JulietaUla/Montserrat) — SIL Open Font License 1.1; verify the exact bundled version and notices.
- Geodata credits: [v2ray-rules-dat](https://github.com/Loyalsoldier/v2ray-rules-dat), [geoip (Loyalsoldier)](https://github.com/Loyalsoldier/geoip), [v2fly/geoip](https://github.com/v2fly/geoip), [domain-list-community](https://github.com/v2fly/domain-list-community). Data and source-code licenses can differ; verify the provenance and applicable terms for each actual bundled file.
- Other Android libraries and notices: [in-app license page](../platform/android/app/src/main/assets/open_source_licenses.html). Additional dependency review is required; it is not a complete software bill of materials.

## Before distribution

- Preserve upstream names, copyright statements, licenses, notices and modification records. Document the exact corresponding source and build instructions for distributed GPL/LGPL/AGPL components, including any applicable relinking requirements.
- Confirm permissions for bundled Psiphon server assets and third-party use of its service. A software license is not permission to use someone else's network; see [Psiphon](https://psiphon.ca/). Treat this integration as experimental pending verification.
- Review provider terms and trademark use for Aether/WARP and other services. Names are used descriptively; no affiliation or endorsement is claimed.
- Verify transitive dependencies, data and font licenses, binary provenance, and the app-level notice page before publication.

This is a repository notice and release-readiness inventory, not a declaration of complete compliance or a legal opinion. See the [roadmap](ROADMAP.md).
