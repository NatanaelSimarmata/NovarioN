// NovarioN 1.23 (vc23) C15 — "Dol by Amura" › Audio 3D. Own wrapper (GPL-3.0 with the app) around
// Google Resonance Audio (Apache-2.0) and OpenAL Soft (LGPL-2.0-or-later, statically linked; source offer in lib152/a3d/src).
// Stereo in -> 4 virtual sources (front L/R + height/surround L/R fed by the decorrelated side signal) -> binaural stereo out.
#ifndef NVA3D_CORE_H
#define NVA3D_CORE_H
#include <stdint.h>
#include <stddef.h>

namespace nva3d {

enum { ENGINE_RESONANCE = 0, ENGINE_OPENAL = 1, ENGINE_STEAM = 2 };   // 249 (1.32): Steam Audio (Valve), UI "Amura"
enum { ENC_PCM16 = 2, ENC_FLOAT = 4 };   // media3 C.ENCODING_PCM_16BIT / C.ENCODING_PCM_FLOAT
static const int B = 256;                  // engine block (frames) = wrapper latency
static const int MAXCHUNK = 4096;          // frames per internal sub-chunk (bigger calls are split)

// Virtual layout (degrees). Azimuth: positive = right. Shared by both engines so they can be compared fairly.
struct Layout {
    float az[4], el[4], dist[4], gain[4];
};
const Layout& layout();

class Engine {
public:
    virtual ~Engine() {}
    virtual bool ok() const = 0;
    // in: 4 planar feeds of B frames (FL, FR, HL, HR); out: planar L/R, B frames
    virtual void block(const float* const* in, float* outL, float* outR) = 0;
    virtual void reset() {}
    virtual int status() const { return 0; }   // engine specific (OpenAL: HRTF status, Resonance: 1)
    virtual int glitches() const { return 0; }  // OpenAL: source restarts after starvation
};

Engine* makeResonance(int rate);
Engine* makeOpenAl(int rate);
Engine* makeSteam(int rate);          // nva3d_steam.cc (dlopen libphonon.so at runtime)
int steamVersion();                   // packed Steam Audio version, 0 when libphonon.so cannot load
void setSofaPath(const char* path);   // custom HRTF .sofa file for the Steam engine (nullptr = built-in)

class Proc {
public:
    Proc(int rate, int engine);
    ~Proc();
    bool ok() const { return eng && eng->ok(); }
    int engine() const { return engineType; }
    int rate() const { return sampleRate; }
    // Processes `frames` interleaved stereo frames (enc PCM16 or float) from in -> out (same count, fixed latency B).
    // Output gain ramps linearly g0 -> g1 over the call (fades on toggle / seek). Returns frames, or -1 on bad args.
    int process(const void* in, void* out, int frames, int enc, float g0, float g1);
    void reset();   // seek / flush: clear fifos + filters (engine tails are kept short anyway)
    void info(int* out6) const;   // {engine status, glitches, lmGain*1000, limiter gain min*1000, latency, ok}
    // test hooks
    float levelGain() const { return lmGain; }
private:
    void runBlock();
    void chunk(const void* in, void* out, int frames, int enc, float g0, float g1);
    int sampleRate, engineType;
    Engine* eng;
    // fifos (interleaved stereo float)
    float* inF; int inN, inR;
    float* outF; int outN, outR;   // outR = read index
    // feeds
    float* feed[4];
    float* oL; float* oR;
    // side delay line + HPF
    float* dly; int dlyMask, dlyPos, dlyLen;
    float hpA, hpX1, hpY1, hpX2, hpY2, hpB0, hpB1, hpB2, hpA1, hpA2;
    // level match
    double pin, pout; float lmGain, calib;
    // per-engine tonal correction (post): up to 3 biquads per channel
public:
    struct Bq { float b0 = 1, b1 = 0, b2 = 0, a1 = 0, a2 = 0, z1[2] = {0, 0}, z2[2] = {0, 0}; };
private:
    Bq eq[3]; int nEq;
    // limiter
    float limEnv, limRel, limMin;
};

}  // namespace nva3d
#endif
