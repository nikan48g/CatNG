# CatNG roadmap

This is a proposed development checklist, not a release schedule. The Android app is experimental and the Windows directory is a placeholder.

## Implemented in the current tree

- [x] Android phone and Android TV interfaces, light/dark theme, Persian RTL.
- [x] Bundled Xray, Aether, Psiphon, Lyrebird and hev-socks5-tunnel components.
- [x] DNS profiles for MasterDNS, StormDNS, CottenDNS and Soar.
- [x] Subscription management, routing, QR import and backup.
- [x] PattNG 2.4.9-P86 source changes ported (see [changelog](../CHANGELOG.md)).

Implemented does not mean tested against every server or approved for public distribution.

## Android stabilization

- [ ] Run regression and integration tests on the current commit, including real devices and each supported ABI.
- [ ] Test each tunnel with authorized test endpoints, connection recovery, DNS handling, routing, and Android TV controls.
- [ ] Test permission changes, update checks, imports, backups, and 16 KiB page-size compatibility.
- [ ] Review sensitive logging, configuration storage, DNS leaks and service lifecycle.

## Public release readiness

- [ ] Confirm the exact source, build flags, patches, dependencies and corresponding-source obligations for every distributed native binary.
- [ ] Complete component notices and preserve upstream copyright, license, trademark and attribution requirements; review the in-app notice page.
- [ ] Verify the bundled provider assets, server-list permissions and Psiphon service authorization before enabling distribution of that functionality.
- [ ] Audit bundled geo data, font versions and licenses; document their redistribution terms.
- [ ] Review the actual privacy behavior and publish an appropriate privacy notice before distribution.
- [ ] Review signing, reproducibility, tests, release notes and APK checksums.

The repository's privacy/visibility is a separate maintainer decision after these checks; this roadmap does not authorize publication.

## Windows

- [ ] Define architecture and supported functionality.
- [ ] Implement and test the client.
- [ ] Review platform-specific dependencies, notices and packaging.

No Windows release or release date is promised.
