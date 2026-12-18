package com.novarion.app.nv;

import androidx.media3.common.audio.BaseAudioProcessor;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * NovarioN 1.23 (vc23) C15 — "Dol by Amura" › Audio 3D processor (patch152_a3d.py: index 7 of MusicService's chain, after
 * NvVis$Proc and before Nv151UsbTap, which stays last). Stereo PCM16/float at any rate; other formats = inactive (NOT_SET).
 * Off / bit-exact / bit-perfect / Android spatializer / lib missing / engine failed -> plain pass-through (identical bytes).
 * Every path change is faded (20 ms out, switch, 20 ms in) by Nv152A3dPure.Machine; native handles are created on a worker
 * thread and adopted when ready, so the audio thread never blocks. No per-buffer allocation (a direct copy buffer is
 * allocated only if a non-direct input buffer ever arrives).
 */
public final class Nv152A3dTap extends BaseAudioProcessor {
    public Nv152A3dTap() { try { Nv152A3d.load(); } catch (Throwable ignored) {} }

    static final Nv152A3dPure.Taker TAKER = new Nv152A3dPure.Taker() {
        public long take(int rate, int eng) { return Nv152A3d.take(rate, eng); }
    };

    int pRate, pEnc;               // pending (onConfigure)
    int rate, enc;                 // active (after flush)
    int fade = 960;
    final Nv152A3dPure.Machine m = new Nv152A3dPure.Machine();
    ByteBuffer tmp;                // direct copy of non-direct input (rare)

    @Override
    public androidx.media3.common.audio.AudioProcessor$AudioFormat onConfigure(androidx.media3.common.audio.AudioProcessor$AudioFormat f) {
        if (Nv152A3dPure.formatOk(f.encoding, f.channelCount, f.sampleRate)) {
            pRate = f.sampleRate; pEnc = f.encoding;
            return f;
        }
        pRate = 0;
        return androidx.media3.common.audio.AudioProcessor$AudioFormat.NOT_SET;
    }

    @Override
    public void onFlush() {
        rate = pRate; enc = pEnc;
        fade = Nv152A3dPure.fadeFrames(rate > 0 ? rate : 48000);
        m.flush(rate);
        releaseOut();
        if (m.reset && m.h != 0) { try { Nv152A3dN.nReset(m.h); } catch (Throwable ignored) {} }
    }

    @Override
    public void onReset() {
        m.resetAll();
        releaseOut();
        rate = 0; pRate = 0;
        Nv152A3d.tapWet = false;
    }

    void releaseOut() {
        if (m.rel0 != 0) { Nv152A3d.release(m.rel0); m.rel0 = 0; }
        if (m.rel1 != 0) { Nv152A3d.release(m.rel1); m.rel1 = 0; }
    }

    @Override
    public void queueInput(ByteBuffer in) {
        int pos = in.position(), lim = in.limit(), n = lim - pos;
        if (n <= 0) return;
        int bpf = enc == Nv152A3dPure.ENC_PCM16 ? 4 : 8;
        int frames = n / bpf;
        int st;
        try { st = Nv152A3d.state(enc, 2, rate); } catch (Throwable t) { st = Nv152A3dPure.ST_OFF; }
        m.step(st, Nv152A3d.engineFast(), rate, frames, fade, st == Nv152A3dPure.ST_ON ? TAKER : null);
        releaseOut();
        ByteBuffer out = replaceOutputBuffer(n);
        boolean done = false;
        if (m.use == Nv152A3dPure.WET) {
            try {
                if (m.reset) Nv152A3dN.nReset(m.h);
                ByteBuffer src = in; int sp = pos;
                if (!in.isDirect()) {
                    if (tmp == null || tmp.capacity() < n) tmp = ByteBuffer.allocateDirect(Math.max(n, 16384)).order(ByteOrder.nativeOrder());
                    tmp.clear(); tmp.put(in); in.position(pos); src = tmp; sp = 0;
                }
                int r = Nv152A3dN.nProcess(m.h, src, sp, out, 0, frames, enc, m.g0, m.g1);
                if (r == frames) {
                    out.position(frames * bpf);
                    if (n > frames * bpf) { in.position(pos + frames * bpf); out.put(in); }   // odd tail bytes (never for whole frames)
                    in.position(lim);
                    out.flip();
                    done = true;
                }
            } catch (Throwable ignored) {}
            if (!done) { m.fail(); out.clear(); in.position(pos); }   // silent buffer now, dry fades in next
        }
        if (!done) {
            if (m.g0 >= 1f && m.g1 >= 1f) {
                out.put(in);                     // unchanged bytes (Audio 3D off = identical to before)
            } else {
                dryRamp(in, pos, lim, out, m.g0, m.g1, frames, bpf);
                in.position(lim);
            }
            out.flip();
        }
        long drop = m.commit(frames, (long) (rate > 0 ? rate : 48000) * 30);   // dry for 30 s: free the engine
        if (drop != 0) Nv152A3d.release(drop);
        Nv152A3d.tapWet = m.wetAudible();
        Nv152A3d.tapState = st;
        // r15-perf: tapAt only feeds activeNow() freshness while wet; skip the clock
        // call + volatile write on every buffer when Audio 3D is dry/off.
        if (Nv152A3d.tapWet) Nv152A3d.tapAt = android.os.SystemClock.uptimeMillis();
    }

    void dryRamp(ByteBuffer in, int pos, int lim, ByteBuffer out, float g0, float g1, int frames, int bpf) {
        in.order(ByteOrder.nativeOrder());
        float dg = frames > 0 ? (g1 - g0) / frames : 0f;
        int p = pos;
        for (int i = 0; i < frames; i++, p += bpf) {
            float gg = g0 + dg * i;
            if (enc == Nv152A3dPure.ENC_PCM16) {
                out.putShort((short) Math.round(in.getShort(p) * gg));
                out.putShort((short) Math.round(in.getShort(p + 2) * gg));
            } else {
                out.putFloat(in.getFloat(p) * gg);
                out.putFloat(in.getFloat(p + 4) * gg);
            }
        }
        for (; p < lim; p++) out.put(in.get(p));
    }
}
