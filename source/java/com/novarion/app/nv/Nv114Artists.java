package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.metrolist.music.MainActivity;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.ArtistEntity;
import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.14 item 1: Perpustakaan > Akses cepat > Artis (+) -> full-screen artist picker inside the app
 * (like Spotify "Pilih artis lain yang kamu suka"): big title, search bar, 3-column grid of round photos + names,
 * tap = check mark + saved to Perpustakaan > Artis (bookmarkedAt), tap again = removed, last tile "Artis lain yang mungkin
 * kamu suka" loads more (YouTube Music "Fans might also like" of artists you play / picked), floating "Selesai".
 * Never navigates anywhere (no Jelajahi, no artist page).
 * Suggestions: 1) your most-played artists from song.db (play time), 2) YTM related artists of those / of picks,
 * 3) fallback: YTM artist search for popular music in your content country. Search bar = YTM artist search.
 */
public final class Nv114Artists {
    private Nv114Artists() {}

    static final String TAG = NvCtx.TAG;

    static {
        Nv105T.p("ar114_title", "Choose artists you like.", "Pilih artis yang kamu suka.", "Choisissez les artistes que vous aimez.", "Válaszd ki a kedvenc előadóidat.", "好きなアーティストを選んでください。", "揀選你鍾意嘅歌手。");
        Nv105T.p("ar114_search", "Search", "Cari", "Rechercher", "Keresés", "検索", "搜尋");
        Nv105T.p("ar114_more", "More artists you might like", "Artis lain yang mungkin kamu suka", "D'autres artistes que vous pourriez aimer", "További előadók, akik tetszhetnek", "おすすめのアーティストをもっと見る", "更多你可能鍾意嘅歌手");
        Nv105T.p("ar114_done", "Done", "Selesai", "Terminé", "Kész", "完了", "完成");
        Nv105T.p("ar114_none", "No artists found", "Artis tidak ditemukan", "Aucun artiste trouvé", "Nincs találat", "アーティストが見つかりません", "搵唔到歌手");
        Nv105T.p("ar114_err", "Could not load artists", "Gagal memuat artis", "Impossible de charger les artistes", "Nem sikerült betölteni az előadókat", "アーティストを読み込めませんでした", "未能載入歌手");
        Nv105T.p("ar114_added", "%d artists added to Library", "%d artis ditambahkan ke Perpustakaan", "%d artistes ajoutés à la bibliothèque", "%d előadó hozzáadva a Könyvtárhoz", "%d 組のアーティストをライブラリに追加しました", "已加入 %d 位歌手到資料庫");
    }

