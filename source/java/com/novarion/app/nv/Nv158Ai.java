package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.metrolist.music.models.MediaMetadata;

import java.util.ArrayList;
import java.util.List;

/**
 * Truth Final r7 worker "ai" — #5 AI plays the user's own collections first, #7 AI sheet above the
 * keyboard, #14 one-time welcome card for new users. Pure decisions in Nv158AiPure (qa158/ai).
 *
 * #5 root cause (r6): "putar My Favorite Music" hit Nv143AiCmd.VAGUE (favorite/playlist) -> went to the
 * AI -> playSong query title search -> a similarly titled song. Now collection commands resolve locally
 * (no quota) before the local parser/AI, an AI playSong query that exactly names a collection/own
 * playlist is redirected to the collection, and the model also gets a playCollection function.
 * Collections are played as a real queue (Nv120.playAll / ListQueue) from song.db — the same rows the
 * Perpustakaan screens show. A matched-but-empty collection answers "masih kosong", never a title search.
 */
final class Nv158Ai {
    private Nv158Ai() {}

    static final String TAG = "Nv158Ai";
    static final int MAX_Q = 500;

    static {
        try {
            Nv105T.p("ai158_empty", "%1$s is still empty, so there is nothing to play yet.",
                    "%1$s masih kosong, jadi belum ada yang bisa diputar.",
                    "%1$s est encore vide, rien à lire pour le moment.",
                    "A(z) %1$s még üres, nincs mit lejátszani.",
                    "%1$s はまだ空なので、再生できるものがありません。",
                    "%1$s 還是空的,目前沒有可播放的內容。");
            Nv105T.p("ai158_which_pl", "Which playlist? You have: %1$s. Say e.g. \"play playlist %2$s\".",
                    "Playlist yang mana? Kamu punya: %1$s. Sebut misalnya \"putar playlist %2$s\".",
                    "Quelle playlist ? Vous avez : %1$s. Dites par ex. « joue la playlist %2$s ».",
                    "Melyik lejátszási lista? Ezek vannak: %1$s. Mondd pl.: „játszd a(z) %2$s listát”.",
                    "どのプレイリストですか?お持ちなのは:%1$s。例:「プレイリスト %2$s を再生」。",
                    "哪一個播放清單?你有:%1$s。例如說「播放播放清單 %2$s」。");
            Nv105T.p("ai158_no_pl", "You have no playlists yet. Create one in Perpustakaan first.",
                    "Kamu belum punya playlist. Buat dulu di Perpustakaan ya.",
                    "Vous n'avez pas encore de playlist. Créez-en une dans Perpustakaan.",
                    "Még nincs lejátszási listád. Hozz létre egyet a Perpustakaan-ban.",
                    "プレイリストがまだありません。Perpustakaan で作成してください。",
                    "你還沒有播放清單,請先在 Perpustakaan 建立。");
            // r14 (Nova, r13 test): welcome card is English ONLY in every locale — all columns identical.
            Nv105T.p("ai158_w_title", "Welcome to NovarioN! 🎉", "Welcome to NovarioN! 🎉",
                    "Welcome to NovarioN! 🎉", "Welcome to NovarioN! 🎉", "Welcome to NovarioN! 🎉", "Welcome to NovarioN! 🎉");
            Nv105T.p("ai158_w_ai", "✦ NovarioN AI — tap the ✦ star on Home, then ask or command: \"play my favorites\", volume, EQ, 3D sound style…",
                    "✦ NovarioN AI — tap the ✦ star on Home, then ask or command: \"play my favorites\", volume, EQ, 3D sound style…",
                    "✦ NovarioN AI — tap the ✦ star on Home, then ask or command: \"play my favorites\", volume, EQ, 3D sound style…",
                    "✦ NovarioN AI — tap the ✦ star on Home, then ask or command: \"play my favorites\", volume, EQ, 3D sound style…",
                    "✦ NovarioN AI — tap the ✦ star on Home, then ask or command: \"play my favorites\", volume, EQ, 3D sound style…",
                    "✦ NovarioN AI — tap the ✦ star on Home, then ask or command: \"play my favorites\", volume, EQ, 3D sound style…");
            Nv105T.p("ai158_w_di", "Dynamic Island — music controls float at the top of the screen, even over other apps (turn it on in Settings).",
                    "Dynamic Island — music controls float at the top of the screen, even over other apps (turn it on in Settings).",
                    "Dynamic Island — music controls float at the top of the screen, even over other apps (turn it on in Settings).",
                    "Dynamic Island — music controls float at the top of the screen, even over other apps (turn it on in Settings).",
                    "Dynamic Island — music controls float at the top of the screen, even over other apps (turn it on in Settings).",
                    "Dynamic Island — music controls float at the top of the screen, even over other apps (turn it on in Settings).");
            Nv105T.p("ai158_w_proj", "Create Project — make lyric videos, posters and more from your songs (Library › Create Project).",
                    "Create Project — make lyric videos, posters and more from your songs (Library › Create Project).",
                    "Create Project — make lyric videos, posters and more from your songs (Library › Create Project).",
                    "Create Project — make lyric videos, posters and more from your songs (Library › Create Project).",
                    "Create Project — make lyric videos, posters and more from your songs (Library › Create Project).",
                    "Create Project — make lyric videos, posters and more from your songs (Library › Create Project).");
            Nv105T.p("ai158_w_ok", "Got it, let's go!", "Got it, let's go!", "Got it, let's go!", "Got it, let's go!",
                    "Got it, let's go!", "Got it, let's go!");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== #5 collections
    /** User playlist names (editable only = buatan sendiri). Off the main thread (DB). */
    static List<Nv120.Pl> userPlaylists() {
        try { return Nv120.playlists(true); } catch (Throwable t) { Log.w(TAG, "pls", t); return new ArrayList<Nv120.Pl>(); }
    }

    static List<String> names(List<Nv120.Pl> pls) {
        List<String> out = new ArrayList<String>();
        for (Nv120.Pl p : pls) if (p.name != null && p.name.trim().length() > 0) out.add(p.name);
        return out;
    }

    /**
     * Local collection command, checked BEFORE Nv143AiCmd/AI in Nv142Ai.musicBlocking (bg thread).
     * true = handled (played, empty, or "which playlist?") — no AI call, no quota.
     */
    static boolean tryLocal(String userText, Nv142Ai.Reply rep) {
        try {
            // cheap pre-check without DB: alias hit, or a play verb (then playlist names are worth loading)
            Nv158AiPure.Hit h = Nv158AiPure.parseCommand(userText, null);
            List<Nv120.Pl> pls = null;
            if (h == null) {
                pls = userPlaylists();
                if (!pls.isEmpty()) h = Nv158AiPure.parseCommand(userText, names(pls));
            }
            if (h == null) return false;
            playHit(h, pls, rep);
            return true;
        } catch (Throwable t) { Log.w(TAG, "tryLocal", t); return false; }
    }

    /** AI playSong query redirect: exact collection / own-playlist name -> play it instead of searching. */
    static boolean tryQuery(String query, Nv142Ai.Reply rep) {
        try {
            Nv158AiPure.Hit h = Nv158AiPure.matchQuery(query, null);
            List<Nv120.Pl> pls = null;
            if (h == null) {
                pls = userPlaylists();
                if (!pls.isEmpty()) h = Nv158AiPure.matchQuery(query, names(pls));
            }
            if (h == null) return false;
            playHit(h, pls, rep);
            return true;
        } catch (Throwable t) { Log.w(TAG, "tryQuery", t); return false; }
    }

    /** playCollection function call: kind enum / playlist name from the model. */
    static boolean tryKind(String kind, String name, boolean shuffle, Nv142Ai.Reply rep) {
        try {
            int k = kindOf(kind);
            if (name != null && name.trim().length() > 0) {
                List<Nv120.Pl> pls = userPlaylists();
                String m = Nv158AiPure.matchPlaylist(Nv158AiPure.norm(name), names(pls));
                if (m != null) { playHit(new Nv158AiPure.Hit(Nv158AiPure.K_PL_NAMED, shuffle, m), pls, rep); return true; }
                if (k == Nv158AiPure.K_NONE) return false;   // unknown name: let the caller report, never search it
            }
            if (k == Nv158AiPure.K_NONE) return false;
            playHit(new Nv158AiPure.Hit(k, shuffle, null), null, rep);
            return true;
        } catch (Throwable t) { Log.w(TAG, "tryKind", t); return false; }
    }

    static int kindOf(String kind) {
        if (kind == null) return Nv158AiPure.K_NONE;
        String k = kind.trim().toLowerCase(java.util.Locale.ROOT);
        if (k.equals("favorites") || k.equals("favourites") || k.equals("liked")) return Nv158AiPure.K_FAV;
        if (k.equals("weekly")) return Nv158AiPure.K_WEEK;
        if (k.equals("monthly")) return Nv158AiPure.K_MONTH;
        if (k.equals("top70") || k.equals("top")) return Nv158AiPure.K_TOP;
        if (k.equals("downloads")) return Nv158AiPure.K_DL;
        if (k.equals("local")) return Nv158AiPure.K_LOCAL;
        if (k.equals("history")) return Nv158AiPure.K_HIST;
        if (k.equals("uploaded")) return Nv158AiPure.K_UP;
        if (k.equals("library")) return Nv158AiPure.K_LIB;
        if (k.equals("playlist")) return Nv158AiPure.K_PL_GENERIC;
        return Nv158AiPure.K_NONE;
    }

    /** Display/queue title per kind (existing Perpustakaan strings where they exist). */
    static String title(int kind, String plName) {
        switch (kind) {
            case Nv158AiPure.K_FAV: return t("lb110_fav");
            case Nv158AiPure.K_WEEK: return t("lb110_week");
            case Nv158AiPure.K_MONTH: return t("lb110_month");
            case Nv158AiPure.K_TOP: return t("lb110_top");
            case Nv158AiPure.K_DL: return t("lb110_dl");
            case Nv158AiPure.K_LOCAL: return t("lb110_device");
            case Nv158AiPure.K_HIST: return t("lb110_hist");
            case Nv158AiPure.K_UP: return t("lb110_up");
            case Nv158AiPure.K_LIB: return t("lb110_back");
            case Nv158AiPure.K_PL_NAMED: return plName;
            default: return t("lb110_mypl");
        }
    }

    /** Rows for a kind, same sources/order as the Perpustakaan screens. Off the main thread. */
    static List<Nv120.Row> rows(int kind, String plId) {
        List<Nv120.Row> out = new ArrayList<Nv120.Row>();
        try {
            switch (kind) {
                case Nv158AiPure.K_FAV: return Nv120.likedRows();
                case Nv158AiPure.K_DL: return Nv120.downloadedRows();
                case Nv158AiPure.K_WEEK:
                    out = Nv120.playlistRows("LP_WEEKLY_MOST");
                    if (out.isEmpty()) out = recentTop(7);
                    return out;
                case Nv158AiPure.K_MONTH:
                    out = Nv120.playlistRows("LP_MONTHLY_MOST");
                    if (out.isEmpty()) out = recentTop(30);
                    return out;
                case Nv158AiPure.K_TOP:   // same definition as sync Teratas 70 (Nv139Sync): event play time
                    return query("SELECT " + Nv120.ROW_COLS + " FROM song s JOIN (SELECT songId, SUM(playTime) pt FROM event GROUP BY songId) e "
                            + "ON e.songId = s.id WHERE e.pt > 0 ORDER BY e.pt DESC LIMIT 70");
                case Nv158AiPure.K_LOCAL:
                    return query("SELECT " + Nv120.ROW_COLS + " FROM song s WHERE s.isLocal = 1 OR s.id LIKE 'LOCAL\\_%' ESCAPE '\\' "
                            + "OR s.id LIKE 'nvl:%' ORDER BY s.title COLLATE NOCASE LIMIT " + MAX_Q);
                case Nv158AiPure.K_HIST:
                    return query("SELECT " + Nv120.ROW_COLS + " FROM song s JOIN (SELECT songId, MAX(timestamp) ts FROM event GROUP BY songId) e "
                            + "ON e.songId = s.id ORDER BY e.ts DESC LIMIT 100");
                case Nv158AiPure.K_UP:
                    return query("SELECT " + Nv120.ROW_COLS + " FROM song s WHERE s.isUploaded = 1 ORDER BY s.rowid DESC LIMIT " + MAX_Q);
                case Nv158AiPure.K_LIB:
                    return query("SELECT " + Nv120.ROW_COLS + " FROM song s WHERE s.inLibrary IS NOT NULL AND IFNULL(s.isLocal, 0) = 0 "
                            + "ORDER BY s.inLibrary DESC LIMIT " + MAX_Q);
                case Nv158AiPure.K_PL_NAMED:
                    return plId == null ? out : Nv120.playlistRows(plId);
                default: return out;
            }
        } catch (Throwable t) { Log.w(TAG, "rows " + kind, t); return out; }
    }

    static List<Nv120.Row> recentTop(int days) {
        long from = System.currentTimeMillis() - days * 86400000L;
        return query("SELECT " + Nv120.ROW_COLS + " FROM song s JOIN (SELECT songId, SUM(playTime) pt FROM event WHERE timestamp >= "
                + from + " GROUP BY songId) e ON e.songId = s.id WHERE e.pt > 0 ORDER BY e.pt DESC LIMIT 70");
    }

    static List<Nv120.Row> query(String sql) {
        List<Nv120.Row> out = new ArrayList<Nv120.Row>();
        for (String[] r : Nv120.q(sql)) out.add(Nv120.row(r, 0));
        return out;
    }

    /** Plays the hit as a queue; always adds exactly one user-facing line to rep.did. Bg thread. */
    static void playHit(Nv158AiPure.Hit h, List<Nv120.Pl> pls, Nv142Ai.Reply rep) {
        if (h.kind == Nv158AiPure.K_PL_GENERIC) {
            if (pls == null) pls = userPlaylists();
            if (pls.isEmpty()) { rep.did.add(t("ai158_no_pl")); return; }
            if (pls.size() == 1) { playRows(title(Nv158AiPure.K_PL_NAMED, pls.get(0).name),
                    Nv120.playlistRows(pls.get(0).id), h.shuffle, rep); return; }
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < pls.size() && i < 8; i++) { if (i > 0) b.append(", "); b.append(pls.get(i).name); }
            if (pls.size() > 8) b.append(", …");
            rep.did.add(Nv105T.f("ai158_which_pl", b.toString(), pls.get(0).name));
            return;
        }
        String plId = null;
        if (h.kind == Nv158AiPure.K_PL_NAMED) {
            if (pls == null) pls = userPlaylists();
            for (Nv120.Pl p : pls) if (h.plName != null && h.plName.equals(p.name)) { plId = p.id; break; }
        }
        playRows(title(h.kind, h.plName), rows(h.kind, plId), h.shuffle, rep);
    }

    static void playRows(final String title, List<Nv120.Row> rows, final boolean shuffle, Nv142Ai.Reply rep) {
        if (rows == null || rows.isEmpty()) { rep.did.add(Nv105T.f("ai158_empty", title)); return; }
        if (rows.size() > MAX_Q) rows = rows.subList(0, MAX_Q);
        final List<MediaMetadata> mds = Nv120.mds(rows);
        if (mds.isEmpty()) { rep.did.add(Nv105T.f("ai158_empty", title)); return; }
        final boolean[] ok = {false};
        Nv142Ai.runMain(new Runnable() { public void run() {
            if (Nv120.pc() == null) return;
            Nv120.playAll(title, mds, 0, shuffle);
            ok[0] = true;
        }});
        if (!ok[0]) { rep.did.add(t("ai143_c_noplayer")); return; }
        rep.changedPlayback = true;
        rep.did.add(Nv105T.f("ai143_c_play", title + " (" + mds.size() + ")"));
    }

    // ================================================================== #7 keyboard
    /**
     * In-app AI sheet (overlay already does this in Nv147Di.styleWindow): fixed 66% height + BOTTOM +
     * ADJUST_RESIZE left the input row under the keyboard (dialog windows are not reliably resized,
     * esp. edge-to-edge Android 15). Same proven pattern: ADJUST_NOTHING + IME insets -> bottom padding
     * lifts the input, window grows by the keyboard height so results stay visible; scrolls to bottom.
     */
    static void kbFix(final View root, final Window w, final ScrollView sc) {
        if (root == null || w == null || Build.VERSION.SDK_INT < 30) return;   // older: ADJUST_RESIZE stays
        try {
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
            w.setDecorFitsSystemWindows(false);
            final int screenH = root.getContext().getResources().getDisplayMetrics().heightPixels;
            final int base = Math.round(screenH * 0.66f);
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                    try {
                        int ime = in.getInsets(WindowInsets.Type.ime()).bottom;
                        int nav = in.getInsets(WindowInsets.Type.navigationBars()).bottom;
                        int top = in.getInsets(WindowInsets.Type.statusBars()).top;
                        int pad = Nv158AiPure.kbPad(ime, nav);
                        if (v.getPaddingBottom() != pad)
                            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), pad);
                        int want = Nv158AiPure.kbHeight(base, pad, nav, screenH, top);
                        WindowManager.LayoutParams lp = w.getAttributes();
                        if (lp.height != want) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, want);
                        if (ime > 0 && sc != null)
                            sc.post(new Runnable() { public void run() { sc.fullScroll(View.FOCUS_DOWN); } });
                    } catch (Throwable ignored) {}
                    return in;
                }
            });
        } catch (Throwable t) { Log.w(TAG, "kbFix", t); }
    }

    // ================================================================== #14 welcome card
    static final String K_SEEN = "ai158_welcome_seen", K_BASE = "ai158_welcome_base",
            K_FRESH = "ai158_welcome_fresh", K_FIRST = "ai158_welcome_first_login";
    static volatile long lastTick;
    static volatile boolean showing;

    /**
     * From Nv116.gate (main thread, ~1/s). Records the r7 baseline on first run (logged in already =
     * existing user -> suppress forever; not logged in = fresh), then shows the card once after the
     * first login of a genuinely new account. Cheap: prefs reads only, throttled to 2 s.
     */
    static void welcomeTick() {
        long now = System.currentTimeMillis();
        if (now - lastTick < 2000 || showing) return;
        lastTick = now;
        try {
            SharedPreferences p = NvCtx.prefs();
            if (p.getBoolean(K_SEEN, false)) return;
            boolean loggedIn = Nv116.loggedIn();
            if (!p.getBoolean(K_BASE, false)) {
                p.edit().putBoolean(K_BASE, true).putBoolean(K_FRESH, !loggedIn).apply();
                if (loggedIn) p.edit().putBoolean(K_SEEN, true).apply();   // existing user updating: never
                return;
            }
            long first = p.getLong(K_FIRST, 0);
            if (loggedIn && first == 0) { first = now; p.edit().putLong(K_FIRST, now).apply(); }
            long joined = 0;
            try { joined = p.getLong("nv116_joined", 0); } catch (Throwable ignored) {}
            int d = Nv158AiPure.welcome(false, true, p.getBoolean(K_FRESH, false), loggedIn, joined, first, now);
            if (d == Nv158AiPure.W_SUPPRESS) { p.edit().putBoolean(K_SEEN, true).apply(); return; }
            if (d != Nv158AiPure.W_SHOW) return;
            Activity a = NvCtx.activity();
            if (a == null || a.isFinishing()) return;
            try {
                Nv105Welcome.Root wr = Nv116.WEL.get();
                if (wr != null && wr.isAttachedToWindow()) return;          // still on the welcome/login screen
                if (Nv116.gateDlg != null && Nv116.gateDlg.isShowing()) return;
            } catch (Throwable ignored) {}
            showWelcome(a);
        } catch (Throwable t) { Log.w(TAG, "welcomeTick", t); }
    }

    static void showWelcome(final Activity a) {
        try {
            showing = true;
            final Nv142AiUi.Pal pal = Nv142AiUi.palMusic(a);
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bg = new Nv225Gd();
            bg.setColor(pal.bg);
            bg.setCornerRadius(dp(a, 24));
            root.setBackground(bg);
            root.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 18));
            TextView ti = tv(a, t("ai158_w_title"), 20, pal.fg, true);
            root.addView(ti);
            for (String k : new String[]{"ai158_w_ai", "ai158_w_di", "ai158_w_proj"}) {
                TextView b = tv(a, t(k), 14.5f, pal.fg2, false);
                b.setLineSpacing(0, 1.15f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = dp(a, 12);
                root.addView(b, lp);
            }
            TextView ok = tv(a, t("ai158_w_ok"), 15, pal.onAcc, true);
            ok.setGravity(Gravity.CENTER);
            GradientDrawable ob = new Nv225Gd();
            ob.setColor(pal.acc);
            ob.setCornerRadius(dp(a, 999));
            ok.setBackground(ob);
            ok.setPadding(dp(a, 16), dp(a, 12), dp(a, 16), dp(a, 12));
            LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-1, -2);
            ol.topMargin = dp(a, 18);
            root.addView(ok, ol);
            ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
            ScrollView sv = new ScrollView(a);
            sv.addView(root);
            d.setContentView(sv);
            d.setCanceledOnTouchOutside(true);
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface di) {
                    showing = false;
                    try { NvCtx.prefs().edit().putBoolean(K_SEEN, true).apply(); } catch (Throwable ignored) {}
                }
            });
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                int width = Math.round(a.getResources().getDisplayMetrics().widthPixels * 0.9f);
                w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
                w.setGravity(Gravity.CENTER);
                w.setDimAmount(0.35f);
            }
            d.show();
        } catch (Throwable t) { showing = false; Log.w(TAG, "showWelcome", t); }
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(col);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }
}
