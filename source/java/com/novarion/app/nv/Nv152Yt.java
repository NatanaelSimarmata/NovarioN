package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavHostController;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 1.23 vc23 worker "yt": shared core of C3 / C6 (+ strings, prefs and icons used by the other Nv152Yt* classes).
 *
 * C3 ⚙ (YouTube top bar, next to ✦): opens the REAL NovarioN settings hub (1.23 r3: the Pengaturan TAB root, Compose route "you",
 * through the real bottom-nav click — Nv154Yt; r2 wrongly opened route "settings" = the 'Ubah' page) while the YouTube mode is SUSPENDED: the mode Dialog is hidden (views and state kept), the hub is pushed on
 * the music NavHost, a watcher follows it. Back on the hub root pops it -> the mode is shown again exactly as it was. Choosing
 * another music tab from the hub's bottom bar ends the YouTube mode (the user went to music). While suspended the YouTube
 * Music + Spotify login cards (Nv113.AccRows provider rows) are hidden before every frame; everything else stays identical.
 *
 * C6 last mode: "yt" is stored when the mode shows (also while suspended in the hub), "music" when the user leaves it or a
 * cold start does not restore it. MainActivity.onCreate (patch152_yt.py) -> onCreate(): plain launcher start + last "yt" +
 * Google user + YouTube signed in -> the mode opens directly. Notification / widget / Dynamic Island / deep links / share keep
 * their target (onNewIntent steps the mode aside for them).
 */
public final class Nv152Yt {
    private Nv152Yt() {}

    static final String TAG = "Nv152Yt";

