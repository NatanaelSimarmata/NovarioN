package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.navigation.NavHostController;
import com.metrolist.innertube.models.PlaylistItem;
import com.metrolist.innertube.pages.HomePage;
import com.metrolist.music.constants.LibraryFilter;
import com.metrolist.music.ui.screens.library.LibraryEditorialKt;
import com.metrolist.music.ui.screens.library.LibraryTabState;
import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.10 item 4 (Nova 08:19-08:42): Perpustakaan = personal collection dashboard (tasks/tugas110-perpustakaan-mockup.jpg),
 * following the app theme. Order: header + search, Smart Downloads card, quick access (6 tiles), Mix & Rekomendasi
 * (account mixes seen on Home), Playlist saya, Aktivitas Perpustakaan, Koleksi lainnya. The top chip row is gone; the list
 * screens (Playlist/Lagu/Album/Artis/Podcast) get a small "‹ Perpustakaan" header instead (sorting, grid, + stay there).
 * Data: read-only queries on song.db on a worker thread; no new permissions.
 */
public final class Nv110Lib {
    private Nv110Lib() {}

    static {
        Nv105T.p("lb110_sub", "Your music collection", "Koleksi musik kamu", "Votre collection musicale", "A zenegyűjteményed", "あなたの音楽コレクション", "你的音樂收藏");
        Nv105T.p("lb110_search", "Search your library…", "Cari di perpustakaanmu…", "Rechercher dans votre bibliothèque…", "Keresés a könyvtárban…", "ライブラリを検索…", "搜尋你的音樂庫…");
        Nv105T.p("lb110_quick", "Quick access", "Akses cepat", "Accès rapide", "Gyors elérés", "クイックアクセス", "快速存取");
        Nv105T.p("lb110_pl", "Playlists", "Playlist", "Playlists", "Lejátszási listák", "プレイリスト", "播放清單");
        Nv105T.p("lb110_songs", "Songs", "Lagu", "Titres", "Dalok", "曲", "歌曲");
        Nv105T.p("lb110_albums", "Albums", "Album", "Albums", "Albumok", "アルバム", "專輯");
        Nv105T.p("lb110_artists", "Artists", "Artis", "Artistes", "Előadók", "アーティスト", "歌手");
        Nv105T.p("lb110_fav", "Favourites", "Favorit", "Favoris", "Kedvencek", "お気に入り", "最愛");
        Nv105T.p("lb110_dl", "Downloads", "Unduhan", "Téléchargements", "Letöltések", "ダウンロード", "下載");
        Nv105T.p("lb110_mix", "Mix & Recommendations", "Mix & Rekomendasi", "Mix & recommandations", "Mixek és ajánlások", "ミックス & おすすめ", "合輯與推薦");
        Nv105T.p("lb110_mypl", "My playlists", "Playlist saya", "Mes playlists", "Saját listáim", "マイプレイリスト", "我的播放清單");
        Nv105T.p("lb110_all", "See all", "Lihat semua", "Tout voir", "Összes", "すべて表示", "查看全部");
        Nv105T.p("lb110_songs_n", "%d songs", "%d lagu", "%d titres", "%d dal", "%d 曲", "%d 首歌曲");
        Nv105T.p("lb110_act", "Library activity", "Aktivitas Perpustakaan", "Activité de la bibliothèque", "Könyvtár-aktivitás", "ライブラリのアクティビティ", "音樂庫動態");
        Nv105T.p("lb110_last", "Last added", "Terakhir ditambahkan", "Dernier ajout", "Utoljára hozzáadva", "最近追加", "最近加入");
        Nv105T.p("lb110_dlc", "Downloaded songs", "Lagu diunduh", "Titres téléchargés", "Letöltött dalok", "ダウンロード済みの曲", "已下載歌曲");
        Nv105T.p("lb110_upd", "Recently updated playlists", "Playlist baru diperbarui", "Playlists récemment mises à jour", "Nemrég frissített listák", "最近更新したプレイリスト", "最近更新的播放清單");
        Nv105T.p("lb110_none", "Nothing yet", "Belum ada", "Rien pour l'instant", "Még semmi", "まだありません", "暫時沒有");
        Nv105T.p("lb110_more", "More collections", "Koleksi lainnya", "Autres collections", "További gyűjtemények", "その他のコレクション", "更多收藏");
        Nv105T.p("lb110_top", "My top 70", "Teratas saya 70", "Mon top 70", "Saját top 70", "マイトップ 70", "我的前 70");   // 1.22 vc33 task 3; 1.06 vc43: 70 (Nova 15:35)
        Nv105T.p("lb143_navfail", "Couldn't open the page, try again", "Gagal membuka halaman, coba lagi", "Impossible d'ouvrir la page, réessayez", "Nem sikerült megnyitni az oldalt, próbáld újra", "ページを開けませんでした。もう一度お試しください", "無法開啟頁面，請再試一次");
        Nv105T.p("lb110_device", "Local music", "Musik lokal", "Musique locale", "Helyi zene", "ローカル音楽", "本機音樂");
        Nv105T.p("lb110_hist", "History", "Riwayat", "Historique", "Előzmények", "履歴", "記錄");
        Nv105T.p("lb110_up", "Uploaded", "Diunggah", "Importés", "Feltöltött", "アップロード済み", "已上傳");
        Nv105T.p("lb110_pod", "Podcasts", "Podcast", "Podcasts", "Podcastok", "ポッドキャスト", "Podcast");
        Nv105T.p("lb110_month", "Monthly top", "Terpopuler Bulanan", "Top du mois", "Havi top", "月間トップ", "每月熱門");
        Nv105T.p("lb110_week", "Weekly top", "Terpopuler Mingguan", "Top de la semaine", "Heti top", "週間トップ", "每週熱門");
        Nv105T.p("lb110_back", "Library", "Perpustakaan", "Bibliothèque", "Könyvtár", "ライブラリ", "音樂庫");
        Nv105T.p("lb110_stats", "Stats", "Statistik", "Statistiques", "Statisztika", "統計", "統計");   // 1.02 vc39 home: Perpustakaan entry = just "Statistik" (Runtutan moved to Akun)
        Nv105T.p("lb110_add", "Add", "Tambah", "Ajouter", "Hozzáadás", "追加", "新增");
        Nv105T.p("lb110_sd_d", "Download songs automatically to listen offline", "Unduh lagu otomatis untuk didengar offline", "Téléchargez automatiquement pour écouter hors ligne", "Dalok automatikus letöltése offline hallgatáshoz", "曲を自動でダウンロードしてオフライン再生", "自動下載歌曲以離線收聽");
    }

