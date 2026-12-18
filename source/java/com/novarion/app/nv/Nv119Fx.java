package com.novarion.app.nv;

import android.util.Log;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.audio.BaseAudioProcessor;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * NovarioN 1.19 (task 8): "Sound style" DSP, added to MusicService's audio processor chain (before NvVis).
 * Speed/pitch parts of a style (Nightcore, Daycore, Lo-fi) go through PlaybackParameters (Nv119Menu.applyParams).
 * 16-bit PCM and float PCM; any other encoding is passed through untouched.
 */
public final class Nv119Fx extends BaseAudioProcessor {
    public static final int NORMAL = 0, NIGHTCORE = 1, DAYCORE = 2, LOFI = 3, D3 = 4, CONCERT = 5, BASS = 6, ROOM = 7, VINYL = 8, VOCAL = 9;
    public static volatile int style = -1;

    static int style() {
        if (style < 0) {
            try { style = NvCtx.prefs().getInt("fx119_style", 0); } catch (Throwable t) { style = 0; }
        }
        return style;
    }

    int enc, ch, rate, built = -2;
    // 1.20 task 242: declared output format (precision / HQ resampling) + resampler state
    int outRate, outEnc;
    Nv242AudioPure.Resampler rsL, rsR;
    float[][] rsScratch = new float[2][0];

    // 1.23 r14 (worker I): excess pitch shift for Nada beyond the player-safe ratio band
    // (Nv165PitchPure). Set from Nv119Menu.applyParams (main thread), read per buffer here.
    static volatile float pitchQ = 1f;
    public static void setPitchQ(float q) { pitchQ = q; }
    final Nv165PitchPure.Shifter shifter = new Nv165PitchPure.Shifter();
    float[][] scratch = new float[2][0];
    final float[] v2 = new float[2];   // r18-perf: was a new float[2] per sample frame (~48k allocs/s on the playback thread)

    @Override
    public androidx.media3.common.audio.AudioProcessor$AudioFormat onConfigure(androidx.media3.common.audio.AudioProcessor$AudioFormat f) {
        if ((f.encoding == 2 || f.encoding == 4) && f.channelCount > 0 && f.channelCount <= 8 && f.sampleRate > 0) {
            enc = f.encoding; ch = f.channelCount; rate = f.sampleRate; built = -2;
            shifter.configure(rate, ch);
            try { Nv148Bp.onStream(f.sampleRate, f.encoding, f.channelCount); } catch (Throwable ignored) {}   // 1.23 r20 BitPerfect negotiation: rate+encoding+channels
            // 1.20 task 242: precision (16/24-float/32-float) + HQ resampling declare the output
            // format; bypass / AAudio-wanted / defaults keep the exact stream format. Downstream
            // taps accept float (Nv152A3dTap, Nv151UsbTap srcBits float=24).
            outRate = rate; outEnc = enc; rsL = null; rsR = null;
            try {
                int[] of = Nv242Audio.outputFormat(rate, enc, ch, Nv148Bp.bypass());
                outRate = of[0]; outEnc = of[1];
                if (outRate != rate) {
                    rsL = new Nv242AudioPure.Resampler(rate, outRate);
                    rsR = new Nv242AudioPure.Resampler(rate, outRate);
                }
            } catch (Throwable t) { outRate = rate; outEnc = enc; rsL = null; rsR = null; }
            // 258: one log line per stream so a stutter report can be tied to the exact
            // format/DSP path (e.g. 44.1 kHz file resampled to 48 kHz) instead of guessing.
            try {
                Log.i(NvCtx.TAG, "258 stream rate=" + rate + " ch=" + ch + " enc=" + enc
                        + " -> outRate=" + outRate + " outEnc=" + outEnc
                        + " style=" + style() + " dsp242=" + Nv242Audio.dspActive()
                        + " conv=" + Nv242Audio.conv + " norm=" + Nv242Audio.norm
                        + " rg=" + Nv242Audio.rg + " dither=" + Nv242Audio.dither
                        + " prec=" + Nv242Audio.prec + " resample=" + Nv242Audio.resample);
            } catch (Throwable ignored) {}
            try { NvUtil.MAIN.post(new Runnable() { public void run() { Nv119Menu.applyParams(); } }); } catch (Throwable ignored) {}
            if (outRate == rate && outEnc == enc) return f;
            return new androidx.media3.common.audio.AudioProcessor$AudioFormat(outRate, ch, outEnc);
        }
        return androidx.media3.common.audio.AudioProcessor$AudioFormat.NOT_SET;
    }

