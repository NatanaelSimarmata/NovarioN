package com.novarion.app.nv;

import androidx.media3.common.audio.BaseAudioProcessor;
import java.nio.ByteBuffer;


public final class Nv151UsbTap extends BaseAudioProcessor {
    public Nv151UsbTap() {}

    int pRate, pCh, pEnc;
    int rate, ch, enc;
    static byte[] ZERO = new byte[8192];

    @Override
    public androidx.media3.common.audio.AudioProcessor$AudioFormat onConfigure(androidx.media3.common.audio.AudioProcessor$AudioFormat f) {
        try {


            if (Nv151UsbPure.srcBits(f.encoding) > 0 && f.channelCount >= 1 && f.channelCount <= 8 && f.sampleRate > 0) {
                pRate = f.sampleRate; pCh = f.channelCount; pEnc = f.encoding;
                return f;
            }
        } catch (Throwable ignored) {}
        pRate = 0;
        return androidx.media3.common.audio.AudioProcessor$AudioFormat.NOT_SET;
    }

    @Override
    public void onFlush() {
        rate = pRate; ch = pCh; enc = pEnc;
        if (rate > 0) {
            try { Nv151Usb.prepare(rate, ch, enc); } catch (Throwable ignored) {}
            try { Nv242Aaudio.prepare(rate, ch, enc); } catch (Throwable ignored) {}
        }
    }

    @Override
    public void onReset() {
        rate = 0; pRate = 0;
        try { Nv151Usb.streamReset(); } catch (Throwable ignored) {}
        try { Nv242Aaudio.streamReset(); } catch (Throwable ignored) {}
    }

    @Override
    public void queueInput(ByteBuffer in) {
        int len = in.remaining();
        if (len <= 0) return;
        if (Nv242Aaudio.engaged) {
            int r = Nv242Aaudio.write(in, len);
            if (r >= 0) {
                if (r > 0) {
                    in.position(in.position() + r);
                    zeros(r);
                }
                return;
            }

        }
        if (Nv151Usb.engaged) {
            int r = Nv151Usb.write(in, len);
            if (r >= 0) {
                if (r > 0) {
                    in.position(in.position() + r);
                    zeros(r);
                }
                return;
            }

        }
        if (Nv151Usb.zeroing()) {
            in.position(in.limit());
            zeros(len);
            return;
        }
        ByteBuffer out = replaceOutputBuffer(len);
        out.put(in);
        out.flip();
    }

    void zeros(int n) {
        ByteBuffer out = replaceOutputBuffer(n);
        byte[] z = ZERO;
        while (n > 0) { int k = Math.min(n, z.length); out.put(z, 0, k); n -= k; }
        out.flip();
    }
}
