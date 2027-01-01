#!/usr/bin/env bash
# Builds CatNG's Go DNS tunnel engines for Windows: StormDNS (pinned to the commit CatNG
# Android uses) and CatNG's own soar-client wrapper around Lantern's Soar.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ANDROID_ROOT="${CATNG_ANDROID_ROOT:-$ROOT/../android}"
CACHE="${CATNG_CORES_CACHE:-$ROOT/build/catng-cores}"
BIN="$ROOT/desktop/src/main/resources/bin/windows"
STORM_COMMIT=74385bc9854d4f4aab9cb7d78dc8c90de75860bd
SOAR_COMMIT=8e947a7733796954418fbc0027d6f81ea8ec71fb
mkdir -p "$CACHE" "$BIN"

export GOOS=windows GOARCH=amd64 CGO_ENABLED=0

if [ ! -d "$CACHE/StormDNS/.git" ]; then
  git clone https://github.com/iampedii/StormDNS.git "$CACHE/StormDNS"
fi
git -C "$CACHE/StormDNS" fetch --all --quiet || true
git -C "$CACHE/StormDNS" checkout --quiet "$STORM_COMMIT"
( cd "$CACHE/StormDNS" && go build -trimpath -ldflags "-s -w" -o "$BIN/stormdns.exe" ./cmd/client )

SOAR_SRC="$ANDROID_ROOT/dns-engines/soar-client"
SOAR_LIB="$ANDROID_ROOT/dns-engines/.build/soar"
if [ ! -d "$SOAR_LIB/.git" ]; then
  mkdir -p "$(dirname "$SOAR_LIB")"
  git clone https://github.com/getlantern/soar.git "$SOAR_LIB"
fi
git -C "$SOAR_LIB" checkout --quiet "$SOAR_COMMIT"
( cd "$SOAR_SRC" && go build -trimpath -ldflags "-s -w" -o "$BIN/soar-client.exe" . )

echo "stormdns.exe and soar-client.exe are in $BIN"