    // ------------------------------------------------------------------ building blocks
    static final class Bq {
        double b0 = 1, b1, b2, a1, a2, x1, x2, y1, y2;
        float run(float x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            if (Math.abs(y) < 1e-20) y = 0;
            return (float) y;
        }
        void set(double nb0, double nb1, double nb2, double na0, double na1, double na2) {
            b0 = nb0 / na0; b1 = nb1 / na0; b2 = nb2 / na0; a1 = na1 / na0; a2 = na2 / na0;
        }
        static Bq lp(int sr, double f, double q) {
            Bq b = new Bq(); double w = 2 * Math.PI * f / sr, c = Math.cos(w), a = Math.sin(w) / (2 * q);
            b.set((1 - c) / 2, 1 - c, (1 - c) / 2, 1 + a, -2 * c, 1 - a); return b;
        }
        static Bq hp(int sr, double f, double q) {
            Bq b = new Bq(); double w = 2 * Math.PI * f / sr, c = Math.cos(w), a = Math.sin(w) / (2 * q);
            b.set((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + a, -2 * c, 1 - a); return b;
        }
        static Bq peak(int sr, double f, double q, double db) {
            Bq b = new Bq(); double A = Math.pow(10, db / 40), w = 2 * Math.PI * f / sr, c = Math.cos(w), a = Math.sin(w) / (2 * q);
            b.set(1 + a * A, -2 * c, 1 - a * A, 1 + a / A, -2 * c, 1 - a / A); return b;
        }
        static Bq shelf(int sr, double f, double db, boolean low) {
            Bq b = new Bq(); double A = Math.pow(10, db / 40), w = 2 * Math.PI * f / sr, c = Math.cos(w), s = Math.sin(w);
            double al = s / 2 * Math.sqrt(2), sq = 2 * Math.sqrt(A) * al;
            if (low) b.set(A * ((A + 1) - (A - 1) * c + sq), 2 * A * ((A - 1) - (A + 1) * c), A * ((A + 1) - (A - 1) * c - sq),
                    (A + 1) + (A - 1) * c + sq, -2 * ((A - 1) + (A + 1) * c), (A + 1) + (A - 1) * c - sq);
            else b.set(A * ((A + 1) + (A - 1) * c + sq), -2 * A * ((A - 1) + (A + 1) * c), A * ((A + 1) + (A - 1) * c - sq),
                    (A + 1) - (A - 1) * c + sq, 2 * ((A - 1) - (A + 1) * c), (A + 1) - (A - 1) * c - sq);
            return b;
        }
    }

    /** Small Freeverb-style reverb (4 combs + 2 allpasses) per channel. */
    static final class Verb {
        final float[][] comb; final int[] ci; final float[] cs; final float[][] ap; final int[] ai;
        final float fb, damp;
        Verb(int sr, float size, float fb, float damp, int spread) {
            int[] cl = {1116, 1188, 1277, 1356}; int[] al = {556, 441};
            double k = sr / 44100.0 * size;
            comb = new float[4][]; ci = new int[4]; cs = new float[4];
            for (int i = 0; i < 4; i++) comb[i] = new float[Math.max(8, (int) ((cl[i] + spread) * k))];
            ap = new float[2][]; ai = new int[2];
            for (int i = 0; i < 2; i++) ap[i] = new float[Math.max(8, (int) ((al[i] + spread) * k))];
            this.fb = fb; this.damp = damp;
        }
        float run(float x) {
            float in = x * 0.25f, out = 0;
            for (int i = 0; i < 4; i++) {
                float[] b = comb[i]; int p = ci[i];
                float y = b[p];
                cs[i] = y * (1 - damp) + cs[i] * damp;
                b[p] = in + cs[i] * fb;
                ci[i] = Nv170PerfPure.wrapNext(p, b.length);   // r19-perf: was % per sample
                out += y;
            }
            for (int i = 0; i < 2; i++) {
                float[] b = ap[i]; int p = ai[i];
                float bo = b[p];
                b[p] = out + bo * 0.5f;
                out = bo - out;
                ai[i] = Nv170PerfPure.wrapNext(p, b.length);   // r19-perf
            }
            return out;
        }
    }

