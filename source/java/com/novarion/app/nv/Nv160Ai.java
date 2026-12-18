package com.novarion.app.nv;

import android.app.Activity;
import android.graphics.Rect;
import android.os.Build;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ScrollView;


public final class Nv160Ai {
    private Nv160Ai() {}

    static final String TAG = "Nv160Ai";

    static {
        try {
            Nv105T.p("ai160_chip_style", "≈ Sound Style", "≈ Gaya Suara", "≈ Style sonore",
                    "≈ Hangstílus", "≈ サウンドスタイル", "≈ 音效風格");
            Nv105T.p("ai160_chip_ambient", "Ambient Mode", "Mode Ambient", "Mode ambiance",
                    "Ambient mód", "アンビエントモード", "氛圍模式");
            Nv105T.p("ai160_chip_ytfav", "YouTube Favorites", "Favorit YouTube", "Favoris YouTube",
                    "YouTube-kedvencek", "YouTube お気に入り", "YouTube 最愛");
            Nv105T.p("ai160_chip_ythist", "Watch history", "Riwayat tontonan", "Historique de visionnage",
                    "Megtekintési előzmények", "視聴履歴", "觀看記錄");
            Nv105T.p("ai160_style_on", "✦ Sound style: %1$s", "✦ Gaya suara: %1$s",
                    "✦ Style sonore : %1$s", "✦ Hangstílus: %1$s",
                    "✦ サウンドスタイル:%1$s", "✦ 音效風格:%1$s");
            Nv105T.p("ai160_ambient_on", "✦ Ambient Mode on (tap anywhere to exit)",
                    "✦ Mode Ambient menyala (ketuk di mana saja untuk keluar)",
                    "✦ Mode ambiance activé (touchez pour sortir)",
                    "✦ Ambient mód be (koppints a kilépéshez)",
                    "✦ アンビエントモード オン(タップで終了)",
                    "✦ 氛圍模式開啟(點任意處離開)");
            Nv105T.p("ai160_ambient_app", "✦ Ambient Mode opens inside NovarioN (nothing is playing / you're in another app)",
                    "✦ Mode Ambient dibuka di dalam NovarioN (belum ada lagu diputar / kamu di aplikasi lain)",
                    "✦ Le mode ambiance s'ouvre dans NovarioN (rien ne joue / autre appli)",
                    "✦ Az Ambient mód a NovarioN-ban nyílik meg (nem szól zene / másik appban vagy)",
                    "✦ アンビエントモードは NovarioN 内で開きます(再生中なし/別アプリ)",
                    "✦ 氛圍模式在 NovarioN 內開啟(沒有播放/在其他應用程式)");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }


    public static void kbFix(final View root, final Window w, final ScrollView sc, final View input) {
        Nv161Ai.kbFix(root, w, sc, input);
    }


    static String chipLabel(int chip) {
        switch (chip) {
            case Nv160AiPure.CHIP_MIX: return t("ai159_chip_mix");
            case Nv160AiPure.CHIP_FAV: return t("ai159_chip_fav");
            case Nv160AiPure.CHIP_TOP: return t("ai159_chip_top");
            case Nv160AiPure.CHIP_STYLE: return t("ai160_chip_style");
            case Nv160AiPure.CHIP_AMBIENT: return t("ai160_chip_ambient");
            case Nv160AiPure.CHIP_YT_FAV: return t("ai160_chip_ytfav");
            case Nv160AiPure.CHIP_YT_WL: return t("yt140_wl");
            case Nv160AiPure.CHIP_YT_HIST: return t("ai160_chip_ythist");
            case Nv160AiPure.CHIP_YT_SUBS: return t("ai159_subs");
            default: return "";
        }
    }


    public static void addChips(final Nv142AiUi.Sheet s) {
        for (final int chip : Nv160AiPure.chips(s.ytLayer)) {
            final String label = chipLabel(chip);
            s.chipAction(label, new Runnable() { public void run() { chipTap(s, label, chip); } });
        }
    }


    static void chipTap(final Nv142AiUi.Sheet s, final String label, final int chip) {
        if (s.busy) return;
        s.turnNo++;
        s.hideKb();
        s.chips.setVisibility(View.GONE);
        s.bubble(label, true);
        s.setBusy(true);
        Nv142Ai.bg(new Runnable() { public void run() {
            final Nv142Ai.Reply rep = new Nv142Ai.Reply();
            rep.ctx = s.a;
            rep.ytLayer = s.ytLayer;
            try {
                if (chip == Nv160AiPure.CHIP_STYLE) styleOnly(rep);
                else if (chip == Nv160AiPure.CHIP_AMBIENT) ambientOnly(s, rep);
                else {
                    Nv159AiPure.Dec d = Nv160AiPure.chipDec(chip, s.ytLayer);
                    if (d != null) Nv159Ai.playDec(d, rep);
                }
            } catch (Throwable t) { Log.w(TAG, "chip " + chip, t); }
            rep.local = true;
            rep.text = rep.did.isEmpty() ? null : Nv142AiCore.join(rep.did);
            if (rep.text == null) rep.err = t("ai142_err_empty");
            Nv142Ai.remember(s.history, label, rep.text);
            Nv142Ai.ui(new Runnable() { public void run() {
                s.setBusy(false);
                s.refreshQuota();
                if (rep.text != null) s.ai(rep.text);
                if (rep.err != null) s.err(rep.err);
                s.afterTurn(rep);
            }});
        }});
    }


    static void styleOnly(Nv142Ai.Reply rep) {
        final int cur = Nv119Fx.style();
        final int k = Nv159AiPure.pickStyle(cur, Nv142AiCore.STYLES.length, Math.random());
        Nv142Ai.runMain(new Runnable() { public void run() {
            try {
                Nv119Fx.style = k;
                NvCtx.prefs().edit().putInt("fx119_style", k).apply();
                Nv119Menu.applyParams();
            } catch (Throwable t) { Log.w(TAG, "style", t); }
        }});
        rep.did.add(Nv105T.f("ai160_style_on", Nv119Menu.ST_T[k]));
    }


    static void ambientOnly(final Nv142AiUi.Sheet s, Nv142Ai.Reply rep) {
        final boolean[] ambient = {false};
        Nv142Ai.runMain(new Runnable() { public void run() {


            try {
                if (!s.ov && s.a instanceof Activity && Nv119Ambient.now() != null) {
                    Nv119Ambient.show((Activity) s.a);
                    ambient[0] = Nv119Ambient.cur != null && Nv119Ambient.cur.isShowing();
                }
            } catch (Throwable t) { Log.w(TAG, "ambient", t); }
        }});
        rep.did.add(t(ambient[0] ? "ai160_ambient_on" : "ai160_ambient_app"));
    }
}
