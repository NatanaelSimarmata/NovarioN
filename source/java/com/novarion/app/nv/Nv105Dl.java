package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaScannerConnection;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.datasource.cache.SimpleCacheSpan;
import androidx.media3.exoplayer.offline.Download;
import androidx.media3.exoplayer.offline.DownloadManager;
import androidx.media3.exoplayer.offline.DownloadService;
import androidx.media3.exoplayer.scheduler.Requirements;
import androidx.media3.exoplayer.scheduler.RequirementsWatcher;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.DownloadUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function3;

/**
 * TUGAS 7: Smart Downloads (new neon screen, Library entry, Wi-Fi-only through Media3 Requirements,
 * Liked Songs / Your Playlists / Your Taste sources, Music/NovarioN export, 1..300 count).
 */
public final class Nv105Dl {
    private Nv105Dl() {}

    static final String TAG = "NovarioN";
    public static final int SRC_LIKED = 0, SRC_PLAYLISTS = 1, SRC_TASTE = 2;
    public static final int LOC_INTERNAL = 0, LOC_APP = 1;
    static final int REQ_NETWORK = 1, REQ_UNMETERED = 2;
    static volatile DownloadUtil util;
    static volatile boolean running;
    static volatile boolean cancelled;
    static volatile int lastReq = -1;
    static final Object LOCK = new Object();

    static SharedPreferences p() { return NvCtx.prefs(); }
    public static boolean wifiOnly() { return p().getBoolean("dl_wifi", false); }
    public static boolean on() { return p().getBoolean("ad_on", false); }
    public static int count() { return Math.max(1, Math.min(300, p().getInt("ad_count", 50))); }
    public static int src() {
        SharedPreferences sp = p();
        if (sp.contains("ad_src5")) return Math.max(0, Math.min(2, sp.getInt("ad_src5", SRC_LIKED)));
        int old = sp.getInt("ad_src", 2); // 1.04: 0 liked, 1 taste, 2 mixed
        return old == 1 ? SRC_TASTE : SRC_LIKED;
    }
    /** 223/315 Kualitas download: 0 Medium, 1 High (default), 2 Ultra, 3 Extreme, 4 Impossible. */
    public static int dlQuality() { return Math.max(0, Math.min(4, p().getInt("ad_quality", 1))); }
    public static int loc() { if (Nv137Guest.isGuest()) return LOC_APP;   // 1.02 vc39 guest: no Music/NovarioN copy (in-app downloads stay)
        return p().getInt("ad_loc", LOC_APP) == LOC_INTERNAL ? LOC_INTERNAL : LOC_APP; }
    static boolean hold() { return p().getBoolean("ad_hold", false); }

    // ------------------------------------------------------------------ hooks
    /** DownloadUtil constructor hook: keep the instance (also when the process was started by a service). */
    public static void onUtil(DownloadUtil u) {
        try {
            util = u;
            NvDl.lastUtil = u;
            try { if (NvCtx.ctx() == null && u.context != null) NvCtx.init(u.context); } catch (Throwable ignored) {}
            applyNow();
            hookExport(u);
            kickExport();
        } catch (Throwable t) { Log.w(TAG, "dl onUtil", t); }
    }

    static DownloadUtil util() {
        DownloadUtil u = null;
        try { u = NvDl.util(); } catch (Throwable ignored) {}
        if (u != null) { util = u; return u; }
        return util;
    }

    /** Replaces NvDl.apply's manual pause: Wi-Fi-only is enforced by Media3 Requirements. */
    public static void apply() {
        NvUtil.MAIN.post(new Runnable() { public void run() { applyNow(); } });
        try {
            kickExport();
        } catch (Throwable ignored) {}
    }

    static void applyNow() {
        try {
            DownloadUtil u = util();
            if (u == null || u.downloadManager == null) return;
            DownloadManager dm = u.downloadManager;
            int want = wifiOnly() ? REQ_UNMETERED : REQ_NETWORK;
            setRequirements(u.context != null ? u.context : NvCtx.ctx(), dm, want);
            boolean pause = NvDl.userPaused;
            NvDl.reason = pause ? NvText.t("dl_paused") : (wifiOnly() && NvDl.metered(NvCtx.ctx()) ? NvText.t("dl_usermob") : null);
            if (dm.downloadsPaused != pause) dm.setDownloadsPaused(pause);
            NvDl.appliedPaused = pause;
        } catch (Throwable t) { Log.w(TAG, "dl apply105", t); }
    }

    /** Equivalent of media3 DownloadManager.setRequirements (stripped by R8 in this build). */
    static void setRequirements(Context ctx, DownloadManager dm, int flags) {
        RequirementsWatcher old = dm.requirementsWatcher;
        if (old != null && old.requirements != null && old.requirements.requirements == flags) return;
        try {
            if (old != null) {
                if (old.networkCallback != null) {
                    try { ((ConnectivityManager) old.context.getSystemService("connectivity")).unregisterNetworkCallback(old.networkCallback); } catch (Throwable ignored) {}
                    old.networkCallback = null;
                }
                if (old.receiver != null) {
                    try { old.context.unregisterReceiver(old.receiver); } catch (Throwable ignored) {}
                    old.receiver = null;
                }
            }
        } catch (Throwable t) { Log.w(TAG, "req stop", t); }
        RequirementsWatcher w = new RequirementsWatcher(ctx, dm.requirementsListener, new Requirements(flags));
        dm.requirementsWatcher = w;
        int notMet = w.start();
        dm.onRequirementsStateChanged(w, notMet);
        lastReq = flags;
        Log.i(TAG, "dl requirements=" + flags + " notMet=" + notMet);
    }

