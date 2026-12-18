package com.novarion.app.nv;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavHostController;
import androidx.lifecycle.SavedStateHandle;
import com.metrolist.music.ui.screens.Screens;
import com.metrolist.music.utils.SearchRoutes;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import kotlin.jvm.functions.Function2;

/**
 * 1.10 vc47 rc (task 4): "Kenali lagu › Nyanyikan" result straight into NovarioN's own search.
 *  (a) share(): patched as the first statement of MainActivity.handleDeepLinkIntent (patch147_rc.py). MainActivity is
 *      already the "NovarioN" entry of the system share sheet (ACTION_SEND text/plain intent-filter from Metrolist), so
 *      no second share entry and no manifest change. Text shared from Google's song result (title / artist /
 *      g.co, share.google or google.com/search?q= link), Spotify / Apple / Deezer share texts and plain
 *      "Judul – Artis" open NovarioN search results. YouTube / YouTube Music / NovarioN links keep the old behaviour
 *      (Metrolist plays them / Nv116 imports), only cleaned to the bare link.
 *  (b) returnFromHandoff(): Nv146Rc's panel calls markHandoff() after launching Google / YouTube and checkReturn() on
 *      window focus. Once per hand-off: a clip copied after the hand-off -> search results with it; otherwise the Cari
 *      page with the search field focused + keyboard (same path as re-tapping the Cari tab).
 */
public final class Nv147Rc {
    static final String TAG = "Nv147Rc";

    static void strings() {}

    static {
        Nv105T.p("rc147_sing_sub", "Google / YouTube song search, then Copy the title (or Share → NovarioN)", "Pencarian lagu Google / YouTube, lalu Salin judulnya (atau Bagikan → NovarioN)",
                "Recherche Google / YouTube, puis Copier le titre (ou Partager → NovarioN)", "Google / YouTube dalkeresés, majd Másold a címet (vagy Megosztás → NovarioN)",
                "Google / YouTube の曲検索 → 曲名をコピー（または 共有 → NovarioN）", "Google / YouTube 歌曲搜尋，然後複製歌名（或 分享 → NovarioN）");
        Nv105T.p("rc147_google", "Google song search opened — hum or sing there", "Pencarian lagu Google dibuka — senandungkan/nyanyikan di sana",
                "Recherche de titres Google ouverte — fredonnez ou chantez-y", "Megnyílt a Google dalkeresés — ott dúdolj vagy énekelj",
                "Google の曲検索を開きました — そこでハミングまたは歌ってください", "已開啟 Google 歌曲搜尋 — 在那裡哼唱或唱歌");
        Nv105T.p("rc147_yt", "YouTube opened — tap the mic and sing or hum", "YouTube dibuka — ketuk mic lalu nyanyikan/senandungkan",
                "YouTube ouvert — touchez le micro et chantez ou fredonnez", "Megnyílt a YouTube — koppints a mikrofonra, és énekelj vagy dúdolj",
                "YouTube を開きました — マイクをタップして歌うかハミング", "已開啟 YouTube — 點麥克風然後唱或哼");
        Nv105T.p("rc147_share_hint", "Once found: tap Copy on the title (or long-press it → Copy), then come back to NovarioN — it searches by itself. Or Share → NovarioN. Nothing copied? NovarioN asks you to say the title.",
                "Setelah ketemu: ketuk Salin judulnya (atau tekan lama → Salin), lalu kembali ke NovarioN — langsung dicari. Atau Bagikan → NovarioN. Tidak menyalin? NovarioN memintamu menyebut judulnya.",
                "Une fois trouvé : touchez Copier sur le titre (ou appui long → Copier), puis revenez dans NovarioN — la recherche démarre seule. Ou Partager → NovarioN. Rien copié ? NovarioN vous demande de dire le titre.",
                "Ha megvan: koppints a cím Másolás gombjára (vagy nyomd hosszan → Másolás), majd térj vissza a NovarioN-be — magától keres. Vagy Megosztás → NovarioN. Nem másoltál? A NovarioN megkér, hogy mondd ki a címet.",
                "見つかったら：曲名の「コピー」をタップ（または長押し → コピー）して NovarioN に戻ると自動で検索。または 共有 → NovarioN。コピーしなかった場合は曲名を言うよう求められます。",
                "找到後：點歌名的「複製」（或長按 → 複製），再回到 NovarioN — 會自動搜尋。或 分享 → NovarioN。沒有複製？NovarioN 會請你說出歌名。");
        Nv105T.p("rc147_back_empty", "Type the song title — or share it from Google: Share → NovarioN", "Ketik judul lagunya — atau dari Google: Bagikan → NovarioN",
                "Tapez le titre — ou depuis Google : Partager → NovarioN", "Írd be a dal címét — vagy a Google-ből: Megosztás → NovarioN",
                "曲名を入力 — または Google で「共有」→ NovarioN", "輸入歌名 — 或在 Google 點「分享」→ NovarioN");
        Nv105T.p("rc147_clip", "Searching the copied text: %s", "Mencari teks yang disalin: %s", "Recherche du texte copié : %s",
                "A másolt szöveg keresése: %s", "コピーしたテキストで検索：%s", "正在搜尋已複製的文字：%s");
        Nv105T.p("rc147_reading", "Reading the shared link…", "Membaca tautan yang dibagikan…", "Lecture du lien partagé…",
                "A megosztott link olvasása…", "共有リンクを読み込み中…", "正在讀取分享的連結…");
        Nv105T.p("rc147_none", "No song title in the shared text — type it in search", "Tidak ada judul lagu di teks yang dibagikan — ketik di kolom cari",
                "Aucun titre dans le texte partagé — tapez-le dans la recherche", "Nincs dalcím a megosztott szövegben — írd be a keresőbe",
                "共有テキストに曲名がありません — 検索に入力してください", "分享的文字中沒有歌名 — 請在搜尋中輸入");
    }

