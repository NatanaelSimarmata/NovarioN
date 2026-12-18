package com.novarion.app.nv;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.exoplayer.offline.DefaultDownloadIndex;
import androidx.media3.exoplayer.offline.Download;
import androidx.media3.exoplayer.offline.DownloadService;
import com.metrolist.music.playback.DownloadUtil;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NovarioN 1.19 (task 1 + 4): saving songs to Music/NovarioN and Smart Download progress.
 *
 * Real root cause of 1.17/1.18: DownloadManager.downloads only holds downloads that are NOT finished (Media3 drops
 * terminal states from that list). Save to device (1.18) looked the song up there -> "NOT_DOWNLOADED" -> "Gagal
 * menyimpan lagu"; the Smart Download export loop also walked that list, saw no finished song and never copied
 * anything (so no fail toast either). Finished downloads are now read from the download index (database).
 * WebM/Opus is remuxed into Ogg Opus (.ogg, audio/ogg) without re-encoding: Music/ accepts it on every Android.
 */
public final class Nv119 {
    private Nv119() {}

    static final String TAG = "NovarioN";
    public static final int SAVED = 1, EXISTS = 0, SAVED_DL = 2;

    static {
        Nv105T.p("sv119_exists", "Already in Music/NovarioN", "Sudah ada di Music/NovarioN", "Déjà dans Music/NovarioN",
                "Már megvan a Music/NovarioN mappában", "Music/NovarioN に保存済みです", "已在 Music/NovarioN 中");
        Nv105T.p("sv119_dl", "Saved to Download/NovarioN", "Tersimpan di Download/NovarioN", "Enregistré dans Download/NovarioN",
                "Mentve: Download/NovarioN", "Download/NovarioN に保存しました", "已儲存到 Download/NovarioN");
        Nv105T.p("sv119_saving", "Saving…", "Menyimpan…", "Enregistrement…", "Mentés…", "保存中…", "正在儲存…");
        Nv105T.p("sd119_n_title", "Smart Downloads", "Unduhan Pintar", "Téléchargements intelligents", "Intelligens letöltések",
                "スマートダウンロード", "智能下載");
        Nv105T.p("sd119_n_prog", "%1$d/%2$d songs downloaded", "%1$d/%2$d lagu terunduh", "%1$d/%2$d titres téléchargés",
                "%1$d/%2$d dal letöltve", "%1$d/%2$d 曲ダウンロード済み", "已下載 %1$d/%2$d 首歌曲");
        Nv105T.p("sd119_n_done", "Done: %1$d/%2$d songs. Smart Downloads turned off", "Selesai: %1$d/%2$d lagu. Unduhan Pintar dimatikan",
                "Terminé : %1$d/%2$d titres. Téléchargements intelligents désactivés", "Kész: %1$d/%2$d dal. Intelligens letöltések kikapcsolva",
                "完了：%1$d/%2$d 曲。スマートダウンロードをオフにしました", "完成：%1$d/%2$d 首歌曲。智能下載已關閉");
        Nv105T.p("rs119_busy", "Restoring…", "Memulihkan…", "Restauration…", "Visszaállítás…", "復元中…", "正在還原…");
        Nv105T.p("rs119_sub", "The app restarts by itself when it is done", "Aplikasi akan mulai ulang sendiri setelah selesai",
                "L'application redémarre d'elle-même à la fin", "Az alkalmazás a végén magától újraindul", "完了するとアプリが自動で再起動します", "完成後應用程式會自動重新啟動");
        Nv105T.p("imp119_fav", "Save to Favourites", "Simpan ke Favorit", "Enregistrer dans les favoris", "Mentés a kedvencekhez", "お気に入りに保存", "儲存到最愛");
        Nv105T.p("imp119_faved", "%1$d songs added to Favourites", "%1$d lagu ditambahkan ke Favorit", "%1$d titres ajoutés aux favoris", "%1$d dal hozzáadva a kedvencekhez", "%1$d 曲をお気に入りに追加しました", "已將 %1$d 首歌曲加入最愛");
        Nv105T.p("sd119_n_ch", "Smart Downloads progress", "Progres Unduhan Pintar", "Progression des téléchargements intelligents",
                "Intelligens letöltések állapota", "スマートダウンロードの進行状況", "智能下載進度");
    }

