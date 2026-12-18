#!/bin/bash
# NovarioN 1.23 (vc23) C15 — build libnva3d.so ("Dol by Amura" › Audio 3D) for the 4 Android ABIs, or a host test archive.
# Contents: own wrapper (nva3d_*.cc) + Google Resonance Audio core (Apache-2.0, ext/resonance-audio-master, minimal subset:
# no geometrical_acoustics / vorbis / unity / tests; wav reader kept: the SADIE HRIRs are embedded WAVs) + Eigen 3.4.0 headers (MPL-2.0, EIGEN_MPL2_ONLY) + pffft
# (BSD-like FFTPACK licence, ext/pffft) + SADIE HRTF assets (Apache-2.0) + OpenAL Soft 1.24.3 static (LGPL-2.0+, openal_build.sh).
# Usage: bash lib152/a3d/build.sh [abi ...|host]   Output: lib149/so/<abi>/libnva3d.so   (NDK r27c, API 26, 16 KB pages)
# Run under: flock /tmp/nv152native.lock (heavy). Uses nice 19 and 2 parallel compiles.
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
NDK="${NDK:-$HOME/workspace/tools/ndk/android-ndk-r27c}"
TCB="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
OUT="$HERE/../../lib149/so"
API=26
RA="$HERE/ext/resonance-audio-master"
ABIS="${*:-arm64-v8a armeabi-v7a x86 x86_64}"

RA_CC="platforms/common/utils.cc platforms/common/room_effects_utils.cc"
for f in ambisonics/ambisonic_binaural_decoder ambisonics/ambisonic_lookup_table ambisonics/associated_legendre_polynomials_generator \
  ambisonics/foa_rotator ambisonics/hoa_rotator ambisonics/stereo_from_soundfield_converter api/resonance_audio_api \
  base/audio_buffer base/channel_view base/misc_math base/simd_utils base/spherical_angle config/source_config \
  dsp/biquad_filter dsp/channel_converter dsp/circular_buffer dsp/delay_filter dsp/distance_attenuation dsp/fft_manager \
  dsp/filter_coefficient_generators dsp/fir_filter dsp/gain dsp/gain_mixer dsp/gain_processor dsp/mixer dsp/mono_pole_filter \
  dsp/multi_channel_iir dsp/near_field_processor dsp/occlusion_calculator dsp/partitioned_fft_filter dsp/reflections_processor \
  dsp/resampler dsp/reverb_onset_compensator dsp/reverb_onset_update_processor dsp/sh_hrir_creator dsp/shoe_box_room \
  dsp/spectral_reverb dsp/stereo_panner dsp/utils graph/ambisonic_binaural_decoder_node graph/ambisonic_mixing_encoder_node \
  graph/buffered_source_node graph/foa_rotator_node graph/gain_mixer_node graph/gain_node graph/graph_manager \
  graph/hoa_rotator_node graph/mixer_node graph/mono_from_soundfield_node graph/near_field_effect_node graph/occlusion_node \
  graph/reflections_node graph/resonance_audio_api_impl graph/reverb_node graph/source_parameters_manager \
  graph/stereo_mixing_panner_node node/processing_node node/sink_node node/source_node utils/buffer_crossfader \
  utils/buffer_partitioner utils/buffer_unpartitioner utils/lockless_task_queue utils/planar_interleaved_conversion \
  utils/sample_type_conversion utils/sum_and_difference_processor utils/wav utils/wav_reader; do RA_CC="$RA_CC resonance_audio/$f.cc"; done
RA_CC="$RA_CC third_party/SADIE_hrtf_database/generated/hrtf_assets.cc"

INC="-I$RA/resonance_audio -I$RA -I$RA/third_party/SADIE_hrtf_database/generated -I$HERE/ext/eigen-3.4.0 -I$HERE/ext/pffft -I$HERE/ext/steam-audio-4.8.1/include \
 -I$HERE/ext/openal-soft-1.24.3/include -I$HERE"
DEF="-DEIGEN_MPL2_ONLY -DNDEBUG -DAL_LIBTYPE_STATIC"

