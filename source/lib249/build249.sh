#!/bin/bash
# 249 (1.32) — build libnva3d.so with Steam Audio engine ("Amura") for the 4 Android ABIs into lib249/so/<abi>/,
# reusing the cached Resonance/OpenAL objects from lib152/a3d/build/<abi>/obj (run lib152/a3d/build.sh first if absent).
# Also installs the OFFICIAL Valve libphonon.so (Steam Audio SDK 4.8.1, steamaudio_4.8.1.zip,
# sha256 4a0aa5ec1176f38f0b0993a37c2259d9e86f27e22d5e24f83ec4c3cb9a1d5449) stripped, per ABI:
#   arm64-v8a=android-armv8  armeabi-v7a=android-armv7  x86_64=android-x64  x86=android-x86
# Usage: STEAM_SDK=/path/to/extracted/steamaudio bash lib249/build249.sh
set -euo pipefail
B="$(cd "$(dirname "$0")/.." && pwd)"
NDK="${NDK:-$HOME/workspace/tools/ndk/android-ndk-r27c}"
TCB="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
API=26
A3D="$B/lib152/a3d"
INC="-I$A3D -I$A3D/ext/steam-audio-4.8.1/include"
for ABI in arm64-v8a armeabi-v7a x86 x86_64; do
  case $ABI in
    arm64-v8a)   T=aarch64-linux-android; F2="";        SDK=android-armv8 ;;
    armeabi-v7a) T=armv7a-linux-androideabi; F2="-mthumb -mfpu=neon"; SDK=android-armv7 ;;
    x86)         T=i686-linux-android; F2="-msse2 -mfpmath=sse"; SDK=android-x86 ;;
    x86_64)      T=x86_64-linux-android; F2="";         SDK=android-x64 ;;
  esac
  OD="$B/lib249/build/$ABI/obj"; mkdir -p "$OD" "$B/lib249/so/$ABI"
  FL="-O2 -fPIC -ffunction-sections -fdata-sections -fvisibility=hidden -fvisibility-inlines-hidden $F2 -DPLATFORM_ANDROID"
  for f in nva3d_core nva3d_steam nva3d_jni; do
    nice -n 19 "$TCB/${T}${API}-clang++" -std=c++17 $FL $INC -DNDEBUG -Wall -c "$A3D/$f.cc" -o "$OD/nv_$f.o"
  done
  # cached objects minus the ones just recompiled
  OBJS=$(ls "$A3D/build/$ABI/obj"/*.o | grep -vE 'nv_nva3d_(core|jni)\.o$')
  AL_LIBS=$(ls "$A3D/build/$ABI/openal/"*.a)
  nice -n 19 "$TCB/${T}${API}-clang++" -shared -static-libstdc++ $OBJS "$OD"/nv_nva3d_core.o "$OD"/nv_nva3d_steam.o "$OD"/nv_nva3d_jni.o $AL_LIBS -llog -lm -ldl \
    -Wl,--gc-sections -Wl,--version-script="$A3D/nva3d.map" \
    -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now \
    -Wl,--no-undefined -Wl,--build-id=sha1 -Wl,-soname,libnva3d.so -o "$B/lib249/so/$ABI/libnva3d.so"
  "$TCB/llvm-strip" --strip-unneeded "$B/lib249/so/$ABI/libnva3d.so"
  if [ -n "${STEAM_SDK:-}" ]; then
    cp "$STEAM_SDK/lib/$SDK/libphonon.so" "$B/lib249/so/$ABI/libphonon.so"
    "$TCB/llvm-strip" --strip-all "$B/lib249/so/$ABI/libphonon.so"
  fi
  ls -l "$B/lib249/so/$ABI/"
done