    static String t(String k) { return Nv105T.t(k); }

    /** 1.06 vc43: length of "Teratas Saya" (was 100, Nova 2026-12-10 15:35). Smali side: patch133/134 "70". */
    static final int TOP_N = 70;

    static volatile WeakReference<NavHostController> NAV = new WeakReference<NavHostController>(null);
    static volatile LibraryTabState TABS;
    static volatile boolean REDIR;
    static volatile WeakReference<Dash> CUR = new WeakReference<Dash>(null);

    // ================================================================== compose hooks
    static final Function1 DASH_FACTORY = new Function1() { public Object invoke(Object o) { Dash d = new Dash((Context) o); CUR = new WeakReference<Dash>(d); return d; } };
    static final Function1 DASH_UPDATE = new Function1() { public Object invoke(Object o) { try { ((Dash) o).reload(); } catch (Throwable ignored) {} return Unit.INSTANCE; } };
    static final Function1 TABS_FACTORY = new Function1() { public Object invoke(Object o) { return new Back((Context) o); } };
    static final Function1 TABS_UPDATE = new Function1() { public Object invoke(Object o) { try { ((Back) o).bind(); } catch (Throwable ignored) {} return Unit.INSTANCE; } };

    static void grabTabs(Composer composer) {
        try {
            Object o = ((GapComposer) composer).consume(LibraryEditorialKt.LocalLibraryTabs);
            if (o instanceof LibraryTabState) TABS = (LibraryTabState) o;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "110 lib tabs", t); }
    }

    /** Replaces the body of LibraryMixScreen (the "Semua / Library" view). */
    public static void dash(NavHostController nav, Composer composer) {
        if (nav != null) {
            NAV = new WeakReference<NavHostController>(nav);
            try { Nv106Sp.NAV = new WeakReference<NavHostController>(nav); } catch (Throwable ignored) {}
        }
        grabTabs(composer);
        AndroidView_androidKt.AndroidView(DASH_FACTORY, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), DASH_UPDATE, composer, 0, 0);
    }

    /** Replaces the body of LibraryTabsFromScope (title + chip row in the list screens). */
    public static void tabs(Composer composer) {
        grabTabs(composer);
        try {
            LibraryTabState s0 = TABS;
            if (s0 != null && s0.current == LibraryFilter.PLAYLISTS && !REDIR) {
                REDIR = true;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    try { LibraryTabState s = TABS; if (s != null && s.onSelect != null) s.onSelect.invoke(LibraryFilter.LIBRARY); } catch (Throwable ignored) {}
                    Nv120Pl.openLibrary(NvCtx.activity());
                    NvUtil.MAIN.postDelayed(new Runnable() { public void run() { REDIR = false; } }, 800);
                }});
            }
        } catch (Throwable ignored) {}
        GapComposer g = (GapComposer) composer;
        if (TABS == null) {
            g.startReplaceGroup(0x4e564c31);
        } else {
            g.startReplaceGroup(0x4e564c32);
            AndroidView_androidKt.AndroidView(TABS_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), TABS_UPDATE, composer, 0, 0);
        }
        g.end(false);
    }

    static void select(LibraryFilter f) {
        if (f == LibraryFilter.PLAYLISTS) { Nv120Pl.openLibrary(NvCtx.activity()); return; } // 1.20 task 2: Spotify-style "Playlist Kamu"
        try {
            LibraryTabState s = TABS;
            if (s != null && s.onSelect != null) s.onSelect.invoke(f);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "110 lib select", t); }
    }

    static volatile String lastRoute;
    static volatile long lastGoAt;

    /**
     * 1.06 vc43 lib: navigation from our own Views. Runs on the main thread, uses the Perpustakaan NavHostController (fallback
     * Nv120Pg.navc), ignores a double fire of the same route within 700 ms (own click + decor hotspot) and shows a short
     * toast instead of failing silently (vc42: exceptions were only logged). A navigate() that did not change the
     * current entry (dead controller) also gets the toast.
     */
    static void go(final String route) {
        if (route == null) return;
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            NvUtil.MAIN.post(new Runnable() { public void run() { go(route); } });
            return;
        }
        long now = android.os.SystemClock.uptimeMillis();
        if (route.equals(lastRoute) && now - lastGoAt < 700) return;
        lastRoute = route; lastGoAt = now;
        NavHostController n = NAV.get();
        if (n == null) { try { n = Nv120Pg.navc(); } catch (Throwable ignored) {} }
        if (n == null) { goFailed(route, null); return; }
        final String before = entryId(n);
        try {
            NavHostController.navigate$default(n, route, null, 6);
        } catch (Throwable t) { goFailed(route, t); return; }
        final NavHostController fn = n;
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            String after = entryId(fn);
            if (before != null && before.equals(after)) goFailed(route, null);
        }}, 600);
    }

    static String entryId(NavHostController n) {
        try { androidx.navigation.NavBackStackEntry e = n.impl.getCurrentBackStackEntry$navigation_runtime_release(); return e == null ? null : e.id; }
        catch (Throwable t) { return null; }
    }

    static void goFailed(String route, Throwable t) {
        Log.w(NvCtx.TAG, "110 lib nav failed " + route, t);
        lastRoute = null;
        try { NvUtil.toast(t("lb143_navfail")); } catch (Throwable ignored) {}
    }

    // ================================================================== colours / helpers
    static boolean dark(Context c) { try { return NvUtil.dark(c); } catch (Throwable t) { return true; } }
    // 1.11 item 2: tiles/cards use the theme card colour (same as the Pengaturan cards); text contrasts with what it sits on
    static int pageC(Context c) { return Nv111.pageArgb(dark(c) ? 0xFF101018 : 0xFFF4F4F4); }
    static int fg(Context c) { return Nv111.on(pageC(c)); }
    static int fg2(Context c) { return Nv111.onV(pageC(c)); }
    static int cardC(Context c) { return Nv111.cardArgb(dark(c) ? 0xFF24282E : 0xFFE6E8EC); }
    static int cfg(Context c) { return Nv111.on(cardC(c)); }
    static int cfg2(Context c) { return Nv111.onV(cardC(c)); }
    static int lineC(Context c) { return Nv111.lum(cardC(c)) < 0.5f ? 0x26FFFFFF : 0x1A000000; }
    static int acc() { return Nv110W.accent(); }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable box(Context c, int fill, float r, int stroke) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(fill);
        g.setCornerRadius(dp(c, r));
        if (stroke != 0) g.setStroke(Math.max(1, dp(c, 1)), stroke);
        return g;
    }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(col);
        t.setSingleLine(false);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static TextView one(Context c, String s, float sp, int col, boolean bold) {
        TextView t = tv(c, s, sp, col, bold);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    // ================================================================== data
    static final class Pl { String id, name, thumb; int count; long upd; }
    static final class Mix { String id, title, thumb, sub; }
    static final class Data {
        int liked, downloaded, uploaded, songs = -1, albums = -1, artists = -1, local = -1;
        String lastTitle, lastThumb;
        boolean hasWeekly, hasMonthly, loggedIn, spotify;
        final List<Pl> pls = new ArrayList<Pl>();
        final List<Mix> mixes = new ArrayList<Mix>();
    }

    static Data load(Context c) {
        Data d = new Data();
        SQLiteDatabase db = null;
        try {
            File f = c.getDatabasePath("song.db");
            try { Nv153FixDl.healOnce(); } catch (Throwable ignored) {}   // 1.23 r2 task 17 (off main: load runs on NET)
            try { Nv153FixArt.kick(0); } catch (Throwable ignored) {}   // 1.23 r2 task 23 (gated: max every 6 h)
            try { Nv114Artists.repair(); } catch (Throwable ignored) {}   // 237 artis disukai anti-hilang
            if (f.exists()) {
                db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
                d.liked = count(db, "SELECT COUNT(*) FROM song WHERE liked = 1");
                d.downloaded = count(db, "SELECT COUNT(*) FROM song WHERE " + Nv153FixDlPure.DL_WHERE);   // 1.23 r2 task 17: real downloads only (cached-by-playback rows excluded)
                d.uploaded = count(db, "SELECT COUNT(*) FROM song WHERE isUploaded = 1");
                d.songs = countE(db, "SELECT COUNT(*) FROM song WHERE inLibrary IS NOT NULL");
                d.albums = countE(db, "SELECT COUNT(*) FROM album WHERE bookmarkedAt IS NOT NULL");
                d.artists = countE(db, "SELECT COUNT(*) FROM artist WHERE bookmarkedAt IS NOT NULL");
                d.local = countE(db, "SELECT COUNT(*) FROM song WHERE isLocal = 1");
                Cursor k = db.rawQuery("SELECT title, thumbnailUrl FROM song WHERE inLibrary IS NOT NULL OR likedDate IS NOT NULL "
                        + "ORDER BY MAX(IFNULL(inLibrary, 0), IFNULL(likedDate, 0)) DESC LIMIT 1", null);
                try { if (k.moveToFirst()) { d.lastTitle = k.getString(0); d.lastThumb = k.getString(1); } } finally { k.close(); }
                d.hasWeekly = count(db, "SELECT COUNT(*) FROM playlist WHERE id = 'LP_WEEKLY_MOST'") > 0;
                d.hasMonthly = count(db, "SELECT COUNT(*) FROM playlist WHERE id = 'LP_MONTHLY_MOST'") > 0;
                k = db.rawQuery("SELECT p.id, p.name, p.thumbnailUrl, p.remoteSongCount, "
                        + "(SELECT COUNT(*) FROM playlist_song_map m WHERE m.playlistId = p.id), "
                        + "(SELECT s.thumbnailUrl FROM playlist_song_map m JOIN song s ON s.id = m.songId WHERE m.playlistId = p.id ORDER BY m.position LIMIT 1), "
                        + "MAX(IFNULL(p.lastUpdateTime, 0), IFNULL(p.createdAt, 0), IFNULL(p.bookmarkedAt, 0)) "
                        + "FROM playlist p WHERE p.id NOT LIKE 'LP\\_%' ESCAPE '\\' ORDER BY 7 DESC LIMIT 30", null);
                try {
                    while (k.moveToNext()) {
                        Pl p = new Pl();
                        p.id = k.getString(0); p.name = k.getString(1);
                        p.thumb = k.isNull(2) ? k.getString(5) : k.getString(2);
                        int local = k.getInt(4);
                        p.count = local > 0 ? local : (k.isNull(3) ? 0 : k.getInt(3));
                        p.upd = k.getLong(6);
                        d.pls.add(p);
                    }
                } finally { k.close(); }
            }
        } catch (Throwable t) {
            Log.w(NvCtx.TAG, "110 lib db", t);
        } finally { if (db != null) try { db.close(); } catch (Throwable ignored) {} }
        try { d.loggedIn = Nv105.loggedIn(c); } catch (Throwable ignored) {}
        try { d.spotify = Boolean.TRUE.equals(com.metrolist.music.spotify.SpotifySession.connected.getValue()); } catch (Throwable ignored) {}
        if (d.loggedIn) d.mixes.addAll(mixes());
        return d;
    }

    /** 1.12: -1 on error (treated as \"not empty\" so no false (+) button). */
    static int countE(SQLiteDatabase db, String q) {
        Cursor k = null;
        try { k = db.rawQuery(q, null); return k.moveToFirst() ? k.getInt(0) : -1; }
        catch (Throwable t) { return -1; }
        finally { if (k != null) k.close(); }
    }

    static int count(SQLiteDatabase db, String q) {
        Cursor k = null;
        try { k = db.rawQuery(q, null); return k.moveToFirst() ? k.getInt(0) : 0; }
        catch (Throwable t) { return 0; }
        finally { if (k != null) k.close(); }
    }

    // ---- account mixes: remembered from the Home feed (My Supermix, Discover Mix, New Release Mix, My Mix N)
    static final String MIX_PREF = "nv110_mixes";

    /** Called from Nv105Home.process with the raw Home sections. Cheap: a few string checks. */
    public static void noteHome(List in) {
        try {
            if (in == null) return;
            JSONArray arr = new JSONArray();
            java.util.HashSet<String> seen = new java.util.HashSet<String>();
            for (Object o : in) {
                if (!(o instanceof HomePage.Section)) continue;
                List items = ((HomePage.Section) o).items;
                if (items == null) continue;
                for (Object it : items) {
                    if (!(it instanceof PlaylistItem)) continue;
                    PlaylistItem p = (PlaylistItem) it;
                    String id = p.id, title = p.title;
                    if (id == null || title == null || !id.startsWith("RD")) continue;
                    String lt = title.toLowerCase(java.util.Locale.ROOT);
                    if (!(lt.contains("mix") || lt.contains("supermix"))) continue;
                    if (!seen.add(id)) continue;
                    JSONObject j = new JSONObject();
                    j.put("id", id); j.put("t", title);
                    if (p.thumbnail != null) j.put("th", p.thumbnail);
                    if (p.songCountText != null) j.put("s", p.songCountText);
                    else if (p.description != null) j.put("s", p.description);
                    arr.put(j);
                    if (arr.length() >= 10) break;
                }
                if (arr.length() >= 10) break;
            }
            if (arr.length() == 0) return; // keep the last known list (Home pages without mixes)
            NvCtx.prefs().edit().putString(MIX_PREF, arr.toString()).apply();
        } catch (Throwable t) { Log.w(NvCtx.TAG, "110 note mixes", t); }
    }

    static List<Mix> mixes() {
        List<Mix> out = new ArrayList<Mix>();
        try {
            String s = NvCtx.prefs().getString(MIX_PREF, null);
            if (s == null) return out;
            JSONArray a = new JSONArray(s);
            for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i);
                Mix m = new Mix();
                m.id = j.optString("id"); m.title = j.optString("t"); m.thumb = j.optString("th", null); m.sub = j.optString("s", null);
                out.add(m);
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "110 mixes", t); }
        return out;
    }

    // ================================================================== dashboard view
    static final class Dash extends FrameLayout {
        final ScrollView sv;
        final LinearLayout col;
        long loadedAt;
        int insetTop, insetBot;

        Dash(Context c) {
            super(c);
            try { NvCtx.init(c); } catch (Throwable ignored) {}
            sv = new ScrollView(c);
            sv.setVerticalScrollBarEnabled(false);
            sv.setClipToPadding(false);
            sv.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
            addView(sv, new FrameLayout.LayoutParams(-1, -1));
            setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets in) {
                    insetTop = in.getSystemWindowInsetTop();
                    insetBot = in.getSystemWindowInsetBottom();
                    pad();
                    return in;
                }
            });
            pad();
            build(new Data());
        }

        void pad() {
            Context c = getContext();
            int top = insetTop > 0 ? insetTop : statusBar(c);
            col.setPadding(0, top + dp(c, 8), 0, Math.max(insetBot, 0) + dp(c, 330));
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            requestApplyInsets();
            reload();
        }

        @Override public void onWindowFocusChanged(boolean has) {
            super.onWindowFocusChanged(has);
            if (has) reload();
        }

        void reload() {
            long now = System.currentTimeMillis();
            if (now - loadedAt < 1500) return;
            loadedAt = now;
            final Context c = getContext().getApplicationContext();
            NvUtil.NET.execute(new Runnable() { public void run() {
                final Data d = load(c);
                NvUtil.MAIN.post(new Runnable() { public void run() { try { build(d); } catch (Throwable t) { Log.w(NvCtx.TAG, "110 lib build", t); } } });
            }});
        }

        void build(Data d) {
            Context c = getContext();
            int scroll = sv.getScrollY();
            col.removeAllViews();
            int side = dp(c, 16); final float S = 16f;
            // 1 header + search
            LinearLayout head = new LinearLayout(c);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setPadding(side, 0, side, 0);
            head.addView(new Ico(c, "bars", acc()), new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)));
            LinearLayout ht = new LinearLayout(c);
            ht.setOrientation(LinearLayout.VERTICAL);
            ht.addView(one(c, t("lb110_back"), 30f, fg(c), true));
            ht.addView(one(c, t("lb110_sub"), 14f, fg2(c), false));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1f);
            hl.leftMargin = dp(c, 12);
            head.addView(ht, hl);
            View hist = new Ico(c, "clock", fg(c));
            hist.setOnClickListener(new OnClickListener() { public void onClick(View v) { go("history"); } });
            // 1.12 (1): the hidden Compose top bar covers this icon -> decor hotspot forwards the tap
            Nv112.hot(hist, new Runnable() { public void run() { go("history"); } });
            hist.setContentDescription(t("lb110_hist"));
            head.addView(hist, new LinearLayout.LayoutParams(dp(c, 40), dp(c, 40)));
            col.addView(head);

            LinearLayout search = new LinearLayout(c);
            search.setGravity(Gravity.CENTER_VERTICAL);
            search.setPadding(dp(c, 16), 0, dp(c, 16), 0);
            search.setBackground(box(c, cardC(c), 26, lineC(c)));
            search.addView(new Ico(c, "search", cfg2(c)), new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
            TextView sh = one(c, t("lb110_search"), 15f, cfg2(c), false);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, -2, 1f);
            sl.leftMargin = dp(c, 12);
            search.addView(sh, sl);
            search.setOnClickListener(new OnClickListener() { public void onClick(View v) { try { Nv106Sp.openLibSearch(); } catch (Throwable t) { Log.w(NvCtx.TAG, "110 lib search", t); } } });
            col.addView(search, lp(c, -1, dp(c, 52), S, 14, S, 0));

            // 2 Smart Downloads card
            boolean on = false;
            try { on = Nv105Dl.on(); } catch (Throwable ignored) {}
            LinearLayout sd = new LinearLayout(c);
            sd.setGravity(Gravity.CENTER_VERTICAL);
            sd.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
            GradientDrawable sg = new Nv225Gd(GradientDrawable.Orientation.TL_BR, new int[]{Nv111.mix(cardC(c), acc() | 0xFF000000, 0.22f), cardC(c)});
            sg.setCornerRadius(dp(c, 22));
            sg.setStroke(Math.max(1, dp(c, 1)), alpha(acc(), 0x88));
            sd.setBackground(sg);
            FrameLayout sic = new FrameLayout(c);
            sic.setBackground(box(c, alpha(acc(), 0x40), 18, 0));
            Ico dli = new Ico(c, "download", cfg(c));
            FrameLayout.LayoutParams dil = new FrameLayout.LayoutParams(dp(c, 34), dp(c, 34), Gravity.CENTER);
            sic.addView(dli, dil);
            sd.addView(sic, new LinearLayout.LayoutParams(dp(c, 64), dp(c, 64)));
            LinearLayout st = new LinearLayout(c);
            st.setOrientation(LinearLayout.VERTICAL);
            LinearLayout tr = new LinearLayout(c);
            tr.setGravity(Gravity.CENTER_VERTICAL);
            tr.addView(one(c, t("sd_title"), 17f, cfg(c), true));
            TextView badge = one(c, t(on ? "sd_on" : "sd_off"), 11.5f, on ? 0xFFFFFFFF : cfg2(c), true);
            badge.setPadding(dp(c, 9), dp(c, 2), dp(c, 9), dp(c, 3));
            badge.setBackground(box(c, on ? 0xFF22A55A : lineC(c), 12, 0));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
            bl.leftMargin = dp(c, 8);
            tr.addView(badge, bl);
            st.addView(tr);
            TextView sdd = tv(c, t("lb110_sd_d"), 13f, cfg2(c), false);
            sdd.setPadding(0, dp(c, 3), 0, 0);
            st.addView(sdd);
            LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(0, -2, 1f);
            stl.leftMargin = dp(c, 14);
            sd.addView(st, stl);
            sd.addView(new Ico(c, "chev", cfg(c)), new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
            sd.setOnClickListener(new OnClickListener() { public void onClick(View v) { try { Nv105Dl.show(v.getContext()); } catch (Throwable t) { Log.w(NvCtx.TAG, "110 sd", t); } } });
            col.addView(sd, lp(c, -1, -2, S, 14, S, 0));

            // 3 quick access
            col.addView(title(c, t("lb110_quick"), null, null), lp(c, -1, -2, S, 20, S, 8));
            // 1.13 (5): row 1 WITH (+): Artis, Album, Lagu; row 2 WITHOUT (+): Di perangkat, Favorit, Unduhan
            LinearLayout q = new LinearLayout(c);
            q.setPadding(side - dp(c, 3), 0, side - dp(c, 3), 0);
            // 1.14 (1): Artis (+) is always there and opens the in-app artist picker (never Jelajahi)
            q.addView(tile(c, "person", t("lb110_artists"), 0, d.artists <= 0, new Runnable() { public void run() { select(LibraryFilter.ARTISTS); } },
                    new Runnable() { public void run() { Nv114Artists.open(c); } }, true), new LinearLayout.LayoutParams(0, dp(c, 78), 1f));
            // 205 (Nova 14:33): Album tile removed from Akses cepat, replaced by Playlist -> Playlist Kamu
            q.addView(tile(c, "addpl", Nv105T.t("pl120_title_short"), 0, false, new Runnable() { public void run() { select(LibraryFilter.PLAYLISTS); } },
                    new Runnable() { public void run() { select(LibraryFilter.PLAYLISTS); } }), new LinearLayout.LayoutParams(0, dp(c, 78), 1f));
            q.addView(tile(c, "note", t("lb110_songs"), 0, d.songs == 0, new Runnable() { public void run() { select(LibraryFilter.SONGS); } },
                    new Runnable() { public void run() { Nv112.searchWith(Nv112.F_SONGS); } }), new LinearLayout.LayoutParams(0, dp(c, 78), 1f));
            col.addView(q);
            LinearLayout q2 = new LinearLayout(c);
            q2.setPadding(side - dp(c, 3), dp(c, 6), side - dp(c, 3), 0);
            q2.addView(tile(c, "phone", t("lb110_device"), 0, new Runnable() { public void run() { go("local_songs"); } }), new LinearLayout.LayoutParams(0, dp(c, 78), 1f));
            q2.addView(tile(c, "heart", t("lb110_fav"), d.liked, new Runnable() { public void run() { go("auto_playlist/liked"); } }), new LinearLayout.LayoutParams(0, dp(c, 78), 1f));
            View dlTile = tile(c, "download", t("lb110_dl"), d.downloaded, new Runnable() { public void run() { go("auto_playlist/downloaded"); } });
            try { Nv144Of.markLib(dlTile); } catch (Throwable t144) {}   // 1.07 vc44 off: accent ring + "Offline" chip on this same tile while offline (no 2nd entry)
            q2.addView(dlTile, new LinearLayout.LayoutParams(0, dp(c, 78), 1f));
            col.addView(q2);

            // 4 Mix & Rekomendasi (account mixes; hidden when none / logged out)
            if (!d.mixes.isEmpty()) {
                col.addView(title(c, t("lb110_mix"), null, null), lp(c, -1, -2, S, 22, S, 8));
                HorizontalScrollView hs = new HorizontalScrollView(c);
                hs.setHorizontalScrollBarEnabled(false);
                LinearLayout row = new LinearLayout(c);
                row.setPadding(side, 0, side, 0);
                for (final Mix m : d.mixes) {
                    row.addView(mixCard(c, m), lp(c, dp(c, 176), dp(c, 132), 0, 0, 10, 0));
                }
                hs.addView(row);
                col.addView(hs);
            }

            // 6 Aktivitas Perpustakaan
            col.addView(title(c, t("lb110_act"), null, null), lp(c, -1, -2, S, 22, S, 8));
            LinearLayout act = new LinearLayout(c);
            act.setOrientation(LinearLayout.VERTICAL);
            act.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
            act.setBackground(box(c, cardC(c), 20, lineC(c)));
            act.addView(actRow(c, "plus", t("lb110_last"), d.lastTitle != null ? d.lastTitle : t("lb110_none"), d.lastThumb));
            act.addView(actRow(c, "download", t("lb110_dlc"), Nv105T.f("lb110_songs_n", d.downloaded), null));
            col.addView(act, lp(c, -1, -2, S, 0, S, 0));

            // 7 Koleksi lainnya (icons)
            col.addView(title(c, t("lb110_more"), null, null), lp(c, -1, -2, S, 22, S, 8));
            List<Object[]> more = new ArrayList<Object[]>();
            more.add(new Object[]{"trend", t("lb110_top"), "top_playlist/" + TOP_N});
            more.add(new Object[]{"upload", t("lb110_up"), "auto_playlist/uploaded"});
            more.add(new Object[]{"mic", t("lb110_pod"), null});
            more.add(new Object[]{"chart", t("lb110_stats"), "stats"});
            if (d.spotify) more.add(new Object[]{"circle", "Spotify", "spotify"});
            LinearLayout grid = null;
            for (int i = 0; i < more.size(); i++) {
                if (i % 4 == 0) {
                    grid = new LinearLayout(c);
                    grid.setPadding(side - dp(c, 3), i == 0 ? 0 : dp(c, 6), side - dp(c, 3), 0);
                    col.addView(grid);
                }
                final Object[] e = more.get(i);
                grid.addView(tile(c, (String) e[0], (String) e[1], 0, new Runnable() { public void run() {
                    if (e[2] == null) select(LibraryFilter.PODCASTS); else go((String) e[2]);
                } }), new LinearLayout.LayoutParams(0, dp(c, 84), 1f));
            }
            if (grid != null) for (int i = more.size() % 4; i > 0 && i < 4; i++) grid.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
            // 1.22: "Buat Proyek ( + )" at the very bottom of Perpustakaan
            try { col.addView(Nv122.libCard(c, cardC(c), cfg(c), cfg2(c), lineC(c), acc()), lp(c, -1, -2, S, 22, S, 0)); } catch (Throwable t122) {}
            // r25 task 5: social video downloader directly below "Buat Proyek"
            try { col.addView(Nv181Dl.libCard(c, cardC(c), cfg(c), cfg2(c), lineC(c), acc()), lp(c, -1, -2, S, 14, S, 24)); } catch (Throwable t181) {}
            final int sy = scroll;
            sv.post(new Runnable() { public void run() { sv.scrollTo(0, sy); } });
        }

        View title(Context c, String s, String more, final Runnable r) {
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(one(c, s, 19f, fg(c), true), new LinearLayout.LayoutParams(0, -2, 1f));
            if (more != null) {
                TextView m = one(c, more + "  \u203A", 14f, acc(), false);
                m.setPadding(dp(c, 8), dp(c, 4), 0, dp(c, 4));
                m.setOnClickListener(new OnClickListener() { public void onClick(View v) { r.run(); } });
                row.addView(m);
            }
            return row;
        }

        View tile(Context c, String icon, String label, int badge, boolean empty, final Runnable r) {
            return tile(c, icon, label, badge, empty, r, r);
        }

        /** 1.12 (6): empty -> a (+) badge; tapping the tile opens the matching picker (add) instead. */
        View tile(Context c, String icon, String label, int badge, boolean empty, final Runnable r, final Runnable add) {
            return tile(c, icon, label, badge, empty, r, add, false);
        }

        View tile(Context c, String icon, String label, int badge, boolean empty, final Runnable r, final Runnable add, boolean alwaysPlus) {
            View v = tile(c, icon, label, badge, empty ? add : r);
            if ((empty || alwaysPlus) && v instanceof FrameLayout) {
                TextView pl = one(c, "+", 16f, Nv111.on(acc() | 0xFF000000), true);
                pl.setGravity(Gravity.CENTER);
                GradientDrawable g = new Nv225Gd();
                g.setShape(GradientDrawable.OVAL); g.setColor(acc() | 0xFF000000);
                pl.setBackground(g);
                FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(dp(c, 24), dp(c, 24), Gravity.TOP | Gravity.END);
                bl.topMargin = dp(c, 5); bl.rightMargin = dp(c, 8);
                pl.setContentDescription(t("lb110_add") + " " + label);
                final Runnable fa = add;
                pl.setOnClickListener(new OnClickListener() { public void onClick(View x) { fa.run(); } });
                ((FrameLayout) v).addView(pl, bl);
            }
            return v;
        }

        View tile(Context c, String icon, String label, int badge, final Runnable r) {
            FrameLayout w = new FrameLayout(c);
            w.setPadding(dp(c, 3), 0, dp(c, 3), 0);
            LinearLayout t = new LinearLayout(c);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setBackground(box(c, cardC(c), 18, lineC(c)));
            t.addView(new Ico(c, icon, acc()), new LinearLayout.LayoutParams(dp(c, 28), dp(c, 28)));
            TextView l = one(c, label, 12.5f, cfg(c), false);
            l.setGravity(Gravity.CENTER);
            l.setPadding(dp(c, 4), dp(c, 5), dp(c, 4), 0);
            t.addView(l, new LinearLayout.LayoutParams(-1, -2));
            w.addView(t, new FrameLayout.LayoutParams(-1, -1));
            if (badge > 0) {
                TextView b = one(c, badge > 999 ? "999+" : String.valueOf(badge), 10.5f, 0xFFFFFFFF, true);
                b.setPadding(dp(c, 6), dp(c, 1), dp(c, 6), dp(c, 2));
                b.setBackground(box(c, acc() | 0xFF000000, 10, 0));
                FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
                bl.topMargin = dp(c, 4); bl.rightMargin = dp(c, 7);
                w.addView(b, bl);
            }
            t.setOnClickListener(new OnClickListener() { public void onClick(View v) { r.run(); } });
            t.setContentDescription(label);
            return w;
        }

        View mixCard(Context c, final Mix m) {
            FrameLayout f = new FrameLayout(c);
            f.setBackground(box(c, cardC(c), 18, lineC(c)));
            f.setClipToOutline(true);
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (m.thumb != null) NvUtil.image(iv, m.thumb, dp(c, 180));
            f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            View sh = new View(c);
            sh.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x00000000, 0x22000000, 0xCC000000}));
            f.addView(sh, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(c, 12), 0, dp(c, 12), dp(c, 10));
            tx.addView(one(c, m.title, 15f, 0xFFFFFFFF, true));
            if (m.sub != null && m.sub.length() > 0) tx.addView(one(c, m.sub, 12f, 0xCCFFFFFF, false));
            f.addView(tx, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            f.setOnClickListener(new OnClickListener() { public void onClick(View v) { go("online_playlist/" + m.id); } });
            return f;
        }

        View plCard(Context c, final Pl p) {
            LinearLayout l = new LinearLayout(c);
            l.setOrientation(LinearLayout.VERTICAL);
            FrameLayout cov = new FrameLayout(c);
            cov.setBackground(box(c, cardC(c), 16, 0));
            cov.setClipToOutline(true);
            if (p.thumb != null) {
                ImageView iv = new ImageView(c);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                NvUtil.image(iv, p.thumb, dp(c, 128));
                cov.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            } else {
                cov.addView(new Ico(c, "note", acc()), new FrameLayout.LayoutParams(dp(c, 44), dp(c, 44), Gravity.CENTER));
            }
            l.addView(cov, new LinearLayout.LayoutParams(dp(c, 128), dp(c, 128)));
            TextView n = one(c, p.name, 14f, fg(c), true);
            n.setPadding(0, dp(c, 6), 0, 0);
            l.addView(n);
            l.addView(one(c, Nv105T.f("lb110_songs_n", p.count), 12.5f, fg2(c), false));
            l.setOnClickListener(new OnClickListener() { public void onClick(View v) { go("local_playlist/" + p.id); } });
            return l;
        }

        View actRow(Context c, String icon, String label, String value, String thumb) {
            LinearLayout r = new LinearLayout(c);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, dp(c, 8), 0, dp(c, 8));
            if (thumb != null) {
                ImageView iv = new ImageView(c);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackground(box(c, cardC(c), 8, 0));
                iv.setClipToOutline(true);
                NvUtil.image(iv, thumb, dp(c, 40));
                r.addView(iv, new LinearLayout.LayoutParams(dp(c, 36), dp(c, 36)));
            } else {
                FrameLayout ic = new FrameLayout(c);
                ic.setBackground(box(c, alpha(acc(), 0x33), 10, 0));
                ic.addView(new Ico(c, icon, acc()), new FrameLayout.LayoutParams(dp(c, 20), dp(c, 20), Gravity.CENTER));
                r.addView(ic, new LinearLayout.LayoutParams(dp(c, 36), dp(c, 36)));
            }
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(one(c, label, 12.5f, cfg2(c), false));
            tx.addView(one(c, value, 14.5f, cfg(c), false));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
            tl.leftMargin = dp(c, 12);
            r.addView(tx, tl);
            return r;
        }
    }

    static int alpha(int col, int a) { return (col & 0x00FFFFFF) | ((a & 255) << 24); }

    static int statusBar(Context c) {
        try {
            int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
            return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 24);
        } catch (Throwable t) { return dp(c, 24); }
    }

    /** w/h in px (or -1/-2); margins in dp. */
    static LinearLayout.LayoutParams lp(Context c, int w, int h, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.leftMargin = dp(c, l); p.topMargin = dp(c, t); p.rightMargin = dp(c, r); p.bottomMargin = dp(c, b);
        return p;
    }

    // ================================================================== list-screen header ("‹ Perpustakaan · Playlist")
    static final class Back extends LinearLayout {
        final TextView title;
        Back(Context c) {
            super(c);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(c, 8), dp(c, 6), dp(c, 16), dp(c, 6));
            TextView arrow = tv(c, "\u2039", 30f, fg(c), false);
            arrow.setPadding(dp(c, 8), 0, dp(c, 10), dp(c, 3));
            addView(arrow);
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(one(c, t("lb110_back"), 12.5f, fg2(c), false));
            title = one(c, "", 24f, fg(c), true);
            tx.addView(title);
            addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            setOnClickListener(new OnClickListener() { public void onClick(View v) { select(LibraryFilter.LIBRARY); } });
            bind();
        }

        void bind() {
            LibraryTabState s = TABS;
            String k = "lb110_back";
            if (s != null && s.current != null) {
                switch (s.current.ordinal()) {
                    case 0: k = "lb110_songs"; break;
                    case 1: k = "lb110_artists"; break;
                    case 2: k = "lb110_albums"; break;
                    case 3: k = "lb110_pl"; break;
                    case 4: k = "lb110_pod"; break;
                    default: k = "lb110_back";
                }
            }
            title.setText(t(k));
            title.setTextColor(fg(getContext()));
        }

        /** Keep clear of the status bar when the list scrolls this header to the very top of the screen. */
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            post(new Runnable() { public void run() {
                try {
                    int[] xy = new int[2];
                    getLocationOnScreen(xy);
                    int sb = statusBar(getContext());
                    if (xy[1] < sb) setPadding(getPaddingLeft(), sb - Math.max(0, xy[1]) + dp(getContext(), 6), getPaddingRight(), getPaddingBottom());
                } catch (Throwable ignored) {}
            }});
        }
    }

    // ================================================================== simple line icons (no software layers)
    static final class Ico extends View {
        final String kind; final int col;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        final RectF r = new RectF();
        Ico(Context c, String kind, int col) { super(c); this.kind = kind; this.col = col; }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()), u = s / 24f;
            c.save();
            c.translate((getWidth() - s) / 2f, (getHeight() - s) / 2f);
            p.setColor(col);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f * u);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            path.reset();
            switch (kind) {
                case "bars": { float[] hs = {6, 12, 18, 10, 15, 7}; p.setStrokeWidth(2.4f * u); for (int i = 0; i < hs.length; i++) { float x = (3 + i * 3.6f) * u; c.drawLine(x, (12 - hs[i] / 2) * u, x, (12 + hs[i] / 2) * u, p); } break; }
                case "clock": c.drawCircle(12 * u, 12 * u, 9 * u, p); path.moveTo(12 * u, 7 * u); path.lineTo(12 * u, 12 * u); path.lineTo(15.5f * u, 14 * u); c.drawPath(path, p); break;
                case "search": c.drawCircle(10.5f * u, 10.5f * u, 6.5f * u, p); c.drawLine(15.5f * u, 15.5f * u, 20.5f * u, 20.5f * u, p); break;
                case "download": path.moveTo(12 * u, 4 * u); path.lineTo(12 * u, 15 * u); path.moveTo(7.5f * u, 10.5f * u); path.lineTo(12 * u, 15 * u); path.lineTo(16.5f * u, 10.5f * u); path.moveTo(5 * u, 19.5f * u); path.lineTo(19 * u, 19.5f * u); c.drawPath(path, p); break;
                case "upload": path.moveTo(12 * u, 15 * u); path.lineTo(12 * u, 4 * u); path.moveTo(7.5f * u, 8.5f * u); path.lineTo(12 * u, 4 * u); path.lineTo(16.5f * u, 8.5f * u); path.moveTo(5 * u, 19.5f * u); path.lineTo(19 * u, 19.5f * u); c.drawPath(path, p); break;
                case "chev": path.moveTo(9 * u, 6 * u); path.lineTo(15 * u, 12 * u); path.lineTo(9 * u, 18 * u); c.drawPath(path, p); break;
                case "plus": c.drawLine(6 * u, 12 * u, 18 * u, 12 * u, p); c.drawLine(12 * u, 6 * u, 12 * u, 18 * u, p); break;
                case "list": for (int i = 0; i < 3; i++) { float y = (7 + i * 5) * u; c.drawLine(9 * u, y, 20 * u, y, p); c.drawPoint(4.5f * u, y, p); } p.setStyle(Paint.Style.FILL); for (int i = 0; i < 3; i++) c.drawCircle(4.5f * u, (7 + i * 5) * u, 1.3f * u, p); break;
                case "note": path.moveTo(9 * u, 17 * u); path.lineTo(9 * u, 5 * u); path.lineTo(19 * u, 3.5f * u); path.lineTo(19 * u, 15 * u); c.drawPath(path, p); p.setStyle(Paint.Style.FILL); c.drawCircle(6.5f * u, 17.5f * u, 2.8f * u, p); c.drawCircle(16.5f * u, 15.5f * u, 2.8f * u, p); break;
                case "disc": c.drawCircle(12 * u, 12 * u, 9 * u, p); c.drawCircle(12 * u, 12 * u, 2.5f * u, p); r.set(6 * u, 6 * u, 18 * u, 18 * u); c.drawArc(r, 200, 60, false, p); break;
                case "person": c.drawCircle(12 * u, 8 * u, 4 * u, p); r.set(4.5f * u, 13.5f * u, 19.5f * u, 27 * u); c.drawArc(r, 180, 180, false, p); break;
                case "heart": p.setStyle(Paint.Style.FILL); path.moveTo(12 * u, 20 * u); path.cubicTo(2 * u, 13.5f * u, 3 * u, 4.5f * u, 8 * u, 4.5f * u); path.cubicTo(10 * u, 4.5f * u, 11.3f * u, 5.8f * u, 12 * u, 7.2f * u); path.cubicTo(12.7f * u, 5.8f * u, 14 * u, 4.5f * u, 16 * u, 4.5f * u); path.cubicTo(21 * u, 4.5f * u, 22 * u, 13.5f * u, 12 * u, 20 * u); path.close(); c.drawPath(path, p); break;
                case "trend": path.moveTo(3 * u, 17 * u); path.lineTo(9 * u, 11 * u); path.lineTo(13 * u, 15 * u); path.lineTo(21 * u, 7 * u); path.moveTo(15.5f * u, 7 * u); path.lineTo(21 * u, 7 * u); path.lineTo(21 * u, 12.5f * u); c.drawPath(path, p); break;
                case "phone": r.set(6.5f * u, 2.5f * u, 17.5f * u, 21.5f * u); c.drawRoundRect(r, 2.5f * u, 2.5f * u, p); c.drawLine(10.5f * u, 18.5f * u, 13.5f * u, 18.5f * u, p); break;
                case "mic": r.set(9 * u, 3 * u, 15 * u, 14 * u); c.drawRoundRect(r, 3 * u, 3 * u, p); r.set(5.5f * u, 5 * u, 18.5f * u, 17 * u); c.drawArc(r, 20, 140, false, p); c.drawLine(12 * u, 17 * u, 12 * u, 21 * u, p); break;
                case "chart": c.drawLine(5 * u, 20 * u, 5 * u, 13 * u, p); c.drawLine(10 * u, 20 * u, 10 * u, 6 * u, p); c.drawLine(15 * u, 20 * u, 15 * u, 10 * u, p); c.drawLine(20 * u, 20 * u, 20 * u, 4 * u, p); break;
                case "circle": c.drawCircle(12 * u, 12 * u, 9 * u, p); r.set(7 * u, 9 * u, 17 * u, 13 * u); c.drawArc(r, 200, 140, false, p); r.set(8 * u, 12 * u, 16 * u, 15.5f * u); c.drawArc(r, 200, 140, false, p); break;
                default: c.drawCircle(12 * u, 12 * u, 8 * u, p);
            }
            c.restore();
        }
    }
}
