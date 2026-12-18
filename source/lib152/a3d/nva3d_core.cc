// NovarioN 1.23 (vc23) C15 — Audio 3D wrapper (own code, GPL-3.0 with the app). See nva3d_core.h.
#include "nva3d_core.h"
#include <math.h>
#include <string.h>
#include <stdlib.h>
#include <new>

namespace nva3d {

// Front pair like a good speaker triangle, slightly raised; height/surround pair behind-above carries only the
// decorrelated side (ambience) so voices stay centred and nothing smears.
static const Layout kLayout = {
    { -40.f, 40.f, -110.f, 110.f },   // azimuth (deg, + = right)
    {  10.f, 10.f,   40.f,  40.f },   // elevation (deg)
    {  1.6f, 1.6f,   1.8f,  1.8f },   // distance (m) — no distance attenuation is applied, only direction / near-field off
    {  1.0f, 1.0f,  0.42f, 0.42f },   // feed gain
};
const Layout& layout() { return kLayout; }

static const float kSideDelayMs = 11.0f;   // precedence: height layer arrives after the front -> no comb on centre
static const float kSideHpHz = 220.0f;     // keep bass in the front pair

// static level calibration per engine (measured with pink noise in qa152/a3d host test; AGC fine-tunes ±6 dB)
static float calibFor(int engine) { return engine == ENGINE_OPENAL ? 1.9f : engine == ENGINE_STEAM ? 1.0f : 1.0f; }   // Steam: host-measured in qa249 (AGC fine-tunes)   // OpenAL HRTF renders ~5.6 dB lower

// RBJ cookbook. type 0 peak, 1 low shelf, 2 high shelf (S = 1)
static void design(Proc::Bq& q, int type, double f, double gdb, double Q, int rate) {
    double A = pow(10.0, gdb / 40.0), w = 2 * M_PI * f / rate, cw = cos(w), sw = sin(w);
    double b0, b1, b2, a0, a1, a2;
    if (type == 0) {
        double al = sw / (2 * Q);
        b0 = 1 + al * A; b1 = -2 * cw; b2 = 1 - al * A; a0 = 1 + al / A; a1 = -2 * cw; a2 = 1 - al / A;
    } else {
        double al = sw / 2 * sqrt(2.0), sA = 2 * sqrt(A) * al;
        if (type == 1) {
            b0 = A * ((A + 1) - (A - 1) * cw + sA); b1 = 2 * A * ((A - 1) - (A + 1) * cw); b2 = A * ((A + 1) - (A - 1) * cw - sA);
            a0 = (A + 1) + (A - 1) * cw + sA; a1 = -2 * ((A - 1) + (A + 1) * cw); a2 = (A + 1) + (A - 1) * cw - sA;
        } else {
            b0 = A * ((A + 1) + (A - 1) * cw + sA); b1 = -2 * A * ((A - 1) + (A + 1) * cw); b2 = A * ((A + 1) + (A - 1) * cw - sA);
            a0 = (A + 1) - (A - 1) * cw + sA; a1 = 2 * ((A - 1) - (A + 1) * cw); a2 = (A + 1) - (A - 1) * cw - sA;
        }
    }
    q.b0 = (float)(b0 / a0); q.b1 = (float)(b1 / a0); q.b2 = (float)(b2 / a0); q.a1 = (float)(a1 / a0); q.a2 = (float)(a2 / a0);
}

static float* falloc(size_t n) {
    void* p = nullptr;
    if (posix_memalign(&p, 16, n * sizeof(float)) != 0) return nullptr;
    memset(p, 0, n * sizeof(float));
    return (float*)p;
}

Proc::Proc(int rate, int engine) : sampleRate(rate), engineType(engine), eng(nullptr), inF(nullptr), inN(0), inR(0),
    outF(nullptr), outN(0), outR(0), oL(nullptr), oR(nullptr), dly(nullptr), dlyMask(0), dlyPos(0), dlyLen(0),
    pin(0), pout(0), lmGain(1.f), calib(1.f), nEq(0), limEnv(0), limRel(0), limMin(1.f) {
    for (int i = 0; i < 4; i++) feed[i] = nullptr;
    if (rate < 8000 || rate > 384000) return;
    inF = falloc(2 * (B + MAXCHUNK));
    outF = falloc(2 * (2 * B + MAXCHUNK));
    for (int i = 0; i < 4; i++) feed[i] = falloc(B);
    oL = falloc(B); oR = falloc(B);
    int dl = (int)(rate * kSideDelayMs / 1000.f);
    int sz = 1; while (sz <= dl + 1) sz <<= 1;
    dly = falloc(sz); dlyMask = sz - 1; dlyLen = dl;
    if (!inF || !outF || !feed[0] || !feed[1] || !feed[2] || !feed[3] || !oL || !oR || !dly) return;
    // RBJ Butterworth high-pass
    double w = 2 * M_PI * kSideHpHz / rate, cw = cos(w), al = sin(w) / (2 * 0.70710678);
    double a0 = 1 + al;
    hpB0 = (float)((1 + cw) / 2 / a0); hpB1 = (float)(-(1 + cw) / a0); hpB2 = hpB0;
    hpA1 = (float)(-2 * cw / a0); hpA2 = (float)((1 - al) / a0);
    limRel = (float)exp(-1.0 / (0.120 * rate));   // 120 ms release
    calib = calibFor(engine);
    // tonal correction measured with pink noise (qa152/a3d/measure.cc): bring each engine back near the original balance
    nEq = 0;
    double ny = rate * 0.45;
    if (engine == ENGINE_OPENAL) {
        design(eq[nEq++], 1, 110, 4.0, 0.7, rate);     // HRTF bass loss
        design(eq[nEq++], 0, 380, -2.4, 0.9, rate);
        design(eq[nEq++], 0, 3000 < ny ? 3000 : ny, -4.6, 0.8, rate);   // concha/ear-canal presence peak
    } else {
        design(eq[nEq++], 0, 1500 < ny ? 1500 : ny, 1.3, 0.7, rate);
        design(eq[nEq++], 2, 9000 < ny ? 9000 : ny, 6.5, 0.7, rate);    // SADIE top-octave roll-off
    }
    eng = engine == ENGINE_OPENAL ? makeOpenAl(rate) : engine == ENGINE_STEAM ? makeSteam(rate) : makeResonance(rate);
    reset();
}

Proc::~Proc() {
    delete eng;
    free(inF); free(outF); for (int i = 0; i < 4; i++) free(feed[i]); free(oL); free(oR); free(dly);
}

void Proc::reset() {
    inN = 0; inR = 0; outR = 0; outN = B;   // B frames of silence = constant latency
    if (outF) memset(outF, 0, sizeof(float) * 2 * (2 * B + MAXCHUNK));
    if (dly) memset(dly, 0, sizeof(float) * (dlyMask + 1));
    dlyPos = 0; hpX1 = hpX2 = hpY1 = hpY2 = 0;
    limEnv = 0; limMin = 1.f;
    for (int i = 0; i < 3; i++) { eq[i].z1[0] = eq[i].z1[1] = eq[i].z2[0] = eq[i].z2[1] = 0; }
    pin = pout = 0;   // AGC restarts from the last gain (kept) so a seek does not jump in level
    if (eng) eng->reset();
}

void Proc::runBlock() {
    // feeds from inF[inR .. inR+B)
    double ein = 0;
    const float* src = inF + 2 * inR;
    for (int i = 0; i < B; i++) {
        float l = src[2 * i], r = src[2 * i + 1];
        ein += (double)l * l + (double)r * r;
        float s = (l - r) * 0.5f;
        dly[dlyPos] = s;
        float sd = dly[(dlyPos - dlyLen) & dlyMask];
        dlyPos = (dlyPos + 1) & dlyMask;
        float y = hpB0 * sd + hpB1 * hpX1 + hpB2 * hpX2 - hpA1 * hpY1 - hpA2 * hpY2;
        hpX2 = hpX1; hpX1 = sd; hpY2 = hpY1; hpY1 = y;
        if (fabsf(hpY1) < 1e-20f) hpY1 = 0;   // denormals
        if (fabsf(hpY2) < 1e-20f) hpY2 = 0;
        feed[0][i] = l * kLayout.gain[0];
        feed[1][i] = r * kLayout.gain[1];
        feed[2][i] = y * kLayout.gain[2];
        feed[3][i] = -y * kLayout.gain[3];
    }
    const float* fp[4] = { feed[0], feed[1], feed[2], feed[3] };
    eng->block(fp, oL, oR);
    double eout = 0;
    for (int i = 0; i < B; i++) {
        float a = oL[i], b = oR[i];
        if (!(a == a) || a > 1e4f || a < -1e4f) a = 0;   // NaN / blow-up guard
        if (!(b == b) || b > 1e4f || b < -1e4f) b = 0;
        for (int q = 0; q < nEq; q++) {   // transposed direct form II
            Bq& f = eq[q];
            float ya = f.b0 * a + f.z1[0]; f.z1[0] = f.b1 * a - f.a1 * ya + f.z2[0]; f.z2[0] = f.b2 * a - f.a2 * ya; a = ya;
            float yb = f.b0 * b + f.z1[1]; f.z1[1] = f.b1 * b - f.a1 * yb + f.z2[1]; f.z2[1] = f.b2 * b - f.a2 * yb; b = yb;
        }
        oL[i] = a; oR[i] = b;
        eout += (double)a * a + (double)b * b;
    }
    // level match: slow EMA of power (tau ~2.5 s), ratio clamped to ±6 dB, gain glides per block
    double k = 1.0 - exp(-(double)B / (2.5 * sampleRate));
    float g0 = lmGain;
    if (ein / B > 1e-9) {   // only track while there is real signal (silence / fade-outs freeze the gain)
        pin += (ein / B - pin) * k;
        pout += (eout * calib * calib / B - pout) * k;   // AGC works on the calibrated level
        if (pout > 1e-12 && pin > 1e-12) {
            double t = sqrt(pin / pout);
            if (t < 0.5) t = 0.5; else if (t > 2.0) t = 2.0;
            double kg = 1.0 - exp(-(double)B / (0.8 * sampleRate));
            lmGain = (float)(lmGain + (t - lmGain) * kg);
        }
    }
    float g1 = lmGain;
    // append to outF with calib*AGC, then peak limiter (-0.5 dBFS ceiling, instant attack, 120 ms release)
    float* o = outF + 2 * outN;
    const float T = 0.944f;
    for (int i = 0; i < B; i++) {
        float g = calib * (g0 + (g1 - g0) * (float)i / B);
        float a = oL[i] * g, b = oR[i] * g;
        float pk = fabsf(a) > fabsf(b) ? fabsf(a) : fabsf(b);
        if (pk > limEnv) limEnv = pk; else limEnv = limEnv * limRel + pk * (1.f - limRel);
        if (limEnv < 1e-20f) limEnv = 0;
        float lg = limEnv > T ? T / limEnv : 1.f;
        if (lg < limMin) limMin = lg;
        o[2 * i] = a * lg; o[2 * i + 1] = b * lg;
    }
    outN += B;
    inR += B;
}

static inline float s16(int16_t v) { return v * (1.f / 32768.f); }
static inline int16_t f16(float x) {
    float y = x * 32768.f;
    if (y >= 32767.f) return 32767;
    if (y <= -32768.f) return -32768;
    return (int16_t)lrintf(y);
}

void Proc::chunk(const void* in, void* out, int frames, int enc, float g0, float g1) {
    // 0) compact fifos (both hold < B frames here -> cheap)
    if (outR > 0) {
        if (outN > outR) memmove(outF, outF + 2 * outR, sizeof(float) * 2 * (outN - outR));
        outN -= outR; outR = 0;
    }
    // 1) append input
    float* d = inF + 2 * inN;
    if (enc == ENC_PCM16) {
        const int16_t* s = (const int16_t*)in;
        for (int i = 0; i < 2 * frames; i++) d[i] = s16(s[i]);
    } else {
        memcpy(d, in, sizeof(float) * 2 * frames);
        for (int i = 0; i < 2 * frames; i++) { float x = d[i]; if (!(x == x)) d[i] = 0; }
    }
    inN += frames;
    // 2) process blocks
    inR = 0;
    while (inN - inR >= B) runBlock();
    if (inR > 0) {
        inN -= inR;
        if (inN > 0) memmove(inF, inF + 2 * inR, sizeof(float) * 2 * inN);
        inR = 0;
    }
    // 3) emit `frames` from out fifo (always available: invariant outAvail = B - inN + frames >= frames)
    const float* s = outF + 2 * outR;
    float dg = frames > 0 ? (g1 - g0) / frames : 0.f;
    if (enc == ENC_PCM16) {
        int16_t* q = (int16_t*)out;
        for (int i = 0; i < frames; i++) { float g = g0 + dg * i; q[2 * i] = f16(s[2 * i] * g); q[2 * i + 1] = f16(s[2 * i + 1] * g); }
    } else {
        float* q = (float*)out;
        for (int i = 0; i < frames; i++) { float g = g0 + dg * i; q[2 * i] = s[2 * i] * g; q[2 * i + 1] = s[2 * i + 1] * g; }
    }
    outR += frames;
}

int Proc::process(const void* in, void* out, int frames, int enc, float g0, float g1) {
    if (!ok() || frames < 0 || (enc != ENC_PCM16 && enc != ENC_FLOAT) || !in || !out) return -1;
    int done = 0, bps = enc == ENC_PCM16 ? 4 : 8;
    while (done < frames) {
        int n = frames - done; if (n > MAXCHUNK) n = MAXCHUNK;
        float a = g0 + (g1 - g0) * (float)done / frames, b = g0 + (g1 - g0) * (float)(done + n) / frames;
        chunk((const char*)in + (size_t)done * bps, (char*)out + (size_t)done * bps, n, enc, a, b);
        done += n;
    }
    return frames;
}

void Proc::info(int* o) const {
    o[0] = eng ? eng->status() : -1;
    o[1] = eng ? eng->glitches() : 0;
    o[2] = (int)(lmGain * calib * 1000.f);
    o[3] = (int)(limMin * 1000.f);
    o[4] = B;
    o[5] = ok() ? 1 : 0;
}

}  // namespace nva3d
