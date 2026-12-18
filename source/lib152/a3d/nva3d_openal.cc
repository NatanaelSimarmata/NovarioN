// NovarioN 1.23 (vc23) C15 — Audio 3D engine 1: OpenAL Soft (LGPL-2.0-or-later, static; built-in default HRTF).
// Loopback device (ALC_SOFT_loopback) rendered synchronously on the audio thread; 4 mono callback sources
// (AL_SOFT_callback_buffer) at the same layout as Resonance, light EAX reverb on one aux send.
#include "nva3d_core.h"
#include <math.h>
#include <string.h>
#include <new>
#define AL_ALEXT_PROTOTYPES 1
#include "AL/al.h"
#include "AL/alc.h"
#include "AL/alext.h"
#include "AL/efx.h"
#include "AL/efx-presets.h"

namespace nva3d {

#ifndef NVA3D_PREFILL
#define NVA3D_PREFILL 128
#endif
static const int PREFILL = NVA3D_PREFILL;           // frames queued ahead per source (OpenAL pulls ahead for its resampler)
static const int FCAP = PREFILL + 4 * B + 4096;

struct Fifo {
    float buf[FCAP];
    int r = 0, w = 0;   // linear buffer, compacted when needed
    int starved = 0;
    void clear() { r = 0; w = 0; }
    void prefill() { clear(); memset(buf, 0, sizeof(float) * PREFILL); w = PREFILL; }
    void push(const float* p, int n) {
        if (w + n > FCAP) { int k = w - r; memmove(buf, buf + r, sizeof(float) * k); r = 0; w = k; }
        if (w + n > FCAP) n = FCAP - w;   // cannot happen (consumer keeps up), safety
        memcpy(buf + w, p, sizeof(float) * n); w += n;
    }
};

static ALsizei AL_APIENTRY fifoCb(ALvoid* user, ALvoid* data, ALsizei bytes) noexcept {
    Fifo* f = (Fifo*)user;
    int want = bytes / (int)sizeof(float);
    int have = f->w - f->r;
    int n = want < have ? want : have;
    memcpy(data, f->buf + f->r, sizeof(float) * n);
    f->r += n;
    if (n < want) {   // never return short (short = end of stream for OpenAL): pad with silence, count it
        memset((float*)data + n, 0, sizeof(float) * (want - n));
        f->starved++;
    }
    return bytes;
}

class OpenAlEngine : public Engine {
public:
    explicit OpenAlEngine(int rate) {
        dev = alcLoopbackOpenDeviceSOFT(nullptr);
        if (!dev) return;
        if (!alcIsRenderFormatSupportedSOFT(dev, rate, ALC_STEREO_SOFT, ALC_FLOAT_SOFT)) return;
        ALCint attr[] = {
            ALC_FREQUENCY, rate,
            ALC_FORMAT_CHANNELS_SOFT, ALC_STEREO_SOFT,
            ALC_FORMAT_TYPE_SOFT, ALC_FLOAT_SOFT,
            ALC_HRTF_SOFT, ALC_TRUE,
            ALC_OUTPUT_LIMITER_SOFT, ALC_FALSE,
            ALC_MAX_AUXILIARY_SENDS, 1,
            ALC_MONO_SOURCES, 8,
            ALC_STEREO_SOURCES, 0,
            0 };
        ctx = alcCreateContext(dev, attr);
        if (!ctx) return;
        alcSetThreadContext(ctx);
        alcGetIntegerv(dev, ALC_HRTF_STATUS_SOFT, 1, &hrtf);
        alGenSources(4, src);
        alGenBuffers(4, buf);
        if (alGetError() != AL_NO_ERROR) { alcSetThreadContext(nullptr); return; }
        const Layout& L = layout();
        for (int i = 0; i < 4; i++) {
            fifo[i].prefill();
            alBufferCallbackSOFT(buf[i], AL_FORMAT_MONO_FLOAT32, rate, fifoCb, &fifo[i]);
            alSourcei(src[i], AL_BUFFER, (ALint)buf[i]);
            alSourcei(src[i], AL_SOURCE_RELATIVE, AL_TRUE);
            float az = L.az[i] * (float)M_PI / 180.f, el = L.el[i] * (float)M_PI / 180.f, d = L.dist[i];
            // OpenAL: -z forward, +x right, +y up
            alSource3f(src[i], AL_POSITION, d * sinf(az) * cosf(el), d * sinf(el), -d * cosf(az) * cosf(el));
            alSourcef(src[i], AL_ROLLOFF_FACTOR, 0.f);
            alSourcef(src[i], AL_GAIN, 1.f);
        }
        alDistanceModel(AL_NONE);
        // light room: EAX reverb "living room" scaled down
        if (alcIsExtensionPresent(dev, "ALC_EXT_EFX")) {
            alGenAuxiliaryEffectSlots(1, &slot);
            alGenEffects(1, &fx);
            if (alGetError() == AL_NO_ERROR) {
                EFXEAXREVERBPROPERTIES p = EFX_REVERB_PRESET_LIVINGROOM;
                alEffecti(fx, AL_EFFECT_TYPE, AL_EFFECT_EAXREVERB);
                alEffectf(fx, AL_EAXREVERB_DENSITY, p.flDensity);
                alEffectf(fx, AL_EAXREVERB_DIFFUSION, p.flDiffusion);
                alEffectf(fx, AL_EAXREVERB_GAIN, p.flGain);
                alEffectf(fx, AL_EAXREVERB_GAINHF, p.flGainHF);
                alEffectf(fx, AL_EAXREVERB_GAINLF, p.flGainLF);
                alEffectf(fx, AL_EAXREVERB_DECAY_TIME, 0.6f);
                alEffectf(fx, AL_EAXREVERB_DECAY_HFRATIO, p.flDecayHFRatio);
                alEffectf(fx, AL_EAXREVERB_DECAY_LFRATIO, p.flDecayLFRatio);
                alEffectf(fx, AL_EAXREVERB_REFLECTIONS_GAIN, p.flReflectionsGain);
                alEffectf(fx, AL_EAXREVERB_REFLECTIONS_DELAY, p.flReflectionsDelay);
                alEffectf(fx, AL_EAXREVERB_LATE_REVERB_GAIN, p.flLateReverbGain);
                alEffectf(fx, AL_EAXREVERB_LATE_REVERB_DELAY, p.flLateReverbDelay);
                alEffectf(fx, AL_EAXREVERB_HFREFERENCE, p.flHFReference);
                alEffectf(fx, AL_EAXREVERB_LFREFERENCE, p.flLFReference);
                alEffectf(fx, AL_EAXREVERB_AIR_ABSORPTION_GAINHF, p.flAirAbsorptionGainHF);
                alEffecti(fx, AL_EAXREVERB_DECAY_HFLIMIT, p.iDecayHFLimit);
                alAuxiliaryEffectSloti(slot, AL_EFFECTSLOT_EFFECT, (ALint)fx);
                alAuxiliaryEffectSlotf(slot, AL_EFFECTSLOT_GAIN, 0.35f);
                for (int i = 0; i < 4; i++) alSource3i(src[i], AL_AUXILIARY_SEND_FILTER, (ALint)slot, 0, AL_FILTER_NULL);
            }
            alGetError();
        }
        alSourcePlayv(4, src);
        good = alGetError() == AL_NO_ERROR && hrtf == ALC_HRTF_ENABLED_SOFT;
        alcSetThreadContext(nullptr);
    }
    ~OpenAlEngine() override {
        if (ctx) {
            alcSetThreadContext(ctx);
            alSourceStopv(4, src);
            for (int i = 0; i < 4; i++) alSourcei(src[i], AL_BUFFER, 0);
            alDeleteSources(4, src);
            alDeleteBuffers(4, buf);
            if (slot) { alAuxiliaryEffectSloti(slot, AL_EFFECTSLOT_EFFECT, 0); alDeleteAuxiliaryEffectSlots(1, &slot); }
            if (fx) alDeleteEffects(1, &fx);
            alcSetThreadContext(nullptr);
            alcDestroyContext(ctx);
        }
        if (dev) alcCloseDevice(dev);
    }
    bool ok() const override { return good; }
    void block(const float* const* in, float* outL, float* outR) override {
        alcSetThreadContext(ctx);
        for (int i = 0; i < 4; i++) fifo[i].push(in[i], B);
        alcRenderSamplesSOFT(dev, tmp, B);
        for (int i = 0; i < B; i++) { outL[i] = tmp[2 * i]; outR[i] = tmp[2 * i + 1]; }
        // a stopped source (should never happen: callback never returns short) is restarted
        for (int i = 0; i < 4; i++) {
            ALint st = AL_PLAYING;
            alGetSourcei(src[i], AL_SOURCE_STATE, &st);
            if (st != AL_PLAYING) { restarts++; fifo[i].prefill(); alSourcePlay(src[i]); }
        }
        alcSetThreadContext(nullptr);   // no context reference left on the player thread (engine may be destroyed elsewhere)
    }
    void reset() override {
        if (!ctx) return;
        alcSetThreadContext(ctx);
        alSourceStopv(4, src);
        for (int i = 0; i < 4; i++) { alSourceRewind(src[i]); fifo[i].prefill(); }
        alSourcePlayv(4, src);
        alcSetThreadContext(nullptr);
    }
    int status() const override { return hrtf; }
    int glitches() const override {
        int s = restarts;
        for (int i = 0; i < 4; i++) s += fifo[i].starved;
        return s;
    }
private:
    ALCdevice* dev = nullptr;
    ALCcontext* ctx = nullptr;
    ALuint src[4] = {0, 0, 0, 0}, buf[4] = {0, 0, 0, 0}, slot = 0, fx = 0;
    ALCint hrtf = -1;
    bool good = false;
    int restarts = 0;
    Fifo fifo[4];
    float tmp[2 * B];
};

Engine* makeOpenAl(int rate) { return new (std::nothrow) OpenAlEngine(rate); }

}  // namespace nva3d
