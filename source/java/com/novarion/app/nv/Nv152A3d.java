package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * NovarioN 1.23 (vc23) C15 — "Dol by Amura" › Audio 3D.
 * Headphone 3D sound with height: the stereo song is placed as virtual sources around and above the listener and rendered
 * binaurally by one of three native engines (libnva3d): Google Resonance Audio, OpenAL Soft (built-in HRTF),
 * or Steam Audio by Valve (249/1.32, UI name "Amura": binaural effect + parametric room reflections, optional custom
 * .sofa HRTF; heavier CPU). 264: libphonon.so is a separate per-ABI download (Nv264Amura, Alat AI)
 * instead of shipping in the APK; until downloaded, Amura honestly falls back to Resonance.
 * 265 (Nova 2026-12-16): default ON with Amura as the default engine for a fresh install / pref never set
 * (Nv152A3dPure.initialOn + seedDefaultEngine below; a stored switch/engine choice always wins, and the
 * Resonance fallback when Amura is unavailable lives in the other worker's steamOk/load path). Automatically inactive during Lossless bit-exact playback (setBitExact), bit-perfect USB / Driver NovarioN
 * (Nv148Bp.bypass()) and when Android's own spatializer already spatializes the output.
 *
 * Public API (worker aq wires the Kualitas audio row to it):
 *   on(), setOn(boolean), engine(), setEngine(int 0/1/2), activeNow(), summary(), openSheet(Activity), setBitExact(boolean)
 */
public final class Nv152A3d {
    private Nv152A3d() {}
    static final String TAG = "Nv152A3d";
    public static final String K_ON = "a3d152_on", K_ENGINE = "a3d152_engine";
    public static final int ENGINE_RESONANCE = Nv152A3dPure.ENGINE_RESONANCE, ENGINE_OPENAL = Nv152A3dPure.ENGINE_OPENAL,
            ENGINE_STEAM = Nv152A3dPure.ENGINE_STEAM;

    static {
        Nv105T.p("a3d152_name", "Dol by Amura", "Dol by Amura", "Dol by Amura", "Dol by Amura", "Dol by Amura", "Dol by Amura");
        Nv105T.p("a3d152_title", "Audio 3D", "Audio 3D", "Audio 3D", "3D hang", "3Dオーディオ", "3D 音訊");
        Nv105T.p("a3d152_sub", "Sound all around you, with height", "Suara di sekeliling Anda, dengan ketinggian",
                "Un son tout autour de vous, avec de la hauteur", "Körülölelő hang, magassággal",
                "高さのある、包み込むようなサウンド", "環繞四周、帶有高度感的聲音");
        Nv105T.p("a3d152_engine", "Engine", "Mesin", "Moteur", "Motor", "エンジン", "引擎");
        Nv105T.p("a3d152_res", "Resonance", "Resonance", "Resonance", "Resonance", "Resonance", "Resonance");
        Nv105T.p("a3d152_res_d", "Google Resonance Audio · natural and roomy, smooth height",
                "Google Resonance Audio · alami dan lapang, ketinggian halus",
                "Google Resonance Audio · naturel et spacieux, hauteur douce",
                "Google Resonance Audio · természetes és tágas, lágy magasság",
                "Google Resonance Audio · 自然で広がりがあり、高さもなめらか",
                "Google Resonance Audio · 自然寬敞，高度感柔和");
        Nv105T.p("a3d152_oal", "OpenAL Soft", "OpenAL Soft", "OpenAL Soft", "OpenAL Soft", "OpenAL Soft", "OpenAL Soft");
        Nv105T.p("a3d152_oal_d", "OpenAL Soft HRTF · sharper, more direct placement",
                "OpenAL Soft HRTF · posisi lebih tajam dan langsung",
                "OpenAL Soft HRTF · placement plus net et plus direct",
                "OpenAL Soft HRTF · élesebb, közvetlenebb elhelyezés",
                "OpenAL Soft HRTF · よりシャープで直接的な定位",
                "OpenAL Soft HRTF · 定位更清晰、更直接");
        // 249 (1.32, Nova 12:53): Steam Audio engine, UI name "Amura", Indonesian description verbatim from Nova.
        Nv105T.p("a3d152_amu", "Amura", "Amura", "Amura", "Amura", "Amura", "Amura");
        Nv105T.p("a3d152_amu_d", "The most complete and modern, supports loading a custom HRTF profile (.sofa format) so the ear-space shape can be adjusted, plus realistic room-acoustics simulation.",
                "Paling lengkap dan modern, mendukung pemuatan profil HRTF kustom (format .sofa) agar bentuk ruang telinga bisa disesuaikan, serta simulasi akustik ruangan yg realistis.",
                "Le plus complet et moderne, prise en charge d'un profil HRTF personnalisé (.sofa) et simulation réaliste de l'acoustique de la pièce.",
                "A legteljesebb és legmodernebb, egyéni HRTF-profil (.sofa) betöltésével és valósághű szobaakusztika-szimulációval.",
                "最も完全でモダン。カスタム HRTF プロファイル（.sofa）の読み込みと、リアルな室内音響シミュレーションに対応。",
                "最完整且現代，支援載入自訂 HRTF 設定檔（.sofa 格式）以調整耳部空間形狀，並具備逼真的房間聲學模擬。");
        Nv105T.p("a3d152_cmp", "Amura is the default engine. Switch engines while a song plays to compare them. Amura uses more CPU.",
                "Amura adalah mesin bawaan. Ganti mesin saat lagu diputar untuk membandingkan. Amura memakai CPU lebih berat.",
                "Amura est le moteur par défaut. Changez de moteur pendant la lecture pour les comparer. Amura utilise plus de CPU.",
                "Az Amura az alapértelmezett motor. Lejátszás közben válts motort az összehasonlításhoz. Az Amura több CPU-t használ.",
                "Amura がデフォルトのエンジンです。再生中にエンジンを切り替えて聴き比べできます。Amura は CPU 負荷が高めです。",
                "Amura 是預設引擎。播放歌曲時切換引擎即可比較。Amura 的 CPU 用量較高。");
        Nv105T.p("a3d152_hp", "Best with headphones", "Terbaik dengan headphone", "Idéal avec un casque",
                "Fejhallgatóval a legjobb", "ヘッドホン推奨", "建議使用耳機");
        Nv105T.p("a3d152_st_off", "Off", "Mati", "Désactivé", "Ki", "オフ", "已關閉");
        Nv105T.p("a3d152_st_on", "Active", "Aktif", "Actif", "Aktív", "有効", "已啟用");
        Nv105T.p("a3d152_st_ready", "On · starts with the next sound", "Nyala · mulai saat lagu diputar",
                "Activé · démarre à la lecture", "Be · lejátszáskor indul", "オン · 再生すると開始", "已開啟 · 播放時開始");
        Nv105T.p("a3d152_st_bitexact", "Paused: Lossless bit-exact sound stays untouched",
                "Dijeda: suara Lossless bit-exact tidak diubah",
                "En pause : le son Lossless bit-exact reste intact",
                "Szünetel: a Lossless bit-exact hang érintetlen marad",
                "一時停止中：Lossless ビット完全再生の音は加工しません",
                "已暫停：Lossless 位元完美音訊保持原樣");
        Nv105T.p("a3d152_st_bypass", "Paused: Bit-perfect USB DAC is on", "Dijeda: Bit-perfect USB DAC sedang aktif",
                "En pause : le DAC USB bit-perfect est actif", "Szünetel: a bit-perfect USB DAC be van kapcsolva",
                "一時停止中：ビットパーフェクト USB DAC が有効", "已暫停：位元完美 USB DAC 已開啟");
        Nv105T.p("a3d152_st_system", "Paused: Android spatial audio is already on",
                "Dijeda: audio spasial Android sudah aktif",
                "En pause : l’audio spatial d’Android est déjà actif",
                "Szünetel: az Android térhatású hangja már be van kapcsolva",
                "一時停止中：Android の空間オーディオが有効です",
                "已暫停：Android 空間音訊已開啟");
        Nv105T.p("a3d152_st_style", "Paused: Sound style 3D is on", "Dijeda: Gaya suara 3D sedang dipakai",
                "En pause : le style sonore 3D est actif", "Szünetel: a 3D hangstílus be van kapcsolva",
                "一時停止中：サウンドスタイル「3D」が有効", "已暫停：正在使用聲音風格 3D");
        Nv105T.p("a3d152_st_nolib", "Not available on this device", "Tidak tersedia di perangkat ini",
                "Indisponible sur cet appareil", "Ezen az eszközön nem érhető el", "この端末では利用できません", "此裝置不支援");
        Nv105T.p("a3d152_st_format", "Paused: this sound isn’t stereo", "Dijeda: suara ini bukan stereo",
                "En pause : ce son n’est pas en stéréo", "Szünetel: ez a hang nem sztereó",
                "一時停止中：この音声はステレオではありません", "已暫停：此音訊不是立體聲");
        Nv105T.p("a3d152_st_fail", "Engine couldn’t start · normal sound continues", "Mesin gagal dimulai · suara normal tetap jalan",
                "Le moteur n’a pas pu démarrer · le son normal continue", "A motor nem indult el · a normál hang folytatódik",
                "エンジンを開始できません · 通常の音声で再生します", "引擎無法啟動 · 繼續播放一般音訊");
        Nv105T.p("a3d152_done", "Done", "Selesai", "OK", "Kész", "完了", "完成");
        seedDefaultEngine();   // 265: runs before load() can read K_ENGINE (class init precedes any load call)
    }

    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== settings (cached volatiles; audio thread only reads)
    private static volatile boolean loaded, on, bitExact, sysSpatial;
    private static volatile int engine = ENGINE_STEAM;   // 265: Amura default (load() overwrites with the stored choice)

    static SharedPreferences sp() { try { return NvCtx.prefs(); } catch (Throwable t) { return null; } }

    /** Loads the switch + engine once (called from the Tap's constructor on the main thread, and lazily from the API). */
    public static void load() {
        if (loaded) return;
        synchronized (Nv152A3d.class) {
            if (loaded) return;
            SharedPreferences p = sp();
            if (p != null) {
                // old 1.09 'Suara Spasial' (aq146_spatial) users start OFF too — nothing is migrated as ON (Nova: default off)
                on = Nv152A3dPure.initialOn(p.contains(K_ON), p.getBoolean(K_ON, false), false);
                engine = Nv152A3dPure.engine(p.getInt(K_ENGINE, ENGINE_RESONANCE));
                loaded = true;
                // 264: Amura library state + one-time download permission (never silent)
                if (on && engine == ENGINE_STEAM) { try { Nv264Amura.checkAsync(); } catch (Throwable ignored) {} }
            }
        }
    }

    /**
     * 265: one-time seed of the default engine. load() (other worker) reads
     * p.getInt(K_ENGINE, ENGINE_RESONANCE), so the Amura default is written here ONLY when
     * K_ENGINE was never set; a stored engine (incl. an explicit Resonance pick) is never
     * overwritten. Called from the static block (before any load()) and again from
     * on()/engine() in case prefs were unavailable at class-init time; after the first
     * successful seed the key exists and this is a no-op. The ON default needs no seed:
     * Nv152A3dPure.initialOn already returns true when K_ON is absent.
     */
    static void seedDefaultEngine() {
        try {
            SharedPreferences p = sp();
            if (p != null && !p.contains(K_ENGINE))
                p.edit().putInt(K_ENGINE, Nv152A3dPure.DEFAULT_ENGINE).apply();
        } catch (Throwable ignored) {}
    }

    public static boolean on() { seedDefaultEngine(); load(); return on; }
    public static int engine() { seedDefaultEngine(); load(); return engine; }

    // 264: Amura library state: -1 unknown, 0 not downloaded, 1 ready, 2 load failed.
    // Volatile only — the audio thread reads it, workers/UI update it.
    private static volatile int amuraState = -1;
    public static int amuraState() { return amuraState; }
    public static boolean amuraReady() { return amuraState == 1; }

    /** The engine that really renders right now: Amura only when its library
     *  is ready, otherwise Resonance. The saved choice is never rewritten. */
    public static int effectiveEngine() {
        return Nv264AmuraPure.effectiveEngine(engine, amuraState == 1);
    }

    /** Nv264Amura: download present + verified (or bundled) — Amura may run. */
    public static void noteAmuraReady() {
        if (amuraState != 1) { amuraState = 1; clearFail(); changed(); }
    }

    /** Nv264Amura: download deleted. A library already loaded in this process
     *  keeps working until restart (stillBundled covers the old-APK case). */
    public static void noteAmuraGone(boolean stillBundled) {
        if (steamVer > 0 || stillBundled) { noteAmuraReady(); return; }
        if (amuraState != 0) { amuraState = 0; changed(); }
    }

    static int engineFast() { return effectiveEngine(); }   // audio thread (loaded by the Tap's constructor)

    public static void setOn(boolean v) {
        load();
        on = v;
        clearFail();
        SharedPreferences p = sp();
        if (p != null) p.edit().putBoolean(K_ON, v).apply();
        refreshSystem();
        changed();
        if (v && engine == ENGINE_STEAM) { try { Nv264Amura.checkAsync(); } catch (Throwable ignored) {} }
    }

    public static void setEngine(int e) {
        load();
        engine = Nv152A3dPure.engine(e);
        clearFail();
        SharedPreferences p = sp();
        if (p != null) p.edit().putInt(K_ENGINE, engine).apply();
        changed();
        if (engine == ENGINE_STEAM) { try { Nv264Amura.checkAsync(); } catch (Throwable ignored) {} }
    }

    /** Worker aq: true while the current song plays Lossless bit-exact (Audio 3D then never touches the sound). */
    public static void setBitExact(boolean v) { bitExact = v; }
    public static boolean bitExact() { return bitExact; }

    /** True while the 3D engine is actually shaping the sound (wet path audible). */
    public static boolean activeNow() { return tapWet && SystemClock.uptimeMillis() - tapAt < 1500; }

    /** Short state for the Kualitas audio row subtitle (aq): "Off" / "Active · Resonance" / paused reason. */
    public static String summary() {
        int st = displayState();
        // 264: Amura chosen but its library is not here — say so, never fake Amura
        if (st == Nv152A3dPure.ST_ON || st == Nv152A3dPure.ST_IDLE) {
            String fb = amuraFallbackText();
            if (fb != null) return fb;
        }
        String eng = t(engine() == ENGINE_STEAM ? "a3d152_amu" : engine() == ENGINE_OPENAL ? "a3d152_oal" : "a3d152_res");
        switch (st) {
            case Nv152A3dPure.ST_OFF: return t("a3d152_st_off");
            case Nv152A3dPure.ST_ON: return t("a3d152_st_on") + " · " + eng;
            case Nv152A3dPure.ST_IDLE: return t("a3d152_st_ready") + " · " + eng;
            default: return stateText(st);
        }
    }

    static String stateText(int st) {
        switch (st) {
            case Nv152A3dPure.ST_OFF: return t("a3d152_st_off");
            case Nv152A3dPure.ST_ON: return t("a3d152_st_on");
            case Nv152A3dPure.ST_BITEXACT: return t("a3d152_st_bitexact");
            case Nv152A3dPure.ST_BYPASS: return t("a3d152_st_bypass");
            case Nv152A3dPure.ST_SYSTEM: return t("a3d152_st_system");
            case Nv152A3dPure.ST_NOLIB: return t("a3d152_st_nolib");
            case Nv152A3dPure.ST_FORMAT: return t("a3d152_st_format");
            case Nv152A3dPure.ST_STYLE3D: return t("a3d152_st_style");
            case Nv152A3dPure.ST_ENGINE_FAIL: return t("a3d152_st_fail");
            default: return t("a3d152_st_ready");
        }
    }

    /** 264: honest fallback line when Amura is chosen but not downloaded /
     *  downloading / failed to load; null when Amura really renders. */
    public static String amuraFallbackText() {
        if (engine() != ENGINE_STEAM || amuraState == 1) return null;
        try {
            if (Nv264Amura.downloading())
                return Nv105T.f("amu264_dl_status", Math.max(0, Nv264Amura.downloadPct()));
        } catch (Throwable ignored) {}
        return t(amuraState == 2 ? "amu264_fail_status" : "amu264_missing");
    }

    /** State for UI: the Tap's last state while audio is flowing, else the static rules. */
    static int displayState() {
        if (!on()) return Nv152A3dPure.ST_OFF;
        if (SystemClock.uptimeMillis() - tapAt < 1500) return tapState;
        int st = Nv152A3dPure.state(true, bitExact, bypassNow(), style3d(), sysSpatial, !Nv152A3dN.failed(), true, false);
        return st == Nv152A3dPure.ST_ON ? Nv152A3dPure.ST_IDLE : st;
    }

    /** Player "Sound style" = 3D (Nv119Fx.D3): that style already places the sound -> Audio 3D pauses (never both). */
    static boolean style3d() { try { return Nv119Fx.style() == Nv119Fx.D3; } catch (Throwable t) { return false; } }

    static boolean bypassNow() { try { return Nv148Bp.bypass(); } catch (Throwable t) { return false; } }

    // ================================================================== audio-thread helpers (Nv152A3dTap)
    static volatile boolean tapWet;
    static volatile int tapState;
    static volatile long tapAt;
    private static long sysAt;

    /** Cheap, allocation-free; called per buffer by the Tap. */
    static int state(int enc, int ch, int rate) {
        boolean o = on;
        if (o) {
            long now = SystemClock.uptimeMillis();
            if (now - sysAt > 3000) { sysAt = now; try { NvUtil.MAIN.post(SYS); } catch (Throwable ignored) {} }
        }
        boolean lib = o && Nv152A3dN.available();
        int e = effectiveEngine();   // 264: Amura missing -> Resonance renders, no engine-fail dry path
        boolean fail = o && failRate[e] == rate;
        return Nv152A3dPure.state(o, bitExact, o && bypassNow(), o && style3d(), sysSpatial, lib, Nv152A3dPure.formatOk(enc, ch, rate), fail);
    }

    static final Runnable SYS = new Runnable() { public void run() { sysSpatial = systemSpatial(); } };
    static void refreshSystem() { try { NvUtil.MAIN.post(SYS); } catch (Throwable ignored) {} }

    /** Android 12L+ Spatializer is on and can spatialize stereo music on the current output (same test as aq146). */
    static boolean systemSpatial() {
        if (Build.VERSION.SDK_INT < 32) return false;
        try {
            Context c = NvCtx.ctx();
            android.media.AudioManager am = (android.media.AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            android.media.Spatializer s = am.getSpatializer();
            if (s == null || s.getImmersiveAudioLevel() == android.media.Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE) return false;
            if (!s.isAvailable() || !s.isEnabled()) return false;
            android.media.AudioAttributes aa = new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build();
            android.media.AudioFormat f = new android.media.AudioFormat.Builder()
                    .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setSampleRate(48000)
                    .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_STEREO).build();
            return s.canBeSpatialized(aa, f);
        } catch (Throwable t) { return false; }
    }

    // ================================================================== native handles (created/destroyed on a worker thread)
    private static final int[] failRate = {0, 0, 0};
    static void clearFail() { failRate[0] = 0; failRate[1] = 0; failRate[2] = 0; }

    private static Handler worker;
    private static long ready; private static int readyRate, readyEng;   // guarded by Nv152A3d.class
    private static int reqRate = -1, reqEng = -1; private static boolean busy;

    private static synchronized Handler worker() {
        if (worker == null) {
            HandlerThread ht = new HandlerThread("nv152a3d");
            ht.start();
            worker = new Handler(ht.getLooper());
        }
        return worker;
    }

    /** Returns a ready handle for (rate, eng) and hands ownership to the caller, or 0 (creation requested in background). */
    static long take(final int rate, final int eng) {
        synchronized (Nv152A3d.class) {
            if (ready != 0 && readyRate == rate && readyEng == eng) { long h = ready; ready = 0; reqRate = -1; return h; }
            if (busy || (reqRate == rate && reqEng == eng) || failRate[eng] == rate) return 0;
            reqRate = rate; reqEng = eng; busy = true;
        }
        try {
            worker().post(new Runnable() { public void run() { create(rate, eng); } });
        } catch (Throwable t) { synchronized (Nv152A3d.class) { busy = false; reqRate = -1; } }
        return 0;
    }

    private static volatile int steamVer = -1;   // -1 unknown, 0 absent, >0 packed Steam Audio version

    /** True only if libphonon.so really loads AND this libnva3d contains the Steam engine. Never fake Amura.
     *  264: the downloaded per-ABI file (hash-verified, read-only) is System.load()ed first; the bundled
     *  library is only a fallback for builds up to 1.37. nSteamVersion() is called ONLY after a successful
     *  load: the native side dlopen()s "libphonon.so" once and latches failure for the process, so probing
     *  before the download exists would kill Amura until restart. Failure is not cached either — after the
     *  download finishes, the next attempt in this same process succeeds. Worker thread only. */
    public static boolean steamOk() {
        if (steamVer > 0) return true;
        synchronized (Nv152A3d.class) {
            if (steamVer > 0) return true;
            boolean loadedLib = false, haveLib = false;
            try {
                Context c = NvCtx.ctx();
                java.io.File f = c == null ? null : Nv264Amura.verifiedLib(c);
                if (f != null) {
                    haveLib = true;
                    f.setReadOnly();   // Android 14+: dynamically loaded code must not be writable
                    System.load(f.getAbsolutePath());
                    loadedLib = true;
                } else {
                    try { System.loadLibrary("phonon"); loadedLib = true; haveLib = true; }
                    catch (Throwable ignored) {}   // not bundled any more: Amura simply not downloaded yet
                }
                if (loadedLib && Nv152A3dN.available()) {
                    int v = Nv152A3dN.nSteamVersion();
                    if (v > 0) { steamVer = v; amuraState = 1; return true; }
                }
            } catch (Throwable t) { Log.w(TAG, "steam unavailable", t); }
            amuraState = haveLib ? 2 : 0;   // present but unloadable vs not downloaded yet
            changed();
            return false;
        }
    }

    /** 264: libphonon.so already loaded in this process (deleting the download then applies at restart). */
    public static boolean amuraLoaded() { return steamVer > 0; }

    /** Custom HRTF: <externalFiles>/amura/hrtf.sofa or <files>/amura/hrtf.sofa if the user placed one there. */
    static void pushSofaPath() {
        String path = null;
        try {
            Context c = NvCtx.ctx();
            java.io.File[] dirs = {c.getExternalFilesDir(null), c.getFilesDir()};
            for (java.io.File d : dirs) {
                if (d == null) continue;
                java.io.File f = new java.io.File(new java.io.File(d, "amura"), "hrtf.sofa");
                if (f.isFile() && f.length() > 0) { path = f.getAbsolutePath(); break; }
            }
        } catch (Throwable ignored) {}
        try { Nv152A3dN.nSetSofaPath(path); } catch (Throwable ignored) {}
    }

    static void create(int rate, int eng) {
        long h = 0;
        try {
            if (eng == ENGINE_STEAM) {
                if (!steamOk()) { synchronized (Nv152A3d.class) { busy = false; failRate[eng] = rate; reqRate = -1; } return; }
                pushSofaPath();
            }
            if (Nv152A3dN.available()) h = Nv152A3dN.nCreate(rate, eng);
        } catch (Throwable t) { Log.w(TAG, "create", t); }
        long stale = 0;
        synchronized (Nv152A3d.class) {
            busy = false;
            if (h == 0) { failRate[eng] = rate; reqRate = -1; Log.w(TAG, "engine " + eng + " failed at " + rate + " Hz"); return; }
            stale = ready;
            ready = h; readyRate = rate; readyEng = eng;
        }
        if (stale != 0) destroyNow(stale);
        Log.i(TAG, "engine " + eng + " ready at " + rate + " Hz");
    }

    /** The Tap gives up a handle (never used again by it). */
    static void release(final long h) {
        if (h == 0) return;
        try { worker().post(new Runnable() { public void run() { destroyNow(h); } }); } catch (Throwable t) { destroyNow(h); }
    }
    static void destroyNow(long h) { try { Nv152A3dN.nDestroy(h); } catch (Throwable ignored) {} }

    // ================================================================== bottom sheet "Dol by Amura"
    static final int TXT = 0xFFEAF6FF, MUTED = 0xFF9DC2E8, ICE = 0xFF7FE3FF, CYAN = 0xFF5FD4FF;
    private static final java.util.ArrayList<Runnable> listeners = new java.util.ArrayList<Runnable>();
    static void changed() {
        try {
            NvUtil.MAIN.post(new Runnable() { public void run() {
                for (Runnable r : new java.util.ArrayList<Runnable>(listeners)) { try { r.run(); } catch (Throwable ignored) {} }
            } });
        } catch (Throwable ignored) {}
    }
    /** aq can register a refresh for its row (called on the main thread after any change). */
    public static void addListener(Runnable r) { if (r != null && !listeners.contains(r)) listeners.add(r); }
    public static void removeListener(Runnable r) { listeners.remove(r); }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView text(Context c, String s, float sp, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s); v.setTextSize(sp); v.setTextColor(col);
        v.setIncludeFontPadding(true);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return v;
    }

    /** Opens the "Dol by Amura" sheet: Audio 3D switch, engine choice, headphones note, live state. Main thread. */
    public static void openSheet(final Activity a) {
        if (a == null || a.isFinishing()) return;
        try { sheet(a); } catch (Throwable t) { Log.w(TAG, "sheet", t); }
    }

    static void sheet(final Activity a) {
        load();
        refreshSystem();
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final ScrollView sc = new ScrollView(a);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(a, 20);
        root.setPadding(pad, dp(a, 10), pad, dp(a, 18));
        GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF15306A, 0xFF0A1F4D});
        float r = dp(a, 24);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        bg.setStroke(Math.max(1, dp(a, 1)), 0x4080B8FF);
        root.setBackground(bg);
        sc.addView(root, new FrameLayout.LayoutParams(-1, -2));

        View handle = new View(a);
        GradientDrawable hb = new Nv225Gd(); hb.setColor(0x6678AAE6); hb.setCornerRadius(dp(a, 3));
        handle.setBackground(hb);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 5));
        hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 14);
        root.addView(handle, hl);

        // header: icon + "Dol by Amura" (never translated)
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Icon ic = new Icon(a);
        head.addView(ic, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        TextView title = text(a, t("a3d152_name"), 22, TXT, true);
        title.setShadowLayer(dp(a, 8), 0, 0, 0x997FE3FF);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 12);
        head.addView(title, tl);
        root.addView(head, new LinearLayout.LayoutParams(-1, -2));

        // card 1: Audio 3D switch + live state
        LinearLayout card = card(a);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(a, 16), dp(a, 14), dp(a, 14), dp(a, 14));
        row.setMinimumHeight(dp(a, 68));
        ripple(row);
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(text(a, t("a3d152_title"), 17, TXT, true));
        TextView sub = text(a, t("a3d152_sub"), 13, MUTED, false);
        tx.addView(sub);
        final TextView state = text(a, "", 12.5f, ICE, false);
        state.setPadding(0, dp(a, 4), 0, 0);
        tx.addView(state);
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        final Sw sw = new Sw(a);
        LinearLayout.LayoutParams swl = new LinearLayout.LayoutParams(dp(a, 52), dp(a, 32)); swl.leftMargin = dp(a, 10);
        row.addView(sw, swl);
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = dp(a, 16);
        root.addView(card, cl);

        // card 2: engine choice
        TextView eh = text(a, t("a3d152_engine").toUpperCase(java.util.Locale.ROOT), 12, ICE, true);
        eh.setLetterSpacing(0.08f);
        eh.setPadding(dp(a, 4), dp(a, 18), dp(a, 4), dp(a, 8));
        root.addView(eh);
        final LinearLayout card2 = card(a);
        final Choice[] ch = new Choice[3];
        for (int i = 0; i < 3; i++) {
            if (i > 0) {
                View div = new View(a);
                div.setBackgroundColor(0x3378AAE6);
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 0.7f)));
                dl.leftMargin = dp(a, 16);
                card2.addView(div, dl);
            }
            ch[i] = choice(a, i);
            card2.addView(ch[i].v, new LinearLayout.LayoutParams(-1, -2));
        }
        root.addView(card2, new LinearLayout.LayoutParams(-1, -2));
        TextView cmp = text(a, t("a3d152_cmp"), 12.5f, MUTED, false);
        cmp.setPadding(dp(a, 4), dp(a, 8), dp(a, 4), 0);
        root.addView(cmp);
        // 264: Amura chosen but not downloaded — honest status, tap opens Alat AI
        final TextView amuNote = text(a, "", 12.5f, ICE, false);
        amuNote.setPadding(dp(a, 4), dp(a, 8), dp(a, 4), 0);
        amuNote.setVisibility(View.GONE);
        amuNote.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { Nv262AiTools.openFrom(a, null); } catch (Throwable ignored) {}
        } });
        root.addView(amuNote);

        // headphones note
        LinearLayout note = new LinearLayout(a);
        note.setOrientation(LinearLayout.HORIZONTAL);
        note.setGravity(Gravity.CENTER_VERTICAL);
        note.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
        GradientDrawable nb = new Nv225Gd(); nb.setColor(0x2E5FD4FF); nb.setCornerRadius(dp(a, 14));
        note.setBackground(nb);
        note.addView(new Phones(a), new LinearLayout.LayoutParams(dp(a, 22), dp(a, 22)));
        TextView nt = text(a, t("a3d152_hp"), 14, TXT, false);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f); nl.leftMargin = dp(a, 10);
        note.addView(nt, nl);
        LinearLayout.LayoutParams nll = new LinearLayout.LayoutParams(-1, -2); nll.topMargin = dp(a, 16);
        root.addView(note, nll);

        TextView done = text(a, t("a3d152_done"), 15, 0xFF0A1F4D, true);
        done.setGravity(Gravity.CENTER);
        GradientDrawable db = new Nv225Gd(); db.setColor(CYAN); db.setCornerRadius(dp(a, 22));
        done.setBackground(db);
        done.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
        LinearLayout.LayoutParams dl2 = new LinearLayout.LayoutParams(-1, dp(a, 46)); dl2.topMargin = dp(a, 18);
        root.addView(done, dl2);

        final Runnable refresh = new Runnable() { public void run() {
            boolean o = on();
            sw.set(o);
            state.setText(o ? summary() : t("a3d152_st_off"));
            int e = engine();
            for (int i = 0; i < 3; i++) ch[i].set(i == e);
            card2.setAlpha(o ? 1f : 0.6f);
            String fb = amuraFallbackText();
            amuNote.setText(fb == null ? "" : fb);
            amuNote.setVisibility(fb == null ? View.GONE : View.VISIBLE);
        } };
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setOn(!on()); refresh.run(); } });
        for (int i = 0; i < 3; i++) {
            final int e = i;
            ch[i].v.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                setEngine(e); refresh.run();
                // 264: tapping Amura without its library asks download permission (never silent)
                if (e == ENGINE_STEAM) { try { Nv264Amura.maybeAsk(true); } catch (Throwable ignored) {} }
            } });
        }
        refresh.run();
        final Runnable tick = new Runnable() { public void run() {
            if (!d.isShowing()) return;
            refresh.run();
            NvUtil.MAIN.postDelayed(this, 600);
        } };
        addListener(refresh);
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface x) { removeListener(refresh); NvUtil.MAIN.removeCallbacks(tick); }
        });
        d.setContentView(sc);
        d.setCanceledOnTouchOutside(true);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.55f);
            try { w.setWindowAnimations(android.R.style.Animation_InputMethod); } catch (Throwable ignored) {}
        }
        d.show();
        NvUtil.MAIN.postDelayed(tick, 600);
        // 264: one-time Amura download permission if it is due (never silent)
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            try { Nv264Amura.maybeAsk(false); } catch (Throwable ignored) {}
        } }, 400);
    }

    static LinearLayout card(Context a) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF1A3A7E, 0xFF12306A});
        bg.setCornerRadius(dp(a, 16));
        bg.setStroke(Math.max(1, dp(a, 1)), 0x4080B8FF);
        card.setBackground(bg);
        card.setClipToOutline(true);
        return card;
    }

    static void ripple(View v) {
        try { v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x335FD4FF), null, new ColorDrawable(0xFFFFFFFF))); }
        catch (Throwable ignored) {}
        v.setClickable(true);
    }

    static final class Choice {
        View v; Radio rb;
        void set(boolean s) { rb.set(s); }
    }

    static Choice choice(Context a, int e) {
        Choice c = new Choice();
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(a, 16), dp(a, 12), dp(a, 14), dp(a, 12));
        v.setMinimumHeight(dp(a, 60));
        ripple(v);
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(text(a, t(e == ENGINE_STEAM ? "a3d152_amu" : e == ENGINE_OPENAL ? "a3d152_oal" : "a3d152_res"), 15.5f, TXT, true));
        TextView s = text(a, t(e == ENGINE_STEAM ? "a3d152_amu_d" : e == ENGINE_OPENAL ? "a3d152_oal_d" : "a3d152_res_d"), 12.5f, MUTED, false);
        s.setMaxLines(e == ENGINE_STEAM ? 4 : 2);
        tx.addView(s);
        v.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        c.rb = new Radio(a);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(dp(a, 24), dp(a, 24)); rl.leftMargin = dp(a, 10);
        v.addView(c.rb, rl);
        c.v = v;
        return c;
    }

    /** Pill switch in NvSound colours (cyan when on). */
    static final class Sw extends View {
        boolean on;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rc = new RectF();
        Sw(Context c) { super(c); }
        void set(boolean v) { if (on != v) { on = v; invalidate(); } }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), pad = h * 0.08f;
            rc.set(pad, pad, w - pad, h - pad);
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? CYAN : 0x5578AAE6);
            c.drawRoundRect(rc, rc.height() / 2, rc.height() / 2, p);
            float kr = rc.height() / 2 - h * 0.09f;
            float cx = on ? rc.right - rc.height() / 2 : rc.left + rc.height() / 2;
            p.setColor(on ? 0xFFFFFFFF : 0xFFCFE3F7);
            c.drawCircle(cx, h / 2, kr, p);
        }
    }

    static final class Radio extends View {
        boolean sel;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Radio(Context c) { super(c); }
        void set(boolean v) { if (sel != v) { sel = v; invalidate(); } }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f - h * 0.08f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(h * 0.09f);
            p.setColor(sel ? CYAN : 0x9978AAE6);
            c.drawCircle(w / 2, h / 2, r, p);
            if (sel) { p.setStyle(Paint.Style.FILL); c.drawCircle(w / 2, h / 2, r * 0.52f, p); }
        }
    }

    /** Own mark: head dot with two orbit rings (one tilted = height). No third-party logo. */
    static final class Icon extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rc = new RectF();
        Icon(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2, cy = h / 2;
            p.setStyle(Paint.Style.FILL); p.setColor(0x2E5FD4FF);
            rc.set(0, 0, w, h); c.drawRoundRect(rc, w * 0.28f, w * 0.28f, p);
            p.setColor(ICE); c.drawCircle(cx, cy, w * 0.09f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w * 0.05f);
            rc.set(w * 0.16f, h * 0.38f, w * 0.84f, h * 0.62f); c.drawOval(rc, p);
            c.save(); c.rotate(-58, cx, cy);
            p.setColor(CYAN); rc.set(w * 0.22f, h * 0.40f, w * 0.78f, h * 0.60f); c.drawOval(rc, p);
            c.restore();
        }
    }

    /** Small headphones glyph. */
    static final class Phones extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rc = new RectF();
        Phones(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setColor(ICE); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w * 0.1f); p.setStrokeCap(Paint.Cap.ROUND);
            rc.set(w * 0.14f, h * 0.12f, w * 0.86f, h * 0.84f); c.drawArc(rc, 180, 180, false, p);
            p.setStyle(Paint.Style.FILL);
            rc.set(w * 0.06f, h * 0.52f, w * 0.32f, h * 0.92f); c.drawRoundRect(rc, w * 0.08f, w * 0.08f, p);
            rc.set(w * 0.68f, h * 0.52f, w * 0.94f, h * 0.92f); c.drawRoundRect(rc, w * 0.08f, w * 0.08f, p);
        }
    }
}
