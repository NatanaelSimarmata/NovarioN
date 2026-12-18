/* NovarioN patch327 — Google Oboe 1.10.0 (Apache-2.0, see oboe/LICENSE) output path.
 * Replaces the direct-AAudio JNI in libnvaaudio.so with a real Oboe stream:
 * AudioStreamBuilder setSharingMode(SharingMode::Exclusive) +
 * setPerformanceMode(PerformanceMode::LowLatency), AudioApi::AAudio forced,
 * format/channel/sample-rate conversion NOT allowed (bit-perfect intent).
 * PCM from Nv151UsbTap -> Nv242Aaudio.write -> AudioStream::write() here.
 * Granted sharing/performance/rate/format are read back from the opened Oboe
 * stream (Oboe refreshes them from AAudio after open); the Java caller only
 * claims "engaged" when exclusive + exact rate/channels/format were granted,
 * otherwise it closes and falls back to the normal Android output path.
 * No new permissions. Oboe sources vendored unmodified in lib327/oboe/. */
#include <jni.h>
#include <cstdint>
#include <memory>
#include <oboe/Oboe.h>

namespace {
struct NvOboeStream {
    std::shared_ptr<oboe::AudioStream> stream;
};
}  // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nAvailable(JNIEnv *, jclass) {
    // Oboe itself is linked in; AAudio backend must exist for exclusive mode.
    return oboe::AudioStreamBuilder::isAAudioSupported() ? JNI_TRUE : JNI_FALSE;
}

/* format: 1 = PCM16, 2 = float (same values as oboe::AudioFormat). Handle or 0. */
JNIEXPORT jlong JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nOpen(JNIEnv *, jclass,
                                           jint rate, jint channels, jint format, jint deviceId) {
    if (rate <= 0 || channels <= 0 || channels > 8) return 0;
    if (format != 1 && format != 2) return 0;
    oboe::AudioStreamBuilder builder;
    builder.setDirection(oboe::Direction::Output)
            ->setAudioApi(oboe::AudioApi::AAudio)
            ->setSharingMode(oboe::SharingMode::Exclusive)
            ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
            ->setSampleRate(rate)
            ->setChannelCount(channels)
            ->setFormat(static_cast<oboe::AudioFormat>(format))
            ->setFormatConversionAllowed(false)
            ->setChannelConversionAllowed(false)
            ->setSampleRateConversionQuality(oboe::SampleRateConversionQuality::None)
            ->setUsage(oboe::Usage::Media)
            ->setContentType(oboe::ContentType::Music);
    if (deviceId > 0) builder.setDeviceId(deviceId);
    auto *h = new NvOboeStream();
    oboe::Result r = builder.openStream(h->stream);
    if (r != oboe::Result::OK || !h->stream) { delete h; return 0; }
    // Low latency: buffer = 2 bursts when the OS allows it (same as patch243/326).
    int32_t burst = h->stream->getFramesPerBurst();
    if (burst > 0) h->stream->setBufferSizeInFrames(burst * 2);
    if (h->stream->requestStart() != oboe::Result::OK) {
        h->stream->close();
        delete h;
        return 0;
    }
    return static_cast<jlong>(reinterpret_cast<intptr_t>(h));
}

/* out[0..9] = rate, channels, format, sharing, deviceId, bufCapacity, bufSize,
 * burst, xrun, performanceMode — granted/reported by Oboe/OS, not requested. */
JNIEXPORT void JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nInfo(JNIEnv *env, jclass, jlong handle, jintArray out) {
    if (!handle || !out) return;
    auto *h = reinterpret_cast<NvOboeStream *>(static_cast<intptr_t>(handle));
    auto &s = h->stream;
    auto xrun = s->getXRunCount();
    jint v[10];
    v[0] = s->getSampleRate();
    v[1] = s->getChannelCount();
    v[2] = static_cast<jint>(s->getFormat());
    v[3] = static_cast<jint>(s->getSharingMode());
    v[4] = s->getDeviceId();
    v[5] = s->getBufferCapacityInFrames();
    v[6] = s->getBufferSizeInFrames();
    v[7] = s->getFramesPerBurst();
    v[8] = xrun ? xrun.value() : 0;
    v[9] = static_cast<jint>(s->getPerformanceMode());
    jsize n = env->GetArrayLength(out);
    if (n > 10) n = 10;
    if (n > 0) env->SetIntArrayRegion(out, 0, n, v);
}

/* Blocking Oboe write of `frames` frames; frames written or negative error. */
JNIEXPORT jint JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nWrite(JNIEnv *env, jclass, jlong handle,
                                            jobject buf, jint pos, jint frames) {
    if (!handle || !buf || frames <= 0) return -1;
    auto *h = reinterpret_cast<NvOboeStream *>(static_cast<intptr_t>(handle));
    char *base = static_cast<char *>(env->GetDirectBufferAddress(buf));
    if (!base) return -1;
    // 250 ms timeout: paces the decoder, never wedges the sink (same as before).
    auto r = h->stream->write(base + pos, frames, 250000000LL);
    if (!r) return static_cast<jint>(r.error());
    return r.value();
}

/* out[0..7] = xrun, bufSize, bufCapacity, burst, perfMode, framesWritten,
 * timestampFrames, timestampTimeNs (CLOCK_MONOTONIC). */
JNIEXPORT void JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nStats(JNIEnv *env, jclass, jlong handle, jlongArray out) {
    if (!handle || !out) return;
    auto *h = reinterpret_cast<NvOboeStream *>(static_cast<intptr_t>(handle));
    auto &s = h->stream;
    auto xrun = s->getXRunCount();
    jlong v[8];
    v[0] = xrun ? xrun.value() : -1;
    v[1] = s->getBufferSizeInFrames();
    v[2] = s->getBufferCapacityInFrames();
    v[3] = s->getFramesPerBurst();
    v[4] = static_cast<jint>(s->getPerformanceMode());
    v[5] = s->getFramesWritten();
    v[6] = 0; v[7] = 0;
    auto ts = s->getTimestamp(CLOCK_MONOTONIC);
    if (ts && ts.value().position > 0) {
        v[6] = ts.value().position;
        v[7] = ts.value().timestamp;
    }
    jsize n = env->GetArrayLength(out);
    if (n > 8) n = 8;
    if (n > 0) env->SetLongArrayRegion(out, 0, n, v);
}

JNIEXPORT jint JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nSetBuffer(JNIEnv *, jclass, jlong handle, jint frames) {
    if (!handle || frames <= 0) return -1;
    auto *h = reinterpret_cast<NvOboeStream *>(static_cast<intptr_t>(handle));
    auto r = h->stream->setBufferSizeInFrames(frames);
    return r ? r.value() : -1;
}

JNIEXPORT void JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nClose(JNIEnv *, jclass, jlong handle) {
    if (!handle) return;
    auto *h = reinterpret_cast<NvOboeStream *>(static_cast<intptr_t>(handle));
    if (h->stream) {
        h->stream->requestStop();
        h->stream->close();
        h->stream.reset();
    }
    delete h;
}

}  // extern "C"
