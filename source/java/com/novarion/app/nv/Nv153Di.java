package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;

/**
 * NovarioN 1.23 r2 (worker di) — Android side of the Dynamic Island fixes:
 *  task 4  (a) init also from MusicService.onCreate (patch153_di.py): after the process was restarted for playback only
 *              (no MainActivity, e.g. HiOS cleaned it, media button / notification resume) the island used to never start;
 *          (b) fullscreen probe: a 1 x 1 px invisible, untouchable overlay in the middle of the screen reads the status
 *              bar visibility; the island windows themselves sit in / near the status-bar + camera area where some
 *              system UIs report the status bar as hidden for them -> the floating pill vanished on the home screen;
 *          (c) last background decision kept for the settings page ("Terakhir di luar NovarioN: ...").
 *  task 5  "Mengambang" position from a finger drag (fractions of the screen, prefs di153_fx / di153_fy).
 *  task 20 one-time migration (pref di153_mig1): preset Dinamis + position Menempel di atas, for everybody.
 */
public final class Nv153Di {
    private Nv153Di() {}

    static final String TAG = "NovarioN";

    static {
        p("di153_pos_d",
                "Floating: drag the island with your finger anywhere (left / right, up / down); it snaps to the camera, the centre or an edge when close and stays there. The sliders below fine-tune it. Stick to top: a panel hanging from the top edge of the screen. Stick to side: a small card on the screen edge \u2014 drag it up or down, or across to the other side.",
                "Mengambang: seret pulau dengan jari ke mana saja (kiri / kanan, atas / bawah); otomatis menempel ke kamera, ke tengah, atau ke tepi bila dekat, dan posisinya diingat. Slider di bawah untuk penyesuaian halus. Menempel di atas: panel yang menggantung dari tepi atas layar. Menempel di samping: kartu kecil di tepi layar \u2014 seret ke atas/bawah, atau ke sisi lain.",
                "Flottante : faites glisser l'\u00eele du doigt o\u00f9 vous voulez (gauche / droite, haut / bas) ; elle s'aimante \u00e0 la cam\u00e9ra, au centre ou \u00e0 un bord quand elle en est proche et reste l\u00e0. Les curseurs ci-dessous l'ajustent finement. Coll\u00e9e en haut : un panneau suspendu au bord sup\u00e9rieur de l'\u00e9cran. Coll\u00e9e sur le c\u00f4t\u00e9 : une petite carte au bord de l'\u00e9cran \u2014 faites-la glisser vers le haut ou le bas, ou de l'autre c\u00f4t\u00e9.",
                "Lebeg\u0151: h\u00fazd az ujjaddal b\u00e1rhov\u00e1 (balra / jobbra, fel / le); k\u00f6zel a kamer\u00e1hoz, a k\u00f6z\u00e9phez vagy egy sz\u00e9lhez odatapad, \u00e9s ott marad. Az al\u00e1bbi cs\u00faszk\u00e1kkal finoman \u00e1ll\u00edthatod. Fent r\u00f6gz\u00edtve: a k\u00e9perny\u0151 fels\u0151 sz\u00e9l\u00e9r\u0151l lel\u00f3g\u00f3 panel. Oldalt r\u00f6gz\u00edtve: kis k\u00e1rtya a k\u00e9perny\u0151 sz\u00e9l\u00e9n \u2014 h\u00fazd fel vagy le, vagy \u00e1t a m\u00e1sik oldalra.",
                "\u30d5\u30ed\u30fc\u30c6\u30a3\u30f3\u30b0\uff1a\u6307\u3067\u597d\u304d\u306a\u5834\u6240\u3078\u30c9\u30e9\u30c3\u30b0\uff08\u5de6\u53f3\u30fb\u4e0a\u4e0b\uff09\u3002\u30ab\u30e1\u30e9\u30fb\u4e2d\u592e\u30fb\u7aef\u306b\u8fd1\u3065\u304f\u3068\u5438\u7740\u3057\u3001\u4f4d\u7f6e\u304c\u4fdd\u5b58\u3055\u308c\u307e\u3059\u3002\u4e0b\u306e\u30b9\u30e9\u30a4\u30c0\u30fc\u3067\u5fae\u8abf\u6574\u3002\u4e0a\u306b\u56fa\u5b9a\uff1a\u753b\u9762\u4e0a\u7aef\u304b\u3089\u5782\u308c\u4e0b\u304c\u308b\u30d1\u30cd\u30eb\u3002\u6a2a\u306b\u56fa\u5b9a\uff1a\u753b\u9762\u306e\u7aef\u306e\u5c0f\u3055\u306a\u30ab\u30fc\u30c9 \u2014 \u4e0a\u4e0b\u3001\u307e\u305f\u306f\u53cd\u5bfe\u5074\u3078\u30c9\u30e9\u30c3\u30b0\u3002",
                "\u6d6e\u52d5\uff1a\u7528\u624b\u6307\u628a\u5cf6\u62d6\u5230\u4efb\u4f55\u5730\u65b9\uff08\u5de6\u53f3\u3001\u4e0a\u4e0b\uff09\uff1b\u9760\u8fd1\u93e1\u982d\u3001\u4e2d\u592e\u6216\u908a\u7de3\u6642\u6703\u81ea\u52d5\u8cbc\u9f4a\u4e26\u8a18\u4f4f\u4f4d\u7f6e\u3002\u4e0b\u65b9\u6ed1\u687f\u53ef\u5fae\u8abf\u3002\u56fa\u5b9a\u5728\u4e0a\u65b9\uff1a\u5f9e\u87a2\u5e55\u9802\u7aef\u5782\u4e0b\u7684\u9762\u677f\u3002\u56fa\u5b9a\u5728\u5074\u908a\uff1a\u87a2\u5e55\u908a\u7de3\u7684\u5c0f\u5361\u7247 \u2014 \u53ef\u4e0a\u4e0b\u62d6\u66f3\u6216\u62d6\u5230\u53e6\u4e00\u5074\u3002");
        p("di153_reset", "Reset to default (Dynamic \u00b7 Stick to top \u00b7 225 \u00d7 45 dp)", "Kembalikan ke bawaan (Dinamis \u00b7 Menempel di atas \u00b7 225 \u00d7 45 dp)",
                "R\u00e9tablir par d\u00e9faut (Dynamique \u00b7 Coll\u00e9e en haut \u00b7 225 \u00d7 45 dp)", "Alap\u00e9rtelmez\u00e9s (Dinamikus \u00b7 Fent r\u00f6gz\u00edtve \u00b7 225 \u00d7 45 dp)",
                "\u30c7\u30d5\u30a9\u30eb\u30c8\u306b\u623b\u3059\uff08\u30c0\u30a4\u30ca\u30df\u30c3\u30af\u30fb\u4e0a\u306b\u56fa\u5b9a\u30fb225 \u00d7 45 dp\uff09", "\u6062\u5fa9\u9810\u8a2d\uff08\u52d5\u614b\u30fb\u56fa\u5b9a\u5728\u4e0a\u65b9\u30fb225 \u00d7 45 dp\uff09");
        p("di153_reset_ok", "Back to default: Dynamic, Stick to top, 225 \u00d7 45 dp", "Kembali ke bawaan: Dinamis, Menempel di atas, 225 \u00d7 45 dp",
                "Valeurs par d\u00e9faut : Dynamique, Coll\u00e9e en haut, 225 \u00d7 45 dp", "Alap\u00e9rtelmez\u00e9s: Dinamikus, Fent r\u00f6gz\u00edtve, 225 \u00d7 45 dp",
                "\u30c7\u30d5\u30a9\u30eb\u30c8\u306b\u623b\u3057\u307e\u3057\u305f\uff1a\u30c0\u30a4\u30ca\u30df\u30c3\u30af\u3001\u4e0a\u306b\u56fa\u5b9a\u3001225 \u00d7 45 dp", "\u5df2\u6062\u5fa9\u9810\u8a2d\uff1a\u52d5\u614b\u3001\u56fa\u5b9a\u5728\u4e0a\u65b9\u3001225 \u00d7 45 dp");
        // task 4 diagnosis line on the page (last decision while NovarioN was NOT in front)
        p("di153_last", "Last time outside NovarioN (%1$s): %2$s", "Terakhir di luar NovarioN (%1$s): %2$s", "Derni\u00e8re fois hors de NovarioN (%1$s) : %2$s",
                "Utolj\u00e1ra a NovarioN-on k\u00edv\u00fcl (%1$s): %2$s", "\u524d\u56de NovarioN \u306e\u5916\uff08%1$s\uff09\uff1a%2$s", "\u4e0a\u6b21\u5728 NovarioN \u4e4b\u5916\uff08%1$s\uff09\uff1a%2$s");
        p("di153_w1", "island shown", "pulau tampil", "\u00eele affich\u00e9e", "a sziget l\u00e1tszott", "\u30a2\u30a4\u30e9\u30f3\u30c9\u8868\u793a", "\u5cf6\u5df2\u986f\u793a");
        p("di153_w2", "hidden: another app was fullscreen (status bar hidden)", "disembunyikan: aplikasi lain layar penuh (bilah status tersembunyi)",
                "masqu\u00e9e : une autre app \u00e9tait en plein \u00e9cran (barre d'\u00e9tat masqu\u00e9e)", "rejtve: m\u00e1s alkalmaz\u00e1s teljes k\u00e9perny\u0151s volt (\u00e1llapotsor rejtve)",
                "\u975e\u8868\u793a\uff1a\u4ed6\u306e\u30a2\u30d7\u30ea\u304c\u5168\u753b\u9762\uff08\u30b9\u30c6\u30fc\u30bf\u30b9\u30d0\u30fc\u975e\u8868\u793a\uff09", "\u5df2\u96b1\u85cf\uff1a\u5176\u4ed6\u61c9\u7528\u7a0b\u5f0f\u5168\u87a2\u5e55\uff08\u72c0\u614b\u5217\u96b1\u85cf\uff09");
        p("di153_w3", "hidden: landscape", "disembunyikan: mode lanskap", "masqu\u00e9e : paysage", "rejtve: fekv\u0151 m\u00f3d", "\u975e\u8868\u793a\uff1a\u6a2a\u5411\u304d", "\u5df2\u96b1\u85cf\uff1a\u6a6b\u5411");
        p("di153_w4", "hidden: the player was not found (playback stopped?)", "disembunyikan: pemutar tidak ditemukan (pemutaran berhenti?)",
                "masqu\u00e9e : lecteur introuvable (lecture arr\u00eat\u00e9e ?)", "rejtve: a lej\u00e1tsz\u00f3 nem tal\u00e1lhat\u00f3 (le\u00e1llt a lej\u00e1tsz\u00e1s?)",
                "\u975e\u8868\u793a\uff1a\u30d7\u30ec\u30fc\u30e4\u30fc\u304c\u898b\u3064\u304b\u308a\u307e\u305b\u3093\uff08\u518d\u751f\u505c\u6b62\uff1f\uff09", "\u5df2\u96b1\u85cf\uff1a\u627e\u4e0d\u5230\u64ad\u653e\u5668\uff08\u64ad\u653e\u5df2\u505c\u6b62\uff1f\uff09");
        p("di153_w5", "hidden: paused for more than 30 s", "disembunyikan: dijeda lebih dari 30 detik", "masqu\u00e9e : en pause depuis plus de 30 s",
                "rejtve: 30 mp-n\u00e9l tov\u00e1bb sz\u00fcneteltetve", "\u975e\u8868\u793a\uff1a30 \u79d2\u4ee5\u4e0a\u4e00\u6642\u505c\u6b62", "\u5df2\u96b1\u85cf\uff1a\u66ab\u505c\u8d85\u904e 30 \u79d2");
        p("di153_w6", "hidden by you until the next song", "kamu sembunyikan sampai lagu berikutnya", "masqu\u00e9e par vous jusqu'au titre suivant",
                "te rejtetted el a k\u00f6vetkez\u0151 dalig", "\u6b21\u306e\u66f2\u307e\u3067\u975e\u8868\u793a\u306b\u3057\u307e\u3057\u305f", "\u4f60\u5df2\u96b1\u85cf\u81f3\u4e0b\u4e00\u9996");
        p("di153_w7", "hidden: AI / lyrics panel open", "disembunyikan: panel AI / lirik terbuka", "masqu\u00e9e : panneau IA / paroles ouvert",
                "rejtve: AI / dalsz\u00f6veg panel nyitva", "\u975e\u8868\u793a\uff1aAI\uff0f\u6b4c\u8a5e\u30d1\u30cd\u30eb\u8868\u793a\u4e2d", "\u5df2\u96b1\u85cf\uff1aAI\uff0f\u6b4c\u8a5e\u9762\u677f\u958b\u555f\u4e2d");
        p("di153_w9", "error while drawing the island", "galat saat menampilkan pulau", "erreur d'affichage de l'\u00eele", "hiba a sziget megjelen\u00edt\u00e9sekor",
                "\u30a2\u30a4\u30e9\u30f3\u30c9\u306e\u8868\u793a\u30a8\u30e9\u30fc", "\u986f\u793a\u5cf6\u6642\u767c\u751f\u932f\u8aa4");
        p("di153_w10", "no permission \u201cDisplay over other apps\u201d", "tidak ada izin \u201cTampil di atas aplikasi lain\u201d", "pas d'autorisation \u00ab Superposition \u00bb",
                "nincs \u201eMegjelen\u00edt\u00e9s m\u00e1s alkalmaz\u00e1sok felett\u201d enged\u00e9ly", "\u300c\u4ed6\u306e\u30a2\u30d7\u30ea\u306e\u4e0a\u306b\u91cd\u306d\u3066\u8868\u793a\u300d\u306e\u6a29\u9650\u306a\u3057", "\u6c92\u6709\u300c\u5728\u5176\u4ed6\u61c9\u7528\u7a0b\u5f0f\u4e0a\u5c64\u986f\u793a\u300d\u6b0a\u9650");
    }

