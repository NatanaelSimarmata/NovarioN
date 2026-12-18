/* NovarioN 1.23 r2 (worker loc) — JNI glue for LAME 3.100 (libmp3lame, LGPL-2.0-or-later).
 * Java side: com.novarion.app.nv.Nv153LocMp3. One encoder per handle; a handle is used by one thread at a time.
 * Exposes: open / encode (16-bit interleaved PCM) / flush / LAME-Xing tag frame / close / version. */
#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include "lame.h"

#define JF(n) Java_com_novarion_app_nv_Nv153LocMp3_##n

/* vbrQ < 0 = CBR at kbps; 0..9 = VBR (mtrh) quality. outRate 0 = let LAME choose. */
JNIEXPORT jlong JNICALL JF(nOpen)(JNIEnv *env, jclass cls, jint inRate, jint ch, jint outRate, jint kbps, jint vbrQ) {
    if (inRate < 1000 || inRate > 768000 || ch < 1 || ch > 2) return 0;
    lame_global_flags *g = lame_init();
    if (!g) return 0;
    lame_set_in_samplerate(g, inRate);
    lame_set_num_channels(g, ch);
    if (outRate > 0) lame_set_out_samplerate(g, outRate);
    lame_set_mode(g, ch == 1 ? MONO : JOINT_STEREO);
    if (vbrQ >= 0) {
        lame_set_VBR(g, vbr_mtrh);
        lame_set_VBR_quality(g, (float) (vbrQ > 9 ? 9 : vbrQ));
    } else {
        lame_set_VBR(g, vbr_off);
        lame_set_brate(g, kbps > 0 ? kbps : 192);
    }
    lame_set_quality(g, 2);                 /* -q 2: good quality, still fast on phones */
    lame_set_bWriteVbrTag(g, 1);            /* Xing/Info + LAME tag: exact duration + gapless + seek table */
    lame_set_write_id3tag_automatic(g, 0);  /* the ID3v2 tag is written by Java (UTF-16 titles) */
    if (lame_init_params(g) < 0) { lame_close(g); return 0; }
    return (jlong) (intptr_t) g;
}

JNIEXPORT jint JNICALL JF(nOutRate)(JNIEnv *env, jclass cls, jlong h) {
    return h ? lame_get_out_samplerate((lame_global_flags *) (intptr_t) h) : 0;
}

/* pcm: interleaved (stereo) or mono shorts, frames = samples per channel. Returns bytes written to out, < 0 on error. */
JNIEXPORT jint JNICALL JF(nEncode)(JNIEnv *env, jclass cls, jlong h, jshortArray pcm, jint frames, jbyteArray out) {
    lame_global_flags *g = (lame_global_flags *) (intptr_t) h;
    if (!g || frames < 0) return -10;
    jsize plen = (*env)->GetArrayLength(env, pcm), olen = (*env)->GetArrayLength(env, out);
    int ch = lame_get_num_channels(g);
    if ((jlong) frames * ch > plen) return -11;
    if (frames == 0) return 0;
    jshort *p = (*env)->GetShortArrayElements(env, pcm, NULL);
    jbyte *o = (*env)->GetByteArrayElements(env, out, NULL);
    int n;
    if (!p || !o) n = -12;
    else if (ch == 2) n = lame_encode_buffer_interleaved(g, (short *) p, frames, (unsigned char *) o, olen);
    else n = lame_encode_buffer(g, (const short *) p, (const short *) p, frames, (unsigned char *) o, olen);
    if (p) (*env)->ReleaseShortArrayElements(env, pcm, p, JNI_ABORT);
    if (o) (*env)->ReleaseByteArrayElements(env, out, o, n > 0 ? 0 : JNI_ABORT);
    return n;
}

JNIEXPORT jint JNICALL JF(nFlush)(JNIEnv *env, jclass cls, jlong h, jbyteArray out) {
    lame_global_flags *g = (lame_global_flags *) (intptr_t) h;
    if (!g) return -10;
    jsize olen = (*env)->GetArrayLength(env, out);
    jbyte *o = (*env)->GetByteArrayElements(env, out, NULL);
    if (!o) return -12;
    int n = lame_encode_flush(g, (unsigned char *) o, olen);
    (*env)->ReleaseByteArrayElements(env, out, o, n > 0 ? 0 : JNI_ABORT);
    return n;
}

/* The final Xing/LAME tag frame (overwrites the placeholder first frame). Returns its size, 0 if none, or the needed size if out is too small (as negative). */
JNIEXPORT jint JNICALL JF(nTag)(JNIEnv *env, jclass cls, jlong h, jbyteArray out) {
    lame_global_flags *g = (lame_global_flags *) (intptr_t) h;
    if (!g) return -10;
    jsize olen = (*env)->GetArrayLength(env, out);
    jbyte *o = (*env)->GetByteArrayElements(env, out, NULL);
    if (!o) return -12;
    size_t n = lame_get_lametag_frame(g, (unsigned char *) o, (size_t) olen);
    (*env)->ReleaseByteArrayElements(env, out, o, (n > 0 && n <= (size_t) olen) ? 0 : JNI_ABORT);
    if (n > (size_t) olen) return -(jint) n;
    return (jint) n;
}

JNIEXPORT void JNICALL JF(nClose)(JNIEnv *env, jclass cls, jlong h) {
    if (h) lame_close((lame_global_flags *) (intptr_t) h);
}

JNIEXPORT jstring JNICALL JF(nVersion)(JNIEnv *env, jclass cls) {
    return (*env)->NewStringUTF(env, get_lame_version());
}
