/* NovarioN 1.20 task 242 — AAudio exclusive built-in output (libnvaaudio.so).
 * dlopen("libaaudio.so") + dlsym, so the library itself loads on any Android version and
 * simply reports unavailable where AAudio does not exist (pre-API 26). The stream is opened
 * with AAUDIO_SHARING_MODE_EXCLUSIVE; the caller (Nv242Aaudio) only claims "engaged" when
 * the opened stream really reports exclusive sharing at the requested rate/format — many
 * phones silently downgrade to shared, and that must be labelled fallback, never bit-perfect.
 * No new permissions: AAudio output needs none. */
#define _GNU_SOURCE
#include <jni.h>
#include <dlfcn.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

/* AAudio constants (stable ABI values from <aaudio/AAudio.h>) */
#define NV_AAUDIO_OK 0
#define NV_DIRECTION_OUTPUT 0
#define NV_SHARING_EXCLUSIVE 0
#define NV_SHARING_SHARED 1
#define NV_FORMAT_PCM_I16 1
#define NV_FORMAT_PCM_FLOAT 2
#define NV_PERF_LOW_LATENCY 12
#define NV_USAGE_MEDIA 1
#define NV_CONTENT_MUSIC 2

typedef struct AAudioStreamStruct AAudioStream;
typedef struct AAudioStreamBuilderStruct AAudioStreamBuilder;

typedef int32_t (*fn_create_builder)(AAudioStreamBuilder **);
typedef void (*fn_builder_set_int)(AAudioStreamBuilder *, int32_t);
typedef int32_t (*fn_builder_open)(AAudioStreamBuilder *, AAudioStream **);
typedef int32_t (*fn_builder_delete)(AAudioStreamBuilder *);
typedef int32_t (*fn_stream_get_int)(AAudioStream *);
typedef int32_t (*fn_stream_request)(AAudioStream *);
typedef int32_t (*fn_stream_write)(AAudioStream *, const void *, int32_t, int64_t);
typedef int64_t (*fn_stream_get_i64)(AAudioStream *);
typedef int32_t (*fn_stream_timestamp)(AAudioStream *, int32_t, int64_t *, int64_t *);

static void *g_lib;
static fn_create_builder p_create;
static fn_builder_set_int p_set_direction, p_set_sharing, p_set_rate, p_set_channels,
    p_set_format, p_set_device, p_set_perf, p_set_usage, p_set_content;
static fn_builder_open p_open;
static fn_builder_delete p_builder_delete;
static fn_stream_get_int p_get_rate, p_get_channels, p_get_format, p_get_sharing, p_get_device;
static fn_stream_get_int p_get_bufcap, p_get_bufsize, p_get_burst, p_get_xrun, p_get_perf;
static fn_stream_get_i64 p_get_frames_written;
static fn_stream_timestamp p_get_timestamp;
typedef int32_t (*fn_set_bufsize)(AAudioStream *, int32_t);
static fn_set_bufsize p_set_bufsize;
static fn_stream_request p_start, p_stop, p_close;
static fn_stream_write p_write;
static int g_tried;

