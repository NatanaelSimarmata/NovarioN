#!/bin/bash
# NovarioN 1.23 (vc23) C15 — configure + build OpenAL Soft 1.24.3 as a static, backend-less library (loopback only).
# Usage: bash openal_build.sh <abi|host>   -> lib152/a3d/build/<abi>/openal/ (libopenal.a + deps)
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
ABI="$1"
NDK="${NDK:-$HOME/workspace/tools/ndk/android-ndk-r27c}"
SRC="$HERE/ext/openal-soft-1.24.3"
B="$HERE/build/$ABI/openal"
mkdir -p "$B"
OPTS=(-DLIBTYPE=STATIC -DCMAKE_BUILD_TYPE=Release -DCMAKE_POSITION_INDEPENDENT_CODE=ON
  -DALSOFT_UTILS=OFF -DALSOFT_NO_CONFIG_UTIL=ON -DALSOFT_EXAMPLES=OFF -DALSOFT_TESTS=OFF
  -DALSOFT_INSTALL=OFF -DALSOFT_INSTALL_CONFIG=OFF -DALSOFT_INSTALL_HRTF_DATA=OFF -DALSOFT_INSTALL_AMBDEC_PRESETS=OFF
  -DALSOFT_INSTALL_EXAMPLES=OFF -DALSOFT_INSTALL_UTILS=OFF -DALSOFT_UPDATE_BUILD_VERSION=OFF
  -DALSOFT_DLOPEN=OFF -DALSOFT_EAX=OFF -DALSOFT_RTKIT=OFF -DALSOFT_EMBED_HRTF_DATA=ON
  -DALSOFT_BACKEND_PIPEWIRE=OFF -DALSOFT_BACKEND_PULSEAUDIO=OFF -DALSOFT_BACKEND_ALSA=OFF -DALSOFT_BACKEND_OSS=OFF
  -DALSOFT_BACKEND_SOLARIS=OFF -DALSOFT_BACKEND_SNDIO=OFF -DALSOFT_BACKEND_JACK=OFF -DALSOFT_BACKEND_OBOE=OFF
  -DALSOFT_BACKEND_OPENSL=OFF -DALSOFT_BACKEND_PORTAUDIO=OFF -DALSOFT_BACKEND_SDL2=OFF -DALSOFT_BACKEND_SDL3=OFF
  -DALSOFT_BACKEND_WAVE=OFF -DALSOFT_BACKEND_COREAUDIO=OFF -DALSOFT_BACKEND_WINMM=OFF -DALSOFT_BACKEND_DSOUND=OFF
  -DALSOFT_BACKEND_WASAPI=OFF -DALSOFT_REQUIRE_NEON=OFF)
if [ "$ABI" = host ]; then
  TC=()
else
  TC=(-DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" -DANDROID_ABI="$ABI" -DANDROID_PLATFORM=android-26
      -DANDROID_STL=c++_static -DCMAKE_C_FLAGS="-ffunction-sections -fdata-sections -fvisibility=hidden"
      -DCMAKE_CXX_FLAGS="-ffunction-sections -fdata-sections -fvisibility=hidden -fvisibility-inlines-hidden")
fi
cd "$B"
[ -f Makefile ] || nice -n 19 cmake -G "Unix Makefiles" "${TC[@]}" "${OPTS[@]}" "$SRC" > cmake.log 2>&1 || { tail -30 cmake.log; exit 1; }
nice -n 19 make -j2 OpenAL > make.log 2>&1 || { tail -40 make.log; exit 1; }
ls -l "$B"/*.a
