

#include <jni.h>
#include <new>
#include "nva3d_core.h"

using nva3d::Proc;

extern "C" {

JNIEXPORT jlong JNICALL Java_com_novarion_app_nv_Nv152A3dN_nCreate(JNIEnv*, jclass, jint rate, jint engine) {
    Proc* p = new (std::nothrow) Proc(rate, engine);
    if (!p) return 0;
    if (!p->ok()) { delete p; return 0; }
    return (jlong)(intptr_t)p;
}

JNIEXPORT void JNICALL Java_com_novarion_app_nv_Nv152A3dN_nDestroy(JNIEnv*, jclass, jlong h) {
    delete (Proc*)(intptr_t)h;
}

JNIEXPORT void JNICALL Java_com_novarion_app_nv_Nv152A3dN_nReset(JNIEnv*, jclass, jlong h) {
    if (h) ((Proc*)(intptr_t)h)->reset();
}


JNIEXPORT jint JNICALL Java_com_novarion_app_nv_Nv152A3dN_nProcess(JNIEnv* env, jclass, jlong h, jobject in, jint inPos,
                                                                  jobject out, jint outPos, jint frames, jint enc,
                                                                  jfloat g0, jfloat g1) {
    if (!h || frames < 0) return -1;
    char* a = (char*)env->GetDirectBufferAddress(in);
    char* b = (char*)env->GetDirectBufferAddress(out);
    if (!a || !b) return -1;
    jlong ca = env->GetDirectBufferCapacity(in), cb = env->GetDirectBufferCapacity(out);
    jlong need = (jlong)frames * (enc == nva3d::ENC_PCM16 ? 4 : 8);
    if (inPos < 0 || outPos < 0 || inPos + need > ca || outPos + need > cb) return -1;
    return ((Proc*)(intptr_t)h)->process(a + inPos, b + outPos, frames, enc, g0, g1);
}

JNIEXPORT void JNICALL Java_com_novarion_app_nv_Nv152A3dN_nInfo(JNIEnv* env, jclass, jlong h, jintArray o) {
    if (!h || !o || env->GetArrayLength(o) < 6) return;
    jint v[6];
    int t[6];
    ((Proc*)(intptr_t)h)->info(t);
    for (int i = 0; i < 6; i++) v[i] = t[i];
    env->SetIntArrayRegion(o, 0, 6, v);
}


JNIEXPORT jint JNICALL Java_com_novarion_app_nv_Nv152A3dN_nSteamVersion(JNIEnv*, jclass) {
    return (jint)nva3d::steamVersion();
}

JNIEXPORT void JNICALL Java_com_novarion_app_nv_Nv152A3dN_nSetSofaPath(JNIEnv* env, jclass, jstring path) {
    if (!path) { nva3d::setSofaPath(nullptr); return; }
    const char* c = env->GetStringUTFChars(path, nullptr);
    nva3d::setSofaPath(c);
    if (c) env->ReleaseStringUTFChars(path, c);
}

}