    static SharedPreferences p() { return NvCtx.prefs(); }

    // ------------------------------------------------------------------ downloads incl. finished ones
    /** All downloads: the index (finished + others) overlaid with the live list (fresher state while running). */
    public static List<Object> all(DownloadUtil u) {
        LinkedHashMap<String, Object> m = new LinkedHashMap<String, Object>();
        Cursor c = null;
        try {
            DefaultDownloadIndex ix = u.downloadManager.downloadIndex;
            ix.ensureInitialized();
            c = ix.getCursor(null, null);
            while (c.moveToNext()) {
                Download d = DefaultDownloadIndex.getDownloadForCurrentRow(c);
                if (d != null && d.request != null) m.put(d.request.id, d);
            }
        } catch (Throwable t) { Log.w(TAG, "119 index", t); }
        finally { try { if (c != null) c.close(); } catch (Throwable ignored) {} }
        try {
            for (Object o : new ArrayList<Object>(u.downloadManager.downloads)) {
                Download d = (Download) o;
                m.put(d.request.id, d);
            }
        } catch (Throwable ignored) {}
        return new ArrayList<Object>(m.values());
    }

    static Download get(DownloadUtil u, String id) {
        try {
            for (Object o : new ArrayList<Object>(u.downloadManager.downloads)) {
                Download d = (Download) o;
                if (id.equals(d.request.id)) return d;
            }
        } catch (Throwable ignored) {}
        try { return u.downloadManager.downloadIndex.getDownload(id); } catch (Throwable t) { Log.w(TAG, "119 get", t); }
        return null;
    }

    // ------------------------------------------------------------------ copy
    static boolean exists(ContentResolver cr, Uri coll, String dir, String name) {
        Cursor c = null;
        try {
            c = cr.query(coll, new String[]{"_id"}, "relative_path=? AND _display_name=?", new String[]{dir + "/", name}, null);
            return c != null && c.moveToFirst();
        } catch (Throwable t) { return false; }
        finally { if (c != null) c.close(); }
    }

    static File joined(Context ctx, List<File> files) throws Exception {
        if (files.size() == 1) return files.get(0);
        File tmp = new File(ctx.getCacheDir(), "nv119-src.tmp");
        OutputStream out = new FileOutputStream(tmp);
        try { Nv105Dl.copy(files, out); } finally { out.close(); }
        return tmp;
    }