    static {
        try {
            Nv105T.p("yt152_settings", "Settings", "Pengaturan", "Paramètres", "Beállítások", "設定", "設定");
            Nv105T.p("yt152_set_err", "Settings couldn't be opened", "Pengaturan gagal dibuka", "Impossible d'ouvrir les paramètres", "A beállítások nem nyithatók meg", "設定を開けませんでした", "開唔到設定");
            Nv105T.p("yt152_view_ch", "View channel", "Lihat channel", "Voir la chaîne", "Csatorna megtekintése", "チャンネルを表示", "查看頻道");
            Nv105T.p("yt152_no_ch", "You don't have a YouTube channel yet", "Kamu belum punya channel YouTube", "Vous n'avez pas encore de chaîne YouTube", "Még nincs YouTube-csatornád", "YouTube チャンネルがまだありません", "你仲未有 YouTube 頻道");
            Nv105T.p("yt152_coll", "Library", "Koleksi", "Bibliothèque", "Könyvtár", "ライブラリ", "媒體庫");
            Nv105T.p("yt152_yours", "Your videos", "Video Anda", "Vos vidéos", "Saját videók", "自分の動画", "你的影片");
            Nv105T.p("yt152_private", "Private", "Pribadi", "Privée", "Privát", "非公開", "私人");
            Nv105T.p("yt152_n_videos", "%d videos", "%d video", "%d vidéos", "%d videó", "%d 本の動画", "%d 部影片");
            Nv105T.p("yt152_one_video", "1 video", "1 video", "1 vidéo", "1 videó", "1 本の動画", "1 部影片");
            Nv105T.p("yt152_hist_empty", "Videos you watch will appear here", "Video yang kamu tonton akan muncul di sini", "Les vidéos que vous regardez apparaîtront ici", "Itt jelennek meg a megnézett videók", "視聴した動画がここに表示されます", "你睇過嘅影片會喺度出現");
            Nv105T.p("yt152_open", "Open", "Buka", "Ouvrir", "Megnyitás", "開く", "開啟");
            Nv105T.p("yt152_play", "Play", "Putar", "Lire", "Lejátszás", "再生", "播放");
            Nv105T.p("yt152_dl_sub", "Videos saved on this phone", "Video yang tersimpan di HP ini", "Vidéos enregistrées sur ce téléphone", "A telefonra mentett videók", "このスマホに保存した動画", "儲存喺呢部手機嘅影片");
            // watch-page ⚙ (C4)
            Nv105T.p("yt152_speed", "Playback speed", "Kecepatan pemutaran", "Vitesse de lecture", "Lejátszási sebesség", "再生速度", "播放速度");
            Nv105T.p("yt152_normal", "Normal", "Normal", "Normale", "Normál", "標準", "正常");
            Nv105T.p("yt152_cc", "Captions", "Teks", "Sous-titres", "Feliratok", "字幕", "字幕");
            Nv105T.p("yt152_auto_tr", "Auto-translate", "Terjemahkan otomatis", "Traduction automatique", "Automatikus fordítás", "自動翻訳", "自動翻譯");
            Nv105T.p("yt152_tr_of", "%s (auto-translated)", "%s (diterjemahkan otomatis)", "%s (traduction automatique)", "%s (automatikus fordítás)", "%s(自動翻訳)", "%s(自動翻譯)");
            Nv105T.p("yt152_tr_pick", "Translate captions to", "Terjemahkan teks ke", "Traduire les sous-titres en", "Feliratok fordítása erre:", "字幕の翻訳先", "將字幕翻譯成");
            Nv105T.p("yt152_speed_edge", "Faster than Normal only works when you're behind the live broadcast", "Lebih cepat dari Normal hanya bisa saat tertinggal dari siaran langsung",
                    "Plus rapide que Normale seulement quand vous êtes en retard sur le direct", "Normálnál gyorsabban csak akkor, ha le vagy maradva az élő adástól",
                    "標準より速い再生は、ライブ配信より遅れているときだけ使えます", "只有落後於直播時先可以快過正常速度");
            Nv105T.p("yt152_speed_back1", "You're live again — speed back to Normal", "Sudah kembali ke siaran langsung — kecepatan kembali Normal",
                    "Vous êtes de nouveau en direct — vitesse Normale", "Újra élőben vagy — a sebesség visszaállt Normálra", "ライブに追いつきました — 速度を標準に戻しました", "已追上直播 — 速度返回正常");
            Nv105T.p("yt152_back_live", "Back to LIVE", "Kembali ke LIVE", "Retour au DIRECT", "Vissza az élőhöz", "ライブに戻る", "返回直播");
            Nv105T.p("yt152_dvr_err", "Couldn't go back in this live stream", "Tidak bisa mundur di live ini", "Impossible de revenir en arrière dans ce direct", "Ebben az élő adásban nem lehet visszatekerni", "このライブは巻き戻せません", "呢個直播唔可以倒退");
            Nv105T.p("yt152_fwd10", "+10 seconds", "+10 detik", "+10 secondes", "+10 másodperc", "+10 秒", "+10 秒");
            Nv105T.p("yt152_back10", "-10 seconds", "-10 detik", "-10 secondes", "-10 másodperc", "-10 秒", "-10 秒");
            Nv105T.p("yt152_live_nodl", "Live streams can't be downloaded", "Live tidak bisa didownload", "Les directs ne peuvent pas être téléchargés", "Élő adás nem tölthető le", "ライブ配信はダウンロードできません", "直播唔可以下載");
            // engine messages (were hard-coded Indonesian in Nv140PlEngine)
            Nv105T.p("yt152_e_live", "This live stream can't be played", "Live ini tidak bisa diputar", "Impossible de lire ce direct", "Ez az élő adás nem játszható le", "このライブは再生できません", "呢個直播播唔到");
            Nv105T.p("yt152_e_fmt", "Video format not available", "Format video tidak tersedia", "Format vidéo indisponible", "A videóformátum nem érhető el", "動画の形式を利用できません", "影片格式唔可用");
            Nv105T.p("yt152_e_file", "This video file can't be played", "File video tidak bisa diputar", "Impossible de lire ce fichier vidéo", "A videófájl nem játszható le", "この動画ファイルは再生できません", "呢個影片檔案播唔到");
            Nv105T.p("yt152_e_vid", "This video can't be played", "Video tidak bisa diputar", "Impossible de lire cette vidéo", "A videó nem játszható le", "この動画は再生できません", "呢部影片播唔到");
            Nv105T.p("yt152_e_load", "Couldn't load the video", "Gagal memuat video", "Impossible de charger la vidéo", "Nem sikerült betölteni a videót", "動画を読み込めませんでした", "載入唔到影片");
            Nv105T.p("yt152_e_retry", "The video couldn't play. Try again.", "Video gagal diputar. Coba lagi.", "La vidéo n'a pas pu être lue. Réessayez.", "A videó nem indult el. Próbáld újra.", "動画を再生できませんでした。もう一度お試しください。", "影片播放失敗,請再試一次。");
            Nv105T.p("yt152_e_live2", "The live stream couldn't play", "Live gagal diputar", "Le direct n'a pas pu être lu", "Az élő adás nem indult el", "ライブを再生できませんでした", "直播播放失敗");
            Nv105T.p("yt152_e_live3", "The live stream couldn't play. Try again.", "Live gagal diputar. Coba lagi.", "Le direct n'a pas pu être lu. Réessayez.", "Az élő adás nem indult el. Próbáld újra.", "ライブを再生できませんでした。もう一度お試しください。", "直播播放失敗,請再試一次。");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    /** Decimal comma in id / fr / hu. */
    static boolean comma() { try { int c = Nv105T.col(); return c == 1 || c == 2 || c == 3; } catch (Throwable t) { return false; } }

    // ================================================================== prefs
    static final String K_LAST = "nv152_last_mode", K_CC = "nv152_cc";
    static final String K_TILE_FX = "nv152_tile_fx", K_TILE_FY = "nv152_tile_fy", K_RET_FX = "nv152_ret_fx", K_RET_FY = "nv152_ret_fy";

    static SharedPreferences prefs() { return NvCtx.prefs(); }

    static void setLast(String m) {
        try { if (!m.equals(prefs().getString(K_LAST, null))) prefs().edit().putString(K_LAST, m).apply(); } catch (Throwable ignored) {}
    }
    static String last() { try { return prefs().getString(K_LAST, null); } catch (Throwable t) { return null; } }

    /** Called by the mode when it shows / when the user leaves it (activity alive). */
    static void modeShown() { setLast(Nv152YtPure.MODE_YT); }
    static void modeLeft(Activity a) {
        try { if (a != null && a.isFinishing()) return; } catch (Throwable ignored) {}
        if (suspended) return;
        setLast(Nv152YtPure.MODE_MUSIC);
    }

    // ================================================================== small vector icons (gear, sliders, speed, captions)
    static final class Ic extends View {
        String n; int col; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); final Path path = new Path(); final RectF r = new RectF();
        Ic(Context c, String n, int col) { super(c); this.n = n; this.col = col; }
        void set(int c) { col = c; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth() - getPaddingLeft() - getPaddingRight(), getHeight() - getPaddingTop() - getPaddingBottom()) / 24f;
            if (s <= 0) return;
            int sv = c.save();
            c.translate(getPaddingLeft() + (getWidth() - getPaddingLeft() - getPaddingRight() - 24 * s) / 2f,
                    getPaddingTop() + (getHeight() - getPaddingTop() - getPaddingBottom() - 24 * s) / 2f);
            c.scale(s, s);
            p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            Nv152Yt.draw(c, n, p, path, r);
            c.restoreToCount(sv);
        }
    }