    // ------------------------------------------------------------------ sources
    static List<NvYtm.Item> playlists() {
        List<NvYtm.Item> out = new ArrayList<NvYtm.Item>();
        SQLiteDatabase db = null;
        Cursor c = null;
        try {
            File f = NvCtx.ctx().getDatabasePath("song.db");
            if (!f.exists()) return out;
            db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            Map<String, String[]> artists = new HashMap<String, String[]>();
            Cursor a = null;
            try {
                a = db.rawQuery("SELECT m.songId, a.id, a.name FROM song_artist_map m JOIN artist a ON a.id = m.artistId ORDER BY m.position DESC", null);
                while (a.moveToNext()) artists.put(a.getString(0), new String[]{a.getString(1), a.getString(2)});
            } catch (Throwable ignored) {
            } finally { if (a != null) a.close(); }
            c = db.rawQuery("SELECT s.id, s.title, s.duration, s.thumbnailUrl, s.albumId, s.albumName FROM playlist_song_map m "
                    + "JOIN song s ON s.id = m.songId JOIN playlist p ON p.id = m.playlistId "
                    + "WHERE p.isEditable = 1 ORDER BY COALESCE(p.lastUpdateTime, p.createdAt, 0) DESC, p.id, m.position", null);
            Set<String> seen = new HashSet<String>();
            while (c.moveToNext()) {
                String id = c.getString(0);
                if (id == null || !seen.add(id)) continue;
                NvYtm.Item it = new NvYtm.Item();
                it.kind = "song"; it.id = id; it.title = c.getString(1); it.duration = c.getInt(2);
                it.thumb = c.getString(3); it.albumId = c.getString(4); it.albumName = c.getString(5);
                String[] ar = artists.get(id);
                if (ar != null) { it.artistId = ar[0]; it.artistName = ar[1]; }
                if (it.title != null) out.add(it);
            }
        } catch (Throwable t) {
            Log.w(TAG, "autodl playlists", t);
        } finally {
            if (c != null) c.close();
            if (db != null) db.close();
        }
        return out;
    }

    static List<NvYtm.Item> source(int src) {
        if (src == SRC_PLAYLISTS) return playlists();
        if (src == SRC_TASTE) return NvAuto.taste();
        return NvAuto.liked();
    }

    // ------------------------------------------------------------------ sync
    public static void syncAsync() {
        try { NvUtil.NET.execute(new Runnable() { public void run() { sync(); } }); } catch (Throwable ignored) {}
    }