    static final class Echo {
        final float[] b; int p; final float fb;
        Echo(int sr, double ms, float fb) { b = new float[Math.max(8, (int) (sr * ms / 1000))]; this.fb = fb; }
        float run(float x) { float y = b[p]; b[p] = x + y * fb; p = Nv170PerfPure.wrapNext(p, b.length); return y; }   // r19-perf
    }

    static float soft(float x) {
        // 258: knee 0.89 -> 0.94. Loud masters (Blinding Lights) sit above
        // 0.89 constantly, so the old knee reshaped most of the waveform in
        // every sound style even at gain <= 1 — audible roughness. Peaks
        // still cannot reach 1.0; below 0.94 the style DSP is untouched.
        float a = Math.abs(x);
        if (a <= 0.94f) return x;
        float t = (float) Math.tanh((a - 0.94f) / 0.06f) * 0.06f + 0.94f;
        return x < 0 ? -t : t;
    }

    // per-style state (L/R)
    Bq[] f1 = new Bq[2], f2 = new Bq[2], f3 = new Bq[2];
    Verb[] verb = new Verb[2];
    Echo[] echo = new Echo[2];
    float gain = 1f, wet = 0f, dry = 1f, ew = 0f, width = 1f;
    double lfo;
    int rng = 119;   // r19-perf: xorshift32 state (was java.util.Random: CAS per call, per sample)
    float crackle;

    void build(int s) {
        built = s;
        f1 = new Bq[2]; f2 = new Bq[2]; f3 = new Bq[2]; verb = new Verb[2]; echo = new Echo[2];
        gain = 1f; wet = 0f; dry = 1f; ew = 0f; width = 1f; crackle = 0f;
        for (int c = 0; c < 2; c++) {
            switch (s) {
                case LOFI:
                    f1[c] = Bq.lp(rate, 3500, 0.707); f2[c] = Bq.shelf(rate, 150, 2.0, true);
                    echo[c] = new Echo(rate, 300 + c * 23, 0.25f); ew = 0.18f; gain = 0.95f; width = 0.8f; break;
                case D3:
                    verb[c] = new Verb(rate, 0.6f, 0.70f, 0.4f, c * 23); wet = 0.14f; dry = 0.95f; break;
                case CONCERT:
                    verb[c] = new Verb(rate, 1.6f, 0.86f, 0.3f, c * 23); wet = 0.42f; dry = 0.8f; gain = 0.9f; break;
                case BASS:
                    f1[c] = Bq.shelf(rate, 100, 9.0, true); f2[c] = Bq.peak(rate, 60, 1.0, 2.0); gain = 0.62f; break;
                case ROOM:
                    f1[c] = Bq.lp(rate, 800, 0.707); f2[c] = Bq.lp(rate, 1100, 0.6);
                    verb[c] = new Verb(rate, 0.45f, 0.62f, 0.55f, c * 23); wet = 0.30f; dry = 0.85f; gain = 0.708f; width = 0.6f; break;
                case VINYL:
                    f1[c] = Bq.shelf(rate, 220, 3.0, true); f2[c] = Bq.shelf(rate, 6000, -5.0, false); f3[c] = Bq.hp(rate, 40, 0.707);
                    gain = 0.85f; width = 0.75f; crackle = 1f; break;
                case VOCAL:
                    f1[c] = Bq.peak(rate, 2000, 0.9, 4.5); f2[c] = Bq.hp(rate, 90, 0.707); f3[c] = Bq.shelf(rate, 9000, -2.0, false);
                    gain = 0.85f; width = 0.6f; break;
                default: break;
            }
        }
    }

    float click; // decaying crackle impulse
    float d3Gl = 1f, d3Gr = 1f; int d3Step;   // r19-perf: held pan gains (see Nv170PerfPure.D3_TRIG_STEP)