    static void p(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }
    static SharedPreferences sp() { return NvCtx.prefs(); }
    /** Strings of this file (the class is loaded -> its static block registered them). */
    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== task 20 migration
    static volatile boolean migChecked;

    static void migrate() {
        if (migChecked) return;
        try {
            SharedPreferences p = sp();
            if (p == null) return;
            migChecked = true;
            if (!Nv153DiPure.needsMig(p.getBoolean(Nv153DiPure.K_MIG, false))) return;
            p.edit().putString(Nv145Di.K_PRESET, Nv153DiPure.DEF_PRESET).putInt(Nv148DiGeo.K_POS, Nv153DiPure.DEF_POS)
                    .putBoolean(Nv153DiPure.K_MIG, true).apply();
            Log.i(TAG, "153 di: defaults Dinamis + Menempel di atas applied once");
        } catch (Throwable t) { migChecked = false; Log.w(TAG, "153 di mig", t); }
    }

    /** Reset button: size 225 x 45, preset Dinamis, position Menempel di atas, floating drag position forgotten. */
    static void resetDefaults() {
        try {
            sp().edit().putInt(Nv148DiGeo.K_W, Nv148DiGeo.W_DEF).putInt(Nv148DiGeo.K_H, Nv148DiGeo.H_DEF)
                    .putString(Nv145Di.K_PRESET, Nv153DiPure.DEF_PRESET).putInt(Nv148DiGeo.K_POS, Nv153DiPure.DEF_POS)
                    .remove(Nv153DiPure.K_FX).remove(Nv153DiPure.K_FY).putInt(Nv137Di.K_X, 0).putInt(Nv137Di.K_Y, 0).apply();
        } catch (Throwable t) { Log.w(TAG, "153 di reset", t); }
    }

