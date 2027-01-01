# CatNG bundled DNS engines

This folder builds the open-source DNS tunnel clients that CatNG packages as native
executables (`jniLibs`, `lib*.so`) for Android:

| Output in `app/libs/<abi>/` | Upstream project | License | Pinned commit |
| --- | --- | --- | --- |
| `libmasterdns_client.so` | [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN) | MIT | `7198b45b86c7def2e226e41bcca3eca8ca2ea502` |
| `libstormdns_client.so` | [StormDNS](https://github.com/iampedii/StormDNS) | MIT | `74385bc9854d4f4aab9cb7d78dc8c90de75860bd` |
| `libcottendns_client.so` | [CottenDns](https://github.com/WhiteDNS/CottenDns) | MIT | `ac8e86ed83a5006ab320468daaebe759d9574da6` |
| `libsoar_client.so` | [CatNG `soar-client`](soar-client/) on top of [Soar](https://github.com/getlantern/soar) | Apache-2.0 (Soar) + GPL-3.0 (CatNG) | `8e947a7733796954418fbc0027d6f81ea8ec71fb` |

The first three are built unmodified from their upstream `cmd/client` packages. `soar-client`
is CatNG's own small SOCKS5 client program written against the Soar Go client library; it is
not derived from the WhiteDNS application or its proprietary components.

## Build

Requirements: Go 1.25 or newer (Go 1.27.5 tested), git. Android ABIs:

| ABI | `GOARCH` | extra |
| --- | --- | --- |
| `arm64-v8a` | `arm64` | |
| `armeabi-v7a` | `arm` | `GOARM=7` |
| `x86_64` | `amd64` | |

```powershell
# From platform/android/dns-engines
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

Set `GO_BIN` if `go` is not on `PATH`. Behind a restricted network set `GOPROXY`
(for example `https://goproxy.cn,direct`). The script clones the pinned commits into
`.build/` (git-ignored), then runs:

```
GOOS=linux CGO_ENABLED=0 GOARCH=<arch> go build -trimpath -ldflags "-s -w -R 16384" ...
```

`-R 16384` aligns ELF segments to 16 KiB so the executables also run on Android devices
with 16 KiB memory pages (Go defaults to 4 KiB alignment, which faults on those kernels).

The Soar wrapper builds from `soar-client/` with `go.mod` replacing `github.com/getlantern/soar`
with the checkout in `.build/soar`. Its tests run with:

```powershell
cd soar-client
go test ./...
```

## Runtime notes

- CatNG writes the engine config and resolver files into the app's private `filesDir`, starts
  the executable from `nativeLibraryDir`, closes stdin immediately (upstream prompts never
  block), drains stdout/stderr into the app log, and probes the local SOCKS5 port.
- All four engines listen on `127.0.0.1` as a no-auth SOCKS5 proxy; Xray uses that local port
  as an outbound. The Android VPN service excludes CatNG's own package from the VPN, so engine
  sockets reach DNS resolvers on the real network.
- Master/Storm/Cotten receive only keys from their own `ClientConfig`. CatNG never emits
  WhiteDNS's configuration format or link format; clipboard/QR import does accept WhiteDNS's
  official profile links and maps them to CatNG's own options. The built-in Default Resolver
  list is CatNG's own independently compiled public resolver seed list; no WhiteDNS asset is
  copied or redistributed (see `../../../THIRD_PARTY_NOTICES.md`).

## Licenses

Notices and license texts are collected in [`licenses/`](licenses/). They are also credited in
the app's About screen and reproduced in `app/src/main/assets/open_source_licenses.html`;
source/provenance details and the WhiteDNS license note are in `../../../THIRD_PARTY_NOTICES.md`.
