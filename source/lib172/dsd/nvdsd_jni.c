/* NovarioN 1.23 r20 task 5 — libnvdsd JNI glue for com.novarion.app.nv.Nv172DsdDecoder. */
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include "nvdsd_core.h"

#define CHUNK 65536

typedef struct J {
    JNIEnv *env;       /* valid only during a native call (callbacks run on the calling thread) */
    jobject ra;        /* global ref to Nv149Ra */
    jmethodID mid_read;
    jbyteArray jbuf;   /* global ref, CHUNK bytes */
    NvDsdIo io;
    NvDsd *d;
} J;

static int jread(void *op, int64_t pos, uint8_t *buf, int n) {
    J *j = op;
    JNIEnv *env = j->env;
    if (n > CHUNK) n = CHUNK;
    jint r = (*env)->CallIntMethod(env, j->ra, j->mid_read, (jlong)pos, j->jbuf, 0, n);
    if ((*env)->ExceptionCheck(env)) { (*env)->ExceptionClear(env); return -1; }
    if (r <= 0) return 0;
    if (r > n) r = n;
    (*env)->GetByteArrayRegion(env, j->jbuf, 0, r, (jbyte *)buf);
    return r;
}

static void jfree(JNIEnv *env, J *j) {
    if (!j) return;
    j->env = env;
    if (j->d) nv_dsd_close(j->d);
    if (j->ra) (*env)->DeleteGlobalRef(env, j->ra);
    if (j->jbuf) (*env)->DeleteGlobalRef(env, j->jbuf);
    free(j);
}

/* long nOpen(Nv149Ra ra, long length) — 0 when not DSF/DFF or malformed. */
JNIEXPORT jlong JNICALL Java_com_novarion_app_nv_Nv172DsdDecoder_nOpen(JNIEnv *env, jclass cls, jobject ra, jlong length) {
    (void)cls;
    J *j = calloc(1, sizeof(J));
    if (!j) return 0;
    j->env = env;
    jclass rc = (*env)->GetObjectClass(env, ra);
    j->mid_read = (*env)->GetMethodID(env, rc, "read", "(J[BII)I");
    (*env)->DeleteLocalRef(env, rc);
    if (!j->mid_read || (*env)->ExceptionCheck(env)) { (*env)->ExceptionClear(env); free(j); return 0; }
    j->ra = (*env)->NewGlobalRef(env, ra);
    jbyteArray b = (*env)->NewByteArray(env, CHUNK);
    if (!b) { (*env)->ExceptionClear(env); jfree(env, j); return 0; }
    j->jbuf = (*env)->NewGlobalRef(env, b);
    (*env)->DeleteLocalRef(env, b);
    j->io.opaque = j; j->io.read_at = jread; j->io.length = length;
    j->d = nv_dsd_open(&j->io);
    if (!j->d) { jfree(env, j); return 0; }
    return (jlong)(intptr_t)j;
}

/* long[] nInfo(long h): codec, supported, dsdRate, channels, outRate, outChannels, outBits, durationUs, totalFrames */
JNIEXPORT jlongArray JNICALL Java_com_novarion_app_nv_Nv172DsdDecoder_nInfo(JNIEnv *env, jclass cls, jlong h) {
    (void)cls;
    J *j = (J *)(intptr_t)h;
    if (!j) return NULL;
    const NvDsdInfo *i = nv_dsd_info(j->d);
    jlong v[9] = { i->codec, i->supported, i->dsd_rate, i->channels, i->out_rate,
                   i->out_channels, i->out_bits, i->duration_us, i->total_frames };
    jlongArray a = (*env)->NewLongArray(env, 9);
    if (a) (*env)->SetLongArrayRegion(env, a, 0, 9, v);
    return a;
}

/* int nRead(long h, byte[] out, int off, int len) -> bytes (0 = end, <0 error/unsupported) */
JNIEXPORT jint JNICALL Java_com_novarion_app_nv_Nv172DsdDecoder_nRead(JNIEnv *env, jclass cls, jlong h, jbyteArray out, jint off, jint len) {
    (void)cls;
    J *j = (J *)(intptr_t)h;
    if (!j || len <= 0) return 0;
    j->env = env;
    uint8_t *tmp = malloc(len);
    if (!tmp) return -1;
    int n = nv_dsd_read(j->d, tmp, len);
    if (n > 0) (*env)->SetByteArrayRegion(env, out, off, n, (const jbyte *)tmp);
    free(tmp);
    return n;
}

JNIEXPORT jint JNICALL Java_com_novarion_app_nv_Nv172DsdDecoder_nSeek(JNIEnv *env, jclass cls, jlong h, jlong frame) {
    (void)cls;
    J *j = (J *)(intptr_t)h;
    if (!j) return -1;
    j->env = env;
    return nv_dsd_seek(j->d, frame);
}

JNIEXPORT void JNICALL Java_com_novarion_app_nv_Nv172DsdDecoder_nClose(JNIEnv *env, jclass cls, jlong h) {
    (void)cls;
    jfree(env, (J *)(intptr_t)h);
}
