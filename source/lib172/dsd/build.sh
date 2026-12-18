#!/bin/bash
# NovarioN 1.23 r20 task 5 — build libnvdsd.so (own DSD/DST native decoder) for the 4 Android ABIs.
# Usage: bash lib172/dsd/build.sh [abi ...]   Output: lib149/so/<abi>/libnvdsd.so   (NDK r27c, API 26, 16 KB pages)
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
NDK="${NDK:-$HOME/workspace/tools/ndk/android-ndk-r27c}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
OUT="$HERE/../../lib149/so"
API=26
ABIS="${*:-arm64-v8a armeabi-v7a x86 x86_64}"
CF="-Os -Wall -Wextra -Wno-unused-parameter -ffunction-sections -fdata-sections -fvisibility=hidden -DNDEBUG -fPIC"
for ABI in $ABIS; do
  case $ABI in
    arm64-v8a)   T=aarch64-linux-android; CF2="" ;;
    armeabi-v7a) T=armv7a-linux-androideabi; CF2="-mthumb" ;;
    x86)         T=i686-linux-android; CF2="" ;;
    x86_64)      T=x86_64-linux-android; CF2="" ;;
    *) echo "bad abi $ABI"; exit 1 ;;
  esac
  mkdir -p "$OUT/$ABI"
  nice -n 19 "$TC/${T}${API}-clang" -shared $CF $CF2 \
    "$HERE/nvdsd_jni.c" "$HERE/nvdsd_core.c" -lm \
    -Wl,--gc-sections -Wl,--version-script="$HERE/nvdsd.map" \
    -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now \
    -Wl,--no-undefined -Wl,--build-id=sha1 -Wl,-soname,libnvdsd.so \
    -o "$OUT/$ABI/libnvdsd.so"
  "$TC/llvm-strip" --strip-unneeded "$OUT/$ABI/libnvdsd.so"
  ls -l "$OUT/$ABI/libnvdsd.so"
done
