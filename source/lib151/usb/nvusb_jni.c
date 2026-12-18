/* NovarioN 1.22 (vc22) — JNI glue for com.novarion.app.nv.Nv151UsbN (libnvusb). */
#include <jni.h>
#include <stdlib.h>
#include <errno.h>
#include "nvusb_iso.h"

#define F(name) Java_com_novarion_app_nv_Nv151UsbN_##name
#define DEV(h) ((nv_dev *)(intptr_t)(h))

JNIEXPORT jlong JNICALL F(nOpen)(JNIEnv *e, jclass c, jint fd) { return (jlong)(intptr_t)nv_open(fd); }
JNIEXPORT jint JNICALL F(nSpeed)(JNIEnv *e, jclass c, jlong h) { return nv_speed(DEV(h)); }

/* p = {ep_out, max_packet, interval_us, hs, fb_ep, fb_max, rate, dac_ch, subslot, bits, src_enc, src_ch, gain_q16, ring_ms, prime_ms, dop} */
JNIEXPORT jint JNICALL F(nStart)(JNIEnv *e, jclass c, jlong h, jintArray arr) {
    if (!h || !arr || (*e)->GetArrayLength(e, arr) < 16) return -EINVAL;
    jint v[16];
    (*e)->GetIntArrayRegion(e, arr, 0, 16, v);
    nv_params p;
    p.ep_out = v[0]; p.max_packet = v[1]; p.interval_us = v[2]; p.hs = v[3]; p.fb_ep = v[4]; p.fb_max = v[5]; p.rate = v[6];
    p.fmt.dac_ch = v[7]; p.fmt.subslot = v[8]; p.fmt.bits = v[9]; p.fmt.src_enc = v[10]; p.fmt.src_ch = v[11]; p.fmt.gain_q16 = v[12];
    p.ring_ms = v[13]; p.prime_ms = v[14]; p.dop = v[15];
    return nv_start(DEV(h), &p);
}

JNIEXPORT jint JNICALL F(nWrite)(JNIEnv *e, jclass c, jlong h, jobject buf, jint pos, jint len, jint waitMs) {
    if (!h || !buf || pos < 0 || len < 0) return -EINVAL;
    uint8_t *a = (uint8_t *)(*e)->GetDirectBufferAddress(e, buf);
    jlong cap = (*e)->GetDirectBufferCapacity(e, buf);
    if (!a || cap < 0 || (jlong)pos + len > cap) return -EINVAL;
    return nv_write(DEV(h), a + pos, len, waitMs);
}

JNIEXPORT jint JNICALL F(nWriteA)(JNIEnv *e, jclass c, jlong h, jbyteArray arr, jint off, jint len, jint waitMs) {
    if (!h || !arr || off < 0 || len < 0 || (jlong)off + len > (*e)->GetArrayLength(e, arr)) return -EINVAL;
    jbyte *a = (*e)->GetByteArrayElements(e, arr, NULL);
    if (!a) return -ENOMEM;
    int r = nv_write(DEV(h), (const uint8_t *)a + off, len, waitMs);
    (*e)->ReleaseByteArrayElements(e, arr, a, JNI_ABORT);
    return r;
}

JNIEXPORT jint JNICALL F(nWriteDop)(JNIEnv *e, jclass c, jlong h, jbyteArray arr, jint off, jint len, jint waitMs) {
    if (!h || !arr || off < 0 || len < 0 || (jlong)off + len > (*e)->GetArrayLength(e, arr)) return -EINVAL;
    jbyte *a = (*e)->GetByteArrayElements(e, arr, NULL);
    if (!a) return -ENOMEM;
    int r = nv_write_dop(DEV(h), (const uint8_t *)a + off, len, waitMs);
    (*e)->ReleaseByteArrayElements(e, arr, a, JNI_ABORT);
    return r;
}

JNIEXPORT void JNICALL F(nPause)(JNIEnv *e, jclass c, jlong h, jboolean p) { nv_pause(DEV(h), p ? 1 : 0); }
JNIEXPORT void JNICALL F(nFlush)(JNIEnv *e, jclass c, jlong h) { nv_flush(DEV(h)); }
JNIEXPORT jint JNICALL F(nDrain)(JNIEnv *e, jclass c, jlong h, jint ms) { return nv_drain(DEV(h), ms); }
JNIEXPORT void JNICALL F(nGain)(JNIEnv *e, jclass c, jlong h, jint q16) { nv_gain(DEV(h), q16); }
JNIEXPORT jint JNICALL F(nStats)(JNIEnv *e, jclass c, jlong h, jintArray out) {
    if (!h || !out || (*e)->GetArrayLength(e, out) < 6) return -EINVAL;
    jint v[6];
    int r = nv_stats(DEV(h), (int32_t *)v, 6);
    if (r == 0) (*e)->SetIntArrayRegion(e, out, 0, 6, v);
    return r;
}
JNIEXPORT void JNICALL F(nStop)(JNIEnv *e, jclass c, jlong h) { nv_stop(DEV(h)); }
JNIEXPORT void JNICALL F(nClose)(JNIEnv *e, jclass c, jlong h) { nv_close(DEV(h)); }
