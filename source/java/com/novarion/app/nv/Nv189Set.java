package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.util.Log;
import android.widget.Toast;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.datasource.cache.SimpleCacheSpan;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.23 r33 worker C task 10: Pengaturan > Penyimpanan cache limits.
 *  - "Batas cache gambar lagu" (Coil disk cache, cacheDir/coil) and
 *    "Batas cache lagu & video" (player SimpleCache, files/exoplayer).
 *  - Choices 256 MB / 512 MB / 1 GB / 2 GB / 3 GB / 5 GB for both.
 *  - Enforced three ways: (a) the evictors are built with the chosen size
 *    (patch189_c.py replaces the old forced 30 MB / 300 MB in smali),
 *    (b) DataStore maxSongCacheSize / maxImageCacheSize mirror the choice
 *    (Nv109.lock), (c) choosing a smaller limit evicts oldest entries now.
 *  - Downloads (downloadCache) and projects are never touched.
 */
public final class Nv189Set {
    private Nv189Set() {}

    static final String TAG = "Nv189Set";
    static final String K_IMG = "nv189_img_mb";
    static final String K_SONG = "nv189_song_mb";

    static {
        Nv105T.p("st189_img", "Song image cache limit", "Batas cache gambar lagu", "Limite du cache d'images", "Dal-kép gyorsítótár korlát", "曲画像キャッシュ上限", "歌曲圖片快取上限");
        Nv105T.p("st189_song", "Song cache limit", "Batas cache lagu", "Limite du cache titres", "Dal-gyorsítótár korlát", "曲キャッシュ上限", "歌曲快取上限");   // 196: shared song cache, kept
        Nv105T.p("st189_used", "%1$s · %2$s used", "%1$s · terpakai %2$s", "%1$s · %2$s utilisés", "%1$s · %2$s használatban", "%1$s · 使用中 %2$s", "%1$s · 已用 %2$s");
        Nv105T.p("st189_done", "Cache limit saved. Oldest entries beyond the limit were removed.", "Batas cache disimpan. Isi terlama di atas batas sudah dihapus.", "Limite enregistrée. Les plus anciens éléments au-delà ont été supprimés.", "Korlát mentve. A legrégebbi, korlát feletti elemek törölve.", "上限を保存しました。超過分の古い項目を削除しました。", "已儲存上限，超出嘅最舊項目已刪除。");
    }

    static String t(String k) { return Nv105T.t(k); }

    public static int imgMb() {
        try { return Nv189Pure.normalize(NvCtx.prefs().getInt(K_IMG, Nv189Pure.DEF_IMG_MB), Nv189Pure.DEF_IMG_MB); }
        catch (Throwable e) { return Nv189Pure.DEF_IMG_MB; }
    }

    public static int songMb() {
        try { return Nv189Pure.normalize(NvCtx.prefs().getInt(K_SONG, Nv189Pure.DEF_SONG_MB), Nv189Pure.DEF_SONG_MB); }
        catch (Throwable e) { return Nv189Pure.DEF_SONG_MB; }
    }

    /** patch189_c.py: replaces the forced 30 MB in the playerCache evictor construction. Cross-package: public. */
    public static Integer songLimit(Integer stored) { return Integer.valueOf(songMb()); }

    /** patch189_c.py: replaces the forced 300 MB in the Coil disk-cache size. Cross-package: public. */
    public static Integer imgLimit(Integer stored) { return Integer.valueOf(imgMb()); }

    // ------------------------------------------------------------------ rows in Penyimpanan
    private static Material3SettingsItem imgRow, cacheRow, songRow;   // 313: cacheRow = lagu tersimpan di cache
    private static androidx.compose.runtime.ParcelableSnapshotMutableState tick;
    static volatile long usedImg = -1, usedSong = -1;

    static androidx.compose.runtime.ParcelableSnapshotMutableState tick() {
        if (tick == null) tick = new androidx.compose.runtime.ParcelableSnapshotMutableState(Integer.valueOf(0), androidx.compose.runtime.NeverEqualPolicy.INSTANCE);
        return tick;
    }

    static void bump() {
        try { Object v = tick().getValue(); tick().setValue(Integer.valueOf((v instanceof Integer ? (Integer) v : 0) + 1)); } catch (Throwable ignored) {}
    }

