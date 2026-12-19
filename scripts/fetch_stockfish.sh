#!/usr/bin/env bash
# Fetches the official Stockfish ARM64 binary into jniLibs as libstockfish.so.
# 1) tries the official release tarball, 2) falls back to building from source with the Android NDK.
# Works in GitHub Actions and in Termux (needs curl, tar, find; the fallback also needs git, make, NDK).
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=app/src/main/jniLibs/arm64-v8a/libstockfish.so
mkdir -p "$(dirname "$OUT")"
TMP=$(mktemp -d)

try_release() {
  local tag="$1"
  local url="https://github.com/official-stockfish/Stockfish/releases/download/${tag}/stockfish-android-armv8.tar"
  echo ">> Downloading $url"
  curl -fL --retry 3 -o "$TMP/sf.tar" "$url" || return 1
  tar -xf "$TMP/sf.tar" -C "$TMP" || return 1
  local bin
  bin=$(find "$TMP" -type f -name 'stockfish-android-armv8*' ! -name '*.tar' | head -n1)
  [ -n "$bin" ] || return 1
  cp "$bin" "$OUT"
}

build_source() {
  echo ">> Release download failed, building Stockfish from source with the NDK"
  : "${ANDROID_NDK_HOME:?ANDROID_NDK_HOME must point to an Android NDK}"
  git clone --depth 1 --branch sf_17.1 https://github.com/official-stockfish/Stockfish.git "$TMP/src"
  export PATH="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin:$PATH"
  make -C "$TMP/src/src" -j"$(nproc)" build ARCH=armv8 COMP=ndk
  cp "$TMP/src/src/stockfish" "$OUT"
}

if try_release sf_17.1 || try_release sf_17; then :; else build_source; fi
chmod +x "$OUT"
head -c 4 "$OUT" | grep -q ELF || { echo "!! $OUT is not an ELF binary"; exit 1; }
ls -l "$OUT"
echo ">> Stockfish ready: $OUT"