    // 1.11 vc48 (B+C): in-app mic on return
    static {
        Nv105T.p("rc148_say", "Say the song title", "Sebut judulnya", "Dites le titre", "Mondd ki a dal címét", "曲名を言ってください", "請說出歌名");
        Nv105T.p("rc148_say_ex", "e.g. “Faded Alan Walker” — or tap Cancel to type it", "Contoh: “Faded Alan Walker” — atau ketuk Batal untuk mengetik",
                "ex. « Faded Alan Walker » — ou touchez Annuler pour le taper", "pl. „Faded Alan Walker” — vagy koppints a Mégse gombra a gépeléshez",
                "例：「Faded Alan Walker」— 入力する場合はキャンセル", "例如「Faded Alan Walker」— 或點取消改用輸入");
        Nv105T.p("rc148_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("rc148_type", "Type the song title", "Ketik judul lagunya", "Tapez le titre", "Írd be a dal címét", "曲名を入力してください", "請輸入歌名");
    }

    static String t(String k) { return Nv105T.t(k); }

    static volatile WeakReference<NavHostController> NAV = new WeakReference<NavHostController>(null);

    static NavHostController nav() {
        NavHostController n = NAV.get();
        if (n == null) n = Nv146Rc.nav();
        return n;
    }

    // ================================================================== (a) share target
    /**
     * First statement of MainActivity.handleDeepLinkIntent(Intent, NavHostController). true = handled (the old method
     * returns), false = old code continues (with the intent possibly cleaned to the bare link). Never throws.
     */
    public static boolean share(Activity a, Intent i, NavHostController nav) {
        try {
            if (i == null || !Intent.ACTION_SEND.equals(i.getAction())) return false;
            String text = null, subject = null;
            try { text = i.getStringExtra(Intent.EXTRA_TEXT); } catch (Throwable ignored) {}
            if (text == null) { try { CharSequence cs = i.getCharSequenceExtra(Intent.EXTRA_TEXT); if (cs != null) text = cs.toString(); } catch (Throwable ignored) {} }
            try { subject = i.getStringExtra(Intent.EXTRA_SUBJECT); } catch (Throwable ignored) {}
            if (text == null && subject == null) return false;
            // 256: TikTok/Instagram/YouTube dibagikan ke NovarioN = simpan audio
            // ke HP + putar + A-B loop (bukan cari/putar streaming). Platform lain
            // (Google/Spotify/plain text) tetap alur Kenali lagu di bawah.
            if (Nv256SharePure.supported(text)) {
                consume(i);
                HANDOFF_AT = 0;
                Nv256Share.handle(a, text, subject, false);
                return true;
            }
            if (nav != null) NAV = new WeakReference<NavHostController>(nav);
            // a share is the user's answer to the hand-off: never also run the "came back" auto search
            HANDOFF_AT = 0;
            final Nv147RcPure.Res r = Nv147RcPure.parse(text, subject);
            switch (r.kind) {
                case Nv147RcPure.PASS:
                    if (r.url != null && !r.url.equals(text)) {
                        i.putExtra(Intent.EXTRA_TEXT, r.url);
                        // Spotify / Deezer / Apple links: Nv116.deepLink only looks at getData()
                        try { String h = Nv147RcPure.host(r.url); if (Nv147RcPure.isMusicSvc(h)) i.setData(Uri.parse(r.url)); } catch (Throwable ignored) {}
                    } else if (r.url != null) {
                        try { if (Nv147RcPure.isMusicSvc(Nv147RcPure.host(r.url)) && i.getData() == null) i.setData(Uri.parse(r.url)); } catch (Throwable ignored) {}
                    }
                    return false;
                case Nv147RcPure.SEARCH:
                    consume(i);
                    results(r.query, r.label, Nv147RcPure.shareChips(r));
                    return true;
                case Nv147RcPure.EXPAND:
                    consume(i);
                    try { NvUtil.toast(t("rc147_reading")); } catch (Throwable ignored) {}
                    final String url = r.url;
                    NvUtil.NET.execute(new Runnable() { public void run() {
                        final String q = expand(url);
                        NvUtil.MAIN.post(new Runnable() { public void run() {
                            if (q != null) results(q, q, new ArrayList<Nv146RcPure.Chip>());
                            else searchPage(t("rc147_none"));
                        }});
                    }});
                    return true;
                default:
                    // plain text that is not a song (empty after cleaning): search page + hint instead of nothing
                    if (text != null && Nv147RcPure.urls(text).isEmpty() && !text.trim().isEmpty()) {
                        consume(i);
                        searchPage(t("rc147_none"));
                        return true;
                    }
                    return false;
            }
        } catch (Throwable e) {
            Log.w(TAG, "share", e);
            return false;
        }
    }

    static void consume(Intent i) {
        try { i.removeExtra(Intent.EXTRA_TEXT); i.removeExtra(Intent.EXTRA_SUBJECT); i.setData(null); i.setAction(Intent.ACTION_MAIN); } catch (Throwable ignored) {}
    }

    /** g.co/kgs/… or share.google/… -> google.com/search?…&q=… (max 4 redirect hops, no body read). */
    static String expand(String url) {
        String u = url;
        for (int hop = 0; hop < 4 && u != null; hop++) {
            String q = Nv147RcPure.param(u, "q");
            if (q != null && Nv147RcPure.isGoogle(Nv147RcPure.host(u))) {
                String c = Nv147RcPure.cap(Nv147RcPure.clean(Nv147RcPure.stripJunk(q)));
                if (!c.isEmpty()) return c;
            }
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL(u).openConnection();
                h.setInstanceFollowRedirects(false);
                h.setConnectTimeout(8000); h.setReadTimeout(8000);
                h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android " + Build.VERSION.RELEASE + ") NovarioN/1.10");
                int code = h.getResponseCode();
                String loc = h.getHeaderField("Location");
                if (code < 300 || code >= 400 || loc == null) return null;
                u = new URL(new URL(u), loc).toString();
            } catch (Throwable e) {
                Log.w(TAG, "expand", e);
                return null;
            } finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
        }
        return null;
    }

    // ================================================================== navigation
    static String route() {
        NavHostController n = nav();
        return n == null ? null : Nv146Rc.curRoute(n);
    }

    static boolean onRecognizer(String r) { return r != null && r.startsWith("recognition") && !r.startsWith("recognition_history"); }

    /** Main thread: NovarioN search results for q (+ "Pilihan pencarian suara" chips). The Kenali lagu panel is popped
     *  when it is on top; any other page stays in the back stack (Back returns to it). */
    static void results(final String q, final String label, final List<Nv146RcPure.Chip> chips) {
        Nv163Search.arm(Nv163SearchPure.SRC_YOUTUBE, false);   // r12: QS/recognition result = Search menu, not Jelajahi
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            NvUtil.MAIN.post(new Runnable() { public void run() { results(q, label, chips); } });
            return;
        }
        synchronized (Nv146Rc.LOCK) {
            List<Nv146RcPure.Chip> all = new ArrayList<Nv146RcPure.Chip>();
            all.add(new Nv146RcPure.Chip(label == null ? q : label, q));
            if (chips != null) all.addAll(chips);
            List<String> qs = new ArrayList<String>();
            for (Nv146RcPure.Chip c : all) qs.add(c.query);
            Nv146Rc.S_CHIPS = all; Nv146Rc.S_QUERIES = qs; Nv146Rc.S_AT = System.currentTimeMillis();
        }
        String rt;
        try { rt = SearchRoutes.resultRoute(q); } catch (Throwable e) { Log.w(TAG, "route", e); return; }
        NavHostController n = nav();
        try {
            if (n != null) {
                if (onRecognizer(Nv146Rc.curRoute(n))) n.popBackStack();
                NavHostController.navigate$default(n, rt, null, 6);
            } else Nv110Lib.go(rt);
        } catch (Throwable e) {
            Log.w(TAG, "results nav", e);
            try { Nv110Lib.go(rt); } catch (Throwable ignored) {}
        }
    }

    /** Main thread: the Cari page with the search field focused + keyboard (optional toast). */
    static void searchPage(String hint) {
        Nv163Search.arm(Nv163SearchPure.SRC_YOUTUBE, true);   // r12: open the Search menu (may bind the Jelajahi entry)
        if (hint != null) { try { NvUtil.toast(hint); } catch (Throwable ignored) {} }
        final NavHostController n = nav();
        try {
            if (n != null && onRecognizer(Nv146Rc.curRoute(n))) n.popBackStack();
        } catch (Throwable e) { Log.w(TAG, "pop", e); }
        boolean onSearch = n != null && "search_input".equals(Nv146Rc.curRoute(n));
        if (!onSearch) {
            try { if (!Nv113.goTab("search_input")) Nv110Lib.go("search_input"); } catch (Throwable e) { Log.w(TAG, "tab", e); }
        }
        // r18: guarded — the synthetic selected-tab focus click must not
        // trigger Nv163Search.tabTap teardown of the Search menu.
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() { Nv163Search.focusSearchGuarded(); } }, onSearch ? 120 : 450);
    }

    /** Same as re-tapping the selected Cari tab: SearchScreen bumps "scrollToTopCount" -> requestFocus + keyboard.show. */
    static void focusSearch() {
        try {
            NavHostController n = nav();
            if (n == null || !"search_input".equals(Nv146Rc.curRoute(n))) return;
            Function2 f = Nv113.NAV_CLICK;
            if (f != null) { f.invoke(Screens.Search.INSTANCE, Boolean.TRUE); return; }
            NavBackStackEntry e = n.impl.getCurrentBackStackEntry$navigation_runtime_release();
            if (e == null) return;
            SavedStateHandle h = e.getSavedStateHandle();
            Object o = h.get("scrollToTopCount");
            int c = o instanceof Integer ? (Integer) o : 0;
            h.set(Integer.valueOf(c + 1), "scrollToTopCount");
        } catch (Throwable e) { Log.w(TAG, "focus", e); }
    }

    // ================================================================== (b) back from Google / YouTube
    static volatile long HANDOFF_AT;
    static volatile boolean LOST;
    static volatile String CLIP_AT_HANDOFF;

    /** Nv146Rc panel, right after Google / YouTube was launched (NovarioN still has focus here). */
    static void markHandoff(Context c) {
        HANDOFF_AT = System.currentTimeMillis();
        LOST = false;
        CLIP_AT_HANDOFF = null;
        // API < 26 has no clip timestamp: remember the current text (no "pasted" toast before Android 12 anyway)
        if (Build.VERSION.SDK_INT < 26) {
            try {
                ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData cd = cm == null ? null : cm.getPrimaryClip();
                if (cd != null && cd.getItemCount() > 0) { CharSequence s = cd.getItemAt(0).coerceToText(c); CLIP_AT_HANDOFF = s == null ? null : s.toString(); }
            } catch (Throwable ignored) {}
        }
    }

    /** Nv146Rc panel onWindowFocusChanged. Lost focus after the hand-off -> remember; regained -> once, after a short
     *  delay (a Share → NovarioN that arrived meanwhile clears HANDOFF_AT and wins). */
    static void focus(final android.view.View panel, boolean has) {
        if (HANDOFF_AT == 0) return;
        if (!has) { LOST = true; return; }
        if (!Nv147RcPure.returnDue(HANDOFF_AT, LOST, System.currentTimeMillis())) {
            if (System.currentTimeMillis() - HANDOFF_AT > 15 * 60 * 1000L) HANDOFF_AT = 0;
            return;
        }
        final long at = HANDOFF_AT;
        panel.postDelayed(new Runnable() { public void run() {
            if (HANDOFF_AT != at || !panel.isAttachedToWindow() || !panel.hasWindowFocus()) return;
            HANDOFF_AT = 0; LOST = false;
            back(panel, at);
        }}, 900);
    }

    static void back(android.view.View panel, long at) {
        Context c = panel.getContext();
        Nv147RcPure.Res r = null;
        String shown = null;
        try {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipDescription d = cm.getPrimaryClipDescription();
                long ts = 0;
                if (Build.VERSION.SDK_INT >= 26 && d != null) ts = d.getTimestamp();
                boolean text = d != null && (d.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) || d.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML));
                // only read the clip itself when it is new text (avoids Android 12+'s "pasted" toast for old clips)
                boolean fresh = Build.VERSION.SDK_INT >= 26 ? ts >= at : true;
                if (text && fresh) {
                    ClipData cd = cm.getPrimaryClip();
                    if (cd != null && cd.getItemCount() > 0) {
                        CharSequence s = cd.getItemAt(0).coerceToText(c);
                        if (s != null) { shown = s.toString(); r = Nv147RcPure.clipQuery(shown, ts, at, CLIP_AT_HANDOFF); }
                    }
                }
            }
        } catch (Throwable e) { Log.w(TAG, "clip", e); }
        if (r != null && r.kind == Nv147RcPure.SEARCH) {
            try { NvUtil.toast(Nv105T.f("rc147_clip", r.label)); } catch (Throwable ignored) {}
            results(r.query, r.label, Nv147RcPure.shareChips(r));
            return;
        }
        if (r != null && r.kind == Nv147RcPure.PASS && r.url != null) {
            // copied YouTube / Spotify / NovarioN link -> same handling as sharing it
            try {
                Activity a = NvCtx.activity();
                if (a != null) {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(r.url));
                    i.setClassName(a, "com.metrolist.music.MainActivity"); // explicit: singleTask -> onNewIntent -> handleDeepLinkIntent
                    a.startActivity(i);
                    return;
                }
            } catch (Throwable e) { Log.w(TAG, "clip link", e); }
        }
        if (r != null && r.kind == Nv147RcPure.EXPAND) {
            final String url = r.url;
            NvUtil.NET.execute(new Runnable() { public void run() {
                final String q = expand(url);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (q != null) results(q, q, new ArrayList<Nv146RcPure.Chip>()); else searchPage(t("rc147_back_empty"));
                }});
            }});
            return;
        }
        // 1.11 (C): nothing fresh copied -> the in-app mic "Sebut judulnya" (panel has focus, so the mic is allowed)
        boolean alive = panel instanceof Nv146Rc.Panel && panel.isAttachedToWindow();
        if (Nv147RcPure.backAction(Nv147RcPure.NONE, alive) == Nv147RcPure.BACK_SAY) {
            try { ((Nv146Rc.Panel) panel).sayTitle(); return; } catch (Throwable e) { Log.w(TAG, "say", e); }
        }
        searchPage(t("rc147_back_empty"));
    }
}