    /** WebM/Matroska Opus -> Ogg Opus, packets copied as they are (no re-encode). */
    static void remux(File src, java.io.FileDescriptor fd) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaMuxer mx = null;
        try {
            ex.setDataSource(src.getPath());
            int track = -1; MediaFormat f = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat tf = ex.getTrackFormat(i);
                String mime = tf.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) { track = i; f = tf; break; }
            }
            if (track < 0) throw new Exception("NO_AUDIO_TRACK");
            String mime = f.getString(MediaFormat.KEY_MIME);
            if (!"audio/opus".equals(mime)) throw new Exception("NOT_OPUS " + mime);
            mx = new MediaMuxer(fd, 4 /* MUXER_OUTPUT_OGG */);
            int t = mx.addTrack(f);
            mx.start();
            ex.selectTrack(track);
            int cap = 256 * 1024;
            try { if (f.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) cap = Math.max(cap, f.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)); } catch (Throwable ignored) {}
            ByteBuffer buf = ByteBuffer.allocate(cap);
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            int n, count = 0;
            while ((n = ex.readSampleData(buf, 0)) >= 0) {
                int fl = (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0 ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
                bi.set(0, n, Math.max(0, ex.getSampleTime()), fl);
                mx.writeSampleData(t, buf, bi);
                count++;
                ex.advance();
            }
            if (count == 0) throw new Exception("NO_SAMPLES");
            mx.stop();
        } finally {
            try { if (mx != null) mx.release(); } catch (Throwable ignored) {}
            try { ex.release(); } catch (Throwable ignored) {}
        }
    }

    static Uri insert(ContentResolver cr, Uri coll, String dir, String name, String mime, String[] meta) {
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, dir);
        v.put(MediaStore.MediaColumns.TITLE, meta[0]);
        if (meta[1] != null && coll.toString().contains("/audio/")) v.put("artist", meta[1]);
        v.put(MediaStore.MediaColumns.IS_PENDING, 1);
        try { return cr.insert(coll, v); } catch (Throwable t) { Log.w(TAG, "119 insert " + dir + "/" + name, t); return null; }
    }

    static void publish(ContentResolver cr, Uri uri) {
        ContentValues v2 = new ContentValues();
        v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
        cr.update(uri, v2, null, null);
    }

    /** Copy one finished download to Music/NovarioN (.ogg for Opus, .m4a for AAC). SAVED / EXISTS / SAVED_DL. */
    public static int copy(Context ctx, SimpleCache cache, Download d, String id, String customKey) throws Exception {
        List<File> files = Nv118.spans(cache, id);
        if (files == null && customKey != null) files = Nv118.spans(cache, customKey);
        if (files == null) throw new Exception("NOT_CACHED " + id);
        if (Build.VERSION.SDK_INT < 29) {
            if (d == null) throw new Exception("LEGACY_NO_DOWNLOAD");
            return Nv118.copy(ctx, cache, d);
        }
        String kind = Nv118.sniff(files.get(0));
        String[] meta = Nv105Dl.songMeta(ctx, id);
        String base = Nv105Dl.clean((meta[1] != null && meta[1].length() > 0 ? meta[1] + " - " : "") + meta[0]);
        if (base.length() > 120) base = base.substring(0, 120).trim();
        if (base.length() == 0) base = "NovarioN " + Nv105Dl.clean(id);
        ContentResolver cr = ctx.getContentResolver();
        Uri audio = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String ext = "webm".equals(kind) ? "ogg" : ("mp3".equals(kind) ? "mp3" : ("ogg".equals(kind) ? "ogg" : "m4a"));
        String mime = "ogg".equals(ext) ? "audio/ogg" : ("mp3".equals(ext) ? "audio/mpeg" : "audio/mp4");
        String name = base + "." + ext;
        if (exists(cr, audio, Nv118.DIR, name)) { Log.i(TAG, "119 exists " + name); return EXISTS; }
        Exception err = null;
        Uri uri = insert(cr, audio, Nv118.DIR, name, mime, meta);
        if (uri != null) {
            try {
                if ("webm".equals(kind)) {
                    File src = joined(ctx, files);
                    ParcelFileDescriptor pfd = cr.openFileDescriptor(uri, "rw");
                    if (pfd == null) throw new java.io.IOException("no fd");
                    try { remux(src, pfd.getFileDescriptor()); } finally { pfd.close(); }
                    if (src.getName().equals("nv119-src.tmp")) src.delete();
                } else {
                    OutputStream out = cr.openOutputStream(uri);
                    if (out == null) throw new java.io.IOException("no stream");
                    try { Nv105Dl.copy(files, out); } finally { out.close(); }
                }
                publish(cr, uri);
                Log.i(TAG, "119 saved " + Nv118.DIR + "/" + name);
                return SAVED;
            } catch (Exception e) {
                err = e;
                Log.w(TAG, "119 music write " + name, e);
                try { cr.delete(uri, null, null); } catch (Throwable ignored) {}
            }
        } else err = new Exception("insert null");
        // Fallback (as the stock exporter did): original file into Download/NovarioN.
        Uri dls = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
        String rawExt = "webm".equals(kind) ? "webm" : ext;
        String rawName = base + "." + rawExt;
        if (exists(cr, dls, "Download/NovarioN", rawName)) return SAVED_DL;
        Uri u2 = insert(cr, dls, "Download/NovarioN", rawName, "webm".equals(kind) ? "audio/webm" : mime, meta);
        if (u2 == null) throw err;
        try {
            OutputStream out = cr.openOutputStream(u2);
            if (out == null) throw new java.io.IOException("no stream");
            try { Nv105Dl.copy(files, out); } finally { out.close(); }
            publish(cr, u2);
            Log.i(TAG, "119 saved (fallback) Download/NovarioN/" + rawName);
            return SAVED_DL;
        } catch (Exception e) {
            try { cr.delete(u2, null, null); } catch (Throwable ignored) {}
            throw err;
        }
    }

    // ------------------------------------------------------------------ Save to device (song menu)
    static final java.util.concurrent.ExecutorService IO = java.util.concurrent.Executors.newSingleThreadExecutor(
            new java.util.concurrent.ThreadFactory() { public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "nv119-save"); t.setDaemon(true); return t; } });

    static void toast(final Context c, final String s) {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
        }});
    }

    static String res(Context c, String name, String fb) {
        if (!(c instanceof android.app.Activity)) { String s152 = Nv152Tx.res(name); if (s152 != null) return s152; }   // 1.23 C8
        try {
            int id = c.getResources().getIdentifier(name, "string", c.getPackageName());
            if (id != 0) return c.getString(id);
        } catch (Throwable ignored) {}
        return fb;
    }

    /** Replaces DownloadExporter.export + its toast in SongMenu. Work runs off the main thread. */
    public static void saveAsync(Context ctx, final DownloadUtil u0, final String id) {
        try { if (Nv139Guest.blockSave(ctx)) return; } catch (Throwable ignored) {}   // 1.02 vc39 guest: Simpan ke perangkat needs Google
        final Context c = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        IO.execute(new Runnable() { public void run() {
            String msg;
            try {
                DownloadUtil u = u0 != null ? u0 : Nv105Dl.util();
                if (u == null || u.downloadManager == null || id == null) throw new Exception("NO_UTIL");
                Download d = get(u, id);
                String key = d != null && d.request != null ? d.request.customCacheKey : null;
                if (d != null && d.state != 3) throw new Exception("NOT_DOWNLOADED state=" + d.state);
                int r = copy(c, u.downloadCache, d, id, key);
                msg = r == SAVED ? res(c, "saved_to_device", "Saved to Music/NovarioN")
                        : r == EXISTS ? Nv105T.t("sv119_exists") : Nv105T.t("sv119_dl");
            } catch (Throwable t) {
                Log.w(TAG, "119 save to device " + id, t);
                msg = res(c, "save_to_device_failed", "Failed to save");
            }
            toast(c, msg);
        }});
    }

    // ------------------------------------------------------------------ Smart Download progress / auto-off
    static final int NID = 11901;
    static volatile long lastNote;

    static Set<String> exported() { return new HashSet<String>(p().getStringSet("ad_exp118", new HashSet<String>())); }

    public static void setWant(List<String> ids) {
        StringBuilder b = new StringBuilder();
        for (String s : ids) { if (b.length() > 0) b.append('\n'); b.append(s); }
        p().edit().putString("ad_want119", b.toString()).apply();
    }

    static List<String> want() {
        String s = p().getString("ad_want119", "");
        List<String> out = new ArrayList<String>();
        if (s == null || s.length() == 0) return out;
        for (String x : s.split("\n")) if (x.length() > 0) out.add(x);
        return out;
    }

    public static void clearWant() { p().edit().remove("ad_want119").apply(); cancelNote(); }

    /** Recompute X/Y; show the notification; when everything is done switch Smart Downloads off. */
    public static void progressUpdate() {
        try {
            if (!Nv105Dl.on() || Nv105Dl.hold()) return;
            List<String> w = want();
            if (w.isEmpty()) return;
            DownloadUtil u = Nv105Dl.util();
            if (u == null || u.downloadManager == null) return;
            Map<String, Integer> st = new java.util.HashMap<String, Integer>();
            for (Object o : all(u)) { Download d = (Download) o; st.put(d.request.id, d.state); }
            boolean internal = Nv105Dl.loc() == Nv105Dl.LOC_INTERNAL;
            Set<String> ex = exported();
            int done = 0;
            for (String id : w) {
                Integer s = st.get(id);
                if (internal ? ex.contains(id) : (s != null && s == 3)) done++;
            }
            int total = w.size();
            if (done >= total) {
                p().edit().putBoolean("ad_on", false).remove("ad_want119").apply();
                Log.i(TAG, "119 smart dl complete " + done + "/" + total + " -> off");
                note(done, total, true);
                NvUtil.MAIN.post(new Runnable() { public void run() { Nv105Dl.applyNow(); } });
            } else {
                note(done, total, false);
            }
        } catch (Throwable t) { Log.w(TAG, "119 progress", t); }
    }

    static boolean canNotify(Context c) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    static void note(int done, int total, boolean finished) {
        try {
            Context c = NvCtx.ctx();
            if (c == null || !canNotify(c)) return;
            long now = System.currentTimeMillis();
            if (!finished && now - lastNote < 1500) return;
            lastNote = now;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel("nv119_sd", Nv105T.t("sd119_n_ch"), NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, "nv119_sd") : new Notification.Builder(c);
            b.setSmallIcon(finished ? android.R.drawable.stat_sys_download_done : android.R.drawable.stat_sys_download)
             .setContentTitle(Nv105T.t("sd119_n_title"))
             .setContentText(finished ? Nv105T.f("sd119_n_done", done, total) : Nv105T.f("sd119_n_prog", done, total))
             .setOnlyAlertOnce(true)
             .setOngoing(!finished)
             .setAutoCancel(finished);
            if (!finished) b.setProgress(total, done, false);
            try {
                Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
                if (li != null) li.putExtra("nv152_norestore", true);   // 1.23 C6
                if (li != null) b.setContentIntent(PendingIntent.getActivity(c, NID, li, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            } catch (Throwable ignored) {}
            nm.notify(NID, b.build());
        } catch (Throwable t) { Log.w(TAG, "119 note", t); }
    }

    static void cancelNote() {
        try {
            Context c = NvCtx.ctx();
            NotificationManager nm = c == null ? null : (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NID);
        } catch (Throwable ignored) {}
    }

    /** Internal storage chosen: the song now lives in Music/NovarioN only -> remove the app copy (Smart Download songs). */
    public static void dropAppCopy(Context ctx, String id) {
        try { DownloadService.sendRemoveDownload(ctx, id); Log.i(TAG, "119 removed app copy " + id); }
        catch (Throwable t) { Log.w(TAG, "119 drop " + id, t); }
    }

    // ------------------------------------------------------------------ task 2: Restore feedback
    static volatile android.app.Dialog busy;

    /** Called right before BackupRestoreViewModel.restore: an opaque "Memulihkan…" box so one tap is enough. */
    public static void restoring(Context c) {
        try {
            if (!(c instanceof android.app.Activity)) { Toast.makeText(c, Nv105T.t("rs119_busy"), Toast.LENGTH_LONG).show(); return; }
            final android.app.Activity a = (android.app.Activity) c;
            if (busy != null && busy.isShowing()) return;
            android.app.Dialog d = new android.app.Dialog(a);
            d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            d.setCancelable(false);
            android.widget.LinearLayout box = new android.widget.LinearLayout(a);
            box.setOrientation(android.widget.LinearLayout.VERTICAL);
            box.setGravity(android.view.Gravity.CENTER);
            int pad = NvUtil.dp(a, 24);
            box.setPadding(pad, pad, pad, pad);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(0xFF1B222B); bg.setCornerRadius(NvUtil.dp(a, 24));
            box.setBackground(bg);
            android.widget.ProgressBar pb = new android.widget.ProgressBar(a);
            try { pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(0xFFC7D3E0)); } catch (Throwable ignored) {}
            box.addView(pb, new android.widget.LinearLayout.LayoutParams(NvUtil.dp(a, 44), NvUtil.dp(a, 44)));
            android.widget.TextView t = new android.widget.TextView(a);
            t.setText(Nv105T.t("rs119_busy")); t.setTextColor(0xFFF1F4F8); t.setTextSize(17); t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            t.setGravity(android.view.Gravity.CENTER); t.setPadding(0, NvUtil.dp(a, 14), 0, NvUtil.dp(a, 4));
            box.addView(t);
            android.widget.TextView s2 = new android.widget.TextView(a);
            s2.setText(Nv105T.t("rs119_sub")); s2.setTextColor(0xFFB7C3D0); s2.setTextSize(13); s2.setGravity(android.view.Gravity.CENTER);
            box.addView(s2);
            d.setContentView(box);
            android.view.Window w = d.getWindow();
            if (w != null) w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            d.show();
            busy = d;
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                try { if (busy != null && busy.isShowing()) busy.dismiss(); } catch (Throwable ignored) {}
                busy = null;
            }}, 90000);
        } catch (Throwable t) { Log.w(TAG, "119 restoring", t); }
    }

    // ------------------------------------------------------------------ task 3: Impor -> Favorit
    public static void likeAll(final android.app.Activity a, final List<NvYtm.Item> items) {
        final com.metrolist.music.db.MusicDatabase db = a instanceof com.metrolist.music.MainActivity ? ((com.metrolist.music.MainActivity) a).database : null;
        if (db == null) { NvUtil.toast(NvText.t("imp_fail")); return; }
        Nv114.SOC.execute(new Runnable() { public void run() {
            int n = 0;
            kotlin.jvm.functions.Function1 same = new kotlin.jvm.functions.Function1() { public Object invoke(Object o) { return o; } };
            for (NvYtm.Item it : items) {
                try {
                    com.metrolist.music.db.entities.Song s = db.getSongByIdBlocking(it.id);
                    if (s == null) {
                        List<com.metrolist.music.models.MediaMetadata.Artist> ar = new java.util.ArrayList<com.metrolist.music.models.MediaMetadata.Artist>();
                        if (it.artistName != null) ar.add(new com.metrolist.music.models.MediaMetadata.Artist(it.artistId, it.artistName));
                        com.metrolist.music.models.MediaMetadata.Album al = it.albumId == null ? null : new com.metrolist.music.models.MediaMetadata.Album(it.albumId, it.albumName == null ? "" : it.albumName);
                        com.metrolist.music.models.MediaMetadata md = new com.metrolist.music.models.MediaMetadata(it.id, it.title == null ? it.id : it.title, ar, it.duration > 0 ? it.duration : -1, it.thumb, al,
                                (String) null, (String) null, false, (String) null, (String) null, (String) null, false, (String) null);
                        try { db.insert(md, same); } catch (Throwable t) { Log.w(TAG, "119 fav insert", t); }
                        s = db.getSongByIdBlocking(it.id);
                    }
                    if (s != null && s.song != null) {
                        if (!s.song.liked) db.update(s.song.toggleLike(true));
                        n++;
                    }
                } catch (Throwable t) { Log.w(TAG, "119 fav", t); }
            }
            NvUtil.toast(Nv105T.f("imp119_faved", n));
        }});
    }
}
