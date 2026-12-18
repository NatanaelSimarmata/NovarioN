package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/**
 * NovarioN 1.23 r22 worker A (tasks 2/3/5) — "Menyatu di tepi" (merged/flush) Dynamic Island position
 * settings + prefs. The pill itself is Nv175DiView; placement/drag live in Nv137Di; pure rules Nv175DiPure.
 * Own prefs (persisted): di175_anim (lyric animation, default Karaoke like the reference),
 * di175_content (Lirik / Terjemahan / Keduanya), di175_follow (Ikuti lanskap, default on),
 * di175_mfx/di175_mfy (dragged portrait position fractions). Translation reuses the expanded card's
 * language + cache (Nv153DiCard) — no duplicate language setting. Efisien still locks the whole
 * island off in Nv137Di.tick / Nv145Di.page (unchanged).
 */
public final class Nv175Di {
    private Nv175Di() {}

    public static final String K_ANIM = "di175_anim", K_CONTENT = "di175_content";

    static {
        p("di175_merged", "Merged with edge", "Menyatu di tepi", "Fusionnée au bord", "Szélbe olvadó",
                "端に溶け込む", "與邊緣融合");
        p("di175_sec", "Merged with edge + landscape", "Menyatu di tepi + lanskap", "Fusionnée au bord + paysage",
                "Szélbe olvadó + fekvő mód", "端に溶け込む＋横向き", "與邊緣融合＋橫向");
        p("di175_anim", "Lyric animation (merged)", "Animasi lirik (menyatu)", "Animation des paroles (fusionnée)",
                "Dalszöveg-animáció (szélbe olvadó)", "歌詞アニメーション（溶け込み）", "歌詞動畫（融合）");
        p("di175_content", "Show on the merged pill", "Tampilkan di pulau menyatu", "Afficher sur la pilule fusionnée",
                "Megjelenítés a szélbe olvadó kapszulán", "溶け込みピルに表示", "在融合膠囊上顯示");
        p("di175_content_d", "Both widens the pill automatically: original on top, translation below. The translation language follows \"Lyrics on the expanded card\" below.",
                "Keduanya otomatis melebarkan pulau: lirik asli di atas, terjemahan di bawah. Bahasa terjemahan mengikuti \"Lirik di kartu diperluas\" di bawah.",
                "Les deux élargit automatiquement la pilule : original en haut, traduction en dessous. La langue suit « Paroles sur la carte agrandie » ci-dessous.",
                "Mindkettő automatikusan kiszélesíti a kapszulát: fent az eredeti, alatta a fordítás. A nyelv az alábbi „Dalszöveg a kibontott kártyán” beállítást követi.",
                "両方ではピルが自動で広がり、上に原文、下に翻訳を表示します。翻訳言語は下の「展開カードの歌詞」に従います。",
                "兩者會自動加寬膠囊：上方原文、下方翻譯。翻譯語言依下方「展開卡片上的歌詞」設定。");
        p("di175_follow", "Follow landscape", "Ikuti lanskap", "Suivre le paysage", "Fekvő mód követése",
                "横向きに追従", "跟隨橫向");
        p("di175_follow_d", "On: in landscape the island moves to the top centre of the long edge, and it stays visible in fullscreen apps too. Off: in landscape it stays in portrait orientation at the camera-area position (fused to the camera edge).",
                "Aktif: saat lanskap pulau pindah ke tengah tepi panjang atas, dan tetap tampil juga di aplikasi layar penuh. Nonaktif: saat lanskap pulau tetap tegak (portrait) di posisi area kamera (menyatu ke tepi kamera).",
                "Activé : en paysage, l'île passe au centre du bord supérieur long et reste visible en plein écran. Désactivé : en paysage, elle reste en portrait à la position de la caméra (fusionnée au bord de la caméra).",
                "Be: fekvő módban a sziget a hosszú felső szél közepére kerül, és teljes képernyős alkalmazásokban is látszik. Ki: fekvő módban álló tájolásban marad a kamera területén (a kamera szélébe olvadva).",
                "オン：横向きでは長い上端の中央へ移動し、全画面アプリでも表示されます。オフ：横向きでも縦向きのままカメラ位置（カメラ側の端に融合）に留まります。",
                "開啟：橫向時島會移到長邊上方中央，全螢幕應用程式中也會顯示。關閉：橫向時島保持直向，停在鏡頭區域位置（與鏡頭邊緣融合）。");
        p("di175_drag_d", "Merged with edge: a slim black lyric pill fused to the top edge — drag it in portrait to move it; near the top it snaps back flush. Tap opens the controls card.",
                "Menyatu di tepi: pulau lirik hitam ramping yang menyatu ke tepi atas — seret saat portrait untuk memindahkannya; dekat tepi atas otomatis menempel rata lagi. Ketuk untuk membuka kartu kontrol.",
                "Fusionnée au bord : une pilule de paroles noire et fine fusionnée au bord supérieur — faites-la glisser en portrait ; près du haut, elle se recolle à ras. Touchez pour ouvrir la carte de commandes.",
                "Szélbe olvadó: vékony fekete dalszöveg-kapszula a felső szélbe olvadva — álló módban húzással mozgatható; a felső szél közelében visszaolvad. Koppintásra megnyílik a vezérlőkártya.",
                "端に溶け込む：上端に溶け込む細い黒の歌詞ピル — 縦向きでドラッグして移動でき、上端近くではぴったり戻ります。タップでコントロールカードが開きます。",
                "與邊緣融合：與上緣融合的細長黑色歌詞膠囊 — 直向時可拖曳移動，靠近上緣會自動貼齊。輕觸開啟控制卡片。");
    }