    /** Called by NvAuto.sync (patched) and after SAVE. */
    public static void sync() {
        synchronized (LOCK) { if (running) return; running = true; }
        cancelled = false;
        try {
            if (!on() || hold()) return;
            Context ctx = NvCtx.ctx();
            DownloadUtil u = util();
            if (ctx == null || u == null || u.downloadManager == null) return;
            NvAuto.lastRun = System.currentTimeMillis();
            Map<String, Download> have = new HashMap<String, Download>();
            final boolean internal119 = loc() == LOC_INTERNAL;
            final Set<String> exp119 = Nv119.exported();
            for (Object o : Nv119.all(u)) {
                Download d = (Download) o;
                have.put(d.request.id, d);
            }
            Set<String> tracked = NvAuto.tracked();
            // r8-dl #2: plan in Nv159DlPure. "How Much" n = Smart songs ON TOP of existing downloads:
            // baseline/manual songs are skipped during selection (5 existing + smart 6 = 11, was 6 because
            // already-downloaded songs inside the first-n want set counted toward n). Never deletes (r7 rule).
            Map<String, NvYtm.Item> byId = new LinkedHashMap<String, NvYtm.Item>();
            List<String> srcIds = new ArrayList<String>();
            for (NvYtm.Item it : source(src())) {
                if (it == null || it.id == null || byId.containsKey(it.id)) continue;
                byId.put(it.id, it);
                srcIds.add(it.id);
            }
            Map<String, Integer> haveState = new HashMap<String, Integer>();
            for (Map.Entry<String, Download> e : have.entrySet()) {
                if (Nv121Audio.TEMP.contains(e.getKey())) continue; // r8-dl: temporary lyric-video download, not a download
                haveState.put(e.getKey(), e.getValue().state);
            }
            boolean run159 = p().getBoolean("ad159_run", false); // r8-dl
            Set<String> base159 = run159 ? new HashSet<String>(p().getStringSet("ad159_base", new HashSet<String>())) : null; // r8-dl
            Set<String> owned159 = run159 ? new HashSet<String>(p().getStringSet("ad159_owned", new HashSet<String>())) : null; // r8-dl
            boolean fresh159 = p().getBoolean("ad159_fresh", false); // r8-dl: set by SAVE when turning on with no active run
            Nv159DlPure.Plan plan159 = Nv159DlPure.plan(srcIds, haveState, tracked, base159, owned159, exp119, internal119, fresh159, count()); // r8-dl
            if (cancelled) return;
            tracked = new HashSet<String>(); // r8-dl: tracked = this sync's Smart quota (want) only
            final List<MediaMetadata> add = new ArrayList<MediaMetadata>();
            Set<String> addIds = new HashSet<String>(plan159.add); // r8-dl
            for (String id : plan159.want) { // r8-dl
                if (cancelled) break;
                if (!addIds.contains(id)) { tracked.add(id); continue; } // r8-dl: owned queued/downloading/done/exported
                MediaMetadata m = NvAuto.meta(byId.get(id));
                if (m == null) continue;
                add.add(m);
                tracked.add(id);
            }
            LinkedHashMap<String, NvYtm.Item> want = new LinkedHashMap<String, NvYtm.Item>();
            for (String id : plan159.want) want.put(id, byId.get(id)); // r8-dl
            if (cancelled) return;
            NvAuto.saveTracked(tracked);
            p().edit().putBoolean("ad159_run", true).putBoolean("ad159_fresh", false) // r8-dl
                    .putStringSet("ad159_base", new HashSet<String>(plan159.baseline)) // r8-dl
                    .putStringSet("ad159_owned", new HashSet<String>(plan159.owned)).commit(); // r8-dl
            Nv119.setWant(new ArrayList<String>(want.keySet()));
            Log.i(TAG, "smart dl sync: want=" + want.size() + " add=" + add.size() // r8-dl
                    + " skipped=" + plan159.skipped.size() + " baseline=" + plan159.baseline.size() + " fresh=" + fresh159); // r8-dl
            final DownloadUtil fu = u;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                applyNow();
                for (MediaMetadata m : add) {
                    if (cancelled) break;
                    try { fu.download(m); } catch (Throwable t) { Log.w(TAG, "autodl add", t); }
                }
                kickExport();
            }});
        } catch (Throwable t) {
            Log.w(TAG, "smart dl sync", t);
        } finally {
            running = false;
        }
    }

    /** CANCEL: abort pending (not finished) auto-downloads and hold auto sync until next SAVE. */
    static void cancelPending(Context ctx) {
        cancelled = true;
        p().edit().putBoolean("ad_hold", true).apply();
        final Context app = ctx.getApplicationContext();
        NvUtil.NET.execute(new Runnable() { public void run() {
            try {
                DownloadUtil u = util();
                if (u == null || u.downloadManager == null) return;
                Set<String> tracked = NvAuto.tracked();
                int n = 0;
                for (Object o : new ArrayList<Object>(u.downloadManager.downloads)) {
                    Download d = (Download) o;
                    if (tracked.contains(d.request.id) && d.state != 3) {
                        try { DownloadService.sendRemoveDownload(app, d.request.id); n++; } catch (Throwable ignored) {}
                        tracked.remove(d.request.id);
                    }
                }
                NvAuto.saveTracked(tracked);
                Log.i(TAG, "smart dl cancelled pending=" + n);
            } catch (Throwable t) { Log.w(TAG, "smart dl cancel", t); }
        }});
    }

    static int[] progress() {
        int done = 0, total = 0;
        try {
            DownloadUtil u = util();
            if (u == null || u.downloadManager == null) return new int[]{-1, 0};
            Set<String> tracked = NvAuto.tracked();
            for (Object o : Nv119.all(u)) {
                Download d = (Download) o;
                if (!tracked.contains(d.request.id)) continue;
                total++;
                if (d.state == 3) done++;
            }
        } catch (Throwable ignored) {}
        return new int[]{done, total};
    }

    // ------------------------------------------------------------------ export to Music/NovarioN
    static volatile boolean exporting;
    static volatile boolean exportAgain;
    static volatile boolean failToastShown;
    static volatile DownloadManager hookedDm;
    /** 1.17: own thread for the Music/NovarioN copy (1.05-1.16 shared NvUtil.NET and only ran on a settings change). */
    static final java.util.concurrent.ExecutorService EXP = java.util.concurrent.Executors.newSingleThreadExecutor(
            new java.util.concurrent.ThreadFactory() { public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "nv117-export"); t.setDaemon(true); return t; } });

    static {
        Nv105T.p("sd117_fail", "Could not copy some songs to Music/NovarioN", "Gagal menyalin sebagian lagu ke Music/NovarioN",
                "Impossible de copier certains titres dans Music/NovarioN", "Néhány dalt nem sikerült a Music/NovarioN mappába másolni",
                "一部の曲を Music/NovarioN にコピーできませんでした", "部分歌曲無法複製到 Music/NovarioN");
    }

    /** 1.17 (task 1): every finished download triggers the copy (Media3 listener added straight to the listener set,
     *  DownloadManager.addListener was stripped by R8). */
    static void hookExport(DownloadUtil u) {
        try {
            if (u == null || u.downloadManager == null) return;
            final DownloadManager dm = u.downloadManager;
            if (hookedDm == dm) return;
            hookedDm = dm;
            dm.listeners.add(new androidx.media3.exoplayer.offline.DownloadManager$Listener() {
                public void onDownloadChanged(DownloadManager m, Download d, Exception e) {
                    try { if (d != null && d.state == 3) kickExport(); } catch (Throwable ignored) {}
                    try { EXP.execute(new Runnable() { public void run() { Nv119.progressUpdate(); } }); } catch (Throwable ignored) {}
                }
                public void onDownloadRemoved(DownloadManager m, Download d) {}
            });
            Log.i(TAG, "117 export listener on");
        } catch (Throwable t) { Log.w(TAG, "117 hook export", t); }
    }

    static void kickExport() {
        try { EXP.execute(new Runnable() { public void run() { exportPending(); } }); } catch (Throwable ignored) {}
    }

    static void failToast() {
        if (failToastShown) return;
        failToastShown = true;
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try { Context c = NvCtx.ctx(); if (c != null) Toast.makeText(c, Nv105T.t("sd117_fail"), Toast.LENGTH_LONG).show(); }
            catch (Throwable ignored) {}
        }});
    }

    static void exportPending() {
        if (exporting) { exportAgain = true; return; }
        if (loc() != LOC_INTERNAL) { Log.i(TAG, "118 export off: loc=" + loc()); return; }
        exporting = true;
        try {
          do {
            exportAgain = false;
            exportBatch();
          } while (exportAgain);
        } finally { exporting = false; }
    }

    static void exportBatch() {
        try {
            Context ctx = NvCtx.ctx();
            DownloadUtil u = util();
            if (ctx == null || u == null || u.downloadManager == null || u.downloadCache == null) { Log.i(TAG, "118 export: not ready ctx=" + (ctx != null) + " util=" + (u != null)); return; }
            if (Build.VERSION.SDK_INT < 29 && ctx.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) return;
            // 1.18: every finished download is copied when Alamat Unduhan = Penyimpanan Internal (1.17 only took
            // songs in NvAuto.tracked(), so songs already in Unduhan were skipped and nothing ever ran).
            Set<String> done = new HashSet<String>(p().getStringSet("ad_exp118", new HashSet<String>()));
            int n = 0, seen = 0, fail = 0;
            // 1.19: finished downloads come from the download index (DownloadManager.downloads never holds them).
            Set<String> tracked = NvAuto.tracked();
            for (Object o : Nv119.all(u)) {
                Download d = (Download) o;
                String id = d.request.id;
                if (d.state != 3) continue;
                if (Nv121Audio.TEMP.contains(id)) continue; // 1.21: temporary download for a lyric video, removed afterwards
                if (done.contains(id)) {
                    if (tracked.contains(id)) Nv119.dropAppCopy(ctx, id); // left over from an earlier run
                    continue;
                }
                seen++;
                boolean okOne = false;
                try { Nv119.copy(ctx, u.downloadCache, d, id, d.request.customCacheKey); okOne = true; } catch (Throwable t) { Log.w(TAG, "119 export one " + id, t); }
                if (okOne) {
                    done.add(id); n++; p().edit().putStringSet("ad_exp118", new HashSet<String>(done)).commit();
                    if (tracked.contains(id)) Nv119.dropAppCopy(ctx, id); // Penyimpanan Internal: Music/NovarioN only
                }
                else { fail++; failToast(); }
            }
            Log.i(TAG, "119 export: pending=" + seen + " copied=" + n + " failed=" + fail);
            Nv119.progressUpdate();
        } catch (Throwable t) {
            Log.w(TAG, "export", t);
            failToast();
        }
    }

    static String[] songMeta(Context ctx, String id) {
        String title = id, artist = null;
        SQLiteDatabase db = null; Cursor c = null;
        try {
            File f = ctx.getDatabasePath("song.db");
            db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            c = db.rawQuery("SELECT s.title, (SELECT a.name FROM song_artist_map m JOIN artist a ON a.id = m.artistId WHERE m.songId = s.id ORDER BY m.position LIMIT 1) FROM song s WHERE s.id = ?", new String[]{id});
            if (c.moveToFirst()) { title = c.getString(0); artist = c.getString(1); }
        } catch (Throwable ignored) {
        } finally { if (c != null) c.close(); if (db != null) db.close(); }
        return new String[]{title == null ? id : title, artist};
    }

    static String clean(String s) {
        return s.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
    }

    static boolean exportOne(Context ctx, SimpleCache cache, Download d) {
        String key = d.request.customCacheKey != null ? d.request.customCacheKey : d.request.id;
        TreeSet spans = cache.getCachedSpans(key);
        if (spans == null || spans.isEmpty()) return false;
        List<File> files = new ArrayList<File>();
        long pos = 0;
        for (Object o : spans) {
            SimpleCacheSpan s = (SimpleCacheSpan) o;
            if (!s.isCached || s.file == null || s.position != pos) return false;
            files.add(s.file);
            pos += s.length;
        }
        if (pos <= 0) return false;
        byte[] head = new byte[12];
        try { InputStream in = new FileInputStream(files.get(0)); in.read(head); in.close(); } catch (Throwable t) { return false; }
        String ext, mime;
        if ((head[0] & 0xFF) == 0x1A && (head[1] & 0xFF) == 0x45 && (head[2] & 0xFF) == 0xDF && (head[3] & 0xFF) == 0xA3) { ext = "webm"; mime = "audio/webm"; }
        else if (head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p') { ext = "m4a"; mime = "audio/mp4"; }
        else if (head[0] == 'O' && head[1] == 'g' && head[2] == 'g') { ext = "ogg"; mime = "audio/ogg"; }
        else if (head[0] == 'I' && head[1] == 'D' && head[2] == '3') { ext = "mp3"; mime = "audio/mpeg"; }
        else { ext = "m4a"; mime = "audio/mp4"; }
        String[] meta = songMeta(ctx, d.request.id);
        String name = clean((meta[1] != null ? meta[1] + " - " : "") + meta[0]);
        if (name.length() > 120) name = name.substring(0, 120);
        name = name + " [" + clean(d.request.id) + "]." + ext;
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = ctx.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/NovarioN");
            v.put(MediaStore.MediaColumns.TITLE, meta[0]);
            if (meta[1] != null) v.put("artist", meta[1]);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = cr.insert(MediaStore.Audio.Media.getContentUri("external_primary"), v);
            if (uri == null) return false;
            try {
                OutputStream out = cr.openOutputStream(uri);
                try { copy(files, out); } finally { out.close(); }
                ContentValues v2 = new ContentValues();
                v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(uri, v2, null, null);
                return true;
            } catch (Throwable t) {
                try { cr.delete(uri, null, null); } catch (Throwable ignored) {}
                Log.w(TAG, "export write", t);
                return false;
            }
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "NovarioN");
            if (!dir.exists() && !dir.mkdirs()) return false;
            File f = new File(dir, name);
            try {
                OutputStream out = new FileOutputStream(f);
                try { copy(files, out); } finally { out.close(); }
                MediaScannerConnection.scanFile(ctx, new String[]{f.getPath()}, new String[]{mime}, null);
                return true;
            } catch (Throwable t) { f.delete(); Log.w(TAG, "export legacy", t); return false; }
        }
    }

    static void copy(List<File> files, OutputStream out) throws java.io.IOException {
        byte[] buf = new byte[65536];
        for (File f : files) {
            InputStream in = new FileInputStream(f);
            try { int r; while ((r = in.read(buf)) > 0) out.write(buf, 0, r); } finally { in.close(); }
        }
    }

    // ------------------------------------------------------------------ Library entry (compose item)
    static final Function1 FACTORY = new Function1() { public Object invoke(Object o) { return libRow((Context) o); } };
    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { try { refreshRow((View) o); } catch (Throwable ignored) {} return Unit.INSTANCE; } };
    public static final ComposableLambdaImpl LIB = new ComposableLambdaImpl(true, 0x4e5d1050, new Function3() {
        public Object invoke(Object scope, Object composer, Object flags) {
            AndroidView_androidKt.AndroidView(FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    });

    static View libRow(final Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        FrameLayout wrap = new FrameLayout(c);
        int pad = NvUtil.dp(c, 12);
        wrap.setPadding(pad, NvUtil.dp(c, 6), pad, NvUtil.dp(c, 6));
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        row.setBackground(new Nv105Draw.Neon(c, 18, 0xFF0D1E33, 0xFF07101D, 0xCC27D8FF, 1.2f, 3));
        int ip = NvUtil.dp(c, 14);
        row.setPadding(ip + NvUtil.dp(c, 4), ip, ip + NvUtil.dp(c, 4), ip);
        Nv105Draw.Icon ic = new Nv105Draw.Icon(c, "hex", Nv105Draw.CYAN);
        row.addView(ic, new LinearLayout.LayoutParams(NvUtil.dp(c, 40), NvUtil.dp(c, 40)));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(c);
        t.setText(Nv105T.t("sd_title"));
        t.setTextColor(Color.WHITE); t.setTextSize(16); t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView s = new TextView(c);
        s.setTag("status");
        s.setTextColor(Nv105Draw.CYAN2); s.setTextSize(12.5f);
        col.addView(t); col.addView(s);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = NvUtil.dp(c, 14);
        row.addView(col, lp);
        Nv105Draw.Icon ch = new Nv105Draw.Icon(c, "chev", Nv105Draw.CYAN);
        row.addView(ch, new LinearLayout.LayoutParams(NvUtil.dp(c, 22), NvUtil.dp(c, 22)));
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { show(v.getContext()); } });
        wrap.addView(row, new FrameLayout.LayoutParams(-1, -2));
        refreshRow(wrap);
        return wrap;
    }

    static void refreshRow(View v) {
        TextView s = (TextView) v.findViewWithTag("status");
        if (s == null) return;
        String st = on() && !hold() ? Nv105T.t("sd_on") + " • " + Nv105T.f("sd_songs", count()) : Nv105T.t("sd_entry_sub");
        s.setText(st);
    }

    // ------------------------------------------------------------------ screen widgets
    static final class Tog extends View {
        boolean on;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Tog(Context c, boolean on) {
            super(c); this.on = on; setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Tog.this.on = !Tog.this.on; invalidate(); } });
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), r = h / 2f;
            RectF b = new RectF(h * 0.12f, h * 0.12f, w - h * 0.12f, h - h * 0.12f);
            r = b.height() / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? 0xFF0B5E7A : 0xFF1A2536);
            if (on) p.setShadowLayer(h * 0.2f, 0, 0, 0xAA27D8FF); else p.clearShadowLayer();
            cv.drawRoundRect(b, r, r, p);
            p.clearShadowLayer();
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(h * 0.05f);
            p.setColor(on ? 0xFF27D8FF : 0xFF3A4A60);
            cv.drawRoundRect(b, r, r, p);
            p.setStyle(Paint.Style.FILL);
            float cx = on ? b.right - r : b.left + r;
            p.setColor(on ? 0xFF35E6FF : 0xFF8592A6);
            if (on) p.setShadowLayer(h * 0.3f, 0, 0, 0xFF27D8FF);
            cv.drawCircle(cx, h / 2f, r * 0.74f, p);
            p.clearShadowLayer();
        }
    }

    static final class Ring extends View {
        int value = 50;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Ring(Context c) { super(c); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
        @Override protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight());
            float sw = s * 0.13f;
            RectF r = new RectF(sw, sw, s - sw, s - sw);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFF15304A); p.clearShadowLayer();
            cv.drawArc(r, 0, 360, false, p);
            p.setColor(0xFF27D8FF); p.setShadowLayer(sw, 0, 0, 0xCC27D8FF);
            cv.drawArc(r, -90, Math.max(6f, 360f * value / 300f), false, p);
            p.clearShadowLayer();
        }
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static int dp(Context c, float v) { return NvUtil.dp(c, v); }

    static int glassCol(int col) {   // 223 Jumlah kaca
        int amt = Nv174Ui.glassAmtMode();
        if (amt == 0) return (col & 0x00FFFFFF) | 0x99000000;   // 240 Tinggi bubble, isi jelas
        if (amt == 2) return (col & 0x00FFFFFF) | 0xFF000000;   // Rendah solid
        return col;                                              // Normal sekarang
    }

    static LinearLayout card(Context c, boolean strong) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(new Nv105Draw.Neon(c, 16, glassCol(strong ? 0xFF0E2238 : 0xFF0B1A2C), glassCol(0xFF081322), strong ? 0xEE27D8FF : 0x9927D8FF, 1.1f, Nv174Ui.glassAmtMode() == 2 ? 0 : strong ? 4 : 2.5f));
        int p = dp(c, 18);
        l.setPadding(p, dp(c, 14), p, dp(c, 14));
        return l;
    }

    static LinearLayout.LayoutParams mp(Context c, float topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(c, topDp);
        return lp;
    }

    static View toggleRow(Context c, String icon, String label, Tog tog) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(c, 8), 0, dp(c, 8));
        r.addView(new Nv105Draw.Icon(c, icon, Nv105Draw.CYAN), new LinearLayout.LayoutParams(dp(c, 26), dp(c, 26)));
        TextView t = text(c, label, 15, 0xFFE8F4FF, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = dp(c, 14); lp.rightMargin = dp(c, 8);
        r.addView(t, lp);
        r.addView(tog, new LinearLayout.LayoutParams(dp(c, 54), dp(c, 32)));
        final Tog tg = tog;
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tg.performClick(); } });
        return r;
    }

    public static void show(final Context c0) {
        try {
            Activity a = NvCtx.activity();
            build(a != null ? a : c0);
        } catch (Throwable t) {
            Log.w(TAG, "smart dl show", t);
        }
    }

    static void build(final Context c) {
        final Dialog d = new Dialog(c, android.R.style.Theme_Translucent_NoTitleBar);
        final int[] src = {src()};
        final int[] loc = {loc()};
        final int[] cnt = {count()};
        final int[] qual = {dlQuality()};   // 223

        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(0xCC02060D);   // 240 scrim lebih pekat, tulisan tidak bertumpuk
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        sv.setFillViewport(true);   // 224
        LinearLayout panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        // 224 jangan software layer: panel tinggi melebihi batas tekstur
        // layer di HP Nova -> menu blank, hanya scrim gelap yang tampil
        panel.setBackground(new Nv105Draw.Neon(c, 26, 0xF20A1728, 0xF2050C17, 0xFF27D8FF, 1.4f, Nv174Ui.glassAmtMode() == 2 ? 0 : 6));   // 240 panel pekat latar tema, bubble kaca
        int pp = dp(c, 24);
        panel.setPadding(pp, pp, pp, pp);
        panel.setClickable(true);

        // header: hex icon, title, subtitle, X
        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(new Nv105Draw.Icon(c, "hex", Nv105Draw.CYAN), new LinearLayout.LayoutParams(dp(c, 64), dp(c, 64)));
        LinearLayout hc = new LinearLayout(c);
        hc.setOrientation(LinearLayout.VERTICAL);
        hc.addView(text(c, Nv105T.t("sd_title"), 22, Color.WHITE, true));
        TextView sub = text(c, Nv105T.t("sd_sub"), 13, Nv105Draw.CYAN, false);
        sub.setShadowLayer(dp(c, 6), 0, 0, 0xAA27D8FF);
        hc.addView(sub);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, -2, 1f);
        hlp.leftMargin = dp(c, 14);
        head.addView(hc, hlp);
        Nv105Draw.Icon x = new Nv105Draw.Icon(c, "x", 0xFFB9C8DA);
        x.glow = false;
        x.setContentDescription(Nv105T.t("sd_close"));
        x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(dp(c, 30), dp(c, 30));
        xlp.gravity = Gravity.TOP;
        head.addView(x, xlp);
        panel.addView(head);

        // toggles card
        LinearLayout tc = card(c, false);
        final Tog wifi = new Tog(c, wifiOnly());
        final Tog auto = new Tog(c, on() && !hold());
        tc.addView(toggleRow(c, "wifi", Nv105T.t("sd_wifi"), wifi));
        View div = new View(c); div.setBackgroundColor(0x3327D8FF);
        tc.addView(div, new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 0.8f))));
        tc.addView(toggleRow(c, "sync", Nv105T.t("sd_auto"), auto));
        panel.addView(tc, mp(c, 18));

        // mode label + help
        LinearLayout ml = new LinearLayout(c);
        ml.setOrientation(LinearLayout.HORIZONTAL);
        ml.setGravity(Gravity.CENTER_VERTICAL);
        TextView mt = text(c, Nv105T.t("sd_mode"), 15, Nv105Draw.CYAN, true);
        mt.setShadowLayer(dp(c, 5), 0, 0, 0x8827D8FF);
        ml.addView(mt);
        Nv105Draw.Icon q = new Nv105Draw.Icon(c, "q", Nv105Draw.CYAN);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22));
        qlp.leftMargin = dp(c, 8);
        ml.addView(q, qlp);
        final TextView help = text(c, Nv105T.t("sd_mode_help"), 12.5f, 0xFFB8D8EE, false);
        help.setVisibility(View.GONE);
        help.setPadding(0, dp(c, 6), 0, 0);
        View.OnClickListener toggleHelp = new View.OnClickListener() { public void onClick(View v) { help.setVisibility(help.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE); } };
        q.setOnClickListener(toggleHelp);
        ml.setOnClickListener(toggleHelp);
        panel.addView(ml, mp(c, 18));
        panel.addView(help);

        // mode tiles (single select)
        LinearLayout tiles = new LinearLayout(c);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        final String[] tk = {"sd_liked", "sd_pl", "sd_taste"};
        final String[] ti = {"heart", "note", "mix"};
        final LinearLayout[] tv = new LinearLayout[3];
        final TextView[] tl = new TextView[3];
        final Runnable[] paintTiles = new Runnable[1];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout t = new LinearLayout(c);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(c, 6), dp(c, 12), dp(c, 6), dp(c, 12));
            t.addView(new Nv105Draw.Icon(c, ti[i], Color.WHITE), new LinearLayout.LayoutParams(dp(c, 28), dp(c, 28)));
            tl[i] = text(c, Nv105T.t(tk[i]), 13, Color.WHITE, false);
            tl[i].setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
            tlp.topMargin = dp(c, 6);
            t.addView(tl[i], tlp);
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { src[0] = idx; paintTiles[0].run(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) lp.leftMargin = dp(c, 10);
            t.setMinimumHeight(dp(c, 100));
            tiles.addView(t, lp);
            tv[i] = t;
        }
        paintTiles[0] = new Runnable() { public void run() {
            for (int i = 0; i < 3; i++) {
                boolean sel = src[0] == i;
                tv[i].setBackground(new Nv105Draw.Neon(c, 14, sel ? 0xFF0F3550 : 0xFF0B1A2C, sel ? 0xFF0A2238 : 0xFF081322, sel ? 0xFF35E6FF : 0x6627D8FF, sel ? 1.6f : 1f, sel ? 5 : 2));
                tl[i].setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                tl[i].setTextColor(sel ? Color.WHITE : 0xFFC9D6E6);
            }
        }};
        paintTiles[0].run();
        panel.addView(tiles, mp(c, 10));

        // Address Downloaded (replaces the quality row)
        LinearLayout ac = card(c, false);
        LinearLayout ah = new LinearLayout(c);
        ah.setOrientation(LinearLayout.HORIZONTAL);
        ah.setGravity(Gravity.CENTER_VERTICAL);
        ah.addView(new Nv105Draw.Icon(c, "folder", Nv105Draw.CYAN), new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
        TextView at = text(c, Nv105T.t("sd_addr"), 15, Nv105Draw.CYAN, true);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
        alp.leftMargin = dp(c, 12);
        ah.addView(at, alp);
        ac.addView(ah);
        final String[][] locs = {{"sd_addr_int", "sd_addr_int_p"}, {"sd_addr_app", "sd_addr_app_p"}};
        final Nv105Draw.Icon[] radios = new Nv105Draw.Icon[2];
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            LinearLayout r = new LinearLayout(c);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, dp(c, 10), 0, 0);
            Nv105Draw.Icon rd = new Nv105Draw.Icon(c, i == loc[0] ? "radio_on" : "radio_off", Nv105Draw.CYAN);
            radios[i] = rd;
            r.addView(rd, new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
            LinearLayout cc = new LinearLayout(c);
            cc.setOrientation(LinearLayout.VERTICAL);
            cc.addView(text(c, (i + 1) + ". " + Nv105T.t(locs[i][0]), 14.5f, Color.WHITE, false));
            cc.addView(text(c, Nv105T.t(locs[i][1]), 12, 0xFF8FB4CF, false));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
            clp.leftMargin = dp(c, 12);
            r.addView(cc, clp);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (idx == LOC_INTERNAL && Nv139Guest.blockInternal(v.getContext())) return;   // 1.02 vc39 guest
                loc[0] = idx;
                for (int k = 0; k < 2; k++) { radios[k].kind = k == idx ? "radio_on" : "radio_off"; radios[k].invalidate(); }
            }});
            ac.addView(r);
        }
        panel.addView(ac, mp(c, 16));

        // 223 Kualitas download Medium | High | Ultra (3 ubin sejajar, pas)
        LinearLayout ql = new LinearLayout(c);
        ql.setOrientation(LinearLayout.HORIZONTAL);
        ql.setGravity(Gravity.CENTER_VERTICAL);
        TextView qt = text(c, Nv105T.t("sd_quality"), 15, Nv105Draw.CYAN, true);
        qt.setShadowLayer(dp(c, 5), 0, 0, 0x8827D8FF);
        ql.addView(qt);
        TextView qd = text(c, Nv105T.t("sd_quality_d"), 12, 0xFF8FB4CF, false);
        LinearLayout.LayoutParams qdlp = new LinearLayout.LayoutParams(0, -2, 1f);
        qdlp.leftMargin = dp(c, 10);
        ql.addView(qd, qdlp);
        panel.addView(ql, mp(c, 18));
        LinearLayout qtiles = new LinearLayout(c);   // 315: 5 tingkat, baris 3 + 2
        qtiles.setOrientation(LinearLayout.VERTICAL);
        LinearLayout qrow1 = new LinearLayout(c); qrow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout qrow2 = new LinearLayout(c); qrow2.setOrientation(LinearLayout.HORIZONTAL);
        qtiles.addView(qrow1);
        LinearLayout.LayoutParams qr2lp = new LinearLayout.LayoutParams(-1, -2); qr2lp.topMargin = dp(c, 10);
        qtiles.addView(qrow2, qr2lp);
        final String[] qk = {"Medium", "High", "Ultra", "Extreme Hi-Res", "Impossible Master"};
        final LinearLayout[] qv = new LinearLayout[5];
        final TextView[] qlab = new TextView[5];
        final Runnable[] paintQual = new Runnable[1];
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout t = new LinearLayout(c);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(c, 6), dp(c, 12), dp(c, 6), dp(c, 12));
            qlab[i] = text(c, qk[i], 14, Color.WHITE, false);
            qlab[i].setGravity(Gravity.CENTER);
            t.addView(qlab[i]);
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { qual[0] = idx; paintQual[0].run(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i % 3 > 0) lp.leftMargin = dp(c, 10);
            t.setMinimumHeight(dp(c, 54));
            (i < 3 ? qrow1 : qrow2).addView(t, lp);
            qv[i] = t;
        }
        paintQual[0] = new Runnable() { public void run() {
            for (int i = 0; i < 5; i++) {
                boolean sel = qual[0] == i;
                qv[i].setBackground(new Nv105Draw.Neon(c, 14, glassCol(sel ? 0xFF0F3550 : 0xFF0B1A2C), glassCol(sel ? 0xFF0A2238 : 0xFF081322), sel ? 0xFF35E6FF : 0x6627D8FF, sel ? 1.6f : 1f, Nv174Ui.glassAmtMode() == 2 ? 0 : sel ? 5 : 2));
                qlab[i].setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                qlab[i].setTextColor(sel ? Color.WHITE : 0xFFC9D6E6);
            }
        }};
        paintQual[0].run();
        panel.addView(qtiles, mp(c, 10));
        // 314 label jujur: arti tiap tier + fallback terdekat (Ultra bisa sama High)
        TextView qnote = text(c, Nv105T.t("sd_quality_note"), 12, 0xFF8FB4CF, false);
        panel.addView(qnote, mp(c, 8));

        // How Much (replaces estimated storage)
        LinearLayout hm = card(c, true);
        LinearLayout hr = new LinearLayout(c);
        hr.setOrientation(LinearLayout.HORIZONTAL);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        final Ring ring = new Ring(c);
        ring.value = cnt[0];
        hr.addView(ring, new LinearLayout.LayoutParams(dp(c, 56), dp(c, 56)));
        LinearLayout hcol = new LinearLayout(c);
        hcol.setOrientation(LinearLayout.VERTICAL);
        hcol.addView(text(c, Nv105T.t("sd_how"), 12.5f, Nv105Draw.CYAN, true));
        final TextView big = text(c, Nv105T.f("sd_songs", cnt[0]), 24, Color.WHITE, true);
        hcol.addView(big);
        hcol.addView(text(c, Nv105T.t("sd_how_sub"), 12, 0xFF9FC1DA, false));
        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(0, -2, 1f);
        hclp.leftMargin = dp(c, 14);
        hr.addView(hcol, hclp);
        hm.addView(hr);
        LinearLayout sr = new LinearLayout(c);
        sr.setOrientation(LinearLayout.HORIZONTAL);
        sr.setGravity(Gravity.CENTER_VERTICAL);
        Nv105Draw.Icon minus = new Nv105Draw.Icon(c, "minus", Nv105Draw.CYAN);
        Nv105Draw.Icon plus = new Nv105Draw.Icon(c, "plus", Nv105Draw.CYAN);
        final SeekBar sb = new SeekBar(c);
        sb.setMax(299);
        sb.setProgress(cnt[0] - 1);
        try {
            sb.setProgressTintList(android.content.res.ColorStateList.valueOf(Nv105Draw.CYAN));
            sb.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFF7FF0FF));
            sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF2A4560));
        } catch (Throwable ignored) {}
        final Runnable upd = new Runnable() { public void run() { big.setText(Nv105T.f("sd_songs", cnt[0])); ring.value = cnt[0]; ring.invalidate(); } };
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) { cnt[0] = v + 1; upd.run(); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        minus.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (cnt[0] > 1) { cnt[0]--; sb.setProgress(cnt[0] - 1); upd.run(); } } });
        plus.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (cnt[0] < 300) { cnt[0]++; sb.setProgress(cnt[0] - 1); upd.run(); } } });
        sr.addView(minus, new LinearLayout.LayoutParams(dp(c, 34), dp(c, 34)));
        sr.addView(sb, new LinearLayout.LayoutParams(0, -2, 1f));
        sr.addView(plus, new LinearLayout.LayoutParams(dp(c, 34), dp(c, 34)));
        hm.addView(sr, mp(c, 8));
        int[] pr = progress();
        if (pr[0] >= 0 && pr[1] > 0) hm.addView(text(c, Nv105T.f("sd_ready", pr[0], pr[1]), 12, 0xFF7FE3FF, false), mp(c, 4));
        panel.addView(hm, mp(c, 16));

        // footer note
        LinearLayout nc = card(c, false);
        nc.setOrientation(LinearLayout.HORIZONTAL);
        nc.setGravity(Gravity.CENTER_VERTICAL);
        nc.addView(new Nv105Draw.Icon(c, "star", Nv105Draw.CYAN), new LinearLayout.LayoutParams(dp(c, 26), dp(c, 26)));
        TextView nt = text(c, Nv105T.t("sd_note"), 13, 0xFFCFE3F3, false);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
        nlp.leftMargin = dp(c, 12);
        nc.addView(nt, nlp);
        panel.addView(nc, mp(c, 14));

        // CANCEL / SAVE
        LinearLayout br = new LinearLayout(c);
        br.setOrientation(LinearLayout.HORIZONTAL);
        TextView cancel = text(c, Nv105T.t("sd_cancel"), 15, 0xFFD5E2F0, true);
        cancel.setGravity(Gravity.CENTER);
        cancel.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        cancel.setBackground(new Nv105Draw.Neon(c, 26, 0xFF0B1625, 0xFF08111D, 0x8827D8FF, 1.2f, 2));
        TextView save = text(c, Nv105T.t("sd_save"), 15, 0xFF03202B, true);
        save.setGravity(Gravity.CENTER);
        save.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        save.setBackground(new Nv105Draw.Neon(c, 26, 0xFF5CF0FF, 0xFF1FC8F2, 0xFF8FF6FF, 1.2f, 7));
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, dp(c, 60), 1f);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, dp(c, 60), 1f);
        b2.leftMargin = dp(c, 14);
        br.addView(cancel, b1);
        br.addView(save, b2);
        panel.addView(br, mp(c, 18));

        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            cancelPending(c);
            Toast.makeText(c, Nv105T.t("sd_stopped"), Toast.LENGTH_SHORT).show();
            d.dismiss();
        }});
        save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            boolean wasOn = on() && !hold();
            boolean run159 = p().getBoolean("ad159_run", false); // r8-dl
            Nv119.clearWant();
            p().edit().putBoolean("dl_wifi", wifi.on).putBoolean("ad_on", auto.on).putInt("ad_src5", src[0])
                    .putInt("ad_count", cnt[0]).putInt("ad_loc", loc[0]).putInt("ad_quality", qual[0])   // 223
                    .putBoolean("ad_hold", false).commit();
            // r8-dl #2: turning Smart on with no active run starts a fresh run (existing downloads become
            // baseline, "How Much" adds that many new songs). Resuming after auto-off keeps the run, so
            // raising the count in the same SAVE adds only the difference. Saving with Smart off ends the
            // run, so the next time it is turned on it adds the full "How Much" again.
            if (auto.on && !wasOn && !run159) p().edit().putBoolean("ad159_fresh", true).commit(); // r8-dl
            else if (!auto.on) p().edit().remove("ad159_run").remove("ad159_base") // r8-dl
                    .remove("ad159_owned").remove("ad159_fresh").commit(); // r8-dl
            applyNow();
            if (auto.on) {
                if (loc[0] == LOC_INTERNAL && Build.VERSION.SDK_INT < 29 && c instanceof Activity
                        && c.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
                    try { ((Activity) c).requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, 19970); } catch (Throwable ignored) {}
                    Toast.makeText(c, Nv105T.t("sd_perm"), Toast.LENGTH_LONG).show();
                }
                if (util() == null) Toast.makeText(c, Nv105T.t("sd_noutil"), Toast.LENGTH_LONG).show();
                else if (wifi.on && NvDl.metered(c)) Toast.makeText(c, Nv105T.t("sd_waitwifi"), Toast.LENGTH_LONG).show();
                else Toast.makeText(c, Nv105T.t("sd_started"), Toast.LENGTH_SHORT).show();
                syncAsync();
            } else {
                if (wasOn) { cancelPending(c); p().edit().putBoolean("ad_hold", false).apply(); }
                Toast.makeText(c, Nv105T.t("sd_saved"), Toast.LENGTH_SHORT).show();
            }
            apply();
            d.dismiss();
        }});

        int side = dp(c, 14);
        sv.setPadding(side, dp(c, 28), side, dp(c, 28));
        sv.addView(panel, new FrameLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        int maxW = dp(c, 540);
        if (c.getResources().getDisplayMetrics().widthPixels > maxW) slp.width = maxW;
        root.addView(sv, slp);
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setLayout(-1, -1);
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setDimAmount(0.45f);   // 224
        }
        d.show();
        // 224 jaga-jaga: pastikan panel terukur & terlihat setelah tampil
        panel.post(new Runnable() { public void run() {
            try {
                if (panel.getHeight() == 0 || panel.getVisibility() != View.VISIBLE) {
                    panel.setVisibility(View.VISIBLE);
                    panel.requestLayout(); sv.requestLayout(); root.requestLayout();
                }
                sv.scrollTo(0, 0);
            } catch (Throwable ignored) {}
        }});
    }
}
