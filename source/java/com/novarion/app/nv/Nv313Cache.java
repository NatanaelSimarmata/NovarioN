package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.media3.datasource.cache.ContentMetadata;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.datasource.cache.SimpleCacheSpan;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 313 (Nova 2026-12-17, foto Pengaturan > Penyimpanan): "Penyimpanan
 * buat lagu tersimpan di cache" — daftar nyata lagu di cache lagu
 * (playerCache SimpleCache, kunci = id lagu + salinan nvaq:<id> untuk
 * kualitas tinggi/lossless; lihat Nv313CachePure). Bukan double dengan
 * "Lagu yang diunduh": itu downloadCache terpisah dan tidak pernah
 * disentuh di sini; lagu yang juga terunduh ditandai apa adanya.
 * Ketuk lagu = putar (antrean daftar ini), Hapus per lagu / semua =
 * SimpleCache.removeResource pada playerCache saja (API yang sama
 * dengan DownloadUtil.removeFromPlayerCache + penegakan batas 189).
 * Kunci yang bukan lagu dikenal (URI / id tanpa baris song.db)
 * dihitung jujur sebagai data cache lain, bukan diberi judul karangan.
 */
public final class Nv313Cache {
    private Nv313Cache() {}

    static final String TAG = "Nv313Cache";

