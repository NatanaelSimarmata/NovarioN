package com.novarion.app.nv;


public final class NovarioNAudioArchitecture {
    private NovarioNAudioArchitecture() {}

    public static String summary() {
        return "libnvff FFmpeg decode · libnvdsd DSD native · libnvdst DST (FFmpeg) · "
                + "libnvusb USB DAC direct + DoP · libnvaaudio Oboe exclusive · "
                + "libnva3d Audio 3D binaural · libnvlame MP3 encode";
    }

    public static String[] modules() {
        return new String[]{
                "libnvff.so — FFmpeg demux/decode (Nv149Ff)",
                "libnvdsd.so — DSD native decoder (Nv172DsdDecoder)",
                "libnvdst.so — DST decoder create/decode/destroy (NovarioNDstDecoder)",
                "libnvusb.so — USB DAC direct driver, DoP, gain, buffer stats (Nv151Usb)",
                "libnvaaudio.so — Google Oboe exclusive low-latency output, buffer/xrun stats (Nv242Aaudio)",
                "libnva3d.so — Audio 3D binaural HRTF (Nv152A3d)",
                "libnvlame.so — MP3 encoder (Nv153LocMp3)",
                "DSP Java — EQ parametrik/AutoEq, crossfeed, konvolusi, dither, "
                        + "resampling, ReplayGain/R128 (Nv242Audio)",
        };
    }
}
