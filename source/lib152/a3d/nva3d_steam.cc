// NovarioN 1.32 (249) — "Dol by Amura" engine 2 "Amura": Steam Audio by Valve (Apache-2.0).
// Own wrapper (GPL-3.0 with the app). The official libphonon.so (Steam Audio SDK 4.8.1,
// github.com/ValveSoftware/steam-audio) is NOT linked at build time: it is dlopen()ed at runtime
// (Java also System.loadLibrary("phonon") first), so a missing/incompatible library fails honestly
// (ok()==false -> dry sound) instead of breaking the whole libnva3d. Headers: ext/steam-audio-4.8.1/include.
// Rendering: 4 virtual sources (shared Layout) through IPLBinauralEffect (bilinear HRTF interpolation),
// plus IPLReflectionEffect parametric room reflections fed by the front pair (real room-acoustics
// simulation, mixed low). Custom HRTF: if Java set a .sofa path (amura/hrtf.sofa) it is loaded via
// IPL_HRTFTYPE_SOFA, falling back to the built-in HRTF when the file is invalid.
#include "nva3d_core.h"
#include <dlfcn.h>
#include <math.h>
#include <mutex>
#include <string>
#include <string.h>
#include "phonon.h"
#include "phonon_version.h"

namespace nva3d {
namespace {

struct Api {
    void* lib = nullptr;
    bool tried = false;
    IPLerror (IPLCALL* ContextCreate)(IPLContextSettings*, IPLContext*) = nullptr;
    void (IPLCALL* ContextRelease)(IPLContext*) = nullptr;
    IPLerror (IPLCALL* HRTFCreate)(IPLContext, IPLAudioSettings*, IPLHRTFSettings*, IPLHRTF*) = nullptr;
    void (IPLCALL* HRTFRelease)(IPLHRTF*) = nullptr;
    IPLerror (IPLCALL* BinauralEffectCreate)(IPLContext, IPLAudioSettings*, IPLBinauralEffectSettings*, IPLBinauralEffect*) = nullptr;
    void (IPLCALL* BinauralEffectRelease)(IPLBinauralEffect*) = nullptr;
    void (IPLCALL* BinauralEffectReset)(IPLBinauralEffect) = nullptr;
    IPLAudioEffectState (IPLCALL* BinauralEffectApply)(IPLBinauralEffect, IPLBinauralEffectParams*, IPLAudioBuffer*, IPLAudioBuffer*) = nullptr;
    IPLerror (IPLCALL* ReflectionEffectCreate)(IPLContext, IPLAudioSettings*, IPLReflectionEffectSettings*, IPLReflectionEffect*) = nullptr;
    void (IPLCALL* ReflectionEffectRelease)(IPLReflectionEffect*) = nullptr;
    void (IPLCALL* ReflectionEffectReset)(IPLReflectionEffect) = nullptr;
    IPLAudioEffectState (IPLCALL* ReflectionEffectApply)(IPLReflectionEffect, IPLReflectionEffectParams*, IPLAudioBuffer*, IPLAudioBuffer*, IPLReflectionMixer) = nullptr;
};

Api& api() { static Api a; return a; }
std::mutex& apiMutex() { static std::mutex m; return m; }
std::string& sofaPath() { static std::string p; return p; }

template <typename T> bool sym(void* lib, const char* name, T& out) {
    out = reinterpret_cast<T>(dlsym(lib, name));
    return out != nullptr;
}

/** Loads libphonon.so once. Returns true when every needed entry point resolved. */
bool loadApi() {
    std::lock_guard<std::mutex> lock(apiMutex());
    Api& a = api();
    if (a.tried) return a.lib != nullptr;
    a.tried = true;
    a.lib = dlopen("libphonon.so", RTLD_NOW | RTLD_LOCAL);
    if (!a.lib) return false;
    bool ok = sym(a.lib, "iplContextCreate", a.ContextCreate)
        && sym(a.lib, "iplContextRelease", a.ContextRelease)
        && sym(a.lib, "iplHRTFCreate", a.HRTFCreate)
        && sym(a.lib, "iplHRTFRelease", a.HRTFRelease)
        && sym(a.lib, "iplBinauralEffectCreate", a.BinauralEffectCreate)
        && sym(a.lib, "iplBinauralEffectRelease", a.BinauralEffectRelease)
        && sym(a.lib, "iplBinauralEffectReset", a.BinauralEffectReset)
        && sym(a.lib, "iplBinauralEffectApply", a.BinauralEffectApply)
        && sym(a.lib, "iplReflectionEffectCreate", a.ReflectionEffectCreate)
        && sym(a.lib, "iplReflectionEffectRelease", a.ReflectionEffectRelease)
        && sym(a.lib, "iplReflectionEffectReset", a.ReflectionEffectReset)
        && sym(a.lib, "iplReflectionEffectApply", a.ReflectionEffectApply);
    if (!ok) a.lib = nullptr;   // keep the handle mapped; just report unavailable
    return ok;
}

class SteamEngine : public Engine {
public:
    explicit SteamEngine(int rate) : rate_(rate) {
        if (!loadApi()) return;
        Api& a = api();
        IPLContextSettings cs;
        memset(&cs, 0, sizeof(cs));
        cs.version = STEAMAUDIO_VERSION;
#if defined(__arm__) || defined(__aarch64__)
        cs.simdLevel = IPL_SIMDLEVEL_NEON;
#else
        cs.simdLevel = IPL_SIMDLEVEL_AVX2;
#endif
        if (a.ContextCreate(&cs, &ctx_) != IPL_STATUS_SUCCESS || !ctx_) return;
        IPLAudioSettings as;
        as.samplingRate = rate;
        as.frameSize = B;
        // HRTF: custom .sofa when Java provided an existing file, else built-in.
        std::string sofa;
        { std::lock_guard<std::mutex> lock(apiMutex()); sofa = sofaPath(); }
        if (!sofa.empty()) {
            IPLHRTFSettings hs;
            memset(&hs, 0, sizeof(hs));
            hs.type = IPL_HRTFTYPE_SOFA;
            hs.sofaFileName = sofa.c_str();
            hs.volume = 1.0f;
            hs.normType = IPL_HRTFNORMTYPE_RMS;
            if (a.HRTFCreate(ctx_, &as, &hs, &hrtf_) == IPL_STATUS_SUCCESS && hrtf_) sofa_ = true;
            else hrtf_ = nullptr;
        }
        if (!hrtf_) {
            IPLHRTFSettings hs;
            memset(&hs, 0, sizeof(hs));
            hs.type = IPL_HRTFTYPE_DEFAULT;
            hs.volume = 1.0f;
            hs.normType = IPL_HRTFNORMTYPE_RMS;
            if (a.HRTFCreate(ctx_, &as, &hs, &hrtf_) != IPL_STATUS_SUCCESS || !hrtf_) return;
        }
        for (int i = 0; i < 4; i++) {
            IPLBinauralEffectSettings es;
            es.hrtf = hrtf_;
            if (a.BinauralEffectCreate(ctx_, &as, &es, &fx_[i]) != IPL_STATUS_SUCCESS || !fx_[i]) return;
        }
        // Parametric room reflections (optional: binaural alone still counts as the real engine).
        IPLReflectionEffectSettings rs;
        memset(&rs, 0, sizeof(rs));
        rs.type = IPL_REFLECTIONEFFECTTYPE_PARAMETRIC;
        rs.irSize = rate;          // 1 s
        rs.numChannels = 2;
        if (a.ReflectionEffectCreate(ctx_, &as, &rs, &refl_) != IPL_STATUS_SUCCESS) refl_ = nullptr;
        const Layout& lay = layout();
        for (int i = 0; i < 4; i++) {
            float az = lay.az[i] * (float)M_PI / 180.f, el = lay.el[i] * (float)M_PI / 180.f;
            dir_[i].x = sinf(az) * cosf(el);
            dir_[i].y = sinf(el);
            dir_[i].z = -cosf(az) * cosf(el);   // Steam Audio: -z is ahead
        }
        ok_ = true;
    }

