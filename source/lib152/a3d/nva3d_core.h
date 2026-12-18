


#ifndef NVA3D_CORE_H
#define NVA3D_CORE_H
#include <stdint.h>
#include <stddef.h>

namespace nva3d {

enum { ENGINE_RESONANCE = 0, ENGINE_OPENAL = 1, ENGINE_STEAM = 2 };
enum { ENC_PCM16 = 2, ENC_FLOAT = 4 };
static const int B = 256;
static const int MAXCHUNK = 4096;


struct Layout {
    float az[4], el[4], dist[4], gain[4];
};
const Layout& layout();

class Engine {
public:
    virtual ~Engine() {}
    virtual bool ok() const = 0;

    virtual void block(const float* const* in, float* outL, float* outR) = 0;
    virtual void reset() {}
    virtual int status() const { return 0; }
    virtual int glitches() const { return 0; }
};

Engine* makeResonance(int rate);
Engine* makeOpenAl(int rate);
Engine* makeSteam(int rate);
int steamVersion();
void setSofaPath(const char* path);

class Proc {
public:
    Proc(int rate, int engine);
    ~Proc();
    bool ok() const { return eng && eng->ok(); }
    int engine() const { return engineType; }
    int rate() const { return sampleRate; }


    int process(const void* in, void* out, int frames, int enc, float g0, float g1);
    void reset();
    void info(int* out6) const;

    float levelGain() const { return lmGain; }
private:
    void runBlock();
    void chunk(const void* in, void* out, int frames, int enc, float g0, float g1);
    int sampleRate, engineType;
    Engine* eng;

    float* inF; int inN, inR;
    float* outF; int outN, outR;

    float* feed[4];
    float* oL; float* oR;

    float* dly; int dlyMask, dlyPos, dlyLen;
    float hpA, hpX1, hpY1, hpX2, hpY2, hpB0, hpB1, hpB2, hpA1, hpA2;

    double pin, pout; float lmGain, calib;

public:
    struct Bq { float b0 = 1, b1 = 0, b2 = 0, a1 = 0, a2 = 0, z1[2] = {0, 0}, z2[2] = {0, 0}; };
private:
    Bq eq[3]; int nEq;

    float limEnv, limRel, limMin;
};

}
#endif
