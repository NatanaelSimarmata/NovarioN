#!/bin/bash
# NovarioN patch327 — build libnvaaudio.so = Oboe 1.10.0 (Apache-2.0, vendored
# unmodified in lib327/oboe/) static-linked + nvaaudio_oboe_jni.cpp, for 4 ABIs.
# Output: lib149/so/<abi>/libnvaaudio.so (NDK r27c, API 26, 16 KB pages).
# Conversion sources excluded (DISABLE_CONVERSION): builder forbids conversion.
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
NDK="${NDK:-$HOME/workspace/tools/ndk/android-ndk-r27c}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
OUT="$HERE/../lib149/so"
API=26
ABIS="${*:-arm64-v8a armeabi-v7a x86 x86_64}"
OBOE_SRC="src/aaudio/AAudioLoader.cpp src/aaudio/AudioStreamAAudio.cpp
src/common/AdpfWrapper.cpp src/common/AudioStream.cpp src/common/AudioStreamBuilder.cpp
src/common/FixedBlockAdapter.cpp src/common/FixedBlockReader.cpp src/common/FixedBlockWriter.cpp
src/common/LatencyTuner.cpp src/common/OboeExtensions.cpp src/common/Utilities.cpp
src/common/QuirksManager.cpp src/common/StabilizedCallback.cpp src/common/Trace.cpp
src/common/Version.cpp src/fifo/FifoBuffer.cpp src/fifo/FifoController.cpp
src/fifo/FifoControllerBase.cpp src/fifo/FifoControllerIndirect.cpp
src/opensles/AudioInputStreamOpenSLES.cpp src/opensles/AudioOutputStreamOpenSLES.cpp
src/opensles/AudioStreamBuffered.cpp src/opensles/AudioStreamOpenSLES.cpp
src/opensles/EngineOpenSLES.cpp src/opensles/OpenSLESUtilities.cpp
src/opensles/OutputMixerOpenSLES.cpp"
for ABI in $ABIS; do
  case $ABI in
    arm64-v8a)   T=aarch64-linux-android; CF2="" ;;
    armeabi-v7a) T=armv7a-linux-androideabi; CF2="-mthumb" ;;
    x86)         T=i686-linux-android; CF2="" ;;
    x86_64)      T=x86_64-linux-android; CF2="" ;;
    *) echo "bad abi $ABI"; exit 1 ;;
  esac
  mkdir -p "$OUT/$ABI"
  SRCS=""
  for f in $OBOE_SRC; do SRCS="$SRCS $HERE/oboe/$f"; done
  nice -n 19 "$TC/${T}${API}-clang++" -shared -std=c++17 -Os -DNDEBUG -fPIC \
    -ffunction-sections -fdata-sections -fvisibility=hidden \
    -DDISABLE_CONVERSION=1 $CF2 \
    -I"$HERE/oboe/include" -I"$HERE/oboe/src" \
    "$HERE/nvaaudio_oboe_jni.cpp" $SRCS \
    -static-libstdc++ -llog -lOpenSLES -lm -ldl \
    -Wl,--gc-sections -Wl,--version-script="$HERE/../lib242/aaudio/nvaaudio.map" \
    -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now \
    -Wl,--no-undefined -Wl,--build-id=sha1 -Wl,-soname,libnvaaudio.so \
    -o "$OUT/$ABI/libnvaaudio.so"
  "$TC/llvm-strip" --strip-unneeded "$OUT/$ABI/libnvaaudio.so"
  ls -l "$OUT/$ABI/libnvaaudio.so"
done
