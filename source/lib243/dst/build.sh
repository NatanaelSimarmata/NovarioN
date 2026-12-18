#!/bin/bash
# NovarioN 1.20 task 242 — build libnvdst.so (DST decoder wrapper) for the 4 Android ABIs.
# Usage: bash lib243/dst/build.sh [abi ...]   Output: lib149/so/<abi>/libnvdst.so   (NDK r27c, API 26, 16 KB pages)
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
    "$HERE/nvdst_jni.c" -lm -ldl \
    -Wl,--gc-sections -Wl,--version-script="$HERE/nvdst.map" \
    -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now \
    -Wl,--no-undefined -Wl,--build-id=sha1 -Wl,-soname,libnvdst.so \
    -o "$OUT/$ABI/libnvdst.so"
  "$TC/llvm-strip" --strip-unneeded "$OUT/$ABI/libnvdst.so"
  ls -l "$OUT/$ABI/libnvdst.so"
done
