package com.novarion.app.nv;

import androidx.media3.common.audio.BaseAudioProcessor;
import java.nio.ByteBuffer;

/**
 * NovarioN 1.22 (vc22) task 3 — last processor of MusicService's audio chain (after NvVis; patch151_usb.py). Inactive (zero cost)
 * unless "Bit-perfect USB DAC" is on with mode "Driver NovarioN". While Nv151Usb is engaged the decoded PCM goes to the USB DAC
 * through libnvusb and AudioTrack receives the same number of silent bytes (player clock, position, lyrics keep working; the
 * ring buffer gives back-pressure so the DAC's clock paces the decoder). Not engaged / failed -> plain pass-through.
 * NovarioN DSP before it is bypassed while engaged (Nv148Bp.bypass()).
 */
public final class Nv151UsbTap extends BaseAudioProcessor {
    public Nv151UsbTap() {}

    int pRate, pCh, pEnc;   // pending (onConfigure)
    int rate, ch, enc;      // active (after flush)
    static byte[] ZERO = new byte[8192];

    @Override
    public androidx.media3.common.audio.AudioProcessor$AudioFormat onConfigure(androidx.media3.common.audio.AudioProcessor$AudioFormat f) {
        try {
            // 1.22: always accept the format (passthrough when not engaged) so enabling
            // bit-perfect mid-song can prepare on the next flush instead of next song.
            if (Nv151UsbPure.srcBits(f.encoding) > 0 && f.channelCount >= 1 && f.channelCount <= 8 && f.sampleRate > 0) {   // 1.20 task 242: AAudio tap shares this last processor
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
            try { Nv242Aaudio.prepare(rate, ch, enc); } catch (Throwable ignored) {}   // 1.20 task 242
        }
    }

    @Override
    public void onReset() {
        rate = 0; pRate = 0;
        try { Nv151Usb.streamReset(); } catch (Throwable ignored) {}
        try { Nv242Aaudio.streamReset(); } catch (Throwable ignored) {}   // 1.20 task 242
    }

    @Override
    public void queueInput(ByteBuffer in) {
        int len = in.remaining();
        if (len <= 0) return;
        if (Nv242Aaudio.engaged) {   // 1.20 task 242: AAudio exclusive, AudioTrack gets silence
            int r = Nv242Aaudio.write(in, len);
            if (r >= 0) {
                if (r > 0) {
                    in.position(in.position() + r);
                    zeros(r);
                }
                return;   // r == 0: AAudio timeout, sink retries (DAC/device clock paces us)
            }
            // r < 0: AAudio failed -> fall through (Android path, DSP back via the gate)
        }
        if (Nv151Usb.engaged) {
            int r = Nv151Usb.write(in, len);
            if (r >= 0) {
                if (r > 0) {
                    in.position(in.position() + r);
                    zeros(r);
                }
                return;   // r == 0: ring full (DAC paces us) -> input stays queued, sink retries
            }
            // r < 0: driver failed -> fall through (Android path)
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
