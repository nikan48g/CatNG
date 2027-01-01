# Security policy

CatNG is an experimental GPL-3.0 Android VPN/proxy client. It is not affiliated with or endorsed
by PattNG, v2rayNG, Aether, UAC, Thefeed or any other upstream project.

## Reporting a vulnerability

Please do not open a public issue containing credentials, subscription URLs, private keys, working
proxy links, or personal network details. Report security problems through GitHub's private
vulnerability reporting on this repository when available, or open a minimal issue that describes
the affected component and version without exploitation details and ask for a private channel.

Include the CatNG version (`Settings › About`), Android version/device, and the smallest
reproduction that does not expose your configs. Redact logs before sharing: CatNG does not collect
analytics, but profile URLs, server addresses and keys can appear in logs and exported configs.

## Supported versions

Only the latest published release (currently 1.3.x) receives fixes. Release APKs are signed with the
CatNG release key; debug-signed builds from earlier releases are for testing only and cannot be
updated in place.

## Scope

CatNG downloads no code or core binaries at runtime. Bundled cores (Xray, Aether, UAC, Psiphon,
Lyrebird, hev-socks5-tunnel, DNS engines, Thefeed) keep their own licenses and security processes;
see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). A protocol working with a particular server or
network is not a security guarantee.
