#!/bin/bash
# NovarioN 1.23 r2 (worker loc) — build libnvlame.so (LAME 3.100 MP3 encoder + JNI glue) for the 4 Android ABIs.
# Usage: bash lib153/lame/build.sh [abi ...]        -> lib149/so/<abi>/libnvlame.so  (NDK r27c, API 26, 16 KB pages)
#        bash lib153/lame/build.sh host             -> /tmp/nvlame_host/libnvlame.so (host JVM test)
# LAME source: lame-3.100.tar.gz from https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz
#   sha256 ddfe36cab873794038ae2c1210557ad34857a4b6bdc515785d1da9e175b1da1e (unmodified; only our own config.h + JNI glue are added)
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
L="$HERE/lame-3.100"
[ -d "$L/libmp3lame" ] || (cd "$HERE" && tar xzf lame-3.100.tar.gz --no-same-owner)
NDK="${NDK:-$HOME/workspace/tools/ndk/android-ndk-r27c}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
OUT="$HERE/../../lib149/so"
API=26
SRCS="VbrTag.c bitstream.c encoder.c fft.c gain_analysis.c id3tag.c lame.c newmdct.c presets.c psymodel.c quantize.c quantize_pvt.c reservoir.c set_get.c tables.c takehiro.c util.c vbrquantize.c version.c"
FILES="$HERE/jni/nvlame_jni.c"; for s in $SRCS; do FILES="$FILES $L/libmp3lame/$s"; done
INC="-I$HERE/jni -I$L/include -I$L/libmp3lame"
CF="-Os -DHAVE_CONFIG_H -DNDEBUG -fPIC -ffunction-sections -fdata-sections -fvisibility=hidden -w"
ABIS="${*:-arm64-v8a armeabi-v7a x86 x86_64}"
for ABI in $ABIS; do
  if [ "$ABI" = host ]; then
    JH="${JAVA_HOME:-$HOME/workspace/tools/jdk-17.0.21.1+2}"
    mkdir -p /tmp/nvlame_host
    nice -n 19 gcc -shared $CF $INC -I"$JH/include" -I"$JH/include/linux" $FILES -lm -Wl,--gc-sections \
      -Wl,--version-script="$HERE/jni/nvlame.map" -o /tmp/nvlame_host/libnvlame.so
    ls -l /tmp/nvlame_host/libnvlame.so; continue
  fi
  case $ABI in
    arm64-v8a)   T=aarch64-linux-android; CF2="" ;;
    armeabi-v7a) T=armv7a-linux-androideabi; CF2="-mthumb" ;;
    x86)         T=i686-linux-android; CF2="" ;;
    x86_64)      T=x86_64-linux-android; CF2="" ;;
    *) echo "bad abi $ABI"; exit 1 ;;
  esac
  mkdir -p "$OUT/$ABI"
  nice -n 19 "$TC/${T}${API}-clang" -shared $CF $CF2 $INC $FILES -lm \
    -Wl,--gc-sections -Wl,--version-script="$HERE/jni/nvlame.map" \
    -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now \
    -Wl,--no-undefined -Wl,--build-id=sha1 -Wl,-soname,libnvlame.so \
    -o "$OUT/$ABI/libnvlame.so"
  "$TC/llvm-strip" --strip-unneeded "$OUT/$ABI/libnvlame.so"
  ls -l "$OUT/$ABI/libnvlame.so"
done