static int load_aaudio(void) {
    if (g_lib) return 1;
    if (g_tried) return 0;
    g_tried = 1;
    g_lib = dlopen("libaaudio.so", RTLD_NOW | RTLD_LOCAL);
    if (!g_lib) return 0;
#define SYM(dst, name) do { *(void **)(&(dst)) = dlsym(g_lib, name); if (!(dst)) return 0; } while (0)
    SYM(p_create, "AAudio_createStreamBuilder");
    SYM(p_set_direction, "AAudioStreamBuilder_setDirection");
    SYM(p_set_sharing, "AAudioStreamBuilder_setSharingMode");
    SYM(p_set_rate, "AAudioStreamBuilder_setSampleRate");
    SYM(p_set_channels, "AAudioStreamBuilder_setChannelCount");
    SYM(p_set_format, "AAudioStreamBuilder_setFormat");
    SYM(p_set_device, "AAudioStreamBuilder_setDeviceId");
    SYM(p_set_perf, "AAudioStreamBuilder_setPerformanceMode");
    SYM(p_open, "AAudioStreamBuilder_openStream");
    SYM(p_builder_delete, "AAudioStreamBuilder_delete");
    SYM(p_get_rate, "AAudioStream_getSampleRate");
    SYM(p_get_channels, "AAudioStream_getChannelCount");
    SYM(p_get_format, "AAudioStream_getFormat");
    SYM(p_get_sharing, "AAudioStream_getSharingMode");
    SYM(p_get_device, "AAudioStream_getDeviceId");
    SYM(p_start, "AAudioStream_requestStart");
    *(void **)(&p_get_bufcap) = dlsym(g_lib, "AAudioStream_getBufferCapacityInFrames");
    *(void **)(&p_get_bufsize) = dlsym(g_lib, "AAudioStream_getBufferSizeInFrames");
    *(void **)(&p_get_burst) = dlsym(g_lib, "AAudioStream_getFramesPerBurst");
    *(void **)(&p_get_xrun) = dlsym(g_lib, "AAudioStream_getXRunCount");
    *(void **)(&p_set_bufsize) = dlsym(g_lib, "AAudioStream_setBufferSizeInFrames");
    /* patch326: verifikasi performance mode + timestamp latency; opsional semua */
    *(void **)(&p_get_perf) = dlsym(g_lib, "AAudioStream_getPerformanceMode");
    *(void **)(&p_get_frames_written) = dlsym(g_lib, "AAudioStream_getFramesWritten");
    *(void **)(&p_get_timestamp) = dlsym(g_lib, "AAudioStream_getTimestamp");
    SYM(p_stop, "AAudioStream_requestStop");
    SYM(p_close, "AAudioStream_close");
    SYM(p_write, "AAudioStream_write");
#undef SYM
    /* usage/content setters are API 28+; optional */
    *(void **)(&p_set_usage) = dlsym(g_lib, "AAudioStreamBuilder_setUsage");
    *(void **)(&p_set_content) = dlsym(g_lib, "AAudioStreamBuilder_setContentType");
    return 1;
}

struct nv_stream {
    AAudioStream *s;
    int32_t rate, channels, format, sharing, device, perf;
};

JNIEXPORT jboolean JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nAvailable(JNIEnv *env, jclass cls) {
    (void) env; (void) cls;
    return load_aaudio() ? JNI_TRUE : JNI_FALSE;
}

/* format: 1 = PCM16, 2 = float (AAudio values). Returns handle or 0. */
JNIEXPORT jlong JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nOpen(JNIEnv *env, jclass cls,
                                           jint rate, jint channels, jint format, jint deviceId) {
    (void) env; (void) cls;
    if (!load_aaudio() || rate <= 0 || channels <= 0 || channels > 8) return 0;
    if (format != NV_FORMAT_PCM_I16 && format != NV_FORMAT_PCM_FLOAT) return 0;
    AAudioStreamBuilder *b = NULL;
    if (p_create(&b) != NV_AAUDIO_OK || !b) return 0;
    p_set_direction(b, NV_DIRECTION_OUTPUT);
    p_set_sharing(b, NV_SHARING_EXCLUSIVE);
    p_set_rate(b, rate);
    p_set_channels(b, channels);
    p_set_format(b, format);
    if (deviceId > 0) p_set_device(b, deviceId);
    p_set_perf(b, NV_PERF_LOW_LATENCY);
    if (p_set_usage) p_set_usage(b, NV_USAGE_MEDIA);
    if (p_set_content) p_set_content(b, NV_CONTENT_MUSIC);
    AAudioStream *s = NULL;
    int32_t r = p_open(b, &s);
    p_builder_delete(b);
    if (r != NV_AAUDIO_OK || !s) return 0;
    struct nv_stream *h = (struct nv_stream *) calloc(1, sizeof(*h));
    if (!h) { p_close(s); return 0; }
    h->s = s;
    h->rate = p_get_rate(s);
    h->channels = p_get_channels(s);
    h->format = p_get_format(s);
    h->sharing = p_get_sharing(s);
    h->device = p_get_device(s);
    h->perf = p_get_perf ? p_get_perf(s) : -1;   /* -1 = OS tidak melaporkan */
    /* 243 low latency: buffer = 2 bursts when the OS allows it (structural, measured in stats) */
    if (p_get_burst && p_set_bufsize) { int32_t burst = p_get_burst(s); if (burst > 0) p_set_bufsize(s, burst * 2); }
    if (p_start(s) != NV_AAUDIO_OK) {
        p_close(s);
        free(h);
        return 0;
    }
    return (jlong) (intptr_t) h;
}