    ~SteamEngine() override {
        Api& a = api();
        if (!a.lib) return;
        if (refl_) a.ReflectionEffectRelease(&refl_);
        for (int i = 0; i < 4; i++) if (fx_[i]) a.BinauralEffectRelease(&fx_[i]);
        if (hrtf_) a.HRTFRelease(&hrtf_);
        if (ctx_) a.ContextRelease(&ctx_);
    }

    bool ok() const override { return ok_; }
    int status() const override { return sofa_ ? 2 : 1; }   // 2 = custom .sofa HRTF loaded

    void reset() override {
        if (!ok_) return;
        Api& a = api();
        for (int i = 0; i < 4; i++) a.BinauralEffectReset(fx_[i]);
        if (refl_) a.ReflectionEffectReset(refl_);
    }

    void block(const float* const* in, float* outL, float* outR) override {
        memset(outL, 0, sizeof(float) * B);
        memset(outR, 0, sizeof(float) * B);
        if (!ok_) return;
        Api& a = api();
        float* outCh[2] = {tmpL_, tmpR_};
        IPLAudioBuffer out;
        out.numChannels = 2; out.numSamples = B; out.data = outCh;
        for (int i = 0; i < 4; i++) {
            float* inCh[1] = {const_cast<float*>(in[i])};
            IPLAudioBuffer src;
            src.numChannels = 1; src.numSamples = B; src.data = inCh;
            IPLBinauralEffectParams p;
            memset(&p, 0, sizeof(p));
            p.direction = dir_[i];
            p.interpolation = IPL_HRTFINTERPOLATION_BILINEAR;   // quality; part of why Amura is heavier
            p.spatialBlend = 1.0f;
            p.hrtf = hrtf_;
            a.BinauralEffectApply(fx_[i], &p, &src, &out);
            for (int n = 0; n < B; n++) { outL[n] += tmpL_[n]; outR[n] += tmpR_[n]; }
        }
        if (refl_) {
            for (int n = 0; n < B; n++) mono_[n] = (in[0][n] + in[1][n]) * 0.5f;
            float* inCh[1] = {mono_};
            IPLAudioBuffer src;
            src.numChannels = 1; src.numSamples = B; src.data = inCh;
            IPLReflectionEffectParams p;
            memset(&p, 0, sizeof(p));
            p.type = IPL_REFLECTIONEFFECTTYPE_PARAMETRIC;
            p.reverbTimes[0] = 1.10f; p.reverbTimes[1] = 0.90f; p.reverbTimes[2] = 0.55f;   // small room
            p.eq[0] = p.eq[1] = p.eq[2] = 1.0f;
            p.numChannels = 2;
            p.irSize = rate_;
            a.ReflectionEffectApply(refl_, &p, &src, &out, nullptr);
            const float wet = 0.16f;
            for (int n = 0; n < B; n++) { outL[n] += tmpL_[n] * wet; outR[n] += tmpR_[n] * wet; }
        }
    }

private:
    int rate_;
    bool ok_ = false, sofa_ = false;
    IPLContext ctx_ = nullptr;
    IPLHRTF hrtf_ = nullptr;
    IPLBinauralEffect fx_[4] = {nullptr, nullptr, nullptr, nullptr};
    IPLReflectionEffect refl_ = nullptr;
    IPLVector3 dir_[4];
    float tmpL_[B], tmpR_[B], mono_[B];
};

}  // namespace

Engine* makeSteam(int rate) {
    // iplHRTFCreate is documented not thread-safe: serialize engine creation.
    static std::mutex createMutex;
    std::lock_guard<std::mutex> lock(createMutex);
    return new SteamEngine(rate);
}

int steamVersion() { return loadApi() ? (int)STEAMAUDIO_VERSION : 0; }

void setSofaPath(const char* path) {
    std::lock_guard<std::mutex> lock(apiMutex());
    sofaPath() = path ? path : "";
}

}  // namespace nva3d