    static {
        Nv105T.p("cache313_title", "Songs saved in cache", "Lagu tersimpan di cache",
                "Titres dans le cache", "Dalok a gyorsítótárban", "キャッシュ内の曲", "快取中的歌曲");
        Nv105T.p("cache313_sub",
                "Songs you played are kept here for a while so they can play again quickly or offline. This is not downloads: the oldest songs are removed automatically when the song cache limit is full. Tap a song to play it.",
                "Lagu yang pernah diputar disimpan sementara di sini agar bisa diputar lagi dengan cepat atau offline. Ini bukan unduhan: lagu terlama dihapus otomatis bila batas cache lagu penuh. Ketuk lagu untuk memutarnya.",
                "Les titres écoutés sont gardés ici un moment pour être relus vite ou hors ligne. Ce ne sont pas des téléchargements : les plus anciens sont supprimés automatiquement quand la limite du cache titres est pleine. Touchez un titre pour le lire.",
                "A lejátszott dalok egy ideig itt maradnak, hogy gyorsan vagy offline újra szólhassanak. Ez nem letöltés: a legrégebbi dalok automatikusan törlődnek, ha a dal-gyorsítótár korlátja betelik. Koppints egy dalra a lejátszáshoz.",
                "再生した曲は、すばやく／オフラインで再生できるようしばらくここに保存されます。ダウンロードではありません。曲キャッシュ上限がいっぱいになると古い曲から自動で削除されます。曲をタップすると再生します。",
                "播放過的歌曲會暫時存在這裡，方便快速或離線再播。這不是下載：歌曲快取上限滿時，最舊的歌曲會自動刪除。點按歌曲即可播放。");
        Nv105T.p("cache313_row", "%1$d songs · %2$s used", "%1$d lagu · terpakai %2$s",
                "%1$d titres · %2$s utilisés", "%1$d dal · %2$s használatban",
                "%1$d 曲・使用中 %2$s", "%1$d 首歌 · 已用 %2$s");
        Nv105T.p("cache313_none", "No songs in cache yet", "Belum ada lagu di cache",
                "Aucun titre dans le cache", "Még nincs dal a gyorsítótárban",
                "キャッシュに曲はまだありません", "快取中尚無歌曲");
        Nv105T.p("cache313_loading", "Loading…", "Memuat…", "Chargement…",
                "Betöltés…", "読み込み中…", "載入中…");
        Nv105T.p("cache313_total", "%1$d songs · %2$s used of the %3$s limit",
                "%1$d lagu · terpakai %2$s dari batas %3$s",
                "%1$d titres · %2$s utilisés sur la limite de %3$s",
                "%1$d dal · %2$s használatban a(z) %3$s korlátból",
                "%1$d 曲・上限 %3$s のうち %2$s 使用中", "%1$d 首歌 · 已用 %2$s（上限 %3$s）");
        Nv105T.p("cache313_other",
                "Other cache data (not a known song): %1$s — included in “Delete all song cache”, downloads are not touched.",
                "Data cache lain (bukan lagu yang dikenal): %1$s — ikut terhapus pada “Hapus semua cache lagu”, unduhan tidak disentuh.",
                "Autres données du cache (pas un titre connu) : %1$s — incluses dans « Supprimer tout le cache titres », les téléchargements ne sont pas touchés.",
                "Egyéb gyorsítótár-adat (nem ismert dal): %1$s — a „Teljes dal-gyorsítótár törlése” ezt is törli, a letöltésekhez nem nyúl.",
                "その他のキャッシュデータ（不明な曲）: %1$s —「曲キャッシュをすべて削除」に含まれます。ダウンロードには触れません。",
                "其他快取資料（不是已知歌曲）：%1$s — 會包含在「刪除全部歌曲快取」中，不會動到下載。");
        Nv105T.p("cache313_empty",
                "No songs saved in cache. Play a song and it will appear here while it stays in the song cache.",
                "Belum ada lagu tersimpan di cache. Putar lagu, nanti lagu itu muncul di sini selama masih ada di cache lagu.",
                "Aucun titre dans le cache. Lisez un titre, il apparaîtra ici tant qu'il reste dans le cache titres.",
                "Nincs dal a gyorsítótárban. Játssz le egy dalt, és itt megjelenik, amíg a dal-gyorsítótárban marad.",
                "キャッシュに保存された曲はありません。曲を再生すると、曲キャッシュにある間ここに表示されます。",
                "快取中尚無歌曲。播放一首歌後，只要它還在歌曲快取中，就會出現在這裡。");
        Nv105T.p("cache313_whole", "Complete", "Utuh", "Complet", "Teljes", "完全", "完整");
        Nv105T.p("cache313_part", "%1$d%% saved", "%1$d%% tersimpan", "%1$d %% enregistré",
                "%1$d%% mentve", "%1$d%% 保存済み", "已儲存 %1$d%%");
        Nv105T.p("cache313_partial", "Partly saved", "Tersimpan sebagian",
                "Partiellement enregistré", "Részben mentve", "一部保存済み", "部分儲存");
        Nv105T.p("cache313_copies", "%1$d copies", "%1$d salinan", "%1$d copies",
                "%1$d példány", "%1$d コピー", "%1$d 份副本");
        Nv105T.p("cache313_also_dl", "also in Downloads", "juga ada di Unduhan",
                "aussi dans Téléchargements", "a Letöltésekben is megvan",
                "ダウンロードにもあります", "下載中也有");
        Nv105T.p("cache313_play_all", "Play all", "Putar semua", "Tout lire",
                "Összes lejátszása", "すべて再生", "全部播放");
        Nv105T.p("cache313_del", "Delete", "Hapus", "Supprimer", "Törlés", "削除", "刪除");
        Nv105T.p("cache313_del_all", "Delete all song cache", "Hapus semua cache lagu",
                "Supprimer tout le cache titres", "Teljes dal-gyorsítótár törlése",
                "曲キャッシュをすべて削除", "刪除全部歌曲快取");
        Nv105T.p("cache313_del_all_q",
                "Delete all song cache (%1$s)? Songs here will need the internet to play again. Downloaded songs are not deleted.",
                "Hapus semua cache lagu (%1$s)? Lagu di sini perlu internet untuk diputar lagi. Lagu yang diunduh tidak ikut terhapus.",
                "Supprimer tout le cache titres (%1$s) ? Ces titres auront besoin d'Internet pour être relus. Les titres téléchargés ne sont pas supprimés.",
                "Törlöd a teljes dal-gyorsítótárat (%1$s)? Ezekhez a dalokhoz újra internet kell. A letöltött dalok nem törlődnek.",
                "曲キャッシュをすべて削除しますか（%1$s）？ここにある曲の再生には再びインターネットが必要になります。ダウンロードした曲は削除されません。",
                "要刪除全部歌曲快取（%1$s）嗎？這裡的歌曲需要網路才能再播放。已下載的歌曲不會被刪除。");
        Nv105T.p("cache313_deleted", "Removed from song cache", "Dihapus dari cache lagu",
                "Retiré du cache titres", "Törölve a dal-gyorsítótárból",
                "曲キャッシュから削除しました", "已從歌曲快取刪除");
        Nv105T.p("cache313_deleted_all", "Song cache deleted (%1$s freed)",
                "Cache lagu dihapus (%1$s bebas)", "Cache titres supprimé (%1$s libérés)",
                "Dal-gyorsítótár törölve (%1$s felszabadult)",
                "曲キャッシュを削除しました（%1$s 解放）", "已刪除歌曲快取（釋放 %1$s）");
        Nv105T.p("cache313_capped", "Showing the %1$d most recent songs of %2$d",
                "Menampilkan %1$d lagu terbaru dari %2$d",
                "Affichage des %1$d titres les plus récents sur %2$d",
                "A(z) %2$d dalból a legutóbbi %1$d látható",
                "%2$d 曲中、最近の %1$d 曲を表示", "顯示 %2$d 首歌中最近的 %1$d 首");
        Nv105T.p("cache313_fail", "The song cache could not be read right now.",
                "Cache lagu tidak bisa dibaca sekarang.",
                "Le cache titres ne peut pas être lu pour le moment.",
                "A dal-gyorsítótár most nem olvasható.",
                "現在、曲キャッシュを読み取れません。", "目前無法讀取歌曲快取。");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    public static void init() {}

    // ------------------------------------------------------------------ data
    static final class KeyInfo {
        String key, id; boolean alt; long bytes, touch;
    }

    static final class Entry {
        String id; Nv120.Row row; boolean downloaded;
        final List<KeyInfo> keys = new ArrayList<KeyInfo>();
        long bytes, touch; boolean whole; int pct = -1;
    }

    static final class Snapshot {
        final List<Entry> entries = new ArrayList<Entry>();
        long totalBytes, otherBytes; int otherKeys;
    }

    /** Off the main thread. Null = player cache unavailable right now. */
    static Snapshot load() {
        SimpleCache pc = Nv189Set.playerCache();   // never downloadCache: downloads stay
        if (pc == null) return null;
        Snapshot snap = new Snapshot();
        try { snap.totalBytes = pc.getCacheSpace(); } catch (Throwable ignored) {}
        Map<String, Entry> byId = new LinkedHashMap<String, Entry>();
        try {
            for (Object ko : pc.getKeys()) {
                String key = String.valueOf(ko);
                long bytes = 0, touch = 0;
                try {
                    for (Object so : pc.getCachedSpans(key)) {
                        SimpleCacheSpan s = (SimpleCacheSpan) so;
                        if (s.isCached && s.length > 0) bytes += s.length;   // hole spans are not saved audio
                        if (s.lastTouchTimestamp > touch) touch = s.lastTouchTimestamp;
                    }
                } catch (Throwable ignored) {}
                if (bytes <= 0) continue;   // metadata-only key: no saved song bytes
                String id = Nv313CachePure.songIdOf(key);
                if (id == null) { snap.otherBytes += bytes; snap.otherKeys++; continue; }
                Entry e = byId.get(id);
                if (e == null) { e = new Entry(); e.id = id; byId.put(id, e); }
                KeyInfo ki = new KeyInfo();
                ki.key = key; ki.id = id; ki.alt = Nv313CachePure.isAlt(key);
                ki.bytes = bytes; ki.touch = touch;
                e.keys.add(ki);
                e.bytes += bytes;
                if (touch > e.touch) e.touch = touch;
            }
        } catch (Throwable th) { Log.w(TAG, "load keys", th); return null; }

        // judul/artis nyata dari song.db; id tanpa baris = data cache lain (jujur, tanpa judul karangan)
        Map<String, String[]> rows = new HashMap<String, String[]>();
        List<String> ids = new ArrayList<String>(byId.keySet());
        for (int i = 0; i < ids.size(); i += 400) {
            List<String> part = ids.subList(i, Math.min(ids.size(), i + 400));
            StringBuilder sb = new StringBuilder("SELECT " + Nv120.ROW_COLS
                    + ", s.isDownloaded, (SELECT f.contentLength FROM format f WHERE f.id = s.id)"
                    + " FROM song s WHERE s.id IN (");
            for (int k = 0; k < part.size(); k++) sb.append(k == 0 ? "?" : ",?");
            sb.append(")");
            for (String[] r : Nv120.q(sb.toString(), part.toArray(new String[0])))
                if (r.length > 9 && r[0] != null) rows.put(r[0], r);
        }
        for (Entry e : byId.values()) {
            String[] r = rows.get(e.id);
            if (r == null) { snap.otherBytes += e.bytes; snap.otherKeys += e.keys.size(); continue; }
            e.row = Nv120.row(r, 0);
            e.downloaded = "1".equals(r[8]);
            long fmtLen = -1;
            try { if (r[9] != null) fmtLen = Long.parseLong(r[9]); } catch (Throwable ignored) {}
            for (KeyInfo ki : e.keys) {
                long len = -1;
                try { len = ContentMetadata.getContentLength(pc.getContentMetadata(ki.key)); }
                catch (Throwable ignored) {}
                if (len <= 0 && !ki.alt) len = fmtLen;   // format table = YouTube copy only, never the alt file
                boolean wholeCopy = false;
                if (len > 0) { try { wholeCopy = pc.isCached(0L, len, ki.key); } catch (Throwable ignored) {} }
                if (Nv313CachePure.whole(ki.bytes, len, wholeCopy)) e.whole = true;
                int p = Nv313CachePure.percent(ki.bytes, len);
                if (p > e.pct) e.pct = p;
            }
            snap.entries.add(e);
        }
        Collections.sort(snap.entries, new Comparator<Entry>() {
            public int compare(Entry a, Entry b) {
                return Nv313CachePure.compareTouch(a.touch, a.id, b.touch, b.id);
            }
        });
        return snap;
    }

    // ------------------------------------------------------------------ Penyimpanan row summary
    private static volatile int sumCount = -1;
    private static volatile long sumBytes = -1, sumAt;
    private static volatile boolean sumBusy;

    static String rowSub() {
        int n = sumCount; long b = sumBytes;
        if (n < 0) return t("cache313_loading");
        if (n == 0 && b <= 0) return t("cache313_none");
        return f("cache313_row", n, Nv189Set.fmt(Math.max(0, b)));
    }

    static void noteSummary(Snapshot snap) {
        if (snap == null) return;
        sumCount = snap.entries.size();
        sumBytes = snap.totalBytes;
        sumAt = System.currentTimeMillis();
    }

    /** Throttled background refresh for the Penyimpanan row subtitle; done runs on the main thread. */
    static void refreshSummary(final Runnable done) {
        long now = System.currentTimeMillis();
        if (sumBusy || (sumCount >= 0 && now - sumAt < 4000)) return;
        sumBusy = true;
        Nv120.IO.execute(new Runnable() { public void run() {
            Snapshot snap = null;
            try { snap = load(); } catch (Throwable th) { Log.w(TAG, "summary", th); }
            noteSummary(snap);
            sumBusy = false;
            if (done != null) NvUtil.MAIN.post(done);
        }});
    }

    // ------------------------------------------------------------------ page (bottom sheet, like Alat AI)
    static final class Page {
        Activity a; Nv120.Th th; LinearLayout root; Dialog d; Runnable onChange; Snapshot snap;
    }

    public static void open(final Activity a, final Runnable onChange) {
        if (a == null || a.isFinishing()) return;
        init();
        final Page pg = new Page();
        pg.a = a; pg.th = Nv120.th(a); pg.onChange = onChange;
        pg.root = Nv120Pl.col(a);
        pg.root.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 18), Nv120.dp(a, 20), Nv120.dp(a, 20));
        pg.d = Nv120Pl.sheet(a, pg.th, pg.root);
        fillLoading(pg);
        pg.d.show();
        reload(pg);
    }

    static void changed(Page pg) {
        if (pg.onChange != null) try { pg.onChange.run(); } catch (Throwable ignored) {}
    }

    static void reload(final Page pg) {
        Nv120.IO.execute(new Runnable() { public void run() {
            Snapshot snap = null;
            try { snap = load(); } catch (Throwable th) { Log.w(TAG, "reload", th); }
            final Snapshot fs = snap;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (pg.a.isFinishing()) return;
                pg.snap = fs;
                noteSummary(fs);
                fill(pg);
                changed(pg);
            }});
        }});
    }

    static void fillLoading(Page pg) {
        pg.root.removeAllViews();
        pg.root.addView(Nv120.tv(pg.a, t("cache313_title"), 19f, pg.th.fg, true));
        TextView sub = Nv120.tv(pg.a, t("cache313_loading"), 13f, pg.th.fg2, false);
        sub.setPadding(0, Nv120.dp(pg.a, 6), 0, 0);
        pg.root.addView(sub);
    }

    static void fill(final Page pg) {
        final Activity a = pg.a;
        final Nv120.Th th = pg.th;
        pg.root.removeAllViews();
        pg.root.addView(Nv120.tv(a, t("cache313_title"), 19f, th.fg, true));
        TextView sub = Nv120.tv(a, t("cache313_sub"), 13f, th.fg2, false);
        sub.setPadding(0, Nv120.dp(a, 4), 0, Nv120.dp(a, 2));
        pg.root.addView(sub);
        Snapshot snap = pg.snap;
        if (snap == null) {
            TextView fail = Nv120.tv(a, t("cache313_fail"), 13.5f, th.fg, false);
            fail.setPadding(0, Nv120.dp(a, 10), 0, 0);
            pg.root.addView(fail);
            return;
        }
        TextView total = Nv120.tv(a, f("cache313_total", snap.entries.size(),
                Nv262AiToolsPure.shortSize(snap.totalBytes),
                Nv189Pure.label(Nv189Set.songMb())), 13.5f, th.fg, true);
        total.setPadding(0, Nv120.dp(a, 6), 0, 0);
        pg.root.addView(total);
        if (snap.otherBytes > 0) {
            TextView other = Nv120.tv(a, f("cache313_other",
                    Nv262AiToolsPure.shortSize(snap.otherBytes)), 12.5f, th.fg2, false);
            other.setPadding(0, Nv120.dp(a, 4), 0, 0);
            pg.root.addView(other);
        }
        int shown = Nv313CachePure.shownRows(snap.entries.size());
        if (shown < snap.entries.size()) {
            TextView capped = Nv120.tv(a, f("cache313_capped", shown, snap.entries.size()),
                    12.5f, th.fg2, false);
            capped.setPadding(0, Nv120.dp(a, 4), 0, 0);
            pg.root.addView(capped);
        }

        if (!snap.entries.isEmpty() || snap.totalBytes > 0) {
            LinearLayout btns = new LinearLayout(a);
            btns.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
            bl.topMargin = Nv120.dp(a, 12);
            if (!snap.entries.isEmpty()) {
                TextView play = Nv120Pl.pill(a, th, t("cache313_play_all"), true);
                play.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { play(pg, 0); }
                });
                btns.addView(play);
            }
            if (snap.totalBytes > 0) {
                TextView delAll = Nv120Pl.pill(a, th, t("cache313_del_all"), false);
                delAll.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { deleteAll(pg); }
                });
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2);
                dl.leftMargin = Nv120.dp(a, 8);
                btns.addView(delAll, dl);
            }
            pg.root.addView(btns, bl);
        }

        if (snap.entries.isEmpty()) {
            TextView empty = Nv120.tv(a, t("cache313_empty"), 13.5f, th.fg2, false);
            empty.setPadding(0, Nv120.dp(a, 14), 0, 0);
            pg.root.addView(empty);
            return;
        }
        for (int i = 0; i < shown; i++) pg.root.addView(entryRow(pg, snap.entries.get(i), i));
    }

    static View entryRow(final Page pg, final Entry e, final int index) {
        final Activity a = pg.a;
        final Nv120.Th th = pg.th;
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Nv120.dp(a, 6), Nv120.dp(a, 8), Nv120.dp(a, 6), Nv120.dp(a, 8));
        r.setBackground(Nv120Pl.ripple(a));
        int coverPx = Nv120.dp(a, 48);
        r.addView(Nv120Pl.cover(a, th, e.row.thumb, false, coverPx, 8f),
                new LinearLayout.LayoutParams(coverPx, coverPx));
        LinearLayout tx = Nv120Pl.col(a);
        tx.addView(Nv120.one(a, e.row.title == null ? e.id : e.row.title, 15.5f, th.fg, false));
        StringBuilder sb = new StringBuilder();
        if (e.row.artist != null && e.row.artist.length() > 0) sb.append(e.row.artist).append(" · ");
        sb.append(Nv262AiToolsPure.shortSize(e.bytes)).append(" · ");
        sb.append(e.whole ? t("cache313_whole")
                : e.pct >= 0 ? f("cache313_part", e.pct) : t("cache313_partial"));
        if (e.keys.size() > 1) sb.append(" · ").append(f("cache313_copies", e.keys.size()));
        if (e.downloaded) sb.append(" · ").append(t("cache313_also_dl"));
        tx.addView(Nv120.one(a, sb.toString(), 13f, th.fg2, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = Nv120.dp(a, 12);
        r.addView(tx, tl);
        TextView del = Nv120.tv(a, t("cache313_del"), 13.5f, th.fg, true);
        del.setGravity(Gravity.CENTER);
        del.setPadding(Nv120.dp(a, 14), Nv120.dp(a, 8), Nv120.dp(a, 14), Nv120.dp(a, 8));
        del.setBackground(Nv120.box(th.card2, Nv120.dp(a, 18), th.line, Nv120.dp(a, 1)));
        del.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { deleteOne(pg, e); }
        });
        r.addView(del);
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { play(pg, index); }
        });
        return r;
    }

    /** Ketuk lagu / Putar semua: antrean = daftar yang tampil, mulai dari lagu yang diketuk. */
    static void play(final Page pg, final int start) {
        if (pg.snap == null || pg.snap.entries.isEmpty()) return;
        if (Nv120.pc() == null) { NvUtil.toast(t("cache313_fail")); return; }
        final List<Nv120.Row> rows = new ArrayList<Nv120.Row>();
        int shown = Nv313CachePure.shownRows(pg.snap.entries.size());
        for (int i = 0; i < shown; i++) rows.add(pg.snap.entries.get(i).row);
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<MediaMetadata> mds = Nv120.mds(rows);
            NvUtil.MAIN.post(new Runnable() { public void run() {
                Nv120Pl.dismiss(pg.d);
                Nv120.playAll(t("cache313_title"), mds, start, false);
            }});
        }});
    }

    /** Hapus satu lagu: semua kuncinya (<id> + nvaq:<id>) dari playerCache saja. */
    static void deleteOne(final Page pg, final Entry e) {
        Nv120.IO.execute(new Runnable() { public void run() {
            SimpleCache pc = Nv189Set.playerCache();
            if (pc != null) for (KeyInfo ki : e.keys)
                try { pc.removeResource(ki.key); } catch (Throwable th) { Log.w(TAG, "del " + ki.key, th); }
            NvUtil.MAIN.post(new Runnable() { public void run() {
                NvUtil.toast(t("cache313_deleted"));
                reload(pg);
            }});
        }});
    }

    /** Hapus semua isi cache lagu (termasuk data lain); unduhan di downloadCache tidak disentuh. */
    static void deleteAll(final Page pg) {
        long total = pg.snap == null ? 0 : pg.snap.totalBytes;
        Nv120Pl.confirm(pg.a, f("cache313_del_all_q", Nv262AiToolsPure.shortSize(total)),
                t("cache313_del_all"), new Runnable() { public void run() {
                    Nv120.IO.execute(new Runnable() { public void run() {
                        long freed = 0;
                        SimpleCache pc = Nv189Set.playerCache();
                        if (pc != null) {
                            long before = 0;
                            try { before = pc.getCacheSpace(); } catch (Throwable ignored) {}
                            try {
                                for (Object ko : new ArrayList<Object>(pc.getKeys()))
                                    try { pc.removeResource(String.valueOf(ko)); }
                                    catch (Throwable th) { Log.w(TAG, "delAll", th); }
                            } catch (Throwable th) { Log.w(TAG, "delAll keys", th); }
                            long after = 0;
                            try { after = pc.getCacheSpace(); } catch (Throwable ignored) {}
                            freed = Math.max(0, before - after);
                        }
                        final long ff = freed;
                        NvUtil.MAIN.post(new Runnable() { public void run() {
                            NvUtil.toast(f("cache313_deleted_all", Nv262AiToolsPure.shortSize(ff)));
                            reload(pg);
                        }});
                    }});
                }});
    }
}
