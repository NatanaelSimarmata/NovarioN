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

/**
 * NovarioN 1.23 r9 worker "ai" — A) AI input above the keyboard, B/C) layer-aware quick chips.
 * Pure decisions in Nv160AiPure (qa160/ai). Collections/playback stay in Nv159Ai/Nv158Ai (r8/r7).
 * TEXT_CLASSES: add Nv160Ai (strings ai160_*).
 *
 * A) Root cause (full proof in NOTES-160-ai / Nv160AiPure): the AI sheet is a Views LinearLayout in
 * a Dialog window (in-app: over MainActivity; Dynamic Island: TYPE_APPLICATION_OVERLAY) — no
 * Compose, so no Compose inset consumption; the insets listener on the sheet root did fire (the
 * sheet rose in r7/r8). r8's new obscured/shortfall terms were both measured from
 * getWindowVisibleDisplayFrame() while the window was ADJUST_NOTHING, under which the IME is
 * omitted from visible insets and that frame never moves — both terms were identically 0 and the
 * pad stayed r7's max(ime, nav), which under-covers Gboard's visible toolbar strip (content inset
 * vs visible inset). The overlay sheet never received r8's kbFix at all.
 * Fix: ADJUST_PAN (visible insets include the IME visible frame incl. toolbar; the system also
 * pans the focused input into that frame as an independent lift, releasing once padding does it)
 * + pad measured in screen coordinates against the now-live visible frame, held monotonic while
 * the keyboard is up, window grown so results stay visible, list scrolled to bottom. Applied to
 * BOTH surfaces (in-app + overlay; overlay keeps tap-outside from Nv147Di.styleWindow, whose
 * insets listener/mode this replaces). API <30: ADJUST_PAN only (no Type.ime() there; untested,
 * Nova's phones are API 31/35).
 *
 * B) Music chips: Putar My Mix · Favorit · Top 70 · ≈ Gaya Suara · Mode Ambient (style and
 * ambient are separate chips now; each does only what its label says).
 * C) YouTube-layer chips differ: Favorit YouTube · Tonton nanti · Riwayat tontonan · Langganan ·
 * ≈ Gaya Suara, wired to the r8 YouTube actions (liked/watchLater/history/subscriptionsFeed via
 * Nv159Ai.playDec). No Trending chip: there is no trending action/API in the YouTube layer.
 * The watch-page ✦ sheet keeps its video Q&A chips (openVideo, unchanged).
 */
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

    // ================================================================== A) keyboard
    /** r10-ai: superseded by Nv161Ai.kbFix. r9's SOFT_INPUT_ADJUST_PAN + visible-frame-measured
     *  pad, re-applied on every global layout, made pan and padding fight (continuous window
     *  relayouts under the IME) and typed text never appeared on either surface. Kept as a
     *  delegate so there is exactly one keyboard implementation (see Nv161AiPure). */
    public static void kbFix(final View root, final Window w, final ScrollView sc, final View input) {
        Nv161Ai.kbFix(root, w, sc, input);
    }

    // ================================================================== B/C) quick chips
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

    /** Adds the layer's chips to a sheet (music vs YouTube layer; in-app and Dynamic Island alike). */
    public static void addChips(final Nv142AiUi.Sheet s) {
        for (final int chip : Nv160AiPure.chips(s.ytLayer)) {
            final String label = chipLabel(chip);
            s.chipAction(label, new Runnable() { public void run() { chipTap(s, label, chip); } });
        }
    }

    /** Chip tap = a local turn (no AI/quota): bubble the label, run it, confirm like a typed command. */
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

    /** ≈ Gaya Suara (r9 B): random sound style only (never the current one), no Ambient Mode. Bg thread. */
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

    /** Mode Ambient (r9 B): Ambient Mode only, style untouched. Bg thread. */
    static void ambientOnly(final Nv142AiUi.Sheet s, Nv142Ai.Reply rep) {
        final boolean[] ambient = {false};
        Nv142Ai.runMain(new Runnable() { public void run() {
            // Ambient Mode is a full-screen in-app view: only over a playing song, inside NovarioN
            // (the Dynamic Island overlay surface gets an honest note, like Nv154DiFx).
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