    // ================================================================== task 4 (a) start with the playback service
    /** patch153_di.py: MusicService.onCreate (after super.onCreate). Main thread. */
    public static void onService(Context c) {
        try {
            if (c == null) return;
            Nv137Di.init(c);
            Nv137Di.kick(1500);
        } catch (Throwable t) { Log.w(TAG, "153 di service", t); }
    }

    // ================================================================== task 4 (b) fullscreen probe window
    static View probe;

    static boolean probeOn() { return probe != null && probe.isAttachedToWindow(); }

    static void probeAttach(Context c, WindowManager w) {
        if (probe != null || c == null || w == null || Build.VERSION.SDK_INT < 30) return;
        try {
            View v = new View(c);
            v.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                public WindowInsets onApplyWindowInsets(View vv, WindowInsets in) {
                    try { Nv137Di.setSbHidden(!in.isVisible(WindowInsets.Type.statusBars())); } catch (Throwable ignored) {}
                    return in;
                }
            });
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(1, 1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.CENTER_VERTICAL | Gravity.LEFT;   // far from the status bar / camera
            lp.alpha = 0f;                                          // Android 12+: touches always pass through
            lp.setTitle("NovarioN Dynamic Island probe");
            try { lp.setFitInsetsTypes(0); } catch (Throwable ignored) {}
            w.addView(v, lp);
            probe = v;
        } catch (Throwable t) { probe = null; Log.w(TAG, "153 di probe", t); }
    }

    static void probeDetach(WindowManager w) {
        View v = probe;
        probe = null;
        if (v == null || w == null) return;
        try { w.removeViewImmediate(v); } catch (Throwable ignored) {}
    }

    // ================================================================== task 4 (c) last background decision
    static volatile int lastWhy;
    static volatile long lastAt;

    static void why(int w) {
        if (w == lastWhy && SystemClock.uptimeMillis() - lastAtUp < 5000) return;
        lastWhy = w; lastAt = System.currentTimeMillis(); lastAtUp = SystemClock.uptimeMillis();
    }
    static volatile long lastAtUp;

    /** Line for the settings page, null when nothing was recorded since the app started. */
    static String lastText() {
        int w = lastWhy;
        if (w == Nv153DiPure.WHY_NONE || lastAt == 0) return null;
        String k = "di153_w" + w;
        String s = Nv105T.t(k);
        if (s == null || s.equals(k)) return null;
        String tm = new java.text.SimpleDateFormat("HH.mm", java.util.Locale.ROOT).format(new java.util.Date(lastAt));
        return Nv105T.f("di153_last", tm, s);
    }

    // ================================================================== task 5 floating position
    static float fx() { try { return sp().getFloat(Nv153DiPure.K_FX, -1f); } catch (Throwable e) { return -1f; } }
    static float fy() { try { return sp().getFloat(Nv153DiPure.K_FY, -1f); } catch (Throwable e) { return -1f; } }
    /** Saves the dragged position and zeroes the fine-tune sliders (the drag already includes them). */
    static void saveFloat(float fx, float fy) {
        try { sp().edit().putFloat(Nv153DiPure.K_FX, fx).putFloat(Nv153DiPure.K_FY, fy).putInt(Nv137Di.K_X, 0).putInt(Nv137Di.K_Y, 0).apply(); } catch (Throwable ignored) {}
    }
}