    static void draw(Canvas c, String n, Paint p, Path h, RectF r) {
        h.reset();
        if ("gear".equals(n)) {
            // YouTube-style outline cog: 8 teeth
            int teeth = 8; float ro = 10f, ri = 7.6f;
            for (int i = 0; i < teeth * 4; i++) {
                double a = Math.PI * 2 * i / (teeth * 4) - Math.PI / 2;
                float rr = (i % 4 == 0 || i % 4 == 1) ? ro : ri;
                float x = 12 + (float) Math.cos(a) * rr, y = 12 + (float) Math.sin(a) * rr;
                if (i == 0) h.moveTo(x, y); else h.lineTo(x, y);
            }
            h.close();
            c.drawPath(h, p);
            c.drawCircle(12, 12, 3.3f, p);
        } else if ("tune".equals(n)) {
            c.drawLine(4, 7, 20, 7, p); c.drawLine(4, 12, 20, 12, p); c.drawLine(4, 17, 20, 17, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(15, 7, 2.2f, p); c.drawCircle(8, 12, 2.2f, p); c.drawCircle(13, 17, 2.2f, p);
        } else if ("speed".equals(n)) {
            r.set(3.5f, 4.5f, 20.5f, 21.5f);
            c.drawArc(r, 150, 240, false, p);
            c.drawLine(12, 13, 16.2f, 8.6f, p);
            p.setStyle(Paint.Style.FILL); c.drawCircle(12, 13, 1.6f, p);
        } else if ("cc".equals(n)) {
            r.set(3, 5, 21, 19); c.drawRoundRect(r, 2.5f, 2.5f, p);
            r.set(6, 9.5f, 11, 14.5f); c.drawArc(r, 45, 270, false, p);
            r.set(13, 9.5f, 18, 14.5f); c.drawArc(r, 45, 270, false, p);
        } else if ("chev".equals(n)) {
            h.moveTo(9, 6); h.lineTo(15, 12); h.lineTo(9, 18); c.drawPath(h, p);
        } else if ("more_h".equals(n)) {
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(5.5f, 12, 1.7f, p); c.drawCircle(12, 12, 1.7f, p); c.drawCircle(18.5f, 12, 1.7f, p);
        } else if ("like".equals(n)) {
            h.moveTo(7, 10.5f); h.lineTo(7, 20); h.lineTo(3.5f, 20); h.lineTo(3.5f, 10.5f); h.close();
            h.moveTo(7, 10.5f); h.lineTo(11, 3.5f); h.cubicTo(12.4f, 3.5f, 13.3f, 4.6f, 13, 6); h.lineTo(12.3f, 9.5f); h.lineTo(18.5f, 9.5f);
            h.cubicTo(19.6f, 9.5f, 20.4f, 10.5f, 20.1f, 11.6f); h.lineTo(18.4f, 18.6f); h.cubicTo(18.2f, 19.4f, 17.5f, 20, 16.7f, 20); h.lineTo(7, 20);
            c.drawPath(h, p);
        } else if ("clock".equals(n)) {
            c.drawCircle(12, 12, 8.5f, p); h.moveTo(12, 7.5f); h.lineTo(12, 12); h.lineTo(15.2f, 14.2f); c.drawPath(h, p);
        } else if ("play".equals(n)) {
            r.set(3.5f, 5.5f, 20.5f, 18.5f); c.drawRoundRect(r, 2, 2, p);
            p.setStyle(Paint.Style.FILL); h.moveTo(10, 9); h.lineTo(15, 12); h.lineTo(10, 15); h.close(); c.drawPath(h, p);
        } else if ("download".equals(n)) {
            h.moveTo(12, 4); h.lineTo(12, 15); h.moveTo(7.5f, 10.5f); h.lineTo(12, 15); h.lineTo(16.5f, 10.5f); h.moveTo(5, 19.5f); h.lineTo(19, 19.5f); c.drawPath(h, p);
        }
    }

    static Ic icon(Context c, String n, int col) { return new Ic(c, n, col); }

    // ================================================================== C3: ⚙ in the YouTube top bar
    /** The ⚙ button for Nv140UiPages.tabBar (placed right after the ✦ AI star). */
    static View gearButton(final Nv140UiPages.Host h) {
        Activity a = h.act(); Nv140UiKit.Pal p = h.pal();
        Ic g = icon(a, "gear", p.text);
        int pad = Nv140UiKit.dp(a, 12);
        g.setPadding(pad, pad, pad, pad);
        g.setContentDescription(t("yt152_settings"));
        Nv140UiKit.press(g, p, 0, Nv140UiKit.dp(a, 22));
        g.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv140YtMode.Mode m = Nv140YtMode.CUR.get();
            if (m != null && m.isShowing()) openSettings(m);
        }});
        return g;
    }

    static volatile boolean suspended;
    static WeakReference<Nv140YtMode.Mode> SUSP = new WeakReference<Nv140YtMode.Mode>(null);
    static String belowId, setId;
    static long suspAt;
    static ViewTreeObserver.OnPreDrawListener preDraw;
    static WeakReference<View> preDrawDecor = new WeakReference<View>(null);
    static final List<WeakReference<View>> HIDDEN = new ArrayList<WeakReference<View>>();

    /** true while the NovarioN settings hub is shown on top of a suspended YouTube mode (Nv113 may ask). */
    public static boolean ytSettingsOpen() { return suspended; }

    // 312 (Nova 2026-12-17 14:53 "Pengaturan gagal dibuka"): the controller captured at the source.
    // Before this, nav() only knew controllers other screens happened to stash (Nv120Pg = an nv120page
    // composed, Nv119Menu = the Statistik playlist card, Nv110Lib = Perpustakaan/Obrolan composed).
    // Beranda -> tile YouTube -> ⚙ (or a cold start restored straight into YouTube mode) never visited
    // any of those, so nav() was null and openSettings() toasted yt152_set_err before even trying the
    // real bottom-nav click. patch312 prepends the NavHost graph-builder lambda
    // (MainActivity$$ExternalSyntheticLambda57.invoke, f$0 = the controller): it runs on the first
    // composition of every MainActivity, so the current controller is always known. Public: smali calls it.
    static volatile WeakReference<NavHostController> NAV312 = new WeakReference<NavHostController>(null);

    public static void noteNav(NavHostController n) {
        try { if (n != null) NAV312 = new WeakReference<NavHostController>(n); } catch (Throwable ignored) {}
    }

    static NavHostController nav() {
        NavHostController n = null;
        try { n = NAV312.get(); } catch (Throwable ignored) {}
        if (n == null) try { n = Nv120Pg.navc(); } catch (Throwable ignored) {}
        if (n == null) try { n = Nv110Lib.NAV.get(); } catch (Throwable ignored) {}
        // 312: every other screen that already stashes the same controller (belt and braces; the
        // Lambda57 capture above is the one that is guaranteed to have run).
        if (n == null) try { n = Nv116.NAV.get(); } catch (Throwable ignored) {}
        if (n == null) try { n = Nv146Rc.NAV.get(); } catch (Throwable ignored) {}
        if (n == null) try { n = Nv106Sp.NAV.get(); } catch (Throwable ignored) {}
        if (n == null) try { n = Nv110About.NAV.get(); } catch (Throwable ignored) {}
        return n;
    }

    static NavBackStackEntry top(NavHostController n) {
        try { return n == null ? null : n.impl.getCurrentBackStackEntry$navigation_runtime_release(); } catch (Throwable t) { return null; }
    }

    static String route(NavBackStackEntry e) {
        try { return e == null ? null : Nv144OfPure.routeOf(String.valueOf(e.destination)); } catch (Throwable t) { return null; }
    }

    static boolean inQueue(NavHostController n, String id) {
        if (n == null || id == null) return false;
        try {
            for (Object o : n.impl.backQueue) if (o instanceof NavBackStackEntry && id.equals(((NavBackStackEntry) o).id)) return true;
        } catch (Throwable t) { Log.w(TAG, "queue", t); return true; }   // unknown -> keep waiting (never resume on a guess)
        return false;
    }

    static void openSettings(Nv140YtMode.Mode m) {
        if (suspended) return;
        Activity a = m.a;
        NavHostController n = nav();
        if (n == null) { Nv140UiKit.toast(t("yt152_set_err")); return; }
        NavBackStackEntry below = top(n);
        belowId = below == null ? null : below.id;
        setId = null;
        // 1.23 r2 task 18c (yt): the mini video is NOT paused any more (was Nv140YtWatch.pauseMini()); it moves to the
        // Activity layer together with the hub (Nv153Yt.miniOut) when the mode window is hidden, and keeps playing.
        suspended = true;
        hiddenMode = false;
        seenAt = 0;
        SUSP = new WeakReference<Nv140YtMode.Mode>(m);
        suspAt = SystemClock.uptimeMillis();
        setLast(Nv152YtPure.MODE_YT);
        installPreDraw(a);
        // 1.23 r3 item 3 (yt): the MAIN Pengaturan tab hub (route "you", via the real bottom-nav click), not the 'Ubah'
        // 8-tile page (route "settings") that r2 opened. See Nv154Yt.
        rootId = null;
        popTried = false;
        boolean ok = Nv154Yt.openHub(n);
        if (!ok) { suspended = false; removePreDraw(); Nv140UiKit.toast(t("yt152_set_err")); return; }
        // 1.23 r2 task 18a (yt): the mode window stays on top until the hub entry is on the NavHost AND finished its
        // enter transition (RESUMED) -> the music page below (Beranda) never flashes; see watch().
        NvUtil.MAIN.removeCallbacks(WATCH);
        NvUtil.MAIN.postDelayed(WATCH, 60);
    }

    static boolean hiddenMode;
    static long seenAt;
    static String rootId;      // 1.23 r3: tab root under the hub (Back from the tab hub lands here)
    static boolean popTried;   // 1.23 r3: popped a restored page above the hub once

    /** Hide the mode window (hub is ready below it); the mini video goes along to the Activity layer, still playing. */
    static void hideMode(Nv140YtMode.Mode m) {
        if (hiddenMode) return;
        hiddenMode = true;
        try { Nv153Yt.miniOut(m.a); } catch (Throwable t) { Log.w(TAG, "miniOut", t); }
        try { m.hide(); } catch (Throwable t) { Log.w(TAG, "hide", t); }
    }

    static final Runnable WATCH = new Runnable() { public void run() {
        try { watch(); } catch (Throwable t) { Log.w(TAG, "watch", t); }
        if (suspended) NvUtil.MAIN.postDelayed(this, hiddenMode ? 250 : 50);
    }};

    static void watch() {
        if (!suspended) return;
        Nv140YtMode.Mode m = SUSP.get();
        if (m == null) { end(null, false); return; }
        try { if (m.a.isFinishing()) { end(m, false); return; } } catch (Throwable ignored) {}
        NavHostController n = nav();
        NavBackStackEntry e = top(n);
        long now = SystemClock.uptimeMillis();
        if (setId == null) {
            // 1.23 r3 item 3: wait for the Pengaturan TAB hub ("you") on top; a page the tab restored above it is popped once
            int d = Nv154YtPure.detect(route(e), Nv154Yt.hubInQueue(n), popTried, now - suspAt, Nv154Yt.DETECT_LIMIT_MS);
            if (d == Nv154YtPure.FOUND) {
                setId = e.id; seenAt = now;
                rootId = Nv154YtPure.rootFor(Nv154Yt.firstScreenId(n), setId);
            } else {
                if (d == Nv154YtPure.POP_TO_HUB) { popTried = true; Nv154Yt.popToHub(n); }
                else if (d == Nv154YtPure.GIVE_UP) { Log.w(TAG, "hub entry not seen -> resume"); resume(m); }
                return;
            }
        }
        if (!hiddenMode) {
            boolean ready = e != null && setId.equals(e.id) && Nv153Yt.resumed(e);
            if (ready || now - seenAt > Nv153Yt.HIDE_FALLBACK_MS) hideMode(m);
            return;
        }
        // hub (or a page opened from it: Ubah, Tentang, …) still there -> keep; Back to the tab root / page below -> YouTube;
        // anything else = another music tab was chosen -> the user went to music
        int r = Nv154YtPure.afterHidden(inQueue(n, setId), e == null ? null : e.id, belowId, rootId);
        if (r == Nv154YtPure.KEEP) return;
        if (r == Nv154YtPure.RESUME) { resume(m); return; }
        end(m, true);
    }

    /** Back from the hub: the YouTube mode returns exactly as it was. */
    static void resume(Nv140YtMode.Mode m) {
        suspended = false;
        NvUtil.MAIN.removeCallbacks(WATCH);
        removePreDraw();
        boolean wasHidden = hiddenMode;
        hiddenMode = false;
        try { if (m != null && !m.a.isFinishing()) { if (wasHidden || !m.isShowing()) m.show(); setLast(Nv152YtPure.MODE_YT); } } catch (Throwable t) { Log.w(TAG, "show", t); }
        try { Nv140YtWatch.adoptMini(); } catch (Throwable ignored) {}   // 1.23 r2 18c: the mini video comes back into the mode window
    }

    /** The user left to music (or the activity is going away). */
    static void end(Nv140YtMode.Mode m, boolean toMusic) {
        suspended = false;
        hiddenMode = false;
        NvUtil.MAIN.removeCallbacks(WATCH);
        removePreDraw();
        try { if (m != null) m.dismiss(); } catch (Throwable ignored) {}
        if (toMusic) setLast(Nv152YtPure.MODE_MUSIC);
    }

    /** Nv140YtMode.open while suspended (tile / AI / restore): go back to the mode instead of opening a second one. */
    static boolean reopenSuspended() {
        if (!suspended) return false;
        Nv140YtMode.Mode m = SUSP.get();
        if (m == null) { suspended = false; return false; }
        NavHostController n = nav();
        NavBackStackEntry e = top(n);
        try { if (n != null && e != null && setId != null && setId.equals(e.id)) n.popBackStack(); } catch (Throwable t) { Log.w(TAG, "pop", t); }
        resume(m);
        return true;
    }

    // ---- hide the YouTube Music / Spotify login rows of the hub while it is shown for the YouTube mode
    static void installPreDraw(Activity a) {
        removePreDraw();
        try {
            final View decor = a.getWindow().getDecorView();
            preDraw = new ViewTreeObserver.OnPreDrawListener() { public boolean onPreDraw() {
                if (!suspended) return true;
                try { return !hideAccounts(decor); } catch (Throwable t) { return true; }
            }};
            decor.getViewTreeObserver().addOnPreDrawListener(preDraw);
            preDrawDecor = new WeakReference<View>(decor);
        } catch (Throwable t) { Log.w(TAG, "predraw", t); }
    }

    static void removePreDraw() {
        try {
            View d = preDrawDecor.get();
            if (d != null && preDraw != null) d.getViewTreeObserver().removeOnPreDrawListener(preDraw);
        } catch (Throwable ignored) {}
        preDraw = null;
        // rows hidden for the YouTube view come back for the music side
        for (WeakReference<View> w : HIDDEN) { View v = w.get(); if (v != null) try { v.setVisibility(View.VISIBLE); } catch (Throwable ignored) {} }
        HIDDEN.clear();
    }

    /** Provider names shown in Nv113.AccRows ("YouTube Music", "Spotify"), read from the same tile list the rows were built from. */
    static Set<String> providerNames(Context c) {
        Set<String> s = new HashSet<String>();
        try {
            List tiles = Nv113.ACC_TILES;
            if (tiles != null) for (Object o : tiles) {
                try {
                    com.metrolist.music.ui.component.AccountTileState st = (com.metrolist.music.ui.component.AccountTileState) o;
                    s.add(c.getString(st.provider.nameRes));
                    try { String x = Nv152Tx.str(st.provider.nameRes); if (x != null) s.add(x); } catch (Throwable ignored) {}   // 1.23 r3: same label source as AccRows (C8)
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return s;
    }

    /** @return true when something was hidden in this pass (the frame is skipped and redrawn without it -> no flicker). */
    static boolean hideAccounts(View root) {
        List<Nv113.AccRows> found = new ArrayList<Nv113.AccRows>();
        collect(root, found, 0);
        if (found.isEmpty()) return false;
        Set<String> names = providerNames(root.getContext());
        if (names.isEmpty()) return false;
        boolean changed = false;
        for (Nv113.AccRows ar : found) {
            for (int i = 0; i < ar.getChildCount(); i++) {
                View row = ar.getChildAt(i);
                if (row.getVisibility() == View.GONE) continue;
                if (hasText(row, names, 0)) { row.setVisibility(View.GONE); HIDDEN.add(new WeakReference<View>(row)); changed = true; }
            }
        }
        return changed;
    }

    static void collect(View v, List<Nv113.AccRows> out, int depth) {
        if (v instanceof Nv113.AccRows) { out.add((Nv113.AccRows) v); return; }
        if (depth > 40 || !(v instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out, depth + 1);
    }

    static boolean hasText(View v, Set<String> names, int depth) {
        if (v instanceof TextView) { CharSequence s = ((TextView) v).getText(); return s != null && names.contains(s.toString()); }
        if (depth > 6 || !(v instanceof ViewGroup)) return false;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) if (hasText(g.getChildAt(i), names, depth + 1)) return true;
        return false;
    }

    // ================================================================== C6 hooks (MainActivity, patch152_yt.py)
    static WeakReference<Activity> restoredFor = new WeakReference<Activity>(null);
    static final String X_NORESTORE = "nv152_norestore";

    /** MainActivity.onCreate, right after NvCtx.init(this). Never throws. */
    public static void onCreate(final Activity a, Bundle saved) {
        try {
            if (a == null || restoredFor.get() == a) return;
            restoredFor = new WeakReference<Activity>(a);
            Intent i = a.getIntent();
            String action = i == null ? null : i.getAction();
            boolean launcher = i != null && i.hasCategory(Intent.CATEGORY_LAUNCHER);
            boolean data = i != null && i.getData() != null;
            boolean noRestore = false;
            try { noRestore = i != null && i.getBooleanExtra(X_NORESTORE, false); } catch (Throwable ignored) {}
            boolean guest = true;
            try { guest = Nv137Guest.isGuest(); } catch (Throwable ignored) {}
            boolean internal = internalLaunch();
            String last = last();
            if (!Nv152YtPure.shouldRestore(last, action, launcher, data, noRestore, guest, internal)) {
                if (Nv152YtPure.MODE_YT.equals(last)) setLast(Nv152YtPure.MODE_MUSIC);
                return;
            }
            boolean yt = false;
            try { yt = Nv140YtAuth.signedIn(a.getApplicationContext()); } catch (Throwable ignored) {}
            if (!yt) { setLast(Nv152YtPure.MODE_MUSIC); return; }
            final View decor = a.getWindow().getDecorView();
            final long t0 = SystemClock.uptimeMillis();
            decor.post(new Runnable() { public void run() {
                try {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    boolean ready = decor.isAttachedToWindow() && decor.getWindowToken() != null;
                    if (!ready || SystemClock.uptimeMillis() - t0 < 350) {
                        if (SystemClock.uptimeMillis() - t0 < 8000) decor.postDelayed(this, 150);
                        return;
                    }
                    if (maintenance()) return;                               // NvGate's maintenance screen wins
                    if (Nv140YtMode.isOpen()) return;
                    Nv140YtMode.open(a);
                } catch (Throwable t) { Log.w(TAG, "restore", t); }
            }});
        } catch (Throwable t) { Log.w(TAG, "onCreate", t); }
    }

    /** MainActivity.onNewIntent, before the original body. Notification / widget / link while the mode is up -> step aside. */
    public static void onNewIntent(Activity a, Intent i) {
        try {
            if (a == null || i == null) return;
            if (!Nv140YtMode.isOpen() && !suspended) return;
            boolean noRestore = false;
            try { noRestore = i.getBooleanExtra(X_NORESTORE, false); } catch (Throwable ignored) {}
            if (!Nv152YtPure.leaveForIntent(i.getAction(), i.hasCategory(Intent.CATEGORY_LAUNCHER), i.getData() != null, noRestore)) return;
            if (internalLaunch()) return;
            try {
                Nv140YtWatch.WPage p = Nv140YtWatch.CUR.get();
                if (p != null && p.isShowing() && !p.minimized) p.minimize();
            } catch (Throwable ignored) {}
            if (suspended) { Nv140YtMode.Mode m = SUSP.get(); end(m, true); }
            else Nv140YtMode.close(a);
            setLast(Nv152YtPure.MODE_MUSIC);
        } catch (Throwable t) { Log.w(TAG, "onNewIntent", t); }
    }

    /** Dynamic Island / AI voice opened the app itself (their own launcher intents) in the last 15 s. */
    static boolean internalLaunch() {
        long now = SystemClock.uptimeMillis();
        try { long x = Nv142AiVoice.pendingIslandAt; if (x != 0 && now - x < 15000) return true; } catch (Throwable ignored) {}
        try { long x = Nv147Di.linkAt; if (x != 0 && now - x < 15000) return true; } catch (Throwable ignored) {}
        return false;
    }

    static boolean maintenance() {
        try {
            java.lang.reflect.Field f = Class.forName("com.novarion.app.nv.NvGate").getDeclaredField("maint");
            f.setAccessible(true);
            Object d = f.get(null);
            return d instanceof Dialog && ((Dialog) d).isShowing();
        } catch (Throwable t) { return false; }
    }
}