/* out[0..9] = rate, channels, format, sharing, deviceId, bufCapacity, bufSize,
 * burst, xrun, performanceMode — all as actually granted/reported by the OS. */
JNIEXPORT void JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nInfo(JNIEnv *env, jclass cls, jlong handle, jintArray out) {
    (void) cls;
    if (!handle || !out) return;
    struct nv_stream *h = (struct nv_stream *) (intptr_t) handle;
    jint v[10];
    v[0] = h->rate; v[1] = h->channels; v[2] = h->format; v[3] = h->sharing; v[4] = h->device;
    v[5] = p_get_bufcap ? p_get_bufcap(h->s) : 0;
    v[6] = p_get_bufsize ? p_get_bufsize(h->s) : 0;
    v[7] = p_get_burst ? p_get_burst(h->s) : 0;
    v[8] = p_get_xrun ? p_get_xrun(h->s) : 0;
    v[9] = p_get_perf ? p_get_perf(h->s) : h->perf;
    jsize n = (*env)->GetArrayLength(env, out);
    if (n > 10) n = 10;
    if (n > 0) (*env)->SetIntArrayRegion(env, out, 0, n, v);
}

/* Blocking write of `frames` frames from a direct ByteBuffer at byte offset pos.
 * Returns frames written (>=0, may be short on timeout) or a negative AAudio error. */
JNIEXPORT jint JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nWrite(JNIEnv *env, jclass cls, jlong handle,
                                            jobject buf, jint pos, jint frames) {
    (void) cls;
    if (!handle || !buf || frames <= 0) return -1;
    struct nv_stream *h = (struct nv_stream *) (intptr_t) handle;
    char *base = (char *) (*env)->GetDirectBufferAddress(env, buf);
    if (!base) return -1;
    /* 250 ms timeout: paces the decoder like the USB ring buffer, never wedges the sink */
    int32_t r = p_write(h->s, base + pos, frames, 250000000LL);
    return (jint) r;
}

/* patch326 live stats, out[0..7] = xrun, bufSize, bufCapacity, burst, perfMode,
 * framesWritten, timestampFrames, timestampTimeNs (CLOCK_MONOTONIC=1).
 * -1/0 where the OS does not report; timestamp stays 0 until the stream runs. */
JNIEXPORT void JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nStats(JNIEnv *env, jclass cls, jlong handle, jlongArray out) {
    (void) cls;
    if (!handle || !out) return;
    struct nv_stream *h = (struct nv_stream *) (intptr_t) handle;
    jlong v[8];
    v[0] = p_get_xrun ? p_get_xrun(h->s) : -1;
    v[1] = p_get_bufsize ? p_get_bufsize(h->s) : 0;
    v[2] = p_get_bufcap ? p_get_bufcap(h->s) : 0;
    v[3] = p_get_burst ? p_get_burst(h->s) : 0;
    v[4] = p_get_perf ? p_get_perf(h->s) : h->perf;
    v[5] = p_get_frames_written ? p_get_frames_written(h->s) : 0;
    v[6] = 0; v[7] = 0;
    if (p_get_timestamp) {
        int64_t frames = 0, time_ns = 0;
        if (p_get_timestamp(h->s, 1, &frames, &time_ns) == NV_AAUDIO_OK && frames > 0) {
            v[6] = frames; v[7] = time_ns;
        }
    }
    jsize n = (*env)->GetArrayLength(env, out);
    if (n > 8) n = 8;
    if (n > 0) (*env)->SetLongArrayRegion(env, out, 0, n, v);
}

/* patch326 adaptive buffer tuning: returns the size the OS actually set, or -1. */
JNIEXPORT jint JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nSetBuffer(JNIEnv *env, jclass cls, jlong handle, jint frames) {
    (void) env; (void) cls;
    if (!handle || frames <= 0 || !p_set_bufsize) return -1;
    struct nv_stream *h = (struct nv_stream *) (intptr_t) handle;
    return (jint) p_set_bufsize(h->s, frames);
}

JNIEXPORT void JNICALL
Java_com_novarion_app_nv_Nv242Aaudio_nClose(JNIEnv *env, jclass cls, jlong handle) {
    (void) env; (void) cls;
    if (!handle) return;
    struct nv_stream *h = (struct nv_stream *) (intptr_t) handle;
    if (h->s) {
        p_stop(h->s);
        p_close(h->s);
    }
    free(h);
}
