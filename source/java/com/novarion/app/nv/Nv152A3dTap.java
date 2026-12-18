package com.novarion.app.nv;

import androidx.media3.common.audio.BaseAudioProcessor;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;


public final class Nv152A3dTap extends BaseAudioProcessor {
    public Nv152A3dTap() { try { Nv152A3d.load(); } catch (Throwable ignored) {} }

    static final Nv152A3dPure.Taker TAKER = new Nv152A3dPure.Taker() {
        public long take(int rate, int eng) { return Nv152A3d.take(rate, eng); }
    };

    int pRate, pEnc;
    int rate, enc;
    int fade = 960;
    final Nv152A3dPure.Machine m = new Nv152A3dPure.Machine();
    ByteBuffer tmp;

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
                    if (n > frames * bpf) { in.position(pos + frames * bpf); out.put(in); }
                    in.position(lim);
                    out.flip();
                    done = true;
                }
            } catch (Throwable ignored) {}
            if (!done) { m.fail(); out.clear(); in.position(pos); }
        }
        if (!done) {
            if (m.g0 >= 1f && m.g1 >= 1f) {
                out.put(in);
            } else {
                dryRamp(in, pos, lim, out, m.g0, m.g1, frames, bpf);
                in.position(lim);
            }
            out.flip();
        }
        long drop = m.commit(frames, (long) (rate > 0 ? rate : 48000) * 30);
        if (drop != 0) Nv152A3d.release(drop);
        Nv152A3d.tapWet = m.wetAudible();
        Nv152A3d.tapState = st;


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