    static void p(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }
    public static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences sp() { return NvCtx.prefs(); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== prefs
    /** Merged lyric animation (same 8 as the card); unset = Karaoke (the reference look). */
    public static int anim() { return Nv149DiPure.A_KARAOKE; }   // r23 task 1: menu deleted, karaoke default
    public static int content() { return Nv175DiPure.C_LYR; }    // r29: merged pill = lyrics only, NO translation (Nova)
    /** Ikuti lanskap (task 5), default on. */
    public static boolean followLandscape() {
        try { return sp().getBoolean(Nv175DiPure.K_FOLLOW, true); } catch (Throwable e) { return true; }
    }
    public static float mfx() { try { return sp().getFloat(Nv175DiPure.K_MFX, -1f); } catch (Throwable e) { return -1f; } }
    public static float mfy() { try { return sp().getFloat(Nv175DiPure.K_MFY, -1f); } catch (Throwable e) { return -1f; } }
    /** Remember the dragged portrait position; home (fused centre) clears it. */
    public static void saveMerged(float fx, float fy, boolean home) {
        try {
            if (home) sp().edit().remove(Nv175DiPure.K_MFX).remove(Nv175DiPure.K_MFY).apply();
            else sp().edit().putFloat(Nv175DiPure.K_MFX, fx).putFloat(Nv175DiPure.K_MFY, fy).apply();
        } catch (Throwable ignored) {}
    }

    // ================================================================== settings rows (DI page)
    /** Section for Nv145Di.page (inserted after the Position card). changed may be null. */
    public static View rows(final Activity a, final Nv120.Th th, final Runnable changed) {
        try { Nv153DiCard.touch(); } catch (Throwable ignored) {}   // dic153_m_* labels
        final LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        TextView lab = Nv120.tv(a, t("di175_sec"), 16f, th.fg2, true);
        lab.setPadding(dp(a, 6), 0, 0, 0);
        wrap.addView(lab);
        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(a, 18), dp(a, 14), dp(a, 18), dp(a, 14));
        card.setBackground(Nv120.box(th.card, dp(a, 24), 0, 0));
        wrap.addView(card, lp(a, 6));
        final Runnable[] build = {null};
        build[0] = new Runnable() { public void run() {
            try { fill(a, th, card, build[0], changed); } catch (Throwable ignored) {}
        }};
        build[0].run();
        return wrap;
    }

    static LinearLayout.LayoutParams lp(Context a, int topDp) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2);
        l.topMargin = dp(a, topDp);
        return l;
    }

    static void fill(final Activity a, final Nv120.Th th, LinearLayout card, final Runnable rebuild, final Runnable changed) {
        card.removeAllViews();
        final SharedPreferences sp = sp();
        // r23 task 1: lyric animation/content menu deleted (Nova "hapus ae menunya").
        // r23 task 2: Ikuti lanskap applies to ALL 4 DI positions.
        card.addView(Nv120.tv(a, t("di175_drag_d"), 12.5f, th.fg2, false));
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Nv120.tv(a, t("di175_follow"), 15f, th.fg, true));
        tx.addView(Nv120.tv(a, t("di175_follow_d"), 12.5f, th.fg2, false));
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        final Switch sw = new Switch(a);
        try {
            int[][] states = {{android.R.attr.state_checked}, {}};
            sw.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{th.acc, th.dark ? 0xFFBDBDBD : 0xFFF5F5F5}));
            sw.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{(th.acc & 0x00FFFFFF) | 0x88000000, th.dark ? 0x55FFFFFF : 0x40000000}));
        } catch (Throwable ignored) {}
        sw.setChecked(followLandscape());
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean v) {
                sp.edit().putBoolean(Nv175DiPure.K_FOLLOW, v).apply();
                try { Nv137Di.regeom(); } catch (Throwable ignored) {}
                after(rebuild, changed);
            }
        });
        row.addView(sw);
        card.addView(row, lp(a, 16));
    }

    static void after(Runnable rebuild, Runnable changed) {
        try { if (rebuild != null) rebuild.run(); } catch (Throwable ignored) {}
        try { if (changed != null) changed.run(); } catch (Throwable ignored) {}
        try { Nv137Di.demo(); } catch (Throwable ignored) {}   // live island / preview follows at once
    }
}
