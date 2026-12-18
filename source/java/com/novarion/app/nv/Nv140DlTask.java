package com.novarion.app.nv;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.widget.Toast;
import com.novarion.app.nv.Nv140Yt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 1.03 vc40 (worker "dl") — background download queue (one at a time, in-process thread; no new service/permission).
 * Progress notification only when notifications are already allowed (API 33+: POST_NOTIFICATIONS granted); otherwise
 * in-app progress (Account › Download) + toast when finished.
 */
final class Nv140DlTask {
    private Nv140DlTask() {}

    static final int ST_WAIT = 0, ST_RUN = 1, ST_DONE = 2, ST_FAIL = 3, ST_CANCEL = 4;

    static final class Task {
        final String id; final Video v; final StreamOpt opt; final boolean movies; final AtomicBoolean cancel = new AtomicBoolean();
        volatile int state = ST_WAIT, permille; volatile String stage, err; volatile Nv140DlStore.Item result; volatile boolean movedToApp;
        final int nid;
        Task(String id, Video v, StreamOpt opt, boolean movies, int nid) { this.id = id; this.v = v; this.opt = opt; this.movies = movies; this.nid = nid; }
    }

    static final List<Task> TASKS = new CopyOnWriteArrayList<Task>();
    static final CopyOnWriteArrayList<Runnable> LISTENERS = new CopyOnWriteArrayList<Runnable>();
    static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    static final Handler MAIN = new Handler(Looper.getMainLooper());
    static int nidSeq = 140400;

    static void changed() {
        MAIN.post(new Runnable() { public void run() { for (Runnable r : LISTENERS) try { r.run(); } catch (Throwable ignored) {} } });
    }

    static Task running(String vid) {
        for (Task t : TASKS) if (t.v.id != null && t.v.id.equals(vid) && (t.state == ST_WAIT || t.state == ST_RUN)) return t;
        return null;
    }

    /** Only active / failed tasks are shown (finished ones live in the index). */
    static List<Task> visible() {
        List<Task> l = new ArrayList<Task>();
        for (Task t : TASKS) if (t.state == ST_WAIT || t.state == ST_RUN || t.state == ST_FAIL) l.add(t);
        return l;
    }

    static void dismiss(Task t) { TASKS.remove(t); cancelNote(t); changed(); }

    static void cancel(Task t) {
        t.cancel.set(true);
        if (t.state == ST_WAIT) { t.state = ST_CANCEL; TASKS.remove(t); }
        cancelNote(t);
        changed();
    }

    static Task start(final Context app, final Video v, final StreamOpt opt, final boolean movies) {
        final Task t = new Task(v.id + "_" + opt.height + "_" + System.currentTimeMillis(), v, opt, movies, nidSeq++);
        t.stage = Nv140YtDl.S("dl140_wait");
        TASKS.add(t);
        changed();
        EXEC.execute(new Runnable() { public void run() { runTask(app, t); } });
        return t;
    }

