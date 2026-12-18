/* NovarioN 1.21 task 243 — libnvdst.so: readable DST decoder module.
 * create/decode/destroy surface forwarding to the bundled FFmpeg decoder in
 * libnvff.so (codec "dst") via its existing JNI entry points, resolved with
 * dlopen/dlsym so this module stays a thin, auditable wrapper. It does not
 * claim an independent DST implementation. */
#define _GNU_SOURCE
#include <jni.h>
#include <dlfcn.h>
#include <stdint.h>
#include <stdlib.h>

typedef jlong (*fn_open)(JNIEnv *, jclass, jobject, jlong, jint);
typedef jint (*fn_read)(JNIEnv *, jclass, jlong, jbyteArray, jint, jint);
typedef void (*fn_close)(JNIEnv *, jclass, jlong);
typedef jstring (*fn_codec)(JNIEnv *, jclass, jlong);

static void *g_lib;
static fn_open p_open;
static fn_read p_read;
static fn_close p_close;
static fn_codec p_codec;
static int g_tried;

static int load_ff(void) {
    if (g_lib) return 1;
    if (g_tried) return 0;
    g_tried = 1;
    g_lib = dlopen("libnvff.so", RTLD_NOW | RTLD_LOCAL);
    if (!g_lib) return 0;
#define SYM(dst, name) do { *(void **)(&(dst)) = dlsym(g_lib, name); if (!(dst)) return 0; } while (0)
    SYM(p_open, "Java_com_novarion_app_nv_Nv149Ff_nOpen");
    SYM(p_read, "Java_com_novarion_app_nv_Nv149Ff_nRead");
    SYM(p_close, "Java_com_novarion_app_nv_Nv149Ff_nClose");
    SYM(p_codec, "Java_com_novarion_app_nv_Nv149Ff_nCodec");
#undef SYM
    return 1;
}

JNIEXPORT jlong JNICALL
Java_com_novarion_app_nv_NovarioNDstDecoder_nCreate(JNIEnv *env, jclass cls,
                                                    jobject src, jlong length) {
    if (!load_ff() || !src || length <= 0) return 0;
    return p_open(env, cls, src, length, 0);
}

JNIEXPORT jint JNICALL
Java_com_novarion_app_nv_NovarioNDstDecoder_nDecode(JNIEnv *env, jclass cls,
                                                    jlong handle, jbyteArray out,
                                                    jint off, jint len) {
    if (!load_ff() || !handle || !out || len <= 0) return -1;
    return p_read(env, cls, handle, out, off, len);
}

JNIEXPORT void JNICALL
Java_com_novarion_app_nv_NovarioNDstDecoder_nDestroy(JNIEnv *env, jclass cls, jlong handle) {
    if (!load_ff() || !handle) return;
    p_close(env, cls, handle);
}

JNIEXPORT jstring JNICALL
Java_com_novarion_app_nv_NovarioNDstDecoder_nCodecName(JNIEnv *env, jclass cls, jlong handle) {
    if (!load_ff() || !handle) return NULL;
    return p_codec(env, cls, handle);
}
