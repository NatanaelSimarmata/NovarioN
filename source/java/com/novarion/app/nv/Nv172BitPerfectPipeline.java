package com.novarion.app.nv;

import android.content.SharedPreferences;

/**
 * NovarioN 1.23 r20 task 4 — BitPerfect pipeline: the single gate every DSP stage asks before
 * touching audio, plus the persisted mode. Paths: Driver NovarioN (Nv151Usb, own USB Audio
 * Class driver, exclusive) and Android 14 mixer bit-perfect (Nv148Bp, setPreferredMixerAttributes).
 * Mode AUTO tries the driver first and falls back to Android 14; if neither engages the audio
 * plays through the normal Android path and the settings row says "Fallback … tidak bit-perfect"
 * instead of claiming bit-perfect. No DAC proof is claimed: engagement is what the OS/driver
 * reported, the DAC itself was not measured (Nova has no USB DAC yet).
 */
public final class Nv172BitPerfectPipeline {
    private Nv172BitPerfectPipeline() {}

    static final String K_MODE = "bp172_mode";

    static {
        Nv105T.p("bp172_auto", "Auto", "Otomatis", "Auto", "Automatikus", "自動", "自動");
        Nv105T.p("bp172_fallback", "Fallback · normal Android output, not bit-perfect",
                "Fallback · output Android biasa, tidak bit-perfect",
                "Repli · sortie Android normale, pas bit-perfect",
                "Tartalék · normál Android kimenet, nem bit-perfect",
                "フォールバック · 通常の Android 出力、ビットパーフェクトではありません",
                "備援 · 一般 Android 輸出，非位元完美");
        Nv105T.p("bp172_note_auto", "Auto: Driver NovarioN first, then Android 14 bit-perfect. If neither works, normal Android output is used and labelled fallback.",
                "Otomatis: Driver NovarioN dulu, lalu bit-perfect Android 14. Jika keduanya gagal, output Android biasa dipakai dan ditandai fallback.",
                "Auto : Driver NovarioN d'abord, puis bit-perfect Android 14. Sinon, sortie Android normale étiquetée repli.",
                "Automatikus: előbb Driver NovarioN, aztán Android 14 bit-perfect. Ha egyik sem megy, normál Android kimenet, tartalék jelöléssel.",
                "自動：まず Driver NovarioN、次に Android 14 ビットパーフェクト。どちらも不可なら通常出力（フォールバック表示）。",
                "自動：先 Driver NovarioN，再 Android 14 位元完美；皆不可時使用一般輸出並標示備援。");
        Nv105T.p("bp172_note_a14", "Android 14 mixer bit-perfect only (no exclusive USB driver). The DAC must offer the song's exact sample rate; otherwise fallback is shown.",
                "Hanya bit-perfect mixer Android 14 (tanpa driver USB eksklusif). DAC harus menawarkan sample rate lagu persis; jika tidak, fallback ditampilkan.",
                "Bit-perfect du mixeur Android 14 uniquement. Le DAC doit offrir la fréquence exacte du titre, sinon repli affiché.",
                "Csak Android 14 keverő bit-perfect. A DAC-nak a dal pontos mintavételi frekvenciáját kell kínálnia, különben tartalék jelzés.",
                "Android 14 ミキサーのビットパーフェクトのみ。DAC が曲のサンプルレートに正確に対応しない場合はフォールバック表示。",
                "僅 Android 14 混音器位元完美。DAC 須提供歌曲的精確取樣率，否則顯示備援。");
    }

    static String t(String k) { return Nv105T.t(k); }

    static SharedPreferences sp() { try { return NvCtx.prefs(); } catch (Throwable t) { return null; } }

    static volatile int modeCache = -1;

    /** Current mode (MODE_AUTO / MODE_ANDROID14 / MODE_DRIVER), migrated from the old usb151_mode. */
    public static int mode() {
        int m = modeCache;
        if (m >= 0) return m;
        SharedPreferences p = sp();
        int stored = p == null ? -1 : p.getInt(K_MODE, -1);
        int old = p == null ? 0 : p.getInt(Nv151Usb.K_MODE, 0);
        m = Nv172BitPerfectPure.migrateMode(stored, old);
        modeCache = m;
        return m;
    }

    /** Sets the mode and keeps the legacy usb151_mode in sync (driver allowed -> 1) for older call sites. */
    public static void setMode(int m) {
        if (m < Nv172BitPerfectPure.MODE_AUTO || m > Nv172BitPerfectPure.MODE_AAUDIO) return;
        modeCache = m;
        SharedPreferences p = sp();
        if (p != null) p.edit().putInt(K_MODE, m).apply();
        Nv151Usb.setMode(Nv172BitPerfectPure.driverAllowed(m) ? 1 : 0);
        Nv148Bp.apply();
        try { Nv242Aaudio.onModeChanged(); } catch (Throwable ignored) {}   // 1.20 task 242
    }

    /** Path carrying audio now: PATH_OFF / PATH_ANDROID14 / PATH_DRIVER / PATH_FALLBACK. */
    public static int path() {
        return Nv172BitPerfectPure.path(Nv148Bp.onCache, mode(), Nv151Usb.engaged, Nv148Bp.applied, Nv242Aaudio.engaged);
    }

    /**
     * Audio-thread gate (cheap volatile reads, never throws): true = leave the samples untouched.
     * Covers EQ, Gaya suara, Suara Spasial, Audio 3D, volume normalisation, crossfade, Smart
     * AutoMix and tempo/pitch. Called from patched smali too — must stay public.
     */
    public static boolean dspBypass() {
        try {
            return Nv172BitPerfectPure.dspBypass(Nv148Bp.onCache, mode(), Nv151Usb.engaged,
                    Nv148Bp.applied, Nv152Aq.bitExactNow(), Nv242Aaudio.engaged);
        } catch (Throwable t) { return false; }
    }
}
