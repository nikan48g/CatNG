#!/usr/bin/env bash
# Fetches the Windows engines that CatNG adds on top of ZedSecure's own cores:
# Aether, the four UAC engines (Xray, Tor, PoW, Direct), Thefeed, CottenDNS.
# StormDNS and soar-client are built from source; see tools/build-catng-go-engines.sh.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ANDROID_ROOT="${CATNG_ANDROID_ROOT:-$ROOT/../android}"
CACHE="${CATNG_CORES_CACHE:-$ROOT/build/catng-cores}"
BIN="$ROOT/desktop/src/main/resources/bin/windows"
mkdir -p "$BIN/uac" "$CACHE"

digest() {
  if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1" | awk '{print $1}'; else shasum -a 256 "$1" | awk '{print $1}'; fi
}

unzip_to() {
  if command -v unzip >/dev/null 2>&1; then unzip -q -o "$1" -d "$2"; else "$(cygpath -S)/tar.exe" -xf "$1" -C "$2"; fi
}

download() {
  local url=$1 dest=$2 want=$3 got
  if [ -s "$dest" ] && [ "$(digest "$dest")" = "$want" ]; then return 0; fi
  echo "downloading $(basename "$dest")"
  curl -fsSL --retry 3 -o "$dest" "$url"
  got=$(digest "$dest")
  if [ "$got" != "$want" ]; then
    rm -f "$dest"
    echo "$(basename "$dest") checksum mismatch: got $got, wanted $want" >&2
    exit 1
  fi
}

# Aether v2.5.2 (the build pinned by patterniha/PattNG and CatNG Android)
AETHER_TAG=v2.5.2
aether_zip="$CACHE/aether-$AETHER_TAG.zip"
download "https://github.com/patterniha/Aether/releases/download/$AETHER_TAG/aether-windows-x86_64.zip" \
  "$aether_zip" "baf20c8be173d8ea0d37c80e799bd6e87586ba4f0d09e711a8ad65a0b4c4a878"
rm -rf "$CACHE/aether" && mkdir -p "$CACHE/aether"
unzip_to "$aether_zip" "$CACHE/aether"
cp "$CACHE/aether/aether.exe" "$BIN/aether.exe"
mkdir -p "$ROOT/third-party/aether"
[ -d "$CACHE/aether/LICENSES" ] && cp -r "$CACHE/aether/LICENSES/." "$ROOT/third-party/aether/"

# UAC SNI Spoofer 3.0.0 Windows x64 (Xray, Tor, PoW, Direct)
UAC_TAG=3.0.0
uac_zip="$CACHE/uac-$UAC_TAG-windows-x64.zip"
download "https://github.com/Floxu1/UAC-SNI-Spoofer-Android/releases/download/$UAC_TAG/UAC-$UAC_TAG-windows-x64.zip" \
  "$uac_zip" "c6d86d75e67645fa347816c1acc88d7a57372c47e3a6ba34a4c71f9c58830a51"
rm -rf "$CACHE/uac" && mkdir -p "$CACHE/uac"
unzip_to "$uac_zip" "$CACHE/uac"
UAC_RES="$CACHE/uac/UacSniSpoofer/app/resources"
cp "$UAC_RES/uac-xray.exe" "$BIN/uac-xray.exe"
for f in uac-tor.exe uac-pt.exe aether.dll aether_jni.dll Direct.dll direct_jni.dll; do
  cp "$UAC_RES/$f" "$BIN/uac/$f"
done
if [ -d "$CACHE/uac/UacSniSpoofer/licenses" ]; then
  mkdir -p "$ROOT/third-party/uac"
  cp -r "$CACHE/uac/UacSniSpoofer/licenses/." "$ROOT/third-party/uac/"
fi
if [ -d "$ANDROID_ROOT/app/src/main/assets/tor" ]; then
  cp "$ANDROID_ROOT/app/src/main/assets/tor/bridges-webtunnel.txt" "$BIN/uac/bridges-webtunnel.txt"
  cp "$ANDROID_ROOT/app/src/main/assets/tor/bridges-obfs4.txt" "$BIN/uac/bridges-obfs4.txt"
fi

# Thefeed v0.46.2 Windows x64 client
download "https://github.com/sartoopjj/thefeed/releases/download/v0.46.2/thefeed-client-v0.46.2-windows-amd64.exe" \
  "$CACHE/thefeed-client-v0.46.2-windows-amd64.exe" "2fbf0be6a4120fbde341d2906fbba27b5477a6d0fb7193d6ab42b6f01019ec3e"
cp "$CACHE/thefeed-client-v0.46.2-windows-amd64.exe" "$BIN/thefeed-client.exe"

# CottenDNS Windows x64 client (pinned to CatNG Android's commit)
COTTEN_TAG=v2026.11.04.181141-ac8e86e
cotten_zip="$CACHE/cotten-$COTTEN_TAG-windows-x64.zip"
download "https://github.com/WhiteDNS/CottenDns/releases/download/$COTTEN_TAG/CottenDns_Client_Windows_AMD64.zip" \
  "$cotten_zip" "aeee85c249d9dcaeafd976b6640ed90bd539c19143858026dd7c359441323c48"
rm -rf "$CACHE/cotten" && mkdir -p "$CACHE/cotten"
unzip_to "$cotten_zip" "$CACHE/cotten"
COTTEN_EXE="$(find "$CACHE/cotten" -type f -name '*.exe' | head -1)"
cp "$COTTEN_EXE" "$BIN/cottendns.exe"

if [ ! -s "$BIN/stormdns.exe" ] || [ ! -s "$BIN/soar-client.exe" ]; then
  echo "stormdns.exe / soar-client.exe are missing. Build them with tools/build-catng-go-engines.sh (needs Go)."
fi
echo "CatNG extra cores are in $BIN"