    /** Called from Nv109.filter for every settings group; adds both rows once, in the Penyimpanan group only. */
    static void addStorage(List<Object> out) {
        Object clear = Nv109.field(Nv109.SS, Nv132Set.CLEAR_ALL);
        if (clear == null) return;
        boolean group = false;
        androidx.compose.ui.graphics.painter.Painter icon = null;
        for (Object o : out) {
            if (!(o instanceof Material3SettingsItem)) continue;
            if (o == imgRow && imgRow != null) return;   // already there, never twice
            if (((Material3SettingsItem) o).title == clear) { group = true; icon = ((Material3SettingsItem) o).icon; }
        }
        if (!group) return;
        if (imgRow == null) {
            imgRow = row(icon, true);
            cacheRow = cacheListRow(icon);   // 313: daftar lagu di cache, tepat di atas Batas cache lagu
            songRow = row(icon, false);
            refreshUsed();
        }
        // 313: subtitle jumlah/ukuran lagu cache disegarkan (throttled) tiap grup Penyimpanan digambar
        try { Nv313Cache.refreshSummary(new Runnable() { public void run() { bump(); } }); }
        catch (Throwable ignored) {}
        out.add(imgRow);
        out.add(cacheRow);
        out.add(songRow);
    }

    /** 313: "Lagu tersimpan di cache" — satu-satunya entri daftar isi cache lagu (Nv313Cache). */
    private static Material3SettingsItem cacheListRow(androidx.compose.ui.graphics.painter.Painter icon) {
        Nv313Cache.init();
        return new Material3SettingsItem(icon, Nv109.label("cache313_title"), new Function2() {
            public Object invoke(Object c, Object k) {
                try { tick().getValue(); } catch (Throwable ignored) {}
                com.novarion.app.nvc.NvC.text(Nv313Cache.rowSub(), (Composer) c);
                return Unit.INSTANCE;
            }
        }, (ComposableLambdaImpl) null, false, false, true, new Function0() {
            public Object invoke() {
                try {
                    Nv313Cache.open(NvCtx.activity(), new Runnable() {
                        public void run() { bump(); refreshUsed(); }
                    });
                } catch (Throwable t) { Log.w(TAG, "313 cache list", t); }
                return Unit.INSTANCE;
            }
        }, 0);
    }

    private static Material3SettingsItem row(androidx.compose.ui.graphics.painter.Painter icon, final boolean img) {
        return new Material3SettingsItem(icon, Nv109.label(img ? "st189_img" : "st189_song"), new Function2() {
            public Object invoke(Object c, Object k) {
                try { tick().getValue(); } catch (Throwable ignored) {}
                String sub = Nv189Pure.label(img ? imgMb() : songMb());
                long u = img ? usedImg : usedSong;
                if (u >= 0) sub = Nv105T.f("st189_used", sub, fmt(u));
                com.novarion.app.nvc.NvC.text(sub, (Composer) c);
                return Unit.INSTANCE;
            }
        }, (ComposableLambdaImpl) null, false, false, true, new Function0() {
            public Object invoke() {
                try { pick(NvCtx.activity(), img); } catch (Throwable t) { Log.w(TAG, "pick", t); }
                return Unit.INSTANCE;
            }
        }, 0);
    }

    static String fmt(long bytes) {
        if (bytes < 1024L * 1024L) return Math.max(0, bytes / 1024L) + " KB";
        long mb = bytes / (1024L * 1024L);
        if (mb < 1024) return mb + " MB";
        return String.format(java.util.Locale.US, "%.1f GB", mb / 1024.0);
    }