    @Override
    public void queueInput(ByteBuffer in) {
        int pos = in.position(), lim = in.limit(), n = lim - pos;
        if (n <= 0) return;
        try { Nv149MixTap.tap(in, enc, ch, rate); } catch (Throwable ignored) {}   // 1.12 vc49 mix: Smart AutoMix analysis tap (read-only)
        boolean bypass = Nv148Bp.bypass();
        // 1.20 task 242: new DSP (crossfeed/convolution/loudness/mute/silence/24-bit) + format
        // transform (precision/resampling). All off by default; never while bypassed.
        boolean dsp242 = false;
        try { dsp242 = !bypass && ch <= 2 && Nv242Audio.dspActive(); } catch (Throwable ignored) {}
        boolean transform = (outRate != rate || outEnc != enc) && ch <= 2;   // declared format must be honoured even if bypass flips mid-song (container conversion only, DSP stays off)
        int outCap = n;
        if (transform) {
            int inFrame = (enc == 2 ? 2 : 4) * ch, outFrame = (outEnc == 2 ? 2 : 4) * ch;
            outCap = (int) ((n / inFrame) * (long) outRate / Math.max(1, rate) + 8) * outFrame;
            outCap = Math.max(n, outCap);
        }
        ByteBuffer out = replaceOutputBuffer(outCap);
        int s = bypass ? NORMAL : Nv146Aq.dspStyle(style()); // 1.09 vc46 aq: Suara Spasial; 1.11 vc48: bit-perfect -> untouched
        float q = bypass ? 1f : pitchQ;
        boolean pitchOn = Math.abs(q - 1f) > 0.001f && ch <= 2 && (enc == 2 || enc == 4);
        if ((s == NORMAL || s == NIGHTCORE || s == DAYCORE || ch > 2) && !pitchOn && !dsp242 && !transform) {
            out.put(in);
            out.flip();
            return;
        }
        try {
            int bps = enc == 2 ? 2 : 4, frame = bps * ch;
            int frames = n / frame;
            if (scratch[0].length < frames) scratch = new float[2][frames];
            in.order(ByteOrder.nativeOrder());
            if (s == NORMAL || s == NIGHTCORE || s == DAYCORE) {
                // pitch-only path (style itself is passthrough): decode -> shift -> encode below
                for (int i = 0, p = pos; i < frames; i++, p += frame) {
                    scratch[0][i] = enc == 2 ? in.getShort(p) / 32768f : in.getFloat(p);
                    scratch[1][i] = ch > 1 ? (enc == 2 ? in.getShort(p + bps) / 32768f : in.getFloat(p + bps)) : scratch[0][i];
                }
            } else {
            if (built != s) build(s);
            double dl = 2 * Math.PI * 0.15 / rate;
            int fi = 0;
            for (int p = pos; p + frame <= lim; p += frame, fi++) {
                float l = enc == 2 ? in.getShort(p) / 32768f : in.getFloat(p);
                float r = ch > 1 ? (enc == 2 ? in.getShort(p + bps) / 32768f : in.getFloat(p + bps)) : l;
                if (width != 1f && ch > 1) { float m = (l + r) * 0.5f, sd = (l - r) * 0.5f * width; l = m + sd; r = m - sd; }
                float[] v = v2; v[0] = l; v[1] = r;   // r18-perf: reused, DSP maths unchanged
                for (int c = 0; c < 2; c++) {
                    float x = v[c];
                    if (f3[c] != null) x = f3[c].run(x);
                    if (f2[c] != null) x = f2[c].run(x);
                    if (f1[c] != null) x = f1[c].run(x);
                    if (echo[c] != null) x = x + echo[c].run(x) * ew;
                    if (verb[c] != null) x = x * dry + verb[c].run(x) * wet;
                    v[c] = x;
                }
                if (s == D3) {
                    lfo += dl; if (lfo > 2 * Math.PI) lfo -= 2 * Math.PI;
                    // r19-perf: was sin+cos+sin per sample frame; the 0.15 Hz
                    // pan gains move <0.001 in D3_TRIG_STEP frames, so hold
                    // them between recomputes (phase still advances per frame).
                    if (d3Step <= 0) {
                        d3Step = Nv170PerfPure.D3_TRIG_STEP;
                        float pan = (float) Math.sin(lfo); // -1..1
                        double a = (pan + 1) * Math.PI / 4;
                        d3Gl = (float) (Math.cos(a) * 1.41421356);
                        d3Gr = (float) (Math.sin(a) * 1.41421356);
                    }
                    d3Step--;
                    float m = (v[0] + v[1]) * 0.5f, sd = (v[0] - v[1]) * 0.5f;
                    v[0] = m * (0.35f + 0.65f * d3Gl) + sd; v[1] = m * (0.35f + 0.65f * d3Gr) - sd;
                }
                if (crackle > 0) {
                    // r19-perf: xorshift32, same distributions/levels as the
                    // old Random calls (sequence differs; it is crackle noise)
                    rng = Nv170PerfPure.xorshift32(rng);
                    if (Nv170PerfPure.rngBelow(rng, Math.max(1, rate / 5)) == 0) {
                        rng = Nv170PerfPure.xorshift32(rng);
                        click = (Nv170PerfPure.rngFloat(rng) * 0.06f + 0.02f) * ((rng & 1) == 0 ? 1 : -1);
                    }
                    rng = Nv170PerfPure.xorshift32(rng);
                    float noise = (Nv170PerfPure.rngFloat(rng) - 0.5f) * 0.004f + click;
                    click *= 0.82f;
                    v[0] += noise; v[1] += noise;
                }
                scratch[0][fi] = soft(v[0] * gain);
                scratch[1][fi] = soft(v[1] * gain);
            }
            frames = fi;
            }
            if (pitchOn) { shifter.setQ(q); shifter.process(scratch, frames); }
            if (dsp242) { try { Nv242Audio.process(scratch[0], scratch[1], frames, rate); } catch (Throwable t) { Log.w(NvCtx.TAG, "242 dsp", t); } }
            float[] encL = scratch[0], encR = scratch[1];
            int inFrames = frames;
            if (transform && outRate != rate && rsL != null) {
                int need = rsL.outFrames(frames) + 4;
                if (rsScratch[0].length < need) rsScratch = new float[2][need];
                int gotL = rsL.process(scratch[0], frames, rsScratch[0]);
                int gotR = rsR.process(scratch[1], frames, rsScratch[1]);
                frames = Math.min(gotL, gotR);
                encL = rsScratch[0]; encR = rsScratch[1];
            }
            int oEnc = transform ? outEnc : enc;
            boolean dith = false;
            // 258: float-output fallback encodes float DSP to PCM16 — always
            // TPDF-dither that reduction so quiet tails keep their quality.
            try { dith = !bypass && oEnc == 2 && (Nv242Audio.ditherOn() || Nv242Audio.floatFallbackActive()); } catch (Throwable ignored) {}
            for (int i = 0; i < frames; i++) {
                // 258: final soft ceiling on the DSP/transform path only
                // (passthrough above returns identical bytes; bypass never
                // reaches here with DSP on). Overshoots from EQ/style/
                // convolution/loudness/resampler ringing bend above 0.98
                // instead of hard-clipping at 16-bit encode or in the
                // float AudioTrack. Below the knee: unchanged samples.
                float l = Nv258SerakPure.softCeil(encL[i]);
                float r = Nv258SerakPure.softCeil(encR[i]);
                if (oEnc == 2) {
                    out.putShort(dith ? Nv242Audio.encode16(l, true)
                            : (short) Math.max(-32768, Math.min(32767, Math.round(l * 32767f))));
                    if (ch > 1) out.putShort(dith ? Nv242Audio.encode16(r, false)
                            : (short) Math.max(-32768, Math.min(32767, Math.round(r * 32767f))));
                } else {
                    out.putFloat(l);
                    if (ch > 1) out.putFloat(r);
                }
            }
            // trailing partial frame (same-format path): copy raw so no bytes are lost
            if (!transform) for (int p = pos + inFrames * frame; p < lim; p++) out.put(in.get(p));
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "119 fx", t);
            out.clear();
            in.position(pos);
            out.put(in);
        }
        in.position(lim);
        out.flip();
    }

    @Override public void onFlush() { built = -2; shifter.reset(); try { Nv149MixTap.flush(); } catch (Throwable ignored) {} try { Nv242Audio.onFlush(); } catch (Throwable ignored) {} if (outRate != rate && rate > 0) { rsL = new Nv242AudioPure.Resampler(rate, outRate); rsR = new Nv242AudioPure.Resampler(rate, outRate); } }   // 1.12 vc49 mix: tap re-anchor; r14 pitch grain re-prime; 242 loudness finalise + silence re-arm
    @Override public void onReset() { built = -2; shifter.reset(); }
}