    static final class A { String id, name, thumb; boolean on; }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }

    // ------------------------------------------------------------------ data
    static MusicDatabase db() {
        try {
            Activity a = NvCtx.activity();
            if (a instanceof MainActivity) return ((MainActivity) a).database;
        } catch (Throwable ignored) {}
        return null;
    }

    // ------------------------------------------------------------------ 253 anti-hilang (kambuh lagi 2026-12-16)
    // Akar kambuh: (1) SyncUtils asli (sync langganan artis YTM / full sync) meng-unbookmark
    // artis lokal yang tidak ada di langganan YTM — artis picker memang bukan langganan YTM,
    // apalagi akun YouTube beda/kosong; (2) cadangan prefs 237 hanya diisi picker, artis dari
    // halaman artis / impor YTM / restore server tidak pernah masuk prefs; (3) repair hanya
    // jalan saat Perpustakaan dibuka, sync YTM sesudahnya mengosongkan lagi; (4) pulih-dari-
    // server hanya terpicu bila likes+playlist kosong, artis saja hilang tidak pernah pulih.
    // Fix: prefs = union semua sumber (harvest DB->prefs + prefs->DB dua arah, commit, lock),
    // repair dipanggil di semua jalur baca/tulis artis, trigger server khusus artis di
    // Nv139Sync. Hapus artis yang disengaja lewat picker ini (toggle off menghapus prefs);
    // unbookmark di tempat lain dianggap hilang dan dipulihkan (prioritas Nova: tidak hilang).
    // 257 (kambuh di 1.33, video Nova): repair saja tidak cukup — full sync YTM yang
    // terpicu refresh Perpustakaan/Beranda selesai SESUDAH repair load dan mengosongkan
    // Artis lagi dalam ~1 dtk. patch257.py menetralkan unbookmark di SyncUtils itu
    // sendiri (sync artis jadi union-only); di sini simpan picker dibuat serial (SAVE_Q)
    // + repair penutup sesudah "Selesai". Lihat NOTES-257-artis.md.
    static final String KEY = "nv237_artists";   // [id, name, thumb, bookmarkedAtLocalMs]
    static final Object LOCK = new Object();
    static volatile long lastRepairMs;

    // 257: picker saves run on ONE thread, FIFO. Dulu pool SOC 6 thread: simpan
    // async balapan dengan reload Perpustakaan sesudah "Selesai" (jumlah artis
    // sempat kurang, mis. 2 dari 3) dan repair bisa menyela di tengah toggle-off
    // lalu menghidupkan lagi artis yang sengaja dihapus. Antrean serial ini juga
    // membuat repair penutup di Picker.after() selalu jalan sesudah semua simpan.
    static final java.util.concurrent.ExecutorService SAVE_Q =
            java.util.concurrent.Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "nv257-artist-save");
                    t.setDaemon(true);
                    return t;
                }
            });

    static long nowLocal() {
        long n = System.currentTimeMillis();
        return n + java.util.TimeZone.getDefault().getOffset(n);
    }

    /** id -> [id, name, thumb, at] dari prefs (format lama 3 kolom diterima, at=0). */
    static LinkedHashMap<String, String[]> readPrefs() {
        LinkedHashMap<String, String[]> m = new LinkedHashMap<String, String[]>();
        try {
            org.json.JSONArray arr = new org.json.JSONArray(NvCtx.prefs().getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONArray x = arr.optJSONArray(i);
                if (x == null || x.optString(0).length() == 0) continue;
                m.put(x.optString(0), new String[]{x.optString(0), x.optString(1), x.optString(2),
                        String.valueOf(x.optLong(3, 0))});
            }
        } catch (Throwable t) { Log.w(TAG, "253 artist readPrefs", t); }
        return m;
    }

    /** commit(), bukan apply(): pilihan tidak boleh hilang bila proses mati sesudah toggle. */
    static void writePrefs(LinkedHashMap<String, String[]> m) {
        try {
            org.json.JSONArray out = new org.json.JSONArray();
            for (String[] x : m.values())
                out.put(new org.json.JSONArray().put(x[0]).put(x[1] == null ? "" : x[1])
                        .put(x[2] == null ? "" : x[2]).put(lng(x[3])));
            NvCtx.prefs().edit().putString(KEY, out.toString()).commit();
        } catch (Throwable t) { Log.w(TAG, "253 artist writePrefs", t); }
    }

    static long lng(String s) { try { return s == null ? 0 : Long.parseLong(s); } catch (Throwable t) { return 0; } }

    /** Union dua JSON prefs (Cadangkan restore): tidak pernah menyusut. */
    public static String unionJson(String cur, String inc) {
        try {
            LinkedHashMap<String, String[]> m = new LinkedHashMap<String, String[]>();
            for (String src : new String[]{inc, cur}) {   // cur menang nama/foto/at
                if (src == null || src.length() == 0) continue;
                org.json.JSONArray arr = new org.json.JSONArray(src);
                for (int i = 0; i < arr.length(); i++) {
                    org.json.JSONArray x = arr.optJSONArray(i);
                    if (x == null || x.optString(0).length() == 0) continue;
                    String[] old = m.get(x.optString(0));
                    String name = x.optString(1), th = x.optString(2);
                    long at = x.optLong(3, 0);
                    if (old != null) {
                        if (name.length() == 0) name = old[1];
                        if (th.length() == 0) th = old[2];
                        if (at <= 0) at = lng(old[3]);
                    }
                    m.put(x.optString(0), new String[]{x.optString(0), name, th, String.valueOf(at)});
                }
            }
            org.json.JSONArray out = new org.json.JSONArray();
            for (String[] x : m.values())
                out.put(new org.json.JSONArray().put(x[0]).put(x[1]).put(x[2]).put(lng(x[3])));
            return out.toString();
        } catch (Throwable t) { Log.w(TAG, "253 artist union", t); return cur == null ? "[]" : cur; }
    }

    /** Bookmark / unbookmark. SQL lewat koneksi Room (Nv120.w) supaya layar asli refresh,
     *  dan hanya bookmarkedAt yang diubah — update(entity) lama menimpa nama/foto/channelId/
     *  isLocal/isPodcastChannel/cachedPageJson baris yang sudah ada. Background thread. */
    static boolean save(A a, boolean on) {
        long nowL = nowLocal();
        boolean ok;
        if (on) {
            ok = Nv120.w(new String[]{
                    "INSERT OR IGNORE INTO artist (id, name, thumbnailUrl, channelId, lastUpdateTime, bookmarkedAt, isLocal, isPodcastChannel) VALUES (?, ?, ?, ?, ?, ?, 0, 0)",
                    "UPDATE artist SET bookmarkedAt = COALESCE(bookmarkedAt, ?), channelId = COALESCE(channelId, ?), name = CASE WHEN name IS NULL OR name = '' THEN ? ELSE name END, thumbnailUrl = COALESCE(thumbnailUrl, ?) WHERE id = ?"},
                    new Object[][]{{a.id, a.name == null ? "" : a.name, a.thumb, a.id, nowL, nowL},
                            {nowL, a.id, a.name == null ? "" : a.name, a.thumb, a.id}});
        } else {
            ok = Nv120.w1("UPDATE artist SET bookmarkedAt = NULL WHERE id = ?", a.id);
        }
        if (!ok) {   // fallback jalur lama (Room entity) bila SQL gagal total
            MusicDatabase d = db();
            if (d == null) return false;
            LocalDateTime now = LocalDateTime.now();
            ArtistEntity e = new ArtistEntity(a.id, a.name == null ? "" : a.name, a.thumb, a.id, now, on ? now : null, false, false, null);
            if (on) d.insert(e);
            d.update(e);
        }
        persist(a, on);          // 237/253 cadangan persisten anti-hilang
        return true;
    }

    static void persist(A a, boolean on) {
        synchronized (LOCK) {
            try {
                LinkedHashMap<String, String[]> m = readPrefs();
                if (on) {
                    String[] old = m.get(a.id);
                    long at = old != null && lng(old[3]) > 0 ? lng(old[3]) : nowLocal();
                    m.put(a.id, new String[]{a.id, a.name == null ? "" : a.name,
                            a.thumb == null ? (old == null ? "" : old[2]) : a.thumb, String.valueOf(at)});
                } else m.remove(a.id);
                writePrefs(m);
                try { Nv139Sync.noteArtCount(m.size()); } catch (Throwable ignored) {}
            } catch (Throwable t) { Log.w(TAG, "253 artist persist", t); }
        }
    }

    /**
     * Off main. Dua arah, union saja (tidak pernah menghapus):
     *  DB bookmarked -> prefs (menangkap halaman artis / impor YTM / restore server /
     *  sebelum reset ganti akun), lalu prefs -> DB (memulihkan yang di-unbookmark
     *  SyncUtils YTM / reset / restore Cadangkan lama). Tulis hanya bila ada beda.
     */
    public static void repair() {   // signature ()V dipertahankan (pemanggil smali lama)
        synchronized (LOCK) {
            try {
                lastRepairMs = System.currentTimeMillis();
                LinkedHashMap<String, String[]> m = readPrefs();
                boolean prefsChanged = false;
                java.util.Set<String> inDb = new HashSet<String>();
                for (String[] r : Nv120.q("SELECT id, name, thumbnailUrl, bookmarkedAt FROM artist WHERE bookmarkedAt IS NOT NULL")) {
                    if (r[0] == null || r[0].length() == 0) continue;
                    inDb.add(r[0]);
                    String[] old = m.get(r[0]);
                    if (old == null) {
                        m.put(r[0], new String[]{r[0], r[1] == null ? "" : r[1],
                                r[2] == null ? "" : r[2], String.valueOf(lng(r[3]))});
                        prefsChanged = true;
                    } else {
                        if ((old[1] == null || old[1].length() == 0) && r[1] != null && r[1].length() > 0) { old[1] = r[1]; prefsChanged = true; }
                        if ((old[2] == null || old[2].length() == 0) && r[2] != null && r[2].length() > 0) { old[2] = r[2]; prefsChanged = true; }
                        if (lng(old[3]) <= 0 && lng(r[3]) > 0) { old[3] = r[3]; prefsChanged = true; }
                    }
                }
                if (prefsChanged) writePrefs(m);
                // prefs -> DB: hanya yang bookmark-nya hilang di DB
                java.util.List<String> sql = new ArrayList<String>();
                java.util.List<Object[]> args = new ArrayList<Object[]>();
                long nowL = nowLocal();
                for (String[] x : m.values()) {
                    if (inDb.contains(x[0])) continue;
                    long at = lng(x[3]) > 0 ? lng(x[3]) : nowL;
                    String th = x[2] == null || x[2].length() == 0 ? null : x[2];
                    String ch = x[0].startsWith("UC") ? x[0] : null;
                    sql.add("INSERT OR IGNORE INTO artist (id, name, thumbnailUrl, channelId, lastUpdateTime, bookmarkedAt, isLocal, isPodcastChannel) VALUES (?, ?, ?, ?, ?, ?, 0, 0)");
                    args.add(new Object[]{x[0], x[1] == null ? "" : x[1], th, ch, nowL, at});
                    sql.add("UPDATE artist SET bookmarkedAt = COALESCE(bookmarkedAt, ?), channelId = COALESCE(channelId, ?), name = CASE WHEN name IS NULL OR name = '' THEN ? ELSE name END, thumbnailUrl = COALESCE(thumbnailUrl, ?) WHERE id = ?");
                    args.add(new Object[]{at, ch, x[1] == null ? "" : x[1], th, x[0]});
                }
                if (!sql.isEmpty()) {
                    boolean ok = Nv120.w(sql.toArray(new String[0]), args.toArray(new Object[0][]));
                    Log.i(TAG, "253 artist repair restored=" + (sql.size() / 2) + " ok=" + ok + " prefs=" + m.size());
                }
            } catch (Throwable t) { Log.w(TAG, "253 artist repair", t); }
        }
    }

    /** Repair versi hemat untuk jalur foreground (mergeIfNeeded): maks 1x/60 dtk. */
    public static void repairThrottled() {
        if (System.currentTimeMillis() - lastRepairMs >= 60000L) repair();
    }

    static Set<String> bookmarked(Context c) {
        Set<String> s = new HashSet<String>();
        SQLiteDatabase db = null;
        try {
            File f = c.getDatabasePath("song.db");
            if (!f.exists()) return s;
            db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            Cursor k = db.rawQuery("SELECT id FROM artist WHERE bookmarkedAt IS NOT NULL", null);
            try { while (k.moveToNext()) s.add(k.getString(0)); } finally { k.close(); }
        } catch (Throwable t) { Log.w(TAG, "114 artists bm", t); }
        finally { if (db != null) try { db.close(); } catch (Throwable ignored) {} }
        return s;
    }

    /** Your artists: bookmarked first, then most played (YouTube channel ids only). */
    static List<A> local(Context c, Set<String> bm) {
        List<A> out = new ArrayList<A>();
        SQLiteDatabase db = null;
        try {
            File f = c.getDatabasePath("song.db");
            if (!f.exists()) return out;
            db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            Cursor k = db.rawQuery("SELECT a.id, a.name, a.thumbnailUrl, a.bookmarkedAt IS NOT NULL AS bm, "
                    + "IFNULL((SELECT SUM(s.totalPlayTime) FROM song_artist_map m JOIN song s ON s.id = m.songId WHERE m.artistId = a.id), 0) AS pt "
                    + "FROM artist a WHERE a.id LIKE 'UC%' AND a.isPodcastChannel = 0 AND (a.bookmarkedAt IS NOT NULL OR pt > 0) "
                    + "ORDER BY bm DESC, pt DESC LIMIT 60", null);
            try {
                while (k.moveToNext()) {
                    A a = new A(); a.id = k.getString(0); a.name = k.getString(1); a.thumb = k.getString(2); a.on = k.getInt(3) == 1;
                    if (a.name != null && a.name.length() > 0) out.add(a);
                }
            } finally { k.close(); }
        } catch (Throwable t) { Log.w(TAG, "114 artists local", t); }
        finally { if (db != null) try { db.close(); } catch (Throwable ignored) {} }
        return out;
    }

    /** YouTube Music artist page -> related artists ("Fans might also like" carousel). */
    static List<A> related(String artistId) throws Exception {
        JSONObject r = NvYtm.browse(artistId, null, null);
        return artistsIn(r);
    }

    static List<A> artistsIn(JSONObject r) {
        List<A> out = new ArrayList<A>();
        if (r == null) return out;
        List<JSONObject> rows = new ArrayList<JSONObject>();
        NvYtm.collect(r, "musicTwoRowItemRenderer", rows);
        for (JSONObject o : rows) {
            A a = fromRenderer(o);
            if (a != null) out.add(a);
        }
        return out;
    }

    static A fromRenderer(JSONObject o) {
        try {
            JSONObject ne = o.optJSONObject("navigationEndpoint");
            JSONObject be = ne == null ? null : ne.optJSONObject("browseEndpoint");
            String id = be == null ? null : be.optString("browseId", null);
            if (id == null || !id.startsWith("UC")) return null;
            A a = new A();
            a.id = id;
            a.name = NvYtm.firstRun(o.optJSONObject("title"));
            if (a.name == null || a.name.length() == 0) return null;
            a.thumb = bestThumb(o);
            return a;
        } catch (Throwable t) { return null; }
    }

    /** Largest thumbnail url anywhere under the renderer. */
    static String bestThumb(Object o) {
        String[] best = {null}; int[] w = {-1};
        bestThumb(o, best, w, 0);
        return best[0];
    }

    static void bestThumb(Object o, String[] best, int[] w, int depth) {
        if (o == null || depth > 12) return;
        if (o instanceof JSONObject) {
            JSONObject j = (JSONObject) o;
            JSONArray th = j.optJSONArray("thumbnails");
            if (th != null) {
                for (int i = 0; i < th.length(); i++) {
                    JSONObject x = th.optJSONObject(i);
                    if (x == null) continue;
                    int ww = x.optInt("width", 0);
                    String u = x.optString("url", null);
                    if (u != null && ww > w[0]) { w[0] = ww; best[0] = u; }
                }
                return;
            }
            JSONArray names = j.names();
            if (names == null) return;
            for (int i = 0; i < names.length(); i++) {
                String k = names.optString(i);
                if ("navigationEndpoint".equals(k) || "menu".equals(k)) continue;
                bestThumb(j.opt(k), best, w, depth + 1);
            }
        } else if (o instanceof JSONArray) {
            JSONArray a = (JSONArray) o;
            for (int i = 0; i < a.length(); i++) bestThumb(a.opt(i), best, w, depth + 1);
        }
    }

    /** YouTube Music charts (content country) -> "Top artists" rows; fallback suggestions for new users. */
    static List<A> charts() throws Exception {
        JSONObject r = NvYtm.browse("FEmusic_charts", null, null);
        List<A> out = new ArrayList<A>();
        List<JSONObject> rows = new ArrayList<JSONObject>();
        NvYtm.collect(r, "musicResponsiveListItemRenderer", rows);
        for (JSONObject o : rows) {
            try {
                JSONObject ne = o.optJSONObject("navigationEndpoint");
                JSONObject be = ne == null ? null : ne.optJSONObject("browseEndpoint");
                String id = be == null ? null : be.optString("browseId", null);
                if (id == null || !id.startsWith("UC")) continue;
                A a = new A(); a.id = id;
                JSONObject col = o.optJSONArray("flexColumns").optJSONObject(0).optJSONObject("musicResponsiveListItemFlexColumnRenderer");
                a.name = NvYtm.firstRun(col.optJSONObject("text"));
                a.thumb = bestThumb(o.opt("thumbnail"));
                if (a.name != null && a.name.length() > 0) out.add(a);
            } catch (Throwable ignored) {}
        }
        return out;
    }

    static List<A> search(String q) throws Exception {
        List<A> out = new ArrayList<A>();
        for (NvYtm.Item it : Nv113.searchArtists(q)) {
            if (it.id == null || it.title == null) continue;
            A a = new A(); a.id = it.id; a.name = it.title; a.thumb = it.thumb;
            out.add(a);
        }
        return out;
    }

    // ------------------------------------------------------------------ UI
    static void open(Context c0) {
        try { new Picker(NvCtx.activity() != null ? NvCtx.activity() : c0).show(); }
        catch (Throwable t) { Log.w(TAG, "114 picker", t); Toast.makeText(c0, t("ar114_err") + " (" + Nv114.exName(t) + ")", Toast.LENGTH_SHORT).show(); }
    }

    static final class Picker {
        final Context c;
        final Dialog d;
        final int page, fg, fg2, card, acc;
        final GridLayout grid;
        final TextView status;
        final EditText q;
        final Map<String, A> shown = new LinkedHashMap<String, A>();
        final Set<String> bm = new HashSet<String>();
        final List<String> seeds = new ArrayList<String>();   // artists whose related list is not fetched yet
        final Set<String> seeded = new HashSet<String>();
        int changed;
        boolean busy, searching;
        volatile boolean chartsDone;
        View moreTile;
        int cell;

        Picker(Context ctx) {
            c = ctx;
            Nv114.touch();
            d = new Dialog(c, android.R.style.Theme_DeviceDefault_NoActionBar);
            page = Nv110Lib.pageC(c); fg = Nv111.on(page); fg2 = Nv111.onV(page); card = Nv110Lib.cardC(c);
            acc = Nv110Lib.acc() | 0xFF000000;
            FrameLayout root = new FrameLayout(c);
            root.setBackgroundColor(page);
            ScrollView sv = new ScrollView(c);
            sv.setFillViewport(true);
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(c, 20), dp(c, 44), dp(c, 20), dp(c, 120));
            TextView title = new TextView(c);
            title.setText(t("ar114_title"));
            title.setTextSize(30f); title.setTypeface(Typeface.DEFAULT_BOLD); title.setTextColor(fg);
            title.setLineSpacing(0, 1.05f);
            col.addView(title);
            q = new EditText(c);
            q.setHint("\u2315  " + t("ar114_search"));
            q.setSingleLine(true); q.setTextColor(0xFF111111); q.setHintTextColor(0xFF555555);
            q.setTextSize(16f);
            q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            GradientDrawable qb = new Nv225Gd(); qb.setColor(0xFFFFFFFF); qb.setCornerRadius(dp(c, 6));
            q.setBackground(qb);
            q.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
            LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(-1, -2); ql.topMargin = dp(c, 18);
            col.addView(q, ql);
            status = new TextView(c);
            status.setTextColor(fg2); status.setTextSize(14f);
            status.setPadding(dp(c, 2), dp(c, 14), 0, dp(c, 4));
            status.setText(t("ak114_loading"));
            col.addView(status);
            grid = new GridLayout(c);
            grid.setColumnCount(3);
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.topMargin = dp(c, 6);
            col.addView(grid, gl);
            sv.addView(col);
            root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
            TextView done = new TextView(c);
            done.setText(t("ar114_done"));
            done.setTextSize(18f); done.setTypeface(Typeface.DEFAULT_BOLD); done.setTextColor(0xFF111111);
            done.setGravity(Gravity.CENTER);
            done.setPadding(dp(c, 48), dp(c, 14), dp(c, 48), dp(c, 14));
            GradientDrawable db = new Nv225Gd(); db.setColor(0xFFFFFFFF); db.setCornerRadius(dp(c, 30));
            done.setBackground(db);
            done.setElevation(dp(c, 8));
            FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            dl.bottomMargin = dp(c, 34);
            root.addView(done, dl);
            done.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
            d.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() { public void onCancel(android.content.DialogInterface x) { after(); } });
            q.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                public boolean onEditorAction(TextView v, int a, android.view.KeyEvent e) { doSearch(); return true; }
            });
            q.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int x) {}
                public void onTextChanged(CharSequence s, int a, int b, int x) {}
                public void afterTextChanged(Editable s) { if (s.length() == 0 && searching) { searching = false; rebuild(); } }
            });
            d.setContentView(root);
            int w = c.getResources().getDisplayMetrics().widthPixels - dp(c, 40);
            cell = w / 3;
        }

        void show() {
            d.show();
            try {
                d.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
                d.getWindow().setStatusBarColor(page);
                d.getWindow().setNavigationBarColor(page);
            } catch (Throwable ignored) {}
            loadFirst();
        }

        void finish() {
            try { d.dismiss(); } catch (Throwable ignored) {}
            after();
        }

        boolean afterDone;
        void after() {
            if (afterDone) return;
            afterDone = true;
            if (changed > 0) {
                try { Toast.makeText(c, Nv105T.f("ar114_added", bm.size()), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
            }
            // Perpustakaan dashboard counts / (+) badges
            try { Nv110Lib.Dash ds = Nv110Lib.CUR == null ? null : Nv110Lib.CUR.get(); if (ds != null) ds.reload(); } catch (Throwable ignored) {}
            // 257: sesudah SEMUA simpan picker selesai (antrean serial SAVE_Q),
            // tegaskan lagi prefs->DB lalu reload hitungan sekali lagi, supaya
            // jumlah Artis yang tampil = pilihan terakhir, bukan keadaan tengah
            // simpan. Toggle-off yang disengaja tidak hidup lagi: prefs-nya sudah
            // dihapus save() sebelum repair ini jalan.
            SAVE_Q.execute(new Runnable() { public void run() {
                try { repair(); } catch (Throwable ignored) {}
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    try { Nv110Lib.Dash ds = Nv110Lib.CUR == null ? null : Nv110Lib.CUR.get(); if (ds != null) ds.reload(); } catch (Throwable ignored) {}
                } });
            } });
        }

        void loadFirst() {
            busy = true;
            final Context ac = c.getApplicationContext();
            Nv114.SOC.execute(new Runnable() { public void run() {
                List<A> l = new ArrayList<A>();
                String err = null;
                repair();   // 253: pulihkan dulu sebelum membaca bookmark
                Set<String> b = bookmarked(ac);
                List<A> mine = local(ac, b);
                l.addAll(mine);
                List<String> sd = new ArrayList<String>();
                for (A a : mine) sd.add(a.id);
                try {
                    // first related batch from your top artist so new things show right away
                    if (!sd.isEmpty()) { l.addAll(related(sd.get(0))); }
                    if (l.size() < 12) l.addAll(charts());
                } catch (Throwable t) { err = Nv114.exName(t); Log.w(TAG, "114 artists first", t); }
                final List<A> fl = l; final List<String> fsd = sd; final Set<String> fb = b; final String fe = err;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    busy = false;
                    bm.addAll(fb);
                    seeds.addAll(fsd);
                    if (!fsd.isEmpty()) seeded.add(fsd.get(0));
                    add(fl);
                    rebuild();
                    if (shown.isEmpty()) status.setText(fe != null ? t("ar114_err") + " (" + fe + ")" : t("ar114_none"));
                } });
            }});
        }

        void add(List<A> l) {
            for (A a : l) {
                if (a == null || a.id == null) continue;
                if (shown.containsKey(a.id)) { Nv153FixArt.adoptThumb(shown.get(a.id), a.thumb); continue; }   // 1.23 r2 task 23
                a.on = bm.contains(a.id);
                shown.put(a.id, a);
            }
        }

        void loadMore() {
            if (busy) return;
            busy = true;
            if (moreTile != null) moreTile.setAlpha(0.5f);
            final List<String> todo = new ArrayList<String>();
            // picked artists first (taste you just told us), then your most played
            for (String id : bm) if (!seeded.contains(id) && todo.size() < 2) todo.add(id);
            for (String id : seeds) if (!seeded.contains(id) && !todo.contains(id) && todo.size() < 2) todo.add(id);
            if (todo.isEmpty()) for (A a : shown.values()) if (!seeded.contains(a.id) && todo.size() < 2) todo.add(a.id);
            seeded.addAll(todo);
            Nv114.SOC.execute(new Runnable() { public void run() {
                List<A> l = new ArrayList<A>();
                String err = null;
                for (String id : todo) {
                    try { l.addAll(related(id)); } catch (Throwable t) { err = Nv114.exName(t); Log.w(TAG, "114 artists more", t); }
                }
                if (l.isEmpty() && !chartsDone) {
                    chartsDone = true;
                    try { l.addAll(charts()); } catch (Throwable t) { err = Nv114.exName(t); }
                }
                final List<A> fl = l; final String fe = err;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    busy = false;
                    int before = shown.size();
                    add(fl);
                    rebuild();
                    if (shown.size() == before) Toast.makeText(c, fe != null ? t("ar114_err") + " (" + fe + ")" : t("ar114_none"), Toast.LENGTH_SHORT).show();
                } });
            }});
        }

        void doSearch() {
            final String s = q.getText().toString().trim();
            if (s.length() == 0) { searching = false; rebuild(); return; }
            try { ((InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(q.getWindowToken(), 0); } catch (Throwable ignored) {}
            searching = true;
            status.setText(t("ak114_loading"));
            status.setVisibility(View.VISIBLE);
            grid.removeAllViews();
            Nv114.SOC.execute(new Runnable() { public void run() {
                List<A> r = null; String err = null;
                try { r = search(s); } catch (Throwable t) { err = Nv114.exName(t); Log.w(TAG, "114 artists search", t); }
                final List<A> fr = r; final String fe = err;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (!searching) return;
                    grid.removeAllViews();
                    if (fr == null || fr.isEmpty()) { status.setText(fe != null ? t("ar114_err") + " (" + fe + ")" : t("ar114_none")); return; }
                    status.setVisibility(View.GONE);
                    for (A a : fr) {
                        A known = shown.get(a.id);
                        A use = known != null ? known : a;
                        if (known != null) Nv153FixArt.adoptThumb(known, a.thumb);   // 1.23 r2 task 23: stored row had no photo
                        use.on = bm.contains(use.id);
                        grid.addView(tile(use), lp());
                    }
                } });
            }});
        }

        GridLayout.LayoutParams lp() {
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = cell; p.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            return p;
        }

        void rebuild() {
            if (searching) return;
            grid.removeAllViews();
            status.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
            for (A a : shown.values()) grid.addView(tile(a), lp());
            moreTile = moreTile();
            grid.addView(moreTile, lp());
        }

        View tile(final A a) {
            LinearLayout t = new LinearLayout(c);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            t.setPadding(dp(c, 6), dp(c, 8), dp(c, 6), dp(c, 10));
            int sz = cell - dp(c, 16);
            FrameLayout ph = new FrameLayout(c);
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            GradientDrawable ov = new Nv225Gd(); ov.setShape(GradientDrawable.OVAL); ov.setColor(card);
            iv.setBackground(ov);
            iv.setClipToOutline(true);
            if (a.thumb != null) { try { NvUtil.image(iv, a.thumb, sz); } catch (Throwable ignored) {} }
            else Nv153FixArt.fillTile(iv, a, sz);   // 1.23 r2 task 23: grey circle -> artist page photo
            ph.addView(iv, new FrameLayout.LayoutParams(sz, sz));
            final Check ck = new Check(c, acc);
            ck.on = a.on;
            ph.addView(ck, new FrameLayout.LayoutParams(sz, sz));
            t.addView(ph, new LinearLayout.LayoutParams(sz, sz));
            TextView n = new TextView(c);
            n.setText(a.name);
            n.setTextSize(14.5f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(fg);
            n.setGravity(Gravity.CENTER); n.setMaxLines(2);
            n.setEllipsize(android.text.TextUtils.TruncateAt.END);
            n.setPadding(0, dp(c, 8), 0, 0);
            t.addView(n, new LinearLayout.LayoutParams(-1, -2));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toggle(a, ck); } });
            return t;
        }

        void toggle(final A a, final Check ck) {
            final boolean on = !a.on;
            a.on = on; ck.on = on; ck.invalidate();
            if (on) bm.add(a.id); else bm.remove(a.id);
            changed++;
            SAVE_Q.execute(new Runnable() { public void run() {   // 257: serial, lihat SAVE_Q
                boolean ok = false; String why = null;
                try { ok = save(a, on); } catch (Throwable t) { why = Nv114.exName(t); Log.w(TAG, "114 artist save", t); }
                if (!ok) {
                    final String fw = why == null ? "db" : why;
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        a.on = !on; ck.on = !on; ck.invalidate();
                        if (on) bm.remove(a.id); else bm.add(a.id);
                        Toast.makeText(c, t("ar114_err") + " (" + fw + ")", Toast.LENGTH_SHORT).show();
                    } });
                }
            }});
        }

        View moreTile() {
            LinearLayout t = new LinearLayout(c);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            t.setPadding(dp(c, 6), dp(c, 8), dp(c, 6), dp(c, 10));
            int sz = cell - dp(c, 16);
            TextView m = new TextView(c);
            m.setText(t("ar114_more"));
            m.setTextSize(14.5f); m.setTypeface(Typeface.DEFAULT_BOLD);
            m.setTextColor(Nv111.on(acc));
            m.setGravity(Gravity.CENTER);
            m.setPadding(dp(c, 10), 0, dp(c, 10), 0);
            GradientDrawable g = new Nv225Gd(); g.setShape(GradientDrawable.OVAL); g.setColor(acc);
            m.setBackground(g);
            t.addView(m, new LinearLayout.LayoutParams(sz, sz));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { loadMore(); } });
            return t;
        }
    }

    /** Selected overlay: dim + round check badge. */
    static final class Check extends View {
        boolean on;
        final int acc;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Check(Context c, int acc) { super(c); this.acc = acc; }
        @Override protected void onDraw(Canvas cv) {
            if (!on) return;
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x66000000);
            cv.drawCircle(w / 2f, h / 2f, r, p);
            float br = r * 0.26f, bx = w / 2f + r * 0.62f, by = h / 2f + r * 0.62f;
            p.setColor(acc);
            cv.drawCircle(bx, by, br, p);
            p.setColor(0xFFFFFFFF);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(br * 0.28f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            Path k = new Path();
            k.moveTo(bx - br * 0.45f, by + br * 0.02f); k.lineTo(bx - br * 0.1f, by + br * 0.38f); k.lineTo(bx + br * 0.5f, by - br * 0.35f);
            cv.drawPath(k, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.05f); p.setColor(acc);
            cv.drawCircle(w / 2f, h / 2f, r - r * 0.025f, p);
        }
    }
}