    static void pick(final Activity a, final boolean img) {
        if (a == null) return;
        final int cur = img ? imgMb() : songMb();
        String[] labels = new String[Nv189Pure.CHOICES_MB.length];
        int sel = 0;
        for (int i = 0; i < labels.length; i++) {
            labels[i] = Nv189Pure.label(Nv189Pure.CHOICES_MB[i]);
            if (Nv189Pure.CHOICES_MB[i] == cur) sel = i;
        }
        new AlertDialog.Builder(a).setTitle(t(img ? "st189_img" : "st189_song"))
                .setSingleChoiceItems(labels, sel, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        d.dismiss();
                        apply(a, img, Nv189Pure.CHOICES_MB[w]);
                    }
                })
                .setNegativeButton(t("ak112_cancel"), null)
                .show();
    }

    static void apply(final Context c, final boolean img, final int mb) {
        try { NvCtx.prefs().edit().putInt(img ? K_IMG : K_SONG, mb).apply(); } catch (Throwable ignored) {}
        bump();
        NvUtil.NET.execute(new Runnable() { public void run() {
            // mirror into DataStore so every existing reader sees the same limit
            try {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("maxImageCacheSize", Integer.valueOf(imgMb()));
                m.put("maxSongCacheSize", Integer.valueOf(songMb()));
                NvDs.put(c, m);
                NvPrefs.invalidate();
            } catch (Throwable t) { Log.w(TAG, "ds mirror", t); }
            if (img) enforceImg(c); else enforceSong();
            refreshUsedNow(c);
            NvUtil.MAIN.post(new Runnable() { public void run() {
                bump();
                try { Toast.makeText(c, t("st189_done"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
            }});
        }});
    }

    // ------------------------------------------------------------------ enforcement (background)
    static void refreshUsed() {
        NvUtil.NET.execute(new Runnable() { public void run() {
            Context c = NvCtx.ctx();
            if (c != null) refreshUsedNow(c);
            NvUtil.MAIN.post(new Runnable() { public void run() { bump(); } });
        }});
    }

    static void refreshUsedNow(Context c) {
        try {
            coil3.disk.RealDiskCache dc = diskCache(c);
            if (dc != null) { synchronized (dc.cache.lock) { usedImg = dc.cache.size; } }
        } catch (Throwable ignored) {}
        try {
            SimpleCache pc = playerCache();
            if (pc != null) usedSong = pc.getCacheSpace();
        } catch (Throwable ignored) {}
    }

    static coil3.disk.RealDiskCache diskCache(Context c) {
        try {
            coil3.RealImageLoader l = coil3.SingletonImageLoader.get(c);
            Object v = l.options.diskCacheLazy.getValue();
            return v instanceof coil3.disk.RealDiskCache ? (coil3.disk.RealDiskCache) v : null;
        } catch (Throwable t) { Log.w(TAG, "diskCache", t); return null; }
    }

    static SimpleCache playerCache() {
        try {
            com.metrolist.music.playback.DownloadUtil u = Nv105Dl.util();
            return u == null ? null : u.playerCache;   // never downloadCache: downloads stay
        } catch (Throwable t) { return null; }
    }

    /** Evict oldest Coil entries until the image cache fits the chosen limit. */
    static void enforceImg(Context c) {
        try {
            coil3.disk.RealDiskCache dc = diskCache(c);
            if (dc == null) return;
            long limit = Nv189Pure.bytes(imgMb());
            List<String> keys = new ArrayList<String>();
            List<Long> sizes = new ArrayList<Long>();
            synchronized (dc.cache.lock) {
                dc.cache.initialize();
                // lruEntries is access-ordered: oldest first
                for (Object e : dc.cache.lruEntries.entrySet()) {
                    Map.Entry en = (Map.Entry) e;
                    long s = 0;
                    try {   // DiskLruCache.Entry is package-private: read lengths reflectively
                        java.lang.reflect.Field lf = en.getValue().getClass().getField("lengths");
                        long[] lens = (long[]) lf.get(en.getValue());
                        if (lens != null) for (long x : lens) if (x > 0) s += x;
                    } catch (Throwable ignored) {}
                    keys.add(String.valueOf(en.getKey()));
                    sizes.add(Long.valueOf(s));
                }
            }
            long[] arr = new long[sizes.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = sizes.get(i).longValue();
            int n = Nv189Pure.evictCount(arr, limit);
            for (int i = 0; i < n; i++) { try { dc.remove(keys.get(i)); } catch (Throwable ignored) {} }
            Log.i(TAG, "img cache evicted " + n + "/" + keys.size() + " limitMb=" + imgMb());
        } catch (Throwable t) { Log.w(TAG, "enforceImg", t); }
    }

    /** Evict oldest player-cache resources until song/video cache fits. Downloads untouched. */
    static void enforceSong() {
        try {
            SimpleCache pc = playerCache();
            if (pc == null) return;
            long limit = Nv189Pure.bytes(songMb());
            if (pc.getCacheSpace() <= limit) return;
            // per key: oldest span touch + total span bytes
            final Map<String, long[]> info = new HashMap<String, long[]>();
            for (Object ko : pc.getKeys()) {
                String key = String.valueOf(ko);
                long oldest = Long.MAX_VALUE, size = 0;
                try {
                    TreeSet spans = pc.getCachedSpans(key);
                    if (spans != null) for (Object so : spans) {
                        SimpleCacheSpan s = (SimpleCacheSpan) so;
                        if (s.lastTouchTimestamp < oldest) oldest = s.lastTouchTimestamp;
                        if (s.length > 0) size += s.length;
                    }
                } catch (Throwable ignored) {}
                info.put(key, new long[]{oldest == Long.MAX_VALUE ? 0 : oldest, size});
            }
            List<String> keys = new ArrayList<String>(info.keySet());
            Collections.sort(keys, new Comparator<String>() {
                public int compare(String a, String b) {
                    long d = info.get(a)[0] - info.get(b)[0];
                    return d < 0 ? -1 : d > 0 ? 1 : a.compareTo(b);
                }
            });
            long[] arr = new long[keys.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = info.get(keys.get(i))[1];
            int n = Nv189Pure.evictCount(arr, limit);
            for (int i = 0; i < n; i++) { try { pc.removeResource(keys.get(i)); } catch (Throwable ignored) {} }
            Log.i(TAG, "song cache evicted " + n + "/" + keys.size() + " limitMb=" + songMb() + " now=" + pc.getCacheSpace());
        } catch (Throwable t) { Log.w(TAG, "enforceSong", t); }
    }
}