compile_all() {   # $1 = objdir, $2 = cc, $3 = cxx, $4 = flags
  local OD="$1" CC="$2" CXX="$3" FL="$4" list="$OD/list.txt"
  mkdir -p "$OD"; : > "$list"
  for f in $RA_CC; do
    o="$OD/ra_$(echo "$f" | tr '/' '_').o"
    [ "$o" -nt "$RA/$f" ] || echo "$CXX -std=c++14 $FL $INC $DEF -Wno-deprecated-declarations -c $RA/$f -o $o" >> "$list"
  done
  for f in pffft.c pffft_common.c; do
    o="$OD/pf_${f%.c}.o"
    [ "$o" -nt "$HERE/ext/pffft/$f" ] || echo "$CC $FL -DNDEBUG -I$HERE/ext/pffft -c $HERE/ext/pffft/$f -o $o" >> "$list"
  done
  local NV="nva3d_core.cc nva3d_resonance.cc nva3d_openal.cc nva3d_steam.cc"; [ "$5" = host ] || NV="$NV nva3d_jni.cc"
  for f in $NV; do
    o="$OD/nv_${f%.cc}.o"
    if [ ! "$o" -nt "$HERE/$f" ] || [ "$HERE/nva3d_core.h" -nt "$o" ]; then
      echo "$CXX -std=c++17 $FL $INC $DEF -Wall -c $HERE/$f -o $o" >> "$list"
    fi
  done
  [ -s "$list" ] && tr '\n' '\0' < "$list" | nice -n 19 xargs -0 -P2 -I{} sh -c '{}' || true
  for f in $RA_CC; do [ -f "$OD/ra_$(echo "$f" | tr '/' '_').o" ] || { echo "missing object for $f"; exit 1; }; done
  for f in $NV; do o="$OD/nv_${f%.cc}.o"; [ "$o" -nt "$HERE/$f" ] || { echo "compile failed: $f"; exit 1; }; done
  for f in pffft pffft_common; do [ -f "$OD/pf_$f.o" ] || { echo "compile failed: $f"; exit 1; }; done
}

for ABI in $ABIS; do
  if [ "$ABI" = host ]; then
    OD="$HERE/build/host/obj"
    [ -f "$HERE/build/host/openal/libopenal.a" ] || bash "$HERE/openal_build.sh" host
    compile_all "$OD" "gcc" "g++" "-O2 -fPIC -msse2 -ffunction-sections -fdata-sections" host
    rm -f "$HERE/build/host/libnva3d_host.a"
    ar rcs "$HERE/build/host/libnva3d_host.a" "$OD"/*.o
    ls -l "$HERE/build/host/libnva3d_host.a"
    continue
  fi
  case $ABI in
    arm64-v8a)   T=aarch64-linux-android; F2="" ;;
    armeabi-v7a) T=armv7a-linux-androideabi; F2="-mthumb -mfpu=neon" ;;
    x86)         T=i686-linux-android; F2="-msse2 -mfpmath=sse" ;;
    x86_64)      T=x86_64-linux-android; F2="" ;;
    *) echo "bad abi $ABI"; exit 1 ;;
  esac
  [ -f "$HERE/build/$ABI/openal/libopenal.a" ] || bash "$HERE/openal_build.sh" "$ABI"
  OD="$HERE/build/$ABI/obj"
  FL="-O2 -fPIC -ffunction-sections -fdata-sections -fvisibility=hidden -fvisibility-inlines-hidden $F2 -DPLATFORM_ANDROID"
  compile_all "$OD" "$TCB/${T}${API}-clang" "$TCB/${T}${API}-clang++" "$FL"
  mkdir -p "$OUT/$ABI"
  AL_LIBS=$(ls "$HERE/build/$ABI/openal/"*.a)
  nice -n 19 "$TCB/${T}${API}-clang++" -shared -static-libstdc++ "$OD"/*.o $AL_LIBS -llog -lm -ldl \
    -Wl,--gc-sections -Wl,--version-script="$HERE/nva3d.map" \
    -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384 -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now \
    -Wl,--no-undefined -Wl,--build-id=sha1 -Wl,-soname,libnva3d.so -o "$OUT/$ABI/libnva3d.so"
  "$TCB/llvm-strip" --strip-unneeded "$OUT/$ABI/libnva3d.so"
  ls -l "$OUT/$ABI/libnva3d.so"
done