    static void runTask(final Context c, final Task t) {
        if (t.cancel.get()) { t.state = ST_CANCEL; TASKS.remove(t); changed(); return; }
        t.state = ST_RUN; changed();
        PowerManager.WakeLock wl = null;
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NovarioN:yt140dl");
            wl.acquire(3 * 3600_000L);
        } catch (Throwable ignored) { wl = null; }
        try {
            boolean movies = t.movies && Nv140DlStore.moviesOk(c);
            if (t.movies && !movies) t.movedToApp = true;
            String ext = Nv140YtStream.ext(t.opt);
            String base = Nv140DlStore.safeName(t.v.title) + " " + t.opt.height + "p";
            File dir = movies ? Nv140DlStore.workDir(c) : Nv140DlStore.appDir(c);
            long need = t.opt.approxBytes > 0 ? (long) (t.opt.approxBytes * (movies ? 3.1 : 2.1)) + (50L << 20) : 0;
            if (need > 0 && Nv140DlStore.free(dir) < need) {
                fail(c, t, Nv105T.f("dl140_space", Nv140YtDl.size(need))); return;
            }
            File dst = Nv140DlStore.unique(dir, base, ext);
            // vc41: fetch watch-page details (description, likes, views, date, channel) in parallel; best effort
            final java.util.concurrent.FutureTask<Details> detF = new java.util.concurrent.FutureTask<Details>(new java.util.concurrent.Callable<Details>() {
                public Details call() { Res<Details> rd = Nv140YtApi.details(c, t.v.id); return rd != null && rd.ok ? rd.v : null; }
            });
            Thread detT = new Thread(detF, "nv141-dl-meta"); detT.setDaemon(true); detT.start();
            Res<File> r = Nv140YtStream.download(c, t.v.id, t.opt, dst, new Nv140YtStream.Progress() {
                public void on(int permille, String stage) {
                    t.permille = permille; t.stage = stage; changed(); note(c, t, false);
                }
            }, t.cancel);
            if (t.cancel.get()) { t.state = ST_CANCEL; TASKS.remove(t); cancelNote(t); changed(); return; }
            if (!r.ok) { fail(c, t, r.err); return; }
            File f = r.v;
            // 250: fallback progressive bisa mengubah ekstensi/kualitas file nyata
            // (mis. pilihan 2K webm -> itag 18 mp4 360p); mime & nama ikut file
            // sebenarnya, bukan pilihan awal, supaya simpan ke Movies benar.
            String realExt = f.getName().toLowerCase(java.util.Locale.US).endsWith(".webm") ? "webm" : "mp4";
            if (!realExt.equals(ext) || !f.getName().contains(" " + t.opt.height + "p")) {
                File renamed = Nv140DlStore.unique(dir, Nv140DlStore.safeName(t.v.title) + " " + t.opt.height + "p", realExt);
                if (!renamed.equals(f) && f.renameTo(renamed)) f = renamed;
            }
            ext = realExt;
            Nv140DlStore.Item it = new Nv140DlStore.Item();
            it.id = t.id; it.vid = t.v.id; it.title = t.v.title; it.channel = t.v.channel; it.thumbUrl = t.v.thumb;
            it.quality = t.opt.label; it.height = t.opt.height;
            it.mime = "webm".equals(realExt) ? "video/webm" : "video/mp4";
            it.bytes = f.length(); it.ts = System.currentTimeMillis(); it.durMs = durMs(t.v.duration);
            it.loc = "app"; it.path = f.getPath();
            if (movies) {
                t.stage = Nv140YtDl.S("dl140_st_save"); changed();
                if (Nv140DlStore.publishMovies(c, f, it)) it.loc = "movies";
                else { // keep it in the app instead of losing it
                    File moved = Nv140DlStore.unique(Nv140DlStore.appDir(c), base, ext);
                    if (f.renameTo(moved)) it.path = moved.getPath();
                    t.movedToApp = true;
                }
            }
            try {
                String tu = t.v.thumb;
                if (tu != null && tu.startsWith("http")) {
                    File th = new File(Nv140DlStore.thumbDir(c), t.id + ".jpg");
                    Nv140DlNet.fetchUrl(tu, "Mozilla/5.0", th);
                    it.thumbFile = th.getPath();
                }
            } catch (Throwable ignored) {}
            Details det = null;
            try { det = detF.get(20, java.util.concurrent.TimeUnit.SECONDS); } catch (Throwable ignored) {}
            if (det == null) try { Res<Details> rd = Nv140YtApi.details(c, t.v.id); if (rd != null && rd.ok) det = rd.v; } catch (Throwable ignored) {}
            Nv140YtDl.saveMetaAtDownload(c, t.v, det, it.thumbFile); // never throws; refreshMeta completes it later if det == null
            Nv140DlStore.add(c, it);
            t.result = it; t.permille = 1000; t.state = ST_DONE; t.stage = Nv140YtDl.S("dl140_st_done");
            TASKS.remove(t);
            changed();
            note(c, t, true);
            final String msg = t.movedToApp ? Nv105T.f("dl140_done_app", t.v.title) : Nv105T.f(it.movies() ? "dl140_done_mv" : "dl140_done", t.v.title);
            MAIN.post(new Runnable() { public void run() { try { Toast.makeText(c, msg, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {} } });
        } catch (Throwable e) {
            android.util.Log.w("NovarioN", "140 task", e);
            fail(c, t, Nv140YtDl.S("dl140_err"));
        } finally {
            if (wl != null) try { if (wl.isHeld()) wl.release(); } catch (Throwable ignored) {}
        }
    }

    static long durMs(String d) {
        try {
            if (d == null) return 0;
            String[] p = d.trim().split(":"); long s = 0;
            for (String x : p) s = s * 60 + Long.parseLong(x.trim());
            return s * 1000L;
        } catch (Throwable t) { return 0; }
    }

    static void fail(final Context c, Task t, String err) {
        t.state = ST_FAIL; t.err = err == null ? Nv140YtDl.S("dl140_err") : err; changed();
        note(c, t, true);
        final String msg = Nv105T.f("dl140_fail", t.v.title, t.err);
        MAIN.post(new Runnable() { public void run() { try { Toast.makeText(c, msg, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {} } });
    }

    // ------------------------------------------------------------------ notification (only if already allowed)
    static boolean canNotify(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return false;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null && (Build.VERSION.SDK_INT < 24 || nm.areNotificationsEnabled());
        } catch (Throwable t) { return false; }
    }

    static long lastNote;

    static void note(Context c, Task t, boolean finished) {
        try {
            if (!canNotify(c)) return;
            long now = System.currentTimeMillis();
            if (!finished && now - lastNote < 1000) return;
            lastNote = now;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel("nv140_dl", Nv140YtDl.S("dl140_n_ch"), NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, "nv140_dl") : new Notification.Builder(c);
            boolean ok = t.state == ST_DONE;
            b.setSmallIcon(finished ? (ok ? android.R.drawable.stat_sys_download_done : android.R.drawable.stat_notify_error) : android.R.drawable.stat_sys_download)
             .setContentTitle(t.v.title == null ? "YouTube" : t.v.title)
             .setContentText(finished ? (ok ? Nv140YtDl.S("dl140_st_done") : t.err) : (t.stage + " · " + (t.permille / 10) + "%"))
             .setOnlyAlertOnce(true).setOngoing(!finished).setAutoCancel(finished);
            if (!finished) b.setProgress(1000, t.permille, false);
            try {
                Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
                if (li != null) b.setContentIntent(PendingIntent.getActivity(c, t.nid, li, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            } catch (Throwable ignored) {}
            nm.notify(t.nid, b.build());
        } catch (Throwable e) { android.util.Log.w("NovarioN", "140 note", e); }
    }

    static void cancelNote(Task t) {
        try {
            Context c = NvCtx.ctx();
            NotificationManager nm = c == null ? null : (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(t.nid);
        } catch (Throwable ignored) {}
    }
}
