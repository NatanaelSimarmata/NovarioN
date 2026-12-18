package com.novarion.app.nv;


public final class NovarioNDstDecoder {
    private NovarioNDstDecoder() {}

    private static volatile int lib;
    private static volatile String lastLabel;


    static native long nCreate(Nv149Ra src, long length);

    static native int nDecode(long handle, byte[] out, int off, int len);

    static native void nDestroy(long handle);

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
