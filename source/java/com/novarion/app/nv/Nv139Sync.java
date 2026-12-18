package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeSet;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;


public final class Nv139Sync {
    private Nv139Sync() {}

    static final String TAG = "Nv139Sync";
    static final long GAP = 30L * 60L * 1000L;
    static final int BUDGET = 700000;
    static final int MAXCH = 4;


    static final int HIST_N = 137;
    static final int TOP_N = 70;
    static final String[] SINGLE = {"streak", "hist", "top", "art", "alb"};

    static final ScheduledExecutorService EX = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(
            new java.util.concurrent.ThreadFactory() { public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "nv139-sync"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; } });

    static {
        try {
            Nv105T.p("sy139_bk_t", "Backup created", "Cadangan dibuat", "Sauvegarde créée", "Biztonsági mentés kész", "バックアップを作成しました", "已建立備份");

            Nv105T.p("sy139_bk", "Liked songs, playlists, Runtutan, history, Teratas 70, artists and albums are saved in your Google account when you tap Update data (NovarioN account › Google account). This backup file keeps the rest (chat history, background, settings, ...).",
                    "Lagu disukai, playlist, Runtutan, riwayat, Teratas 70, artis dan album tersimpan di akun Google kamu saat kamu menekan Perbarui data (Akun NovarioN › Akun Google). File cadangan ini menyimpan sisanya (riwayat obrolan, latar, pengaturan, dll.).",
                    "Titres aimés, playlists, Runtutan, historique, Teratas 70, artistes et albums sont enregistrés dans votre compte Google quand vous touchez Mettre à jour les données (Compte NovarioN › Compte Google). Ce fichier de sauvegarde contient le reste (historique des discussions, arrière-plan, paramètres, ...).",
                    "A kedvelt dalok, lejátszási listák, Runtutan, előzmények, Teratas 70, előadók és albumok akkor kerülnek a Google-fiókodba, amikor az Adatok frissítése gombra koppintasz (NovarioN-fiók › Google-fiók). Ez a mentés a többit tartalmazza (csevegési előzmények, háttér, beállítások, ...).",
                    "高評価の曲・プレイリスト・Runtutan・履歴・Teratas 70・アーティスト・アルバムは「データを更新」(NovarioN アカウント › Google アカウント)をタップすると Google アカウントに保存されます。このバックアップには残り(チャット履歴、背景、設定など)が入っています。",
                    "已按讚嘅歌、播放清單、Runtutan、記錄、Teratas 70、歌手同專輯會喺你撳「更新資料」(NovarioN 帳戶 › Google 帳戶)嗰陣儲存到你嘅 Google 帳戶。呢個備份檔儲存其餘資料(對話記錄、背景、設定等)。");
            Nv105T.p("sy139_ok", "OK", "Oke", "OK", "OK", "OK", "確定");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    static volatile Context app;
    static volatile boolean inited;
    static final Set<Activity> STARTED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<Activity, Boolean>());
    static volatile ScheduledFuture<?> pending;
    static final Object LOCK = new Object();

    static SharedPreferences sp() {
        Context c = app != null ? app : NvCtx.ctx();

        return c.getSharedPreferences("nv139sync", 0);
    }


    public static void init(Context c) {
        if (inited || c == null) return;
        inited = true;
        try {
            app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            Application ap = app instanceof Application ? (Application) app : (c instanceof Activity ? ((Activity) c).getApplication() : null);
            if (c instanceof Activity) synchronized (STARTED) { STARTED.add((Activity) c); }
            if (ap != null) ap.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity a, Bundle b) {}
                public void onActivityStarted(Activity a) { synchronized (STARTED) { STARTED.add(a); } foreground(); }
                public void onActivityResumed(Activity a) {}
                public void onActivityPaused(Activity a) {}
                public void onActivityStopped(Activity a) { boolean none; synchronized (STARTED) { STARTED.remove(a); none = STARTED.isEmpty(); } if (none) background(); }
                public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                public void onActivityDestroyed(Activity a) { synchronized (STARTED) { STARTED.remove(a); } }
            });
            EX.schedule(new Runnable() { public void run() { mergeIfNeeded(); } }, 8, TimeUnit.SECONDS);
        } catch (Throwable t) { Log.w(TAG, "init", t); }
    }

    static boolean on() {
        try { return !Nv137Guest.isGuest() && !NvFb.disabled(); } catch (Throwable t) { return false; }
    }

    static long lastFg;

    static void foreground() {
        long now = System.currentTimeMillis();
        if (now - lastFg < 5000) return;
        lastFg = now;
        try { EX.schedule(new Runnable() { public void run() { mergeIfNeeded(); } }, 4, TimeUnit.SECONDS); } catch (Throwable ignored) {}

        try { Nv152Sync.maybeAuto(app, 8); } catch (Throwable ignored) {}
    }


    static void background() {
        try { Nv152Sync.maybeAuto(app, 0); } catch (Throwable ignored) {}
    }


    public static void onBackupRestore(Context c) {
        try {
            if (app == null && c != null) app = c.getApplicationContext();
            Nv167Data.snapshot(c, "restore");
            SharedPreferences.Editor e = sp().edit();
            for (String k : sp().getAll().keySet()) if (k.startsWith("m_") || k.startsWith("h_") || k.startsWith("force_")) e.remove(k);
            e.commit();
            resetRetry();
        } catch (Throwable t) { Log.w(TAG, "backup restore", t); }
    }


    public static void kick() {
        resetRetry();
        try { EX.schedule(new Runnable() { public void run() { mergeIfNeeded(); } }, 2, TimeUnit.SECONDS); } catch (Throwable ignored) {}
    }


    static volatile int failStreak;

    public static void resetRetry() {
        failStreak = 0;
        try { sp().edit().remove("retry").apply(); } catch (Throwable ignored) {}
    }


    public static void backupDone(final Context c) {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try {
                if (!on()) { old(c); return; }
                Activity a = NvCtx.activity();
                if (a != null && !a.isFinishing()) {
                    new AlertDialog.Builder(a).setTitle(t("sy139_bk_t")).setMessage(t("sy139_bk"))
                            .setPositiveButton(t("sy139_ok"), null).show();
                } else Toast.makeText(c, t("sy139_bk"), Toast.LENGTH_LONG).show();
            } catch (Throwable e) { old(c); }
        } });
    }

    static void old(Context c) {
        try {
            int id = c.getResources().getIdentifier("backup_create_success", "string", c.getPackageName());
            Toast.makeText(c, id != 0 ? (Nv152Tx.str(id) != null ? Nv152Tx.str(id) : c.getString(id)) : t("sy139_bk_t"), Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }


    static volatile long[] EXTRA;

    static long[] extra() {
        long[] e = EXTRA;
        if (e != null) return e;
        e = rangesToDays(sp().getString("days", ""));
        EXTRA = e;
        return e;
    }


    public static List days(List l) {
        try {
            if (l == null || !on()) return l;
            long[] e = extra();
            if (e.length == 0) return l;
            long from = 0;
            try { from = Nv139Guest.startDay(); } catch (Throwable ignored) {}
            TreeSet<Long> s = new TreeSet<Long>(Collections.reverseOrder());
            for (Object o : l) if (o instanceof Number) s.add(((Number) o).longValue());
            for (long d : e) if (d >= from) s.add(d);
            return new ArrayList<Long>(s);
        } catch (Throwable t) { Log.w(TAG, "days", t); return l; }
    }


    static long nowLocal() { long n = System.currentTimeMillis(); return n + TimeZone.getDefault().getOffset(n); }
    static long today() { return Math.floorDiv(nowLocal(), 86400000L); }

    static String sha1(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-1").digest(s.getBytes("UTF-8"));
            StringBuilder b = new StringBuilder();
            for (byte x : h) b.append(String.format("%02x", x & 255));
            return b.toString();
        } catch (Throwable t) { return String.valueOf(s.hashCode()); }
    }

    static int bytes(String s) { try { return s.getBytes("UTF-8").length; } catch (Throwable t) { return s.length() * 3; } }

    static long l(String s) { try { return s == null ? 0 : Long.parseLong(s); } catch (Throwable t) { return 0; } }

    static String cut(String s, int n) { return s == null ? "" : (s.length() > n ? s.substring(0, n) : s); }

    static final String[][] PFX = {{"https://i.ytimg.com/vi/", "@y/"}, {"https://lh3.googleusercontent.com/", "@g/"},
            {"https://yt3.ggpht.com/", "@a/"}, {"https://yt3.googleusercontent.com/", "@b/"}};
    static String thIn(String u) {
        if (u == null) return "";
        if (u.startsWith("file:") || u.startsWith("/") || u.startsWith("content:")) return "";
        for (String[] p : PFX) if (u.startsWith(p[0])) return p[1] + u.substring(p[0].length());
        return cut(u, 600);
    }
    static String thOut(String u) {
        if (u == null || u.length() == 0) return null;
        for (String[] p : PFX) if (u.startsWith(p[1])) return p[0] + u.substring(p[1].length());
        return u;
    }

    static String days2ranges(TreeSet<Long> days, int maxRanges) {
        List<long[]> r = new ArrayList<long[]>();
        long a = Long.MIN_VALUE, b = Long.MIN_VALUE;
        for (long d : days) {
            if (a != Long.MIN_VALUE && d == b + 1) { b = d; continue; }
            if (a != Long.MIN_VALUE) r.add(new long[]{a, b});
            a = d; b = d;
        }
        if (a != Long.MIN_VALUE) r.add(new long[]{a, b});
        int from = Math.max(0, r.size() - maxRanges);
        StringBuilder s = new StringBuilder();
        for (int i = from; i < r.size(); i++) {
            if (s.length() > 0) s.append(',');
            s.append(r.get(i)[0]);
            if (r.get(i)[1] != r.get(i)[0]) s.append('-').append(r.get(i)[1]);
        }
        return s.toString();
    }

    static long[] rangesToDays(String s) {
        TreeSet<Long> out = new TreeSet<Long>();
        if (s != null && s.length() > 0) for (String p : s.split(",")) {
            try {
                int k = p.indexOf('-', 1);
                long a = Long.parseLong(k > 0 ? p.substring(0, k) : p), b = k > 0 ? Long.parseLong(p.substring(k + 1)) : a;
                if (b - a > 20000) continue;
                for (long d = a; d <= b; d++) out.add(d);
            } catch (Throwable ignored) {}
        }
        long[] r = new long[out.size()]; int i = 0;
        for (long d : out) r[i++] = d;
        return r;
    }


    static final String SONG_SQL = "SELECT s.id, s.title, s.duration, s.thumbnailUrl, s.albumId, s.albumName, s.isVideo, s.explicit, "
            + "(SELECT GROUP_CONCAT(x, char(30)) FROM (SELECT a.id || char(31) || a.name AS x FROM song_artist_map m JOIN artist a ON a.id = m.artistId "
            + "WHERE m.songId = s.id ORDER BY m.position)) FROM song s WHERE s.isLocal = 0 AND s.id IN ";


    static Map<String, JSONArray> songs(List<String> ids) {
        Map<String, JSONArray> out = new HashMap<String, JSONArray>();
        for (int i = 0; i < ids.size(); i += 400) {
            List<String> part = ids.subList(i, Math.min(ids.size(), i + 400));
            StringBuilder q = new StringBuilder("(");
            for (int k = 0; k < part.size(); k++) q.append(k == 0 ? "?" : ",?");
            q.append(")");
            for (String[] r : Nv120.q(SONG_SQL + q, part.toArray(new String[0]))) {
                try {
                    JSONArray ar = new JSONArray();
                    if (r[8] != null) for (String x : r[8].split("\u001e")) {
                        int k = x.indexOf('\u001f');
                        if (k > 0) ar.put(new JSONArray().put(cut(x.substring(0, k), 100)).put(cut(x.substring(k + 1), 100)));
                        if (ar.length() >= 4) break;
                    }
                    JSONArray e = new JSONArray().put(cut(r[1], 200)).put(l(r[2])).put(thIn(r[3])).put(r[4] == null ? "" : cut(r[4], 100))
                            .put(r[5] == null ? "" : cut(r[5], 200)).put("1".equals(r[6]) ? 1 : 0).put("1".equals(r[7]) ? 1 : 0).put(ar);
                    out.put(r[0], e);
                } catch (Throwable ignored) {}
            }
        }
        return out;
    }

    static long fromDay() { try { return Nv139Guest.startDay(); } catch (Throwable t) { return 0; } }

    static String streakPart() throws Exception {
        long from = fromDay();
        TreeSet<Long> days = new TreeSet<Long>();
        for (String[] r : Nv120.q("SELECT DISTINCT timestamp / 86400000 FROM event")) { long d = l(r[0]); if (d >= from) days.add(d); }
        for (long d : extra()) if (d >= from) days.add(d);
        long td = today();
        long last = days.isEmpty() ? 0 : days.last();
        int best = 0, run = 0; long prev = Long.MIN_VALUE;
        for (long d : days) { run = (prev != Long.MIN_VALUE && d == prev + 1) ? run + 1 : 1; prev = d; best = Math.max(best, run); }
        String rec = "";
        try { NvPrefs.invalidate(); String s = NvPrefs.string(app, "streakRecoveries"); if (s != null) rec = s; } catch (Throwable ignored) {}
        StringBuilder rb = new StringBuilder();
        for (String p : rec.split(",")) {
            String[] x = p.split(":");
            if (x.length == 2 && l(x[0]) >= from && l(x[0]) > 0) { if (rb.length() > 0) rb.append(','); rb.append(l(x[0])).append(':').append(l(x[1])); }
        }
        int cur = 0;
        try { cur = Nv112.streakDays(); } catch (Throwable ignored) {}
        JSONObject o = new JSONObject();
        o.put("days", days2ranges(days, 1500));
        o.put("rec", cut(rb.toString(), 60000));
        o.put("cur", cur);
        o.put("best", Math.max(best, cur));
        o.put("left", Nv134.lastLeft);
        o.put("quota", Nv134.lastQuota);
        o.put("last", last);
        o.put("idle", last > 0 ? Math.max(0, td - last) : -1);
        o.put("tier", Nv134.tierOf(cur));
        o.put("bestTier", Nv134.tierOf(Math.max(best, cur)));
        o.put("wh", Nv134.whOwned());
        o.put("whp", cur % Nv134.WH_DAYS);
        return o.toString();
    }

    static String withSongs(JSONObject o, List<String> ids) throws Exception {
        Map<String, JSONArray> m = songs(ids);
        JSONObject d = new JSONObject();
        for (String id : ids) { JSONArray e = m.get(id); if (e != null && !d.has(id)) d.put(id, e); }
        o.put("songs", d);
        return o.toString();
    }

    static String histPart() throws Exception {
        JSONArray a = new JSONArray(); List<String> ids = new ArrayList<String>();
        for (String[] r : Nv120.q("SELECT songId, timestamp, playTime FROM event WHERE songId NOT LIKE 'nvl:%' AND songId NOT LIKE 'LOCAL\\_%' ESCAPE '\\' ORDER BY id DESC LIMIT " + HIST_N)) {
            a.put(new JSONArray().put(r[0]).put(l(r[1])).put(l(r[2]))); ids.add(r[0]);
        }
        return withSongs(new JSONObject().put("hist", a), ids);
    }

    static String topPart() throws Exception {
        JSONArray a = new JSONArray(); List<String> ids = new ArrayList<String>();
        for (String[] r : Nv120.q("SELECT songId, SUM(playTime), COUNT(*), MIN(timestamp) FROM event WHERE songId NOT LIKE 'nvl:%' AND songId NOT LIKE 'LOCAL\\_%' ESCAPE '\\' GROUP BY songId ORDER BY 2 DESC LIMIT " + TOP_N)) {
            a.put(new JSONArray().put(r[0]).put(l(r[1])).put(l(r[2])).put(l(r[3]))); ids.add(r[0]);
        }
        return withSongs(new JSONObject().put("top", a), ids);
    }


    static void noteArtCount(int n) {
        try {
            String me = localMe();
            if (me != null && n >= 0) sp().edit().putInt("artn_" + me, n).apply();
        } catch (Throwable ignored) {}
    }


    static boolean artistsMissing(String me) {
        try {
            if (me == null) return false;
            Nv114Artists.repairThrottled();
            List<String[]> r = Nv120.q("SELECT EXISTS(SELECT 1 FROM artist WHERE bookmarkedAt IS NOT NULL)");
            if (r.isEmpty() || !"0".equals(r.get(0)[0])) return false;
            SharedPreferences p = sp();
            return !p.contains("artn_" + me) || p.getInt("artn_" + me, 0) > 0;
        } catch (Throwable t) { Log.w(TAG, "253 artistsMissing", t); return false; }
    }

    static String artPart() throws Exception {
        try { Nv114Artists.repair(); } catch (Throwable ignored) {}
        JSONArray a = new JSONArray();
        for (String[] r : Nv120.q("SELECT id, name, thumbnailUrl, bookmarkedAt FROM artist WHERE bookmarkedAt IS NOT NULL ORDER BY bookmarkedAt DESC LIMIT 2000"))
            a.put(new JSONArray().put(r[0]).put(cut(r[1], 100)).put(thIn(r[2])).put(l(r[3])));
        return new JSONObject().put("art", a).toString();
    }

    static String albPart() throws Exception {
        JSONArray a = new JSONArray();
        for (String[] r : Nv120.q("SELECT id, playlistId, title, year, thumbnailUrl, songCount, duration, explicit, bookmarkedAt FROM album "
                + "WHERE bookmarkedAt IS NOT NULL ORDER BY bookmarkedAt DESC LIMIT 2000"))
            a.put(new JSONArray().put(r[0]).put(r[1] == null ? "" : r[1]).put(cut(r[2], 200)).put(l(r[3])).put(thIn(r[4]))
                    .put(l(r[5])).put(l(r[6])).put("1".equals(r[7]) ? 1 : 0).put(l(r[8])));
        return new JSONObject().put("alb", a).toString();
    }


    static final class Chunks {
        final String key; final List<String> out = new ArrayList<String>();
        JSONArray rows = new JSONArray(); JSONObject dict = new JSONObject(); int size = 64; boolean full;
        Chunks(String k) { key = k; }
        boolean add(Object row, List<String> sids, Map<String, JSONArray> m) throws Exception {
            if (full) return false;
            int cost = bytes(row.toString()) + 2;
            List<String> newIds = new ArrayList<String>();
            for (String s : sids) if (!dict.has(s) && m.get(s) != null && !newIds.contains(s)) { newIds.add(s); cost += bytes(m.get(s).toString()) + s.length() + 6; }
            if (size + cost > BUDGET && rows.length() > 0) {
                flush();
                if (out.size() >= MAXCH) { full = true; return false; }
                return add(row, sids, m);
            }
            rows.put(row); size += cost;
            for (String s : newIds) dict.put(s, m.get(s));
            return true;
        }
        void flush() throws Exception {
            if (rows.length() == 0) return;
            out.add(new JSONObject().put(key, rows).put("songs", dict).toString());
            rows = new JSONArray(); dict = new JSONObject(); size = 64;
        }
        List<String> done() throws Exception { if (!full) flush(); return out; }
    }

    static List<String> likedParts() throws Exception {
        List<String[]> rows = Nv120.q("SELECT id, likedDate FROM song WHERE liked = 1 ORDER BY likedDate DESC");
        List<String> ids = new ArrayList<String>();
        for (String[] r : rows) ids.add(r[0]);
        Map<String, JSONArray> m = songs(ids);
        Chunks c = new Chunks("liked");
        for (String[] r : rows) {
            if (!c.add(new JSONArray().put(r[0]).put(l(r[1])), Collections.singletonList(r[0]), m)) break;
        }
        return c.done();
    }

    static List<String> plParts() throws Exception {
        List<String[]> pls = Nv120.q("SELECT id, name, createdAt, lastUpdateTime FROM playlist WHERE browseId IS NULL AND isEditable = 1 "
                + "AND id NOT LIKE 'LP\\_%' ESCAPE '\\' ORDER BY IFNULL(createdAt, 0)");
        Chunks c = new Chunks("pl");
        for (String[] p : pls) {
            List<String> sids = new ArrayList<String>();
            for (String[] r : Nv120.q("SELECT songId FROM playlist_song_map WHERE playlistId = ? ORDER BY position", p[0])) sids.add(r[0]);
            Map<String, JSONArray> m = songs(sids);
            int off = 0;
            boolean stop = false;
            do {

                List<String> seg = sids.subList(off, Math.min(sids.size(), off + 300));
                JSONObject row = new JSONObject().put("i", p[0]).put("n", cut(p[1], 200)).put("c", l(p[2])).put("u", l(p[3])).put("o", off)
                        .put("s", new JSONArray(seg));
                if (!c.add(row, seg, m)) { stop = true; break; }
                off += seg.size();
            } while (off < sids.size());
            if (stop) break;
        }
        return c.done();
    }


    interface Progress { void stage(int s); }


    static String localMe() {
        try {
            String uid = NvFb.p().getString("uid", null);
            if (uid == null || uid.length() == 0) return null;
            String id = null;
            try { id = NvDev.userId(uid); } catch (Throwable ignored) {}
            return id == null || id.length() == 0 ? uid : id;
        } catch (Throwable t) { return null; }
    }


    static long lastAt() {
        try {
            String me = localMe();
            if (me == null) return 0;
            SharedPreferences p = sp();
            long t = p.getLong("t_" + me, 0);
            if (t <= 0 && p.getBoolean("m_" + me, false)) t = p.getLong("last", 0);
            return Math.max(0, t);
        } catch (Throwable t) { return 0; }
    }


    static boolean merged() {
        try { String me = localMe(); return me != null && sp().getBoolean("m_" + me, false); } catch (Throwable t) { return false; }
    }


    static boolean interrupted() {
        try { String me = localMe(); return me != null && sp().getLong("run_" + me, 0) > 0; } catch (Throwable t) { return false; }
    }

    static volatile int lastSkipped;
    static volatile List<String> lastRefused;


    static int upload(Progress cb) {
        synchronized (LOCK) {
            String me = null;
            try {
                if (Nv137Guest.isGuest()) return Nv152SyncPure.GUEST;
                if (NvFb.disabled()) return Nv152SyncPure.KILL;
                if (!Nv144AiNet.online(app)) return Nv152SyncPure.OFFLINE;
                stage(cb, 1);
                me = Nv112Friends.me();
                SharedPreferences p = sp();
                p.edit().putLong("run_" + me, System.currentTimeMillis()).commit();


                if (!p.getBoolean("m_" + me, false) || Nv167Data.libraryEmpty() || artistsMissing(me)) {
                    if (!merge(me, false)) return Nv152SyncPure.MERGE;
                    p.edit().putLong("last", 0).apply();
                }
                try { Nv150Merge.run(me); } catch (Throwable ignored) {}
                stage(cb, 2);
                Map<String, String> docs = new LinkedHashMap<String, String>();
                docs.put("streak", streakPart());
                docs.put("hist", histPart());
                docs.put("top", topPart());
                docs.put("art", artPart());
                docs.put("alb", albPart());
                List<String> lk = likedParts(), pl = plParts();
                for (int i = 0; i < lk.size(); i++) docs.put("liked" + i, lk.get(i));
                for (int i = 0; i < pl.size(); i++) docs.put("pl" + i, pl.get(i));
                Map<String, String> hs = new HashMap<String, String>();
                for (Map.Entry<String, String> e : docs.entrySet()) hs.put(e.getKey(), sha1(e.getValue()));
                stage(cb, 3);

                JSONObject sr = Nv112Friends.call("GET", Nv112Friends.FS() + "/users/" + me + "/sync?pageSize=30&mask.fieldPaths=h&mask.fieldPaths=at&mask.fieldPaths=n", null);
                int sc = Nv112Friends.code(sr);
                if (sc >= 300 && sc != 404 && sc != 400) return Nv152SyncPure.classify(sc, true);

                Map<String, String> srv = sc == 400 ? null : new HashMap<String, String>();
                Map<String, Integer> srvN = sc == 400 ? null : new HashMap<String, Integer>();
                JSONArray sa = sc == 404 || sc == 400 ? null : sr.optJSONArray("documents");
                if (sa != null) for (int i = 0; i < sa.length(); i++) {
                    JSONObject d = sa.optJSONObject(i);
                    String id = d == null ? null : Nv112Friends.lastSeg(d.optString("name"));
                    if (id == null) continue;
                    String h = Nv112Friends.fs(d, "h");
                    srv.put(id, h == null ? "" : h);
                    srvN.put(id, (int) Math.min(Integer.MAX_VALUE, Nv112Friends.fl(d, "n")));
                }


                Map<String, Integer> locN = new HashMap<String, Integer>();
                for (Map.Entry<String, String> e : docs.entrySet()) locN.put(e.getKey(), count(e.getValue()));
                List<String> refused = Nv167DataPure.refusedParts(locN, srvN);


                if (srvN != null && !refused.contains("art")
                        && locN.get("art") != null && srvN.get("art") != null
                        && locN.get("art").intValue() < srvN.get("art").intValue()) {
                    refused.add("art");
                    Log.w(TAG, "253 upload guard art shrink refused local=" + locN.get("art") + " server=" + srvN.get("art"));
                }
                lastRefused = refused;
                if (!refused.isEmpty()) {
                    Log.w(TAG, "167 upload guard refused (local empty, server kept): " + refused
                            + " local=" + locN + " server=" + srvN);
                    Iterator<Map.Entry<String, String>> it = docs.entrySet().iterator();
                    while (it.hasNext()) {
                        Map.Entry<String, String> e = it.next();
                        if (refused.contains(Nv167DataPure.groupOf(e.getKey()))) { hs.remove(e.getKey()); it.remove(); }
                    }
                }
                Nv152SyncPure.Plan plan = Nv152SyncPure.plan(docs, hs, srv, "streak");
                if (!refused.isEmpty()) {
                    Iterator<String> di = plan.delete.iterator();
                    while (di.hasNext()) if (!Nv167DataPure.deleteAllowed(di.next(), refused)) di.remove();
                }
                lastSkipped = plan.tooBig.size();
                if (!plan.tooBig.isEmpty()) Log.w(TAG, "152 parts over 900000 chars, not sent: " + plan.tooBig);
                long now = System.currentTimeMillis();
                String rt = Nv112Friends.root() + "/users/" + me + "/sync/";
                JSONArray w = new JSONArray();
                for (String k : plan.write) {
                    String v = docs.get(k), h = hs.get(k);
                    JSONObject f = new JSONObject().put("d", Nv112Friends.sv(v)).put("h", Nv112Friends.sv(h))
                            .put("n", Nv112Friends.iv(count(v))).put("v", Nv112Friends.iv(1)).put("at", Nv112Friends.tv(now));
                    w.put(new JSONObject().put("update", new JSONObject().put("name", rt + k).put("fields", f)));
                }
                for (String k : plan.delete) w.put(new JSONObject().put("delete", rt + k));
                if (w.length() > 0) {
                    JSONObject r = Nv112Friends.call("POST", Nv112Friends.FS() + ":commit", new JSONObject().put("writes", w));
                    int c = Nv112Friends.code(r);
                    if (c >= 300) { Log.w(TAG, "152 commit " + c); return Nv152SyncPure.classify(c, true); }
                }
                SharedPreferences.Editor e = p.edit().remove("retry");

                if (refused.isEmpty() || w.length() > 0) e.putLong("t_" + me, now).putLong("last", now);


                if (locN.get("art") != null) {
                    int srvArt = srvN != null && srvN.get("art") != null ? srvN.get("art").intValue() : 0;
                    e.putInt("artn_" + me, Math.max(locN.get("art").intValue(), refused.contains("art") ? srvArt : 0));
                }
                for (Map.Entry<String, String> x : hs.entrySet()) if (!plan.tooBig.contains(x.getKey())) e.putString("h_" + me + "_" + x.getKey(), x.getValue());
                for (String g : plan.delete) e.remove("h_" + me + "_" + g);
                for (String k : new String[]{"liked", "pl"}) if (!refused.contains(k))
                    for (int i = 0; i < MAXCH; i++) if (!docs.containsKey(k + i)) e.remove("h_" + me + "_" + k + i);
                e.commit();
                Log.i(TAG, "152 manual upload ok: write " + plan.write + " delete " + plan.delete + " refused " + refused);
                return refused.isEmpty() ? Nv152SyncPure.OK : Nv152SyncPure.GUARD;
            } catch (Nv112Friends.NotReady nr) {
                boolean online = true;
                try { online = Nv144AiNet.online(app); } catch (Throwable ignored) {}
                Log.i(TAG, "152 upload not ready " + nr.code);
                return Nv152SyncPure.classify(nr.code, online);
            } catch (Throwable t) {
                Log.w(TAG, "152 upload", t);
                return Nv152SyncPure.ERR;
            } finally {
                if (me != null) try { sp().edit().remove("run_" + me).commit(); } catch (Throwable ignored) {}
            }
        }
    }

    static void stage(Progress cb, int s) { try { if (cb != null) cb.stage(s); } catch (Throwable ignored) {} }


    static long atOf(JSONObject doc) {
        try {
            JSONObject f = doc == null ? null : doc.optJSONObject("fields");
            JSONObject v = f == null ? null : f.optJSONObject("at");
            return v == null ? 0 : Nv152SyncPure.parseIso(v.optString("timestampValue", null));
        } catch (Throwable t) { return 0; }
    }

    static int count(String d) {
        try {
            JSONObject o = new JSONObject(d);
            for (String k : new String[]{"hist", "top", "liked", "pl", "art", "alb"}) if (o.has(k)) return o.getJSONArray(k).length();

            if (o.has("days")) return rangesToDays(o.optString("days", "")).length;
            return 1;
        } catch (Throwable t) { return 0; }
    }


    static int partCount(String id, JSONObject o) {
        try {
            if (o == null) return 0;
            String g = Nv167DataPure.groupOf(id);
            if (g == null) return 0;
            if (g.equals("streak")) return rangesToDays(o.optString("days", "")).length;
            JSONArray a = o.optJSONArray(g);
            return a == null ? 0 : a.length();
        } catch (Throwable t) { return 0; }
    }

    static void fail(SharedPreferences p, String why) {


        long delay = Nv168PerfPure.retryDelayMs(++failStreak);
        Log.i(TAG, "later: " + why + " (failure " + failStreak + ", retry in " + (delay / 60000) + " min)");
        p.edit().putLong("retry", System.currentTimeMillis() + delay).apply();
        later(delay + 1000);
    }

    static void later(long ms) {
        try {
            ScheduledFuture<?> f = pending;
            if (f != null && !f.isDone()) return;


            pending = EX.schedule(new Runnable() { public void run() { pending = null; mergeIfNeeded(); } }, Math.max(1000, ms), TimeUnit.MILLISECONDS);
        } catch (Throwable ignored) {}
    }


    static void mergeIfNeeded() {
        synchronized (LOCK) {
            try {


                try { Nv114Artists.repairThrottled(); } catch (Throwable ignored) {}
                if (!on()) return;
                SharedPreferences p = sp();
                long retryAt = p.getLong("retry", 0), now = System.currentTimeMillis();
                if (now < retryAt) { later(retryAt - now + 500); return; }
                String lm = localMe();
                boolean mergedFlag = lm != null && p.getBoolean("m_" + lm, false);


                boolean artMiss = mergedFlag && artistsMissing(lm);
                boolean force = mergedFlag
                        && (artMiss || (Nv167DataPure.forceDue(now, p.getLong("force_" + lm, 0), p.getBoolean("pend_" + lm, false))
                        && Nv167Data.libraryEmptyForForce()));


                if (mergedFlag && !force
                        && (p.getBoolean(Nv150Merge.K, false) || Nv150Merge.OLD.equals(lm) || !Nv122Id.isAdmin())) return;
                String me = Nv112Friends.me();
                if (p.getBoolean("m_" + me, false) && !force) { Nv150Merge.run(me); return; }
                if (force) p.edit().putLong("force_" + me, now).apply();
                if (merge(me, true)) { p.edit().putLong("last", 0).apply(); Nv150Merge.run(me); }
            } catch (Nv112Friends.NotReady nr) { fail(sp(), "merge not ready " + nr.code); }
            catch (Throwable t) { Log.w(TAG, "merge", t); }
        }
    }


    public static final class Fetch {
        public boolean ok;
        public int code = -1;
        public final Map<String, JSONObject> parts = new HashMap<String, JSONObject>();
        public final Map<String, Integer> counts = new HashMap<String, Integer>();
        public long at;
        public int library() { return Nv167DataPure.libraryItems(counts); }
    }

    static Fetch parseFetch(JSONObject r, int code) {
        Fetch f = new Fetch();
        f.code = code;
        f.ok = r != null && Nv167DataPure.mayReset(code);
        if (!f.ok) return f;
        JSONArray a = r.optJSONArray("documents");
        if (a != null) for (int i = 0; i < a.length(); i++) {
            JSONObject d = a.optJSONObject(i);
            if (d == null) continue;
            f.at = Math.max(f.at, atOf(d));
            String id = Nv112Friends.lastSeg(d.optString("name"));
            String s = Nv112Friends.fs(d, "d");
            if (id != null && s != null && s.startsWith("{")) try {
                JSONObject o = new JSONObject(s);
                f.parts.put(id, o);
                f.counts.put(id, partCount(id, o));
            } catch (Throwable ignored) {}
        }
        return f;
    }


    public static Fetch fetchVerified(String userId, String token) {
        try {
            JSONObject r = NvFb.http("GET", NvFb.FS + "/users/" + userId + "/sync?pageSize=30", null, null, token);
            int code = r == null ? -1 : r.optInt("_code", 200);
            Fetch f = parseFetch(r, code);
            Log.i(TAG, "167 fetchVerified " + code + " ok=" + f.ok + " parts=" + f.parts.keySet() + " counts=" + f.counts);
            return f;
        } catch (Throwable t) {
            Log.w(TAG, "167 fetchVerified", t);
            return new Fetch();
        }
    }


    public static boolean applyFetched(String me, Fetch f, boolean toast) throws Exception {


        int[] before = (toast && f.library() > 0) ? Nv167Data.libraryCounts() : null;
        if (!f.parts.isEmpty()) apply(f.parts);
        SharedPreferences p = sp();
        boolean pend = p.getBoolean("pend_" + me, false);
        boolean known = p.getLong("t_" + me, 0) > 0;
        int[] after = Nv167Data.libraryCounts();
        boolean localEmpty = after != null && after[0] <= 0 && after[1] <= 0;
        boolean setM = Nv167DataPure.setMerged(f.ok, f.library(), pend, localEmpty, known);
        SharedPreferences.Editor e = p.edit();
        if (setM) e.putBoolean("m_" + me, true).remove("pend_" + me);
        else e.remove("m_" + me);


        if (f.ok) {
            Integer srvArt = f.counts.get("art");
            int locArt = 0;
            try {
                List<String[]> r = Nv120.q("SELECT COUNT(*) FROM artist WHERE bookmarkedAt IS NOT NULL");
                if (!r.isEmpty()) locArt = Integer.parseInt(r.get(0)[0]);
            } catch (Throwable ignored) {}
            e.putInt("artn_" + me, Math.max(locArt, srvArt == null ? 0 : srvArt.intValue()));
        }

        if (f.at > p.getLong("t_" + me, 0)) e.putLong("t_" + me, f.at);
        e.apply();
        Log.i(TAG, "merged " + f.parts.size() + " parts counts=" + f.counts + " setM=" + setM
                + " pend=" + pend + " known=" + known + " localEmpty=" + localEmpty);
        if (toast && f.library() > 0) {
            boolean grew = before != null && after != null && (after[0] > before[0] || after[1] > before[1]);
            if (grew || pend) {
                int fav = 0, art = 0;
                for (Map.Entry<String, Integer> x : f.counts.entrySet()) {
                    String g = Nv167DataPure.groupOf(x.getKey());
                    if ("liked".equals(g)) fav += x.getValue().intValue();
                    else if ("art".equals(g)) art += x.getValue().intValue();
                }
                java.util.Set<String> plIds = new HashSet<String>();
                for (Map.Entry<String, JSONObject> x : f.parts.entrySet()) {
                    String g = Nv167DataPure.groupOf(x.getKey());
                    if ("pl".equals(g)) {
                        JSONArray l = x.getValue().optJSONArray("pl");
                        if (l != null) for (int i = 0; i < l.length(); i++) {
                            JSONObject o = l.optJSONObject(i);
                            if (o != null && o.optString("i", "").length() > 0) plIds.add(o.optString("i"));
                        }
                    }
                }
                Nv167Data.toastRestored(fav, plIds.size(), art);
            }
        }
        if (!setM) {
            if (toast) {
                long now = System.currentTimeMillis();
                if (now - p.getLong("warn_" + me, 0) > 5L * 60L * 1000L) {
                    p.edit().putLong("warn_" + me, now).apply();
                    Nv167Data.toast(Nv167Data.t("data167_empty"));
                }
            }
            fail(p, "server empty after reset/known upload, restore still pending");
            return false;
        }
        failStreak = 0;
        return true;
    }


    static boolean merge(String me, boolean toast) throws Exception {
        JSONObject r = Nv112Friends.call("GET", Nv112Friends.FS() + "/users/" + me + "/sync?pageSize=30", null);
        int code = Nv112Friends.code(r);
        if (code >= 300 && code != 404) { fail(sp(), "list " + code); return false; }
        return applyFetched(me, parseFetch(r, code), toast);
    }

    static final class Sql {
        final List<String> s = new ArrayList<String>(); final List<Object[]> a = new ArrayList<Object[]>();
        void add(String q, Object... x) { s.add(q); a.add(x); }
        boolean run() { return s.isEmpty() || Nv120.w(s.toArray(new String[0]), a.toArray(new Object[0][])); }
    }

    static void apply(Map<String, JSONObject> parts) throws Exception {
        long nowL = nowLocal();
        Set<String> have = new HashSet<String>();
        for (String[] r : Nv120.q("SELECT id FROM song")) have.add(r[0]);
        Sql q = new Sql();

        List<String> keys = new ArrayList<String>(parts.keySet());
        Collections.sort(keys);
        for (String k : keys) {
            JSONObject d = parts.get(k).optJSONObject("songs");
            if (d == null) continue;
            Iterator<String> it = d.keys();
            while (it.hasNext()) {
                String id = it.next();
                if (have.contains(id)) continue;
                JSONArray e = d.optJSONArray(id);
                if (e == null || id.length() == 0 || id.length() > 100) continue;
                have.add(id);
                String alb = e.optString(3, "");
                q.add("INSERT OR IGNORE INTO song (id, title, duration, thumbnailUrl, albumId, albumName, explicit, liked, totalPlayTime, isVideo) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, 0, 0, ?)", id, e.optString(0, id), e.optLong(1, 0), thOut(e.optString(2, "")),
                        alb.length() == 0 ? null : alb, e.optString(4, "").length() == 0 ? null : e.optString(4, ""), e.optInt(6, 0), e.optInt(5, 0));
                JSONArray ar = e.optJSONArray(7);
                if (ar != null) for (int i = 0; i < ar.length(); i++) {
                    JSONArray x = ar.optJSONArray(i);
                    if (x == null || x.optString(0, "").length() == 0) continue;
                    String aid = x.optString(0);
                    q.add("INSERT OR IGNORE INTO artist (id, name, channelId, lastUpdateTime) VALUES (?, ?, ?, ?)",
                            aid, x.optString(1, ""), aid.startsWith("UC") ? aid : null, nowL);
                    q.add("INSERT OR IGNORE INTO song_artist_map (songId, artistId, position) VALUES (?, ?, ?)", id, aid, i);
                }
            }
        }

        for (String k : keys) if (k.startsWith("liked")) {
            JSONArray l = parts.get(k).optJSONArray("liked");
            if (l != null) for (int i = 0; i < l.length(); i++) {
                JSONArray x = l.optJSONArray(i);
                if (x == null || !have.contains(x.optString(0))) continue;
                long ld = x.optLong(1, 0);
                q.add("UPDATE song SET liked = 1, likedDate = COALESCE(likedDate, ?) WHERE id = ? AND liked = 0", ld > 0 ? ld : nowL, x.optString(0));
            }
        }

        for (String k : keys) if (k.startsWith("pl")) {
            JSONArray l = parts.get(k).optJSONArray("pl");
            if (l != null) for (int i = 0; i < l.length(); i++) {
                JSONObject x = l.optJSONObject(i);
                if (x == null) continue;
                String id = x.optString("i", "");
                if (id.length() == 0 || id.length() > 100 || id.startsWith("LP_")) continue;
                long c = x.optLong("c", 0), u = x.optLong("u", 0);
                q.add("INSERT OR IGNORE INTO playlist (id, name, createdAt, lastUpdateTime, isEditable) VALUES (?, ?, ?, ?, 1)",
                        id, x.optString("n", ""), c > 0 ? c : nowL, u > 0 ? u : nowL);
                JSONArray s = x.optJSONArray("s");
                if (s != null) for (int j = 0; j < s.length(); j++) {
                    String sid = s.optString(j, "");
                    if (!have.contains(sid)) continue;
                    q.add("INSERT INTO playlist_song_map (playlistId, songId, position) SELECT ?, ?, IFNULL((SELECT MAX(position) + 1 FROM playlist_song_map "
                            + "WHERE playlistId = ?), 0) WHERE NOT EXISTS (SELECT 1 FROM playlist_song_map WHERE playlistId = ? AND songId = ?)", id, sid, id, id, sid);
                }
            }
        }

        JSONObject ap = parts.get("art");
        JSONArray al = ap == null ? null : ap.optJSONArray("art");
        if (al != null) for (int i = 0; i < al.length(); i++) {
            JSONArray x = al.optJSONArray(i);
            if (x == null || x.optString(0, "").length() == 0) continue;
            String id = x.optString(0); long bm = x.optLong(3, 0) > 0 ? x.optLong(3) : nowL;
            q.add("INSERT OR IGNORE INTO artist (id, name, thumbnailUrl, channelId, lastUpdateTime, bookmarkedAt) VALUES (?, ?, ?, ?, ?, ?)",
                    id, x.optString(1, ""), thOut(x.optString(2, "")), id.startsWith("UC") ? id : null, nowL, bm);
            q.add("UPDATE artist SET bookmarkedAt = ? WHERE id = ? AND bookmarkedAt IS NULL", bm, id);
        }
        JSONObject bp = parts.get("alb");
        JSONArray bl = bp == null ? null : bp.optJSONArray("alb");
        if (bl != null) for (int i = 0; i < bl.length(); i++) {
            JSONArray x = bl.optJSONArray(i);
            if (x == null || x.optString(0, "").length() == 0) continue;
            String id = x.optString(0); long bm = x.optLong(8, 0) > 0 ? x.optLong(8) : nowL;
            long yr = x.optLong(3, 0);
            q.add("INSERT OR IGNORE INTO album (id, playlistId, title, year, thumbnailUrl, songCount, duration, explicit, lastUpdateTime, bookmarkedAt) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", id, x.optString(1, "").length() == 0 ? null : x.optString(1), x.optString(2, ""),
                    yr > 0 ? Long.valueOf(yr) : null, thOut(x.optString(4, "")), x.optLong(5, 0), x.optLong(6, 0), x.optInt(7, 0), nowL, bm);
            q.add("UPDATE album SET bookmarkedAt = ? WHERE id = ? AND bookmarkedAt IS NULL", bm, id);
        }

        JSONObject hp = parts.get("hist");
        JSONArray hl = hp == null ? null : hp.optJSONArray("hist");
        if (hl != null) for (int i = hl.length() - 1; i >= 0; i--) {
            JSONArray x = hl.optJSONArray(i);
            if (x == null || !have.contains(x.optString(0))) continue;
            String sid = x.optString(0); long ts = x.optLong(1, 0), pt = x.optLong(2, 0);
            if (ts <= 0) continue;
            q.add("INSERT INTO event (songId, timestamp, playTime) SELECT ?, ?, ? WHERE NOT EXISTS (SELECT 1 FROM event WHERE songId = ? AND timestamp = ?)",
                    sid, ts, pt, sid, ts);
        }
        if (!q.run()) throw new Exception("merge write");
        try { Nv114Artists.repair(); } catch (Throwable ignored) {}

        JSONObject tp = parts.get("top");
        JSONArray tl = tp == null ? null : tp.optJSONArray("top");
        if (tl != null) {
            Map<String, long[]> loc = new HashMap<String, long[]>();
            for (String[] r : Nv120.q("SELECT songId, SUM(playTime), COUNT(*) FROM event GROUP BY songId")) loc.put(r[0], new long[]{l(r[1]), l(r[2])});
            Sql t = new Sql();
            for (int i = 0; i < tl.length(); i++) {
                JSONArray x = tl.optJSONArray(i);
                if (x == null || !have.contains(x.optString(0))) continue;
                String sid = x.optString(0);
                long sum = x.optLong(1, 0), cnt = x.optLong(2, 0), first = x.optLong(3, 0);
                long[] lc = loc.get(sid); if (lc == null) lc = new long[]{0, 0};
                long dt = sum - lc[0]; long dn = Math.min(300, cnt - lc[1]);
                if (dt < 30000 || first <= 0) continue;
                if (dn < 1) dn = 1;
                for (int j = 0; j < dn; j++)
                    t.add("INSERT INTO event (songId, timestamp, playTime) VALUES (?, ?, ?)", sid, first + j, dt / dn);
                t.add("UPDATE song SET totalPlayTime = MAX(totalPlayTime, ?) WHERE id = ?", sum, sid);
            }
            t.run();
        }

        JSONObject st = parts.get("streak");
        if (st != null) {
            Set<Long> local = new HashSet<Long>();
            for (String[] r : Nv120.q("SELECT DISTINCT timestamp / 86400000 FROM event")) local.add(l(r[0]));
            TreeSet<Long> ex = new TreeSet<Long>();
            for (long d : extra()) ex.add(d);
            boolean any = false;
            for (long d : rangesToDays(st.optString("days", ""))) if (!local.contains(d) && d <= today()) { ex.add(d); any = true; }
            if (any || !ex.isEmpty()) {
                sp().edit().putString("days", days2ranges(ex, 3000)).apply();
                EXTRA = null;
                try { Nv139Guest.clearStart(); } catch (Throwable ignored) {}
            }
            String rec = "";
            try { NvPrefs.invalidate(); String s = NvPrefs.string(app, "streakRecoveries"); if (s != null) rec = s; } catch (Throwable ignored) {}
            Map<Long, Long> m = new java.util.TreeMap<Long, Long>();
            for (String src : new String[]{rec, st.optString("rec", "")}) for (String p : src.split(",")) {
                String[] x = p.split(":");
                if (x.length == 2 && l(x[0]) > 0 && !m.containsKey(l(x[0]))) m.put(l(x[0]), l(x[1]));
            }
            StringBuilder b = new StringBuilder();
            for (Map.Entry<Long, Long> e : m.entrySet()) { if (b.length() > 0) b.append(','); b.append(e.getKey()).append(':').append(e.getValue()); }
            try {
                if (!b.toString().equals(rec)) NvDs.put(app, "streakRecoveries", b.toString());
                else if (any) NvDs.put(app, "nv139SyncAt", String.valueOf(System.currentTimeMillis()));
            } catch (Throwable t) { Log.w(TAG, "rec", t); }
        }
    }
}
