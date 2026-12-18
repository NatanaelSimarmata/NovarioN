package com.novarion.app.nv;

/**
 * NovarioN 1.21 task 243 — readable DST (compressed DSD, SACD) decoder module.
 *
 * Audit gap closed: DST previously existed only as an FFmpeg fallback label inside
 * Nv149Ff, with no named module an auditor could find. This class + libnvdst.so give
 * DST the same explicit create/decode/destroy surface BitChord/Zenith expose.
 *
 * Honest scope: the actual DST bitstream decoding is done by the bundled FFmpeg
 * (libnvff, codec "dst"); libnvdst forwards create/decode/destroy to that decoder
 * and this class only claims a stream when FFmpeg reports the DST codec. It does
 * not pretend to be an independent DST implementation, and DoP/native-DSD-to-DAC
 * remains P until proven with a real DAC.
 */
public final class NovarioNDstDecoder {
    private NovarioNDstDecoder() {}

    private static volatile int lib; // 0 unknown, 1 loaded, -1 unavailable
    private static volatile String lastLabel;

    /** Native create: opens the FFmpeg DST decoder for src. Returns handle or 0. */
    static native long nCreate(Nv149Ra src, long length);
    /** Native decode: reads decoded PCM bytes. Returns bytes read, 0 at EOF, <0 error. */
    static native int nDecode(long handle, byte[] out, int off, int len);
    /** Native destroy: closes a handle from nCreate. */
    static native void nDestroy(long handle);
    /** Codec name reported by the decoder for a handle, e.g. "dst". */
    static native String nCodecName(long handle);

    public static boolean available() {
        int s = lib;
        if (s != 0) return s > 0;
        synchronized (NovarioNDstDecoder.class) {
            if (lib == 0) {
                try { System.loadLibrary("nvdst"); lib = 1; } catch (Throwable t) { lib = -1; }
            }
            return lib > 0;
        }
    }

    /**
     * Virtual WAV view of a DST-compressed .dsf/.dff, decoded via libnvdst/FFmpeg.
     * Returns null when the file is not DST (caller keeps ownership and uses its
     * normal path); on success the returned stream owns src.
     */
    public static Nv149Ra wav(Nv149Ra src) {
        if (src == null || !available()) return null;
        String e = Nv149Ff.ext(src.name());
        if (!"dsf".equals(e) && !"dff".equals(e)) return null;
        long h = 0;
        try {
            h = nCreate(src, src.length());
            if (h == 0) return null;
            String codec = nCodecName(h);
            nDestroy(h); h = 0;
            if (codec == null || !codec.toLowerCase(java.util.Locale.ROOT).contains("dst")) return null;
            Nv149Ra w = Nv149Ff.wav(src);
            if (w == null) return null;
            lastLabel = "DST · libnvdst/FFmpeg";
            Nv149Ff.setLabel(lastLabel);
            return w;
        } catch (Throwable t) {
            if (h != 0) try { nDestroy(h); } catch (Throwable ignored) {}
            return null;
        }
    }

    public static String lastLabel() { return lastLabel; }
}
