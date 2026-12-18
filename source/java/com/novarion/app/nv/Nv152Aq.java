package com.novarion.app.nv;

import android.content.ContentUris;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.datasource.DataSpec;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.models.MediaMetadata;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/**
 * NovarioN 1.23 vc23 C13/C14 (worker aq) — per-song source chain of "Kualitas audio".
 *
 *  High           : JioSaavn AAC 320 (strict match) -> YouTube best
 *  Ultra/Lossless : own lossless file (Musik lokal / WebDAV / SMB) -> third-party FLAC (GD Studio: Netease/JOOX,
 *                   1.23 r33 189-a, real fLaC + header-duration strict) -> Internet Archive FLAC/WAV -> JioSaavn 320 -> YouTube
 *  Medium         : YouTube only (best Opus, Nv146AqPure.choose)
 *
 * Smali hooks (patch152_aq.py), all public static, never throw, null/false = Metrolist's original path:
 *   outer(DataSpec)            DeviceAwareDataSource.open, first line : own lossless file -> local content:// / nvl: spec
 *   http(DataSpec, String id)  MusicService resolver, not-downloaded point (:cond_c) : Internet Archive / JioSaavn spec
 *   allFormats(Uri)            DeviceAwareExtractorsFactory.createExtractors : FLAC / WAV / … need the full extractor set
 * Downloads, offline downloaded songs, Musik lokal songs and Medium never touch this class (downloaded = before :cond_c).
 * One decision per mediaId and playback (Nv152AqPure.reuse) so a song never changes container in the middle.
 * Alt streams use the cache key "nvaq:<id>" (player cache keeps them apart from the YouTube bytes of the same song).
 */
public final class Nv152Aq {
    private Nv152Aq() {}

    static final String TAG = "Nv152Aq";
    static final String KEY = "nvaq:";
    static final long BUDGET_MS = 3800;           // longest wait at the start of a song (then YouTube, lookup continues)
    static final long BUDGET_ULTRA_MS = 11000;    // 319: GD search+url+validate measured 7-11 s live; 7 s budget fell back to High (Nova ~35%)
    static final int T_CONNECT = 3500, T_READ = 3500;
    static final String UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36";

    static {
        Nv105T.p("aq152_this", "This song", "Lagu ini", "Ce titre", "Ez a dal", "この曲", "這首歌");
        Nv105T.p("aq152_none", "Nothing playing", "Tidak ada yang diputar", "Aucune lecture", "Nincs lejátszás", "再生していません", "未在播放");
        Nv105T.p("aq152_checking", "checking sources…", "memeriksa sumber…", "recherche des sources…", "források keresése…",
                "ソースを確認中…", "正在檢查來源…");
        Nv105T.p("aq152_src_local", "your own file", "file milik Anda", "votre propre fichier", "saját fájl", "自分のファイル", "你自己的檔案");
        Nv105T.p("aq152_src_ia", "Internet Archive", "Internet Archive", "Internet Archive", "Internet Archive", "Internet Archive", "Internet Archive");
        Nv105T.p("aq152_bitexact", "bit-exact (no EQ / effects)", "bit-exact (tanpa EQ / efek)", "bit-exact (sans EQ / effets)",
                "bit-exact (EQ / effektek nélkül)", "bit-exact（EQ・エフェクトなし）", "bit-exact（無 EQ／效果）");
        Nv105T.p("aq152_dsd", "DSD → PCM, not bit-exact", "DSD → PCM, bukan bit-exact", "DSD → PCM, pas bit-exact", "DSD → PCM, nem bit-exact",
                "DSD → PCM・bit-exact ではありません", "DSD → PCM，非 bit-exact");
        Nv105T.p("aq152_yt_why_med", "Medium uses YouTube only", "Medium hanya memakai YouTube", "Medium utilise uniquement YouTube",
                "A Medium csak YouTube-ot használ", "Medium は YouTube のみ", "Medium 只使用 YouTube");
        Nv105T.p("aq152_yt_why_none", "no exact match found", "tidak ada yang cocok persis", "aucune correspondance exacte",
                "nincs pontos egyezés", "完全一致なし", "找不到完全相符的版本");
        Nv105T.p("aq152_yt_why_late", "source check was too slow, next play tries again", "pemeriksaan sumber terlalu lama, diputar berikutnya dicoba lagi",
                "vérification trop lente, nouvel essai à la prochaine lecture", "a forrásellenőrzés túl lassú, legközelebb újra próbálja",
                "確認に時間がかかったため次回再試行", "來源檢查太慢，下次播放再試");
        Nv105T.p("aq152_yt_why_fail", "the other source failed", "sumber lain gagal", "l’autre source a échoué", "a másik forrás hibázott",
                "他のソースが失敗", "其他來源失敗");
        Nv105T.p("aq152_yt_why_offline", "offline", "offline", "hors ligne", "offline", "オフライン", "離線");
        Nv105T.p("aq152_dl", "downloaded / cached copy", "salinan unduhan / cache", "copie téléchargée / en cache", "letöltött / gyorsítótárazott másolat",
                "ダウンロード／キャッシュ", "已下載／快取副本");
        Nv105T.p("aq329_gd_limit", "GD Studio is rate-limited, retrying automatically", "GD Studio sedang dibatasi, dicoba lagi otomatis",
                "GD Studio est limité, nouvel essai automatique", "A GD Studio korlátozott, automatikus újrapróbálás",
                "GD Studio が制限中、自動で再試行します", "GD Studio 受限中，將自動重試");
        Nv105T.p("aq329_late", "upgraded to Lossless mid-song", "dinaikkan ke Lossless di tengah lagu",
                "passé en Lossless en cours de lecture", "lejátszás közben Losslessre váltva",
                "再生途中で Lossless に切り替えました", "已在播放中途升級為 Lossless");
        Nv105T.p("aq152_resample", "Without Bit-perfect USB, Android may still resample the output.",
                "Tanpa Bit-perfect USB, Android masih bisa mengubah sample rate keluaran.",
                "Sans Bit-perfect USB, Android peut encore rééchantillonner la sortie.",
                "Bit-perfect USB nélkül az Android még átmintavételezheti a kimenetet.",
                "Bit-perfect USB を使わない場合、Android が出力をリサンプリングすることがあります。",
                "未使用 Bit-perfect USB 時，Android 仍可能對輸出重新取樣。");
    }

    static {   // 1.23 r2 (153-aq, phone test 14): honest per-song reasons
        Nv105T.p("aq153_why_med_wifi", "Medium is in use (On Wi-Fi list): YouTube only", "Medium sedang dipakai (daftar Saat Wi-Fi): hanya YouTube",
                "Medium utilisé (liste En Wi-Fi) : YouTube uniquement", "Medium van használatban (Wi-Fi-lista): csak YouTube",
                "Medium を使用中（Wi-Fi 接続時）：YouTube のみ", "正在使用 Medium（使用 Wi-Fi 時）：僅 YouTube");
        Nv105T.p("aq153_why_med_cell", "Medium is in use (On mobile data list): YouTube only", "Medium sedang dipakai (daftar Saat data seluler): hanya YouTube",
                "Medium utilisé (liste Données mobiles) : YouTube uniquement", "Medium van használatban (mobiladat-lista): csak YouTube",
                "Medium を使用中（モバイルデータ時）：YouTube のみ", "正在使用 Medium（使用行動數據時）：僅 YouTube");
        Nv105T.p("aq153_why_next", "quality changed, applies from the next song", "kualitas diganti, berlaku mulai lagu berikutnya",
                "qualité modifiée, appliquée dès le titre suivant", "minőség módosítva, a következő daltól érvényes",
                "音質を変更しました。次の曲から適用されます", "音質已變更，從下一首歌開始套用");
        Nv105T.p("aq153_js_covers", "JioSaavn only has covers / karaoke of this song", "JioSaavn hanya punya cover / karaoke lagu ini",
                "JioSaavn n’a que des reprises / karaokés de ce titre", "a JioSaavn-on csak feldolgozás / karaoke van ebből a dalból",
                "JioSaavn にはこの曲のカバー／カラオケしかありません", "JioSaavn 只有這首歌的翻唱／卡拉 OK 版");
        Nv105T.p("aq153_js_absent", "this song is not on JioSaavn", "lagu ini tidak ada di JioSaavn", "ce titre n’est pas sur JioSaavn",
                "ez a dal nincs fent a JioSaavn-on", "この曲は JioSaavn にありません", "JioSaavn 上沒有這首歌");
        Nv105T.p("aq153_js_err", "JioSaavn could not be reached, next play tries again", "JioSaavn tidak bisa dihubungi, diputar berikutnya dicoba lagi",
                "JioSaavn injoignable, nouvel essai à la prochaine lecture", "a JioSaavn nem érhető el, legközelebb újra próbálja",
                "JioSaavn に接続できません。次回再試行します", "無法連線到 JioSaavn，下次播放再試");
        Nv105T.p("aq153_js_low", "JioSaavn has no 320 kbps file of this song", "JioSaavn tidak punya file 320 kbps untuk lagu ini",
                "JioSaavn n’a pas de fichier 320 kbps de ce titre", "a JioSaavn-on nincs 320 kbps-os fájl ebből a dalból",
                "JioSaavn にこの曲の 320 kbps ファイルがありません", "JioSaavn 沒有這首歌的 320 kbps 檔案");
        Nv105T.p("aq153_js_stream", "the JioSaavn file did not respond", "file JioSaavn tidak merespons", "le fichier JioSaavn ne répond pas",
                "a JioSaavn-fájl nem válaszolt", "JioSaavn のファイルが応答しません", "JioSaavn 檔案沒有回應");
        Nv105T.p("aq153_no_ll", "no lossless copy", "tidak ada versi lossless", "aucune copie lossless", "nincs lossless példány",
                "ロスレス版なし", "沒有無損版本");
        Nv105T.p("aq153_nometa", "song info incomplete (duration)", "info lagu tidak lengkap (durasi)", "infos du titre incomplètes (durée)",
                "hiányos dalinformáció (hossz)", "曲情報が不完全（長さ）", "歌曲資訊不完整（長度）");
    }

    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== state
    static final class Meta { String title; List<String> artists = new ArrayList<String>(); int dur; }

    static final ConcurrentHashMap<String, Nv152AqPure.Dec> DEC = new ConcurrentHashMap<String, Nv152AqPure.Dec>();
    static final ConcurrentHashMap<String, Meta> META = new ConcurrentHashMap<String, Meta>();
    static final ConcurrentHashMap<String, Future<Nv152AqPure.Dec>> PENDING = new ConcurrentHashMap<String, Future<Nv152AqPure.Dec>>();
    static final ConcurrentHashMap<String, Long> CHECKED = new ConcurrentHashMap<String, Long>();   // url -> last validation ok
    static final ConcurrentHashMap<String, long[]> CHECKED_INFO = new ConcurrentHashMap<String, long[]>();   // 189-a GD: url -> validate() result
    static final CopyOnWriteArrayList<Runnable> LISTENERS = new CopyOnWriteArrayList<Runnable>();
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    // 320: EXEC berprioritas — chain lagu kini (http) selalu di depan prefetch lagu berikutnya,
    // jadi prefetch tidak pernah membuat lagu yang sedang mulai menunggu di antrean.
    static final class PriTask extends java.util.concurrent.FutureTask<Nv152AqPure.Dec>
            implements Comparable<PriTask> {
        final int prio; final long seq;
        PriTask(Callable<Nv152AqPure.Dec> c, int prio, long seq) { super(c); this.prio = prio; this.seq = seq; }
        public int compareTo(PriTask o) { return prio != o.prio ? o.prio - prio : Long.compare(seq, o.seq); }
    }
    static final java.util.concurrent.atomic.AtomicLong SEQ = new java.util.concurrent.atomic.AtomicLong();
    static final ExecutorService EXEC = new java.util.concurrent.ThreadPoolExecutor(4, 4, 0L, TimeUnit.MILLISECONDS,
            new java.util.concurrent.PriorityBlockingQueue<Runnable>(), new ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv152aq"); t.setDaemon(true); t.setPriority(Thread.NORM_PRIORITY - 1); return t; }
    });

    // GD catalogue lookups run here, NOT on EXEC: chain() itself occupies an EXEC thread and
    // prefetch can fill all 4 with chains waiting on their GD subtasks -> deadlock if shared.
    // 320: pool dipisah — GD_EXEC hanya tugas katalog/cabang (search+polling), kandidat url+validate
    // di CAND_EXEC sendiri (sebelumnya 8 thread bersama: kandidat belakang tak sempat diprobe),
    // IA di IA_EXEC sendiri (dokumen berurutan tidak memakan thread GD).
    static final ExecutorService GD_EXEC = Executors.newFixedThreadPool(8, new ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv152aq-gd"); t.setDaemon(true); t.setPriority(Thread.NORM_PRIORITY - 1); return t; }
    });
    static final ExecutorService CAND_EXEC = Executors.newFixedThreadPool(12, new ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv152aq-cand"); t.setDaemon(true); t.setPriority(Thread.NORM_PRIORITY - 1); return t; }
    });
    static final ExecutorService IA_EXEC = Executors.newFixedThreadPool(2, new ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv152aq-ia"); t.setDaemon(true); t.setPriority(Thread.NORM_PRIORITY - 1); return t; }
    });
    static final java.util.Set<String> PREFETCH = java.util.Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

    static volatile String curId;
    static volatile boolean bitExact;
    static volatile boolean lookingUp;
    // 329: GD token bucket + cooldown + late upgrade state
    static final Object GD_LOCK = new Object();
    static long gdMilli = Nv152AqPure.GD_BUCKET_CAP * 1000L, gdLastMs = System.currentTimeMillis();
    static volatile long gdCooldownUntil, gdBlockedAt;
    static volatile String upgradedId;

    // ================================================================== hook 1: DeviceAwareDataSource.open (before routing)
    /** Own lossless file for this mediaId (Ultra only) -> spec pointing at the file; else spec unchanged. Loader thread. */
    public static DataSpec outer(DataSpec s) {
        try {
            if (s == null || s.key == null || s.uri == null) return s;
            String id = s.key;
            if (!remoteId(id, s.uri)) return s;
            ensureListener();   // r9-pl: register even below Ultra (curId/badge/Kualitas audio track the song)
            int tier = Nv146Aq.currentTier();
            if (!Nv146AqPure.losslessTier(tier)) return s;   // 315 Ultra/Extreme/Impossible
            long now = System.currentTimeMillis();
            Nv152AqPure.Dec d = DEC.get(id);
            if (Nv152AqPure.reuse(d, now, s.position, tier)) {
                d.touched = now;
                return d.src == Nv152AqPure.SRC_LOCAL && !d.failed ? toLocal(s, id, d) : s;
            }
            if (s.position > 0) return s;               // no lossless switch in the middle of a song
            Meta m = meta(id);
            Nv152AqPure.Dec loc = m == null ? null : findLocal(m, tier);
            // 320: file lokal tak-terbukti di Extreme/Impossible jangan short-circuit — chain http()
            // membandingkan rank-nya dengan jaringan dan memilih yang terbukti tertinggi.
            if (loc != null && tier >= Nv146AqPure.EXTREME && !Nv146AqPure.tierProven(tier, loc.detail)) loc = null;
            if (loc != null) {
                loc.tier = tier; loc.at = loc.touched = now;
                put(id, loc);
                Log.i(TAG, "lossless own file for " + id + ": " + loc.detail);
                return toLocal(s, id, loc);
            }
            if (d != null && d.src == Nv152AqPure.SRC_LOCAL) DEC.remove(id);
            return s;
        } catch (Throwable t) { Log.w(TAG, "outer", t); return s; }
    }

    static boolean remoteId(String id, Uri u) {
        if (id.startsWith(KEY) || id.startsWith("LOCAL_") || id.startsWith("nvl:")) return false;
        String sc = u.getScheme();
        return !("content".equals(sc) || "file".equals(sc) || "nvl".equals(sc) || "android.resource".equals(sc) || "data".equals(sc));
    }

    static DataSpec toLocal(DataSpec s, String id, Nv152AqPure.Dec d) {
        androidx.media3.datasource.DataSpec$Builder b = s.buildUpon();
        b.uri = Uri.parse(d.uri);
        b.key = KEY + id;
        b.httpRequestHeaders = Collections.emptyMap();
        return b.build();
    }

    // ================================================================== hook 2: resolver, not-downloaded point
    /** Internet Archive / JioSaavn spec for this mediaId, or null (= YouTube as before). Loader thread, waits ≤ BUDGET_MS. */
    public static DataSpec http(DataSpec s, String id) {
        try {
            if (s == null || id == null || id.startsWith(KEY) || id.startsWith("LOCAL_") || id.startsWith("nvl:")) return null;
            ensureListener();   // r9-pl: register even on Medium (was: Medium streams never set curId -> no badge)
            int tier = Nv146Aq.currentTier();
            if (tier == Nv146AqPure.MEDIUM) { noteYt(id, tier, "aq152_yt_why_med"); return null; }
            long t0 = System.currentTimeMillis();
            Nv152AqPure.Dec d = DEC.get(id);
            if (Nv152AqPure.reuse(d, t0, s.position, tier)) {
                d.touched = t0;
                return alt(s, id, d);
            }
            if (s.position > 0) { noteYt(id, tier, "aq152_yt_why_late").provisional = true; return null; }
            if (!online()) { noteYt(id, tier, "aq152_yt_why_offline").provisional = true; return null; }
            Meta m = meta(id);
            if (m == null || m.dur <= 0 || m.title == null) { noteYt(id, tier, Nv152AqPure.W_NOMETA).provisional = true; return null; }
            Future<Nv152AqPure.Dec> f = lookup(id, m, tier);
            Nv152AqPure.Dec r;
            try {
                lookingUp = true; changed();
                long budget = Nv146AqPure.losslessTier(tier) ? BUDGET_ULTRA_MS : BUDGET_MS;
                r = f.get(Math.max(200, budget - (System.currentTimeMillis() - t0)), TimeUnit.MILLISECONDS);
            } catch (java.util.concurrent.TimeoutException te) {
                Log.i(TAG, "lookup slow for " + id + " -> YouTube this time");
                noteYt(id, tier, "aq152_yt_why_late").provisional = true;
                return null;
            } finally { lookingUp = false; }
            if (r == null) { noteYt(id, tier, "aq152_yt_why_none"); return null; }
            if (r.src == Nv152AqPure.SRC_YT) { noteYt(id, tier, r.detail).provisional = r.provisional; return null; }   // 1.23 r2: real reason
            Nv152AqPure.Dec nd = copy(r);
            nd.tier = tier; nd.at = nd.touched = System.currentTimeMillis();
            put(id, nd);
            return alt(s, id, nd);
        } catch (Throwable t) { Log.w(TAG, "http", t); return null; }
    }

    static DataSpec alt(DataSpec s, String id, Nv152AqPure.Dec d) {
        if (d == null || d.failed || d.uri == null) return null;
        if (d.src != Nv152AqPure.SRC_JS && d.src != Nv152AqPure.SRC_IA && d.src != Nv152AqPure.SRC_GD
                && d.src != Nv152AqPure.SRC_LOCAL) return null;   // 320 local hasil banding rank chain
        androidx.media3.datasource.DataSpec$Builder b = s.buildUpon();
        b.uri = Uri.parse(d.uri);
        b.key = KEY + id;
        b.httpRequestHeaders = Collections.emptyMap();
        return b.build();
    }

    static Nv152AqPure.Dec noteYt(String id, int tier, String why) {
        Nv152AqPure.Dec d = new Nv152AqPure.Dec();
        d.src = Nv152AqPure.SRC_YT; d.tier = tier; d.detail = why;
        d.at = d.touched = System.currentTimeMillis();
        Nv152AqPure.Dec old = DEC.get(id);
        if (old == null || old.src != d.src || !eq(old.detail, why)) put(id, d); else DEC.put(id, d);
        return d;
    }

    static void put(String id, Nv152AqPure.Dec d) {
        DEC.put(id, d);
        if (DEC.size() > 300) {                                   // session map stays small: drop entries untouched for 2 h
            long lim = System.currentTimeMillis() - 2L * 3600 * 1000;
            for (Map.Entry<String, Nv152AqPure.Dec> e : DEC.entrySet()) if (e.getValue().touched < lim && !e.getKey().equals(curId)) DEC.remove(e.getKey());
        }
        if (id.equals(curId)) refreshCurrent(); else changed();
    }

    static Nv152AqPure.Dec copy(Nv152AqPure.Dec r) {
        Nv152AqPure.Dec d = new Nv152AqPure.Dec();
        d.src = r.src; d.uri = r.uri; d.detail = r.detail; d.provisional = r.provisional; d.durDiffMs = r.durDiffMs;
        return d;
    }

    // ================================================================== hook 3: extractor choice
    /** true = this item currently plays a FLAC / WAV / … source -> use the full extractor set. */
    public static boolean allFormats(Uri u) {
        try {
            if (u == null || DEC.isEmpty()) return false;
            Nv152AqPure.Dec d = decForUri(u.toString());
            return d != null && !d.failed && Nv152AqPure.lossless(d.src);
        } catch (Throwable t) { return false; }
    }

    static Nv152AqPure.Dec decForUri(String s) {
        Nv152AqPure.Dec d = DEC.get(s);
        if (d != null) return d;
        try {
            Uri u = Uri.parse(s);
            String v = u.isHierarchical() ? u.getQueryParameter("v") : null;
            if (v != null && (d = DEC.get(v)) != null) return d;
            String last = u.getLastPathSegment();
            if (last != null && (d = DEC.get(last)) != null) return d;
        } catch (Throwable ignored) {}
        for (Map.Entry<String, Nv152AqPure.Dec> e : DEC.entrySet())
            if (e.getKey().length() >= 6 && s.contains(e.getKey())) return e.getValue();
        return null;
    }

    // ================================================================== lookup (executor)
    static Future<Nv152AqPure.Dec> lookup(final String id, final Meta m, final int tier) { return lookup(id, m, tier, true); }

    /** 320: prio=true lagu kini, false prefetch. Prefetch basi dibatalkan dari scan(). */
    static Future<Nv152AqPure.Dec> lookup(final String id, final Meta m, final int tier, boolean prio) {
        final String pk = id + "|" + tier;
        Future<Nv152AqPure.Dec> f = PENDING.get(pk);
        if (f != null && !f.isCancelled()) { if (prio) PREFETCH.remove(pk); return f; }
        PriTask task = new PriTask(new Callable<Nv152AqPure.Dec>() {
            public Nv152AqPure.Dec call() {
                try { Nv152AqPure.Dec r = chain(id, m, tier); maybeLateUpgrade(id, tier, r); return r; }
                catch (Throwable t) { Log.w(TAG, "chain " + id, t); return null; }
                finally {
                    PREFETCH.remove(pk);
                    MAIN.postDelayed(new Runnable() { public void run() { PENDING.remove(pk); } }, 60000);
                }
            }
        }, prio ? 1 : 0, SEQ.incrementAndGet());
        Future<Nv152AqPure.Dec> prev = PENDING.putIfAbsent(pk, task);
        if (prev != null && !prev.isCancelled()) return prev;
        if (prev != null) PENDING.replace(pk, prev, task);
        if (!prio) PREFETCH.add(pk);
        EXEC.execute(task);
        return task;
    }

    /** 329 late upgrade: lookup finished after the song already started on a provisional
     *  High/YouTube fallback and found proven lossless -> swap at the same position once.
     *  DEC is replaced first so the reopen (position>0 reuse) picks the alt stream. */
    static void maybeLateUpgrade(final String id, final int tier, final Nv152AqPure.Dec r) {
        try {
            if (r == null || r.failed || r.uri == null || !Nv152AqPure.lossless(r.src)) return;
            if (!Nv146AqPure.losslessTier(tier) || !id.equals(curId)) return;
            Nv152AqPure.Dec cur = DEC.get(id);
            if (cur != null && Nv152AqPure.lossless(cur.src) && !cur.failed) return;   // already lossless
            final boolean prov = cur == null || cur.provisional;
            MAIN.post(new Runnable() { public void run() {
                try {
                    ExoPlayerImpl p = Nv119Menu.player();
                    if (p == null) return;
                    MediaItem ci = p.getCurrentMediaItem();
                    boolean same = ci != null && id.equals(ci.mediaId);
                    long pos = Math.max(0, p.getCurrentPosition());
                    if (!Nv152AqPure.lateUpgradeOk(same, p.getPlayWhenReady(), prov,
                            id.equals(upgradedId), pos, p.getDuration())) return;
                    Nv152AqPure.Dec nd = copy(r);
                    nd.tier = tier; nd.at = nd.touched = System.currentTimeMillis();
                    upgradedId = id;
                    put(id, nd);
                    Log.i(TAG, "329 late upgrade " + id + " at " + pos + "ms -> " + nd.detail);
                    p.seekTo(pos); p.prepare(); p.setPlayWhenReady(true);
                } catch (Throwable t) { Log.w(TAG, "329 late upgrade", t); }
            } });
        } catch (Throwable ignored) {}
    }

    /** 320: batalkan prefetch yang sudah tidak di jendela antrean (lagu kini tidak pernah dibatalkan). */
    static void cancelStalePrefetch(java.util.Set<String> keepIds) {
        for (String pk : new ArrayList<String>(PREFETCH)) {
            String id = pk.substring(0, pk.lastIndexOf('|'));
            if (keepIds.contains(id) || id.equals(curId)) continue;
            Future<Nv152AqPure.Dec> f = PENDING.remove(pk);
            PREFETCH.remove(pk);
            if (f != null) f.cancel(true);
        }
    }

    /**
     * Network part of the chain (own files are handled in outer()). Returns an alternative, or a YouTube decision whose detail is
     * the honest reason key (1.23 r2; Ultra reasons carry the "u:" prefix = "no lossless copy" first). Errors are provisional and
     * never persisted, so the next fresh start tries again.
     */
    static Nv152AqPure.Dec chain(String id, Meta m, int tier) {
        boolean ultra = Nv146AqPure.losslessTier(tier);   // 315
        long now = System.currentTimeMillis();
        long deadline = now + (ultra ? 10500 : 6000);   // 320 deadline konsisten seluruh chain
        Nv152AqPure.Dec c = cacheGetShared(id, tier, now);   // 320 hasil terbukti dibagi antar tier
        if (c != null) {
            if (c.src == Nv152AqPure.SRC_YT) return c;
            if (validate(c.uri, c.src) != null) return c;
            if (c.src == Nv152AqPure.SRC_GD) cacheClear(id, tier); else cachePut(id, tier, null, now);
        }
        // 248 Sumber: tolerance + addon + JioSaavn toggle really drive this chain
        try {
            android.content.Context cx = Nv146Aq.app();
            int tol = Nv248Src.toleranceSec(cx);
            Nv152AqPure.DUR_TOL_S = tol; Nv152AqPure.DUR_TOL_WIDE_S = tol + 3;
        } catch (Throwable ignored) {}
        Nv152AqPure.Dec r = null;
        java.util.concurrent.atomic.AtomicBoolean gdErr = new java.util.concurrent.atomic.AtomicBoolean(false);   // 319
        if (tier >= Nv146AqPure.EXTREME) {
            // 317: jangan berhenti di hasil pertama yang belum terbukti. GD + Internet Archive + addon
            // milik pengguna dicari PARALEL, lalu rank terbukti tertinggi yang dipilih (label tetap jujur).
            r = bestParallel(m, tier, gdErr, deadline);
        } else {
            // 322: addon pilihan pengguna (manifest BitChord / addon lama) dicoba DULU di Ultra,
            // seperti BitChord mencoba addon sebelum sumber bawaan. Addon auth yang menolak
            // masuk cooldown 10 menit (Nv248Src) jadi tidak memperlambat lagu berikutnya.
            if (ultra) r = addon(m, tier);
            if (r == null && ultra) r = gd(m, tier, gdErr, deadline);        // 189-a commercial FLAC
            if (r == null && ultra) r = ia(m, tier, deadline);
            if (r == null && !ultra) r = addon(m, tier);   // 248 own addon server (Sumber)
        }
        String[] why = {null};
        if (r == null && Nv248Src.jioSaavnOn(Nv146Aq.app())) r = js(m, why);
        if (r == null) {
            r = new Nv152AqPure.Dec();
            r.src = Nv152AqPure.SRC_YT;
            String w = why[0] == null ? Nv152AqPure.W_ABSENT : why[0];
            r.detail = (ultra ? Nv152AqPure.ULTRA_PREFIX : "") + w;
            r.provisional = gdErr.get() || Nv152AqPure.W_ERR.equals(w) || Nv152AqPure.W_STREAM.equals(w);   // 319: GD down/slow is not "no lossless"
        }
        // 320: fallback tak-terbukti saat GD error/deadline terpotong = provisional, jangan dikunci;
        // fallback tak-terbukti yang bersih tetap di-cache tapi TTL pendek (freshTier 45 menit).
        if (tier >= Nv146AqPure.EXTREME && !Nv146AqPure.tierProven(tier, r.detail)
                && (gdErr.get() || System.currentTimeMillis() > deadline)) r.provisional = true;
        if (gdErr.get() && r.src == Nv152AqPure.SRC_JS && ultra) r.provisional = true;
        if (!r.provisional) cachePutShared(id, tier, r, now);
        Log.i(TAG, "chain " + id + " tier " + tier + " -> " + r.src + " " + r.detail);
        return r;
    }

    /** 317/320: GD + IA + addon + file lokal paralel untuk Extreme/Impossible; berhenti cepat
     *  hanya bila sudah terbukti. CompletionService: tidak ada polling sleep yang memblokir thread. */
    static Nv152AqPure.Dec bestParallel(final Meta m, final int tier, final java.util.concurrent.atomic.AtomicBoolean gdErr, long deadline) {
        java.util.concurrent.ExecutorCompletionService<Nv152AqPure.Dec> cs =
                new java.util.concurrent.ExecutorCompletionService<Nv152AqPure.Dec>(GD_EXEC);
        int branches = 0;
        cs.submit(new Callable<Nv152AqPure.Dec>() {
            public Nv152AqPure.Dec call() { try { return gd(m, tier, gdErr, deadline); } catch (Throwable t) { return null; } }
        }); branches++;
        // 320: IA di pool sendiri, bukan GD_EXEC
        java.util.concurrent.ExecutorCompletionService<Nv152AqPure.Dec> iaCs =
                new java.util.concurrent.ExecutorCompletionService<Nv152AqPure.Dec>(IA_EXEC);
        iaCs.submit(new Callable<Nv152AqPure.Dec>() {
            public Nv152AqPure.Dec call() { try { return ia(m, tier, deadline); } catch (Throwable t) { return null; } }
        });
        cs.submit(new Callable<Nv152AqPure.Dec>() {
            public Nv152AqPure.Dec call() { try { return addon(m, tier); } catch (Throwable t) { return null; } }
        }); branches++;
        cs.submit(new Callable<Nv152AqPure.Dec>() {
            public Nv152AqPure.Dec call() { try { return findLocal(m, tier); } catch (Throwable t) { return null; } }
        }); branches++;   // 320 lokal tak-terbukti dibandingkan rank, bukan short-circuit
        Nv152AqPure.Dec best = null;
        int done = 0; boolean iaDone = false;
        while (System.currentTimeMillis() < deadline && (done < branches || !iaDone)) {
            long wait = Math.min(250, Math.max(1, deadline - System.currentTimeMillis()));
            try {
                Future<Nv152AqPure.Dec> f = cs.poll(wait, TimeUnit.MILLISECONDS);
                if (f != null) { done++; Nv152AqPure.Dec d = f.get(); if (d != null && (best == null || rankOf(tier, d.detail) > rankOf(tier, best.detail))) best = d; }
                Future<Nv152AqPure.Dec> g = iaCs.poll(0, TimeUnit.MILLISECONDS);
                if (g != null) { iaDone = true; Nv152AqPure.Dec d = g.get(); if (d != null && (best == null || rankOf(tier, d.detail) > rankOf(tier, best.detail))) best = d; }
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            catch (Throwable ignored) {}
            if (best != null && Nv146AqPure.tierProven(tier, best.detail)) break;
        }
        if (best == null || !Nv146AqPure.tierProven(tier, best.detail)) {
            if (done < branches || !iaDone) gdErr.set(true);   // 320 deadline terpotong = provisional
        }
        return best;
    }

    static Nv152AqPure.Dec addon(Meta m, int tier) {
        try {
            String[] hit = Nv248Src.addonLookup(Nv146Aq.app(), m.title,
                    m.artists.isEmpty() ? "" : m.artists.get(0), m.dur, tier);   // 322 tier -> quality= addon
            if (hit == null) return null;
            long[] v = validate(hit[0], Nv152AqPure.SRC_IA);
            if (v == null) return null;
            Nv152AqPure.Dec d = new Nv152AqPure.Dec();
            d.src = Nv152AqPure.SRC_IA;
            d.uri = hit[0];
            String fmt = hit[1].length() > 0 ? hit[1].toUpperCase(java.util.Locale.ROOT) : "Audio";
            // 317: bits/rate/DSD hanya dari header terbukti, bukan klaim addon
            String srcName = hit.length > 2 && hit[2].length() > 0 ? " · Addon " + hit[2] : " · Addon";   // 322 nama addon dari manifest
            if (v.length >= 4 && v[3] >= 2822400) d.detail = fmt + " · DSD " + Math.round(v[3] / 1000f) + " kHz" + srcName;
            else if (v.length >= 4 && v[2] > 0) d.detail = fmt + " " + v[2] + "-bit" + (v[3] >= 48000 ? " " + Math.round(v[3] / 1000f) + " kHz" : "") + srcName;
            else d.detail = fmt + srcName;
            return d;
        } catch (Throwable t) { return null; }
    }

    static Nv152AqPure.Dec js(Meta m, String[] whyOut) {
        String body = get(Nv152AqPure.jsSearchUrl(Nv152AqPure.jsQuery(m.title, m.artists), 15));
        if (body == null) { whyOut[0] = Nv152AqPure.W_ERR; return null; }
        List<Nv152AqPure.JsCand> l = Nv152AqPure.jsParse(body);
        if (l.isEmpty() && !body.trim().startsWith("{")) { whyOut[0] = Nv152AqPure.W_ERR; return null; }   // HTML / block page
        List<String> why = new ArrayList<String>();
        int i = Nv152AqPure.jsPick(l, m.title, m.artists, m.dur, why);
        for (String w : why) Log.d(TAG, "js " + w);
        if (i < 0) { whyOut[0] = Nv152AqPure.jsMiss(l, m.title, m.artists); return null; }
        Nv152AqPure.JsCand c = l.get(i);
        if (!c.has320) { whyOut[0] = Nv152AqPure.W_LOW; return null; }   // texts promise "up to 320 kbps": lower files -> YouTube
        String u = Nv152AqPure.jsStreamUrl(c.enc, true);
        if (u == null) { whyOut[0] = Nv152AqPure.W_STREAM; return null; }
        long[] v = validate(u, Nv152AqPure.SRC_JS);
        if (v == null) { whyOut[0] = Nv152AqPure.W_STREAM; return null; }
        Nv152AqPure.Dec d = new Nv152AqPure.Dec();
        d.src = Nv152AqPure.SRC_JS;
        d.uri = u;
        int kb = Nv152AqPure.kbps(v[0], c.dur > 0 ? c.dur : m.dur);
        d.detail = "AAC" + (kb > 0 ? " · ~" + kb + " kbps" : "");
        return d;
    }

    /** Third-party FLAC (GD Studio -> Netease + JOOX in parallel, first validated hit wins;
     *  sequential was search+url+validate twice over and blew the start-of-song budget).
     *  Strict title/artist, then the FLAC header itself must prove fLaC + duration +-3 s;
     *  anything else falls through honestly. */
    static Nv152AqPure.Dec gd(final Meta m, final int tier, final java.util.concurrent.atomic.AtomicBoolean gdErr, final long deadline) {
        if (m.artists.isEmpty() || m.dur <= 0) return null;
        java.util.concurrent.ExecutorCompletionService<Nv152AqPure.Dec> cs =
                new java.util.concurrent.ExecutorCompletionService<Nv152AqPure.Dec>(GD_EXEC);
        for (int si = 0; si < Nv152AqPure.GD_SOURCES.length; si++) {
            final int fsi = si;
            cs.submit(new Callable<Nv152AqPure.Dec>() {
                public Nv152AqPure.Dec call() {
                    try { return gdSource(m, fsi, tier, gdErr, deadline); }
                    catch (Throwable t) { Log.w(TAG, "gd " + Nv152AqPure.GD_SOURCES[fsi], t); return null; }
                }
            });
        }
        Nv152AqPure.Dec best = null; int bestRank = -1, done = 0;
        while (done < Nv152AqPure.GD_SOURCES.length && System.currentTimeMillis() < deadline) {
            try {
                Future<Nv152AqPure.Dec> f = cs.poll(Math.max(1, deadline - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
                if (f == null) break;
                done++;
                Nv152AqPure.Dec d = f.get();
                if (d == null) continue;
                if (tier < Nv146AqPure.EXTREME) return d;
                int rank = rankOf(tier, d.detail);
                if (rank > bestRank) { best = d; bestRank = rank; }
                if (Nv146AqPure.tierProven(tier, best.detail)) return best;
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            catch (Throwable ignored) {}
        }
        if (done < Nv152AqPure.GD_SOURCES.length && (best == null || !Nv146AqPure.tierProven(tier, best.detail)))
            gdErr.set(true);   // 320 katalog belum selesai saat deadline = provisional
        return best;
    }

    /** 315: rank a lossless decision detail ("FLAC 24-bit 96 kHz · JOOX") for Extreme/Impossible. */
    static int rankOf(int tier, String detail) {
        if (detail == null) return 0;
        String d = detail.toLowerCase(java.util.Locale.ROOT);
        int bits = d.contains("32-bit") ? 32 : d.contains("24-bit") ? 24 : d.contains("16-bit") ? 16 : 0;
        int rate = 0;
        java.util.regex.Matcher mm = java.util.regex.Pattern.compile("(\\d+)\\s*khz").matcher(d);
        if (mm.find()) try { rate = Integer.parseInt(mm.group(1)) * 1000; } catch (Throwable ignored) {}
        return Nv146AqPure.losslessRank(tier, d.contains("dsd"), bits, rate);
    }

    static Nv152AqPure.Dec gdSource(final Meta m, final int si, final int tier,
                                    final java.util.concurrent.atomic.AtomicBoolean gdErr, final long deadline) {
        final String source = Nv152AqPure.GD_SOURCES[si];
        int searchMs = (int) Math.max(800, Math.min(6000, deadline - System.currentTimeMillis()));
        String body = gdGet(Nv152AqPure.gdSearchUrl(source, m.title, m.artists), searchMs, deadline);
        if (body == null && deadline - System.currentTimeMillis() > 4500) {
            // 320: retry sopan sekali dengan backoff (GD rate-limit 50 req/5 mnt/IP, jangan spam)
            try { Thread.sleep(400); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            body = gdGet(Nv152AqPure.gdSearchUrl(source, m.title, m.artists),
                    (int) Math.max(800, Math.min(6000, deadline - System.currentTimeMillis())), deadline);
        }
        if (body == null) { gdErr.set(true); return null; }
        List<String> why = new ArrayList<String>();
        List<Nv152AqPure.GdCand> cands = Nv152AqPure.gdPick(
                Nv152AqPure.gdParseSearch(body, source), m.title, m.artists, why);
        for (String w : why) Log.d(TAG, "gd " + source + " " + w);
        // 320: query kedua judul-saja bila kandidat miskin (artis ejaan beda di katalog);
        // gerbang artis persis gdPick tetap berlaku, hasil digabung + dedup urlId.
        if (cands.size() < 3 && deadline - System.currentTimeMillis() > 5000) {
            String b2 = gdGet(Nv152AqPure.gdSearchTitleUrl(source, m.title, m.artists),
                    (int) Math.max(800, Math.min(5000, deadline - System.currentTimeMillis() - 2500)), deadline);
            if (b2 != null) {
                List<Nv152AqPure.GdCand> more = Nv152AqPure.gdPick(
                        Nv152AqPure.gdParseSearch(b2, source), m.title, m.artists, null);
                java.util.Set<String> have = new java.util.HashSet<String>();
                for (Nv152AqPure.GdCand c : cands) have.add(c.urlId);
                for (Nv152AqPure.GdCand c : more) if (have.add(c.urlId)) cands.add(c);
                java.util.Collections.sort(cands, new java.util.Comparator<Nv152AqPure.GdCand>() {
                    public int compare(Nv152AqPure.GdCand a, Nv152AqPure.GdCand b) {
                        return Nv152AqPure.gdEditionScore(b) - Nv152AqPure.gdEditionScore(a);
                    }
                });
            }
        }
        // 320: kandidat diperiksa paralel di CAND_EXEC dalam gelombang 6 -> s.d. 12/katalog;
        // gelombang kedua hanya bila gelombang pertama belum terbukti (hemat rate-limit GD).
        java.util.concurrent.ExecutorCompletionService<Nv152AqPure.Dec> cs =
                new java.util.concurrent.ExecutorCompletionService<Nv152AqPure.Dec>(CAND_EXEC);
        Nv152AqPure.Dec best = null, bestWide = null;
        int bestRank = -1, bestWideRank = -1, submitted = 0, done = 0;
        while (System.currentTimeMillis() < deadline) {
            while (submitted < cands.size() && submitted < 12 && submitted - done < 6
                    && (best == null || !Nv146AqPure.tierProven(tier, best.detail))) {
                final Nv152AqPure.GdCand c = cands.get(submitted++);
                cs.submit(new Callable<Nv152AqPure.Dec>() {
                    public Nv152AqPure.Dec call() {
                        try {
                            int ms = (int) Math.max(600, Math.min(6000, deadline - System.currentTimeMillis()));
                            String ub = gdGet(Nv152AqPure.gdUrlUrl(source, c.urlId), ms, deadline);
                            if (ub == null) { gdErr.set(true); return null; }
                            Nv152AqPure.GdUrl u = Nv152AqPure.gdParseUrl(ub);
                            if (u == null) return null;
                            long[] v = validate(u.url, Nv152AqPure.SRC_GD,
                                    (int) Math.max(600, Math.min(5000, deadline - System.currentTimeMillis())));
                            if (v == null || v.length < 4) { gdErr.set(true); return null; }
                            long durMs = v[1];   // -1 = FLAC total-samples=0, bits/rate tetap terbukti (320)
                            long diff = durMs < 0 ? -1 : Math.abs(durMs - m.dur * 1000L);
                            boolean wide = diff > Nv152AqPure.DUR_TOL_S * 1000L && diff <= 8000
                                    && v[2] >= 24 && v[3] >= 48000;
                            if (diff > Nv152AqPure.DUR_TOL_S * 1000L && !wide) {
                                Log.d(TAG, "gd " + source + " duration " + durMs + " vs " + m.dur + "s -> rejected");
                                return null;
                            }
                            Nv152AqPure.Dec d = new Nv152AqPure.Dec();
                            d.src = Nv152AqPure.SRC_GD;
                            d.uri = u.url;
                            d.durDiffMs = diff;
                            d.detail = "FLAC" + (v[2] > 0 ? " " + v[2] + "-bit" : "")
                                    + (v[3] >= 48000 ? " " + Math.round(v[3] / 1000f) + " kHz" : "")
                                    + " \u00b7 " + Nv152AqPure.GD_LABELS[si];
                            return d;
                        } catch (Throwable t) { gdErr.set(true); return null; }
                    }
                });
            }
            if (submitted == 0 || done >= submitted) break;
            Future<Nv152AqPure.Dec> f;
            try { f = cs.poll(Math.max(1, deadline - System.currentTimeMillis()), TimeUnit.MILLISECONDS); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            if (f == null) break;
            done++;
            Nv152AqPure.Dec d = null;
            try { d = f.get(); } catch (Throwable ignored) {}
            if (d == null) continue;
            boolean wide = d.durDiffMs > Nv152AqPure.DUR_TOL_S * 1000L;
            int rank = rankOf(tier, d.detail);
            if (wide) {
                if (rank > bestWideRank) { bestWide = d; bestWideRank = rank; }
                continue;
            }
            if (tier < Nv146AqPure.EXTREME) return d;
            if (rank > bestRank) { best = d; bestRank = rank; }
            if (Nv146AqPure.tierProven(tier, best.detail)) return best;
        }
        // 320 pass lebar: hanya bila tidak ada yang terbukti dalam toleransi normal
        if (bestWide != null && (best == null || !Nv146AqPure.tierProven(tier, best.detail))) return bestWide;
        if (best == null && done < submitted) gdErr.set(true);   // kehabisan waktu bukan bukti tidak ada lossless
        return best;
    }

    static Nv152AqPure.Dec ia(Meta m, int tier, long deadline) {
        if (m.artists.isEmpty()) return null;
        String core = Nv152AqPure.core(m.title, m.artists);
        if (core.length() == 0) return null;
        String body = get(Nv152AqPure.iaSearchUrl(m.artists.get(0), core),
                (int) Math.max(600, Math.min(T_READ, deadline - System.currentTimeMillis())));
        if (body == null) return null;
        int tried = 0;
        Nv152AqPure.Dec bestIa = null; int bestIaRank = -1;
        for (Nv152AqPure.IaDoc doc : Nv152AqPure.iaParseSearch(body)) {
            // 320: cek interrupt + deadline antar dokumen (IA berurutan bisa lama)
            if (Thread.currentThread().isInterrupted() || System.currentTimeMillis() >= deadline) break;
            if (!Nv152AqPure.iaAllowed(doc, m.title)) continue;
            if (++tried > (tier >= Nv146AqPure.EXTREME ? 8 : 2)) break;   // 317 dokumen legal lebih banyak
            String meta = get(Nv152AqPure.iaMetaUrl(doc.id),
                    (int) Math.max(600, Math.min(T_READ, deadline - System.currentTimeMillis())));
            if (meta == null) continue;
            List<Nv152AqPure.IaFile> files = Nv152AqPure.iaParseMeta(meta, null);
            int i = Nv152AqPure.iaPick(files, m.title, m.artists, m.dur, null, tier);
            // 320 pass lebar ±8 dtk khusus metadata 24/48+ bila toleransi normal tidak ada
            if (i < 0 && tier >= Nv146AqPure.EXTREME)
                i = Nv152AqPure.iaPick(files, m.title, m.artists, m.dur, null, tier, 8, true);
            if (i < 0) continue;
            Nv152AqPure.IaFile f = files.get(i);
            String u = Nv152AqPure.iaFileUrl(doc.id, f.name);
            long[] v = validate(u, Nv152AqPure.SRC_IA,
                    (int) Math.max(600, Math.min(5000, deadline - System.currentTimeMillis())));
            if (v == null) continue;
            Nv152AqPure.Dec d = new Nv152AqPure.Dec();
            d.src = Nv152AqPure.SRC_IA;
            d.uri = u;
            String fmt = Nv152AqPure.ext(f.name).toUpperCase(java.util.Locale.ROOT);
            // 317: header terbukti mengalahkan metadata; DSD/32-bit/rate ikut label agar tierProven jujur
            int bits = v.length >= 4 && v[2] > 0 ? (int) v[2] : f.bits;
            int rate = v.length >= 4 && v[3] > 0 ? (int) v[3] : f.rate;
            if (Nv152AqPure.dsd(Nv152AqPure.ext(f.name)) || rate >= 2822400)
                d.detail = fmt + " · DSD" + (rate > 0 ? " " + Math.round(rate / 1000f) + " kHz" : "") + " · " + t("aq152_src_ia");
            else
                d.detail = fmt + (bits > 0 ? " " + bits + "-bit" : "") + (rate >= 48000 ? " " + Math.round(rate / 1000f) + " kHz" : "") + " · " + t("aq152_src_ia");
            if (tier < Nv146AqPure.EXTREME) return d;
            int rank = rankOf(tier, d.detail);
            if (rank > bestIaRank) { bestIa = d; bestIaRank = rank; }
            if (Nv146AqPure.tierProven(tier, d.detail)) return d;   // proven hi-res/master: stop searching
        }
        return bestIa;
    }

    // ================================================================== own lossless files (Musik lokal + WebDAV / SMB)
    static Nv152AqPure.Dec findLocal(Meta m, int tier) {
        if (m.dur <= 0 || m.title == null) return null;
        List<Nv152AqPure.LocalCand> cands = new ArrayList<Nv152AqPure.LocalCand>();
        Map<Nv152AqPure.LocalCand, Long> ms = new java.util.IdentityHashMap<Nv152AqPure.LocalCand, Long>();
        try {
            List<Nv149LmLib.Song> songs = Nv149LmLib.SONGS;
            Context c = Nv146Aq.app();
            if ((songs == null || songs.isEmpty()) && c != null && !Nv149LmLib.loaded && Nv149LmLib.hasPerm(c)) {
                // Musik lokal not opened yet in this process: own MediaStore scan, kept 10 min (no UI, read-only)
                if (scanList == null || System.currentTimeMillis() - scanAt > 10L * 60 * 1000) {
                    scanList = Nv149LmLib.scan(c, new ArrayList<String>());
                    scanAt = System.currentTimeMillis();
                }
                songs = scanList;
            }
            if (songs != null) for (Nv149LmLib.Song s : songs) {
                if (s == null || s.name == null || s.id == null) continue;
                String e = Nv152AqPure.ext(s.name);
                if (!Nv152AqPure.losslessExt(e) && !Nv152AqPure.maybeAlacExt(e)) continue;
                if (!Nv149LmLib.playable(s.name)) continue;
                Nv152AqPure.LocalCand lc = new Nv152AqPure.LocalCand();
                lc.id = s.id; lc.title = s.title; lc.artist = s.artist; lc.name = s.name; lc.durMs = s.durMs;
                if (!Nv152AqPure.localPre(lc, m.title, m.artists, m.dur)) continue;
                cands.add(lc);
                ms.put(lc, s.msId);
            }
            // WebDAV / SMB files whose tags NovarioN already read (Musik lokal › server folders)
            if (c != null) {
                JSONObject tags = Nv149LmLib.tagCache(c);
                Iterator<String> it = tags.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    if (!k.startsWith("nvl:s:")) continue;
                    int bar = k.lastIndexOf('|');
                    String sid = bar > 0 ? k.substring(0, bar) : k;
                    String name = Uri.decode(sid.substring(sid.lastIndexOf(':') + 1));
                    String e = Nv152AqPure.ext(name);
                    if (!Nv152AqPure.losslessExt(e) && !Nv152AqPure.maybeAlacExt(e)) continue;
                    JSONObject tg = tags.optJSONObject(k);
                    if (tg == null) continue;
                    Nv152AqPure.LocalCand lc = new Nv152AqPure.LocalCand();
                    lc.id = sid; lc.title = tg.optString("t", null); lc.artist = tg.optString("a", null); lc.name = name;
                    try { lc.durMs = Long.parseLong(tg.optString("d", "0")); } catch (NumberFormatException ex) { lc.durMs = 0; }
                    if (lc.title == null || !Nv152AqPure.localPre(lc, m.title, m.artists, m.dur)) continue;
                    if (!Nv149LmLib.playable(name)) continue;
                    cands.add(lc);
                }
            }
        } catch (Throwable t) { Log.w(TAG, "local scan", t); }
        if (cands.isEmpty()) return null;
        // ALAC only after sniffing (.m4a can be AAC = lossy, never called Lossless)
        for (Nv152AqPure.LocalCand lc : cands) {
            if (!Nv152AqPure.maybeAlacExt(Nv152AqPure.ext(lc.name))) continue;
            lc.alacChecked = true;
            lc.alac = sniffAlac(lc, ms.get(lc));
        }
        if (tier >= Nv146AqPure.EXTREME) for (Nv152AqPure.LocalCand lc : cands) probeHeader(lc, ms.get(lc));   // 315 proven bits/rate
        int i = Nv152AqPure.localPick(cands, m.title, m.artists, m.dur, tier);
        if (i < 0) return null;
        Nv152AqPure.LocalCand lc = cands.get(i);
        Nv152AqPure.Dec d = new Nv152AqPure.Dec();
        d.src = Nv152AqPure.SRC_LOCAL;
        Long msId = ms.get(lc);
        d.uri = lc.id.startsWith("LOCAL_") && msId != null && msId >= 0
                ? ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, msId).toString() : lc.id;
        String e = Nv152AqPure.ext(lc.name);
        d.detail = (Nv152AqPure.maybeAlacExt(e) ? "ALAC" : e.toUpperCase(java.util.Locale.ROOT))
                + (lc.bits > 0 ? " " + lc.bits + "-bit" : "") + (lc.rate >= 48000 ? " " + Math.round(lc.rate / 1000f) + " kHz" : "")
                + " · " + t("aq152_src_local")
                + (Nv152AqPure.dsd(e) ? " · DSD · " + t("aq152_dsd") : "");
        return d;
    }

    static volatile List<Nv149LmLib.Song> scanList;
    static volatile long scanAt;

    /** 315: read FLAC/WAV header of an own file -> proven bits/sample-rate for Extreme/Impossible ranking. */
    static void probeHeader(Nv152AqPure.LocalCand lc, Long msId) {
        Nv149Ra ra = null;
        try {
            String e = Nv152AqPure.ext(lc.name);
            String u = lc.id.startsWith("LOCAL_") && msId != null ? Nv149LmPure.idMs(msId) : lc.id;
            ra = Nv149LmSrc.open(u);
            byte[] b = new byte[65536];   // 320 ALAC config bisa sesudah moov awal
            int n = ra.read(0, b, 0, b.length);
            if (n < 44) return;
            if (Nv152AqPure.dsd(e)) {
                lc.bits = 1; lc.rate = 2822400;
                if (n >= 92 && b[0] == 'D' && b[1] == 'S' && b[2] == 'D' && b[3] == ' ') {   // DSF rate asli @56
                    long r = (b[56] & 0xFFL) | ((b[57] & 0xFFL) << 8) | ((b[58] & 0xFFL) << 16) | ((b[59] & 0xFFL) << 24);
                    if (r >= 2822400) lc.rate = (int) Math.min(r, Integer.MAX_VALUE);
                }
                return;
            }
            long[] fi = Nv189APure.flacInfo(b, n);
            if (fi != null) { lc.rate = (int) fi[0]; lc.bits = (int) fi[1]; return; }
            long[] ai = Nv189APure.aiffInfo(b, n);   // 320
            if (ai != null) { lc.rate = (int) ai[0]; lc.bits = (int) ai[1]; return; }
            long[] al = Nv189APure.alacInfo(b, n);   // 320
            if (al != null) { lc.rate = (int) al[0]; lc.bits = (int) al[1]; return; }
            if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F') {   // WAV fmt chunk scan
                for (int i = 12; i + 24 <= n; i++) {
                    if (b[i] == 'f' && b[i + 1] == 'm' && b[i + 2] == 't' && b[i + 3] == ' ') {
                        lc.rate = (b[i + 12] & 0xFF) | ((b[i + 13] & 0xFF) << 8) | ((b[i + 14] & 0xFF) << 16) | ((b[i + 15] & 0xFF) << 24);
                        lc.bits = (b[i + 22] & 0xFF) | ((b[i + 23] & 0xFF) << 8);
                        return;
                    }
                }
            }
        } catch (Throwable ignored) {}
        finally { if (ra != null) try { ra.close(); } catch (Throwable ignored) {} }
    }

    static boolean sniffAlac(Nv152AqPure.LocalCand lc, Long msId) {
        Nv149Ra ra = null;
        try {
            String u = lc.id.startsWith("LOCAL_") && msId != null
                    ? Nv149LmPure.idMs(msId) : lc.id;
            ra = Nv149LmSrc.open(u);
            long len = ra.length();
            byte[] b = new byte[256 * 1024];
            int n = ra.read(0, b, 0, b.length);
            if (n > 0 && Nv152AqPure.alacBytes(b, n)) return true;
            if (len > b.length) {
                n = ra.read(Math.max(0, len - b.length), b, 0, b.length);
                return n > 0 && Nv152AqPure.alacBytes(b, n);
            }
            return false;
        } catch (Throwable t) { return false; }
        finally { if (ra != null) try { ra.close(); } catch (Throwable ignored) {} }
    }

    // ================================================================== HTTP (short timeouts, read-only GETs)
    static String get(String url) { return get(url, T_READ); }

    static String get(String url, int timeoutMs) { return get(url, timeoutMs, null); }

    static String get(String url, int timeoutMs, int[] codeOut) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(Math.min(T_CONNECT, timeoutMs));
            c.setReadTimeout(timeoutMs);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("Accept-Encoding", "gzip");   // 320 GD/IA JSON lebih kecil+cepat
            int rc = c.getResponseCode(); if (codeOut != null) codeOut[0] = rc;
            if (rc != 200) return null;
            InputStream in = c.getInputStream();
            if ("gzip".equalsIgnoreCase(c.getContentEncoding()))
                in = new java.util.zip.GZIPInputStream(in);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.size() > 3 * 1024 * 1024) return null; }
            in.close();
            return o.toString("UTF-8");
        } catch (Throwable t) { Log.d(TAG, "get " + t.getClass().getSimpleName()); return null; }
        finally { if (c != null) c.disconnect(); }
    }

    /** 329: every GD Studio API call goes through the token bucket (10/min) and the
     *  429/403/5xx cooldown. Returns null (provisional upstream) instead of hammering. */
    static String gdGet(String url, int timeoutMs, long deadline) {
        long now = System.currentTimeMillis();
        if (now < gdCooldownUntil) { gdBlockedAt = now; return null; }
        long wait;
        synchronized (GD_LOCK) {
            wait = Nv152AqPure.gdWaitMs(gdMilli, gdLastMs, now);
            if (wait == 0) { gdMilli = Nv152AqPure.gdMilliTokens(gdMilli, gdLastMs, now) - 1000; gdLastMs = now; }
        }
        if (wait > 0) {
            if (now + wait > deadline - 800) { gdBlockedAt = now; return null; }
            try { Thread.sleep(wait); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return null; }
            synchronized (GD_LOCK) {
                long n2 = System.currentTimeMillis();
                gdMilli = Math.max(0, Nv152AqPure.gdMilliTokens(gdMilli, gdLastMs, n2) - 1000); gdLastMs = n2;
            }
        }
        int[] code = {0};
        String body = get(url, timeoutMs, code);
        long cd = Nv152AqPure.gdCooldownMs(code[0]);
        if (cd > 0) { gdCooldownUntil = System.currentTimeMillis() + cd; gdBlockedAt = System.currentTimeMillis();
            Log.w(TAG, "329 GD http " + code[0] + " cooldown " + cd / 1000 + "s"); }
        return body;
    }

    /** Range GET of the first bytes: 206/200 + audio-like type. Returns {total bytes or -1} or null. Cached 6 h per URL.
     *  189-a SRC_GD returns {total, flacDurMs, bits, sampleRate} and only for real fLaC bytes. */
    static long[] validate(String url, int src) { return validate(url, src, 5000); }

    static long[] validate(String url, int src, int timeoutMs) {
        if (url == null) return null;
        Long ok = CHECKED.get(url);
        if (ok != null && System.currentTimeMillis() - ok < 6L * 3600 * 1000) {
            long[] info = CHECKED_INFO.get(url);
            return (src == Nv152AqPure.SRC_GD || src == Nv152AqPure.SRC_IA) && info != null ? info : new long[]{-1};
        }
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(Math.max(600, Math.min(5000, timeoutMs)));   // 319/320 dibatasi deadline chain
            c.setReadTimeout(Math.max(600, timeoutMs));
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Range", "bytes=0-4095");
            int code = c.getResponseCode();
            String ct = c.getContentType();
            if (code != 206 && code != 200) return null;
            if (ct != null) {
                String l = ct.toLowerCase(java.util.Locale.ROOT);
                if (l.startsWith("text/") || l.contains("html") || l.contains("json") || l.contains("xml")) return null;
            }
            byte[] b = new byte[src == Nv152AqPure.SRC_GD || src == Nv152AqPure.SRC_IA ? 4096 : 16];   // 317 header IA/addon
            InputStream in = c.getInputStream();
            int n = 0, r;
            while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
            in.close();
            if (n < 12) return null;
            if (src == Nv152AqPure.SRC_JS && !(b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p')) return null;        // MP4
            if (src == Nv152AqPure.SRC_IA && !((b[0] == 'f' && b[1] == 'L' && b[2] == 'a' && b[3] == 'C')
                    || (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F') || (b[0] == 'F' && b[1] == 'O' && b[2] == 'R' && b[3] == 'M')
                    || (b[0] == 'D' && b[1] == 'S' && b[2] == 'D' && b[3] == ' ') || (b[0] == 'F' && b[1] == 'R' && b[2] == 'M' && b[3] == '8')
                    || (n >= 8 && b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p' && Nv189APure.alacInfo(b, n) != null))) return null;   // 317 +DSF/DFF, 320 +ALAC terbukti
            long total = -1;
            String cr = c.getHeaderField("Content-Range");
            if (cr != null && cr.lastIndexOf('/') > 0) try { total = Long.parseLong(cr.substring(cr.lastIndexOf('/') + 1).trim()); } catch (NumberFormatException ignored) {}
            if (src == Nv152AqPure.SRC_GD) {
                long[] fi = Nv189APure.flacInfo(b, n);   // gold badge only on proven FLAC bytes
                if (fi == null) return null;
                long[] out = new long[]{total, fi[2] > 0 ? fi[2] * 1000L / fi[0] : -1, fi[1], fi[0]};   // 320 total=0 durasi tak diketahui
                CHECKED.put(url, System.currentTimeMillis());
                CHECKED_INFO.put(url, out);
                return out;
            }
            if (src == Nv152AqPure.SRC_IA) {
                long[] pi = probeBytes(b, n);
                long[] out = pi == null ? new long[]{total} : new long[]{total, pi[0], pi[1], pi[2]};
                CHECKED.put(url, System.currentTimeMillis());
                CHECKED_INFO.put(url, out);
                return out;
            }
            CHECKED.put(url, System.currentTimeMillis());
            return new long[]{total};
        } catch (Throwable t) { return null; }
        finally { if (c != null) c.disconnect(); }
    }

    /** 317: header FLAC/WAV/DSF/DFF -> {durMs, bits, rate} terbukti, atau null. DSD bits=1. */
    static long[] probeBytes(byte[] b, int n) {
        try {
            long[] fi = Nv189APure.flacInfo(b, n);
            if (fi != null) return new long[]{fi[2] > 0 ? fi[2] * 1000L / fi[0] : -1, fi[1], fi[0]};
            long[] ai = Nv189APure.aiffInfo(b, n);   // 320 AIFF bits/rate terbukti
            if (ai != null) return new long[]{-1, ai[1], ai[0]};
            long[] al = Nv189APure.alacInfo(b, n);   // 320 ALAC bits/rate terbukti
            if (al != null) return new long[]{-1, al[1], al[0]};
            if (n >= 44 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F') {
                for (int i = 12; i + 24 <= n; i++) {
                    if (b[i] == 'f' && b[i + 1] == 'm' && b[i + 2] == 't' && b[i + 3] == ' ') {
                        long rate = (b[i + 12] & 0xFFL) | ((b[i + 13] & 0xFFL) << 8) | ((b[i + 14] & 0xFFL) << 16) | ((b[i + 15] & 0xFFL) << 24);
                        int bits = (b[i + 22] & 0xFF) | ((b[i + 23] & 0xFF) << 8);
                        if (rate >= 8000 && bits >= 8) return new long[]{-1, bits, rate};
                    }
                }
            }
            if (n >= 92 && b[0] == 'D' && b[1] == 'S' && b[2] == 'D' && b[3] == ' ') {   // DSF fmt sample rate LE @56
                long rate = (b[56] & 0xFFL) | ((b[57] & 0xFFL) << 8) | ((b[58] & 0xFFL) << 16) | ((b[59] & 0xFFL) << 24);
                return new long[]{-1, 1, rate >= 2822400 ? rate : 2822400};
            }
            if (n >= 16 && b[0] == 'F' && b[1] == 'R' && b[2] == 'M' && b[3] == '8') return new long[]{-1, 1, 2822400};   // DFF
        } catch (Throwable ignored) {}
        return null;
    }

    static boolean online() {
        try {
            Context c = Nv146Aq.app();
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
            return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Throwable t) { return true; }
    }

    // ================================================================== persisted lookup cache (own prefs file)
    private static volatile SharedPreferences prefs;

    static SharedPreferences sp() {
        SharedPreferences p = prefs;
        if (p != null) return p;
        Context c = Nv146Aq.app();
        if (c == null) return null;
        // New file each matcher/source generation — stale negatives must not hide new sources:
        // nv152_aq (pre-r2), nv153_aq (pre-GD: its "no lossless/YT" entries hid GD FLAC entirely).
        for (String oldName : new String[]{"nv152_aq", "nv153_aq", "nv189_aq", "nv317_aq", "nv319_aq"}) {   // 320 generasi resolver baru
            try { SharedPreferences old = c.getSharedPreferences(oldName, Context.MODE_PRIVATE); if (!old.getAll().isEmpty()) old.edit().clear().apply(); }
            catch (Throwable ignored) {}
        }
        return prefs = c.getSharedPreferences("nv320_aq", Context.MODE_PRIVATE);
    }

    static String cacheKey(String id, int tier) { return (tier >= Nv146AqPure.IMPOSSIBLE ? "i:" : tier >= Nv146AqPure.EXTREME ? "x:" : tier >= Nv146AqPure.ULTRA ? "u:" : "h:") + id; }   // 315

    static Nv152AqPure.Dec cacheGet(String id, int tier, long now) {
        try {
            SharedPreferences p = sp();
            String v = p == null ? null : p.getString(cacheKey(id, tier), null);
            if (v == null) return null;
            String[] f = v.split("\t", -1);
            long at = Long.parseLong(f[0]);
            int src = Integer.parseInt(f[1]);
            String det = f.length > 3 ? f[3] : null;
            if (!Nv152AqPure.freshTier(at, src, det, tier, now)) return null;   // 320 tak-terbukti Extreme/Impossible hanya 45 menit
            Nv152AqPure.Dec d = new Nv152AqPure.Dec();
            d.src = src; d.uri = f.length > 2 && f[2].length() > 0 ? f[2] : null; d.detail = f.length > 3 ? f[3] : null;
            if (src != Nv152AqPure.SRC_YT && d.uri == null) return null;
            return d;
        } catch (Throwable t) { return null; }
    }

    /** 320: cache antar tier — hasil terbukti Extreme (24/48+) dari Ultra dipakai Extreme dan
     *  sebaliknya; entri sendiri yang tak-terbukti kalah dari entri tier lain yang terbukti. */
    static Nv152AqPure.Dec cacheGetShared(String id, int tier, long now) {
        Nv152AqPure.Dec own = cacheGet(id, tier, now);
        if (tier < Nv146AqPure.EXTREME) return own;
        if (own != null && Nv146AqPure.tierProven(tier, own.detail)) return own;
        for (int t : new int[]{Nv146AqPure.IMPOSSIBLE, Nv146AqPure.EXTREME, Nv146AqPure.ULTRA}) {
            if (t == tier) continue;
            Nv152AqPure.Dec o = cacheGet(id, t, now);
            if (o != null && o.src != Nv152AqPure.SRC_YT && Nv146AqPure.tierProven(tier, o.detail)) return o;
        }
        return own;
    }

    /** 320: simpan + bagikan hasil terbukti ke tier lossless lain (Ultra terbukti 24/48 -> Extreme). */
    static void cachePutShared(String id, int tier, Nv152AqPure.Dec d, long now) {
        cachePut(id, tier, d, now);
        if (d == null || !Nv152AqPure.lossless(d.src)) return;
        if (Nv146AqPure.tierProven(Nv146AqPure.EXTREME, d.detail)) {
            if (tier != Nv146AqPure.EXTREME) cachePut(id, Nv146AqPure.EXTREME, d, now);
            if (tier != Nv146AqPure.ULTRA) cachePut(id, Nv146AqPure.ULTRA, d, now);
        }
        if (Nv146AqPure.tierProven(Nv146AqPure.IMPOSSIBLE, d.detail) && tier != Nv146AqPure.IMPOSSIBLE)
            cachePut(id, Nv146AqPure.IMPOSSIBLE, d, now);
    }

    static void cachePut(String id, int tier, Nv152AqPure.Dec d, long now) {
        try {
            SharedPreferences p = sp();
            if (p == null) return;
            String v = now + "\t" + (d == null ? Nv152AqPure.SRC_YT : d.src) + "\t" + (d == null || d.uri == null ? "" : d.uri)
                    + "\t" + (d == null || d.detail == null ? "" : d.detail.replace('\t', ' '));
            SharedPreferences.Editor e = p.edit().putString(cacheKey(id, tier), v);
            Map<String, ?> all = p.getAll();
            if (all.size() > 800) {                                  // trim: drop the oldest ~200
                List<Map.Entry<String, ?>> l = new ArrayList<Map.Entry<String, ?>>(all.entrySet());
                Collections.sort(l, new java.util.Comparator<Map.Entry<String, ?>>() {
                    public int compare(Map.Entry<String, ?> a, Map.Entry<String, ?> b) { return Long.compare(at(a.getValue()), at(b.getValue())); }
                });
                for (int i = 0; i < 200 && i < l.size(); i++) e.remove(l.get(i).getKey());
            }
            e.apply();
        } catch (Throwable t) { Log.w(TAG, "cache", t); }
    }

    /** 189-a: drop a persisted entry entirely (expired GD signed URL -> re-resolve next play). */
    static void cacheClear(String id, int tier) {
        try {
            SharedPreferences p = sp();
            if (p != null) p.edit().remove(cacheKey(id, tier)).apply();
        } catch (Throwable ignored) {}
    }

    static long at(Object v) { try { return Long.parseLong(String.valueOf(v).split("\t", 2)[0]); } catch (Throwable t) { return 0; } }

    /** Persisted negative so a failing alternative is not retried for 2 days.
     *  189-a: a GD failure is usually an expired signed URL, so only clear the entry —
     *  the next play re-resolves instead of being stuck on High/YouTube for 2 days. */
    static void cacheFail(String id, int src) {
        long now = System.currentTimeMillis();
        if (src == Nv152AqPure.SRC_GD) { cacheClear(id, Nv146AqPure.ULTRA); cacheClear(id, Nv146AqPure.EXTREME); cacheClear(id, Nv146AqPure.IMPOSSIBLE); return; }
        Nv152AqPure.Dec f = new Nv152AqPure.Dec();
        f.src = Nv152AqPure.SRC_YT; f.detail = Nv152AqPure.W_STREAM;
        cachePut(id, Nv146AqPure.ULTRA, f, now);
        cachePut(id, Nv146AqPure.HIGH, f, now);
    }

    // ================================================================== player side (main thread): metadata, prefetch, failures
    static volatile WeakReference<ExoPlayerImpl> REG = new WeakReference<ExoPlayerImpl>(null);
    static volatile long regTry;

    static void ensureListener() {
        ExoPlayerImpl p = REG.get();
        // r9-pl: re-register when the player instance changed (service/player recreated) — the old
        // check kept the listener on the dead player forever, so curId went stale/null.
        if (p != null && p == Nv119Menu.player()) return;
        long now = System.currentTimeMillis();
        if (now - regTry < 2000) return;
        regTry = now;
        MAIN.post(new Runnable() { public void run() { register(); } });
    }

    static void register() {
        try {
            ExoPlayerImpl p = Nv119Menu.player();
            if (p == null || REG.get() == p) return;
            p.addListener(LISTENER);
            REG = new WeakReference<ExoPlayerImpl>(p);
            scan(p);
        } catch (Throwable t) { Log.w(TAG, "register", t); }
    }

    static final androidx.media3.common.Player$Listener LISTENER = new androidx.media3.common.Player$Listener() {
        @Override public void onMediaItemTransition(int reason, MediaItem item) {
            // 258: new song = fresh watchdog budget
            try {
                String nid = item == null ? null : item.mediaId;
                if (nid != null && !nid.equals(wdId)) { wdId = nid; wdTries = 0; wdPos = -1; }
            } catch (Throwable ignored) {}
            try { ExoPlayerImpl p = REG.get(); if (p != null) scan(p); } catch (Throwable ignored) {}
        }

        @Override public void onTimelineChanged(androidx.media3.common.Timeline tl, int reason) {
            try { ExoPlayerImpl p = REG.get(); if (p != null) scan(p); } catch (Throwable ignored) {}
        }

        @Override public void onPlayerError(PlaybackException e) {
            try {
                String id = curId;
                Nv152AqPure.Dec d = id == null ? null : DEC.get(id);
                if (d != null && d.src != Nv152AqPure.SRC_YT && !d.failed) {
                    d.failed = true;
                    final String fid = id;
                    final int fsrc = d.src;
                    EXEC.execute(new Runnable() { public void run() { cacheFail(fid, fsrc); } });
                    Log.w(TAG, "alt source failed for " + id + " (" + d.detail + ") -> YouTube");
                    refreshCurrent();
                }
                // 258: Medium/YouTube errors had no recovery here at all, and
                // when MusicService's PlaybackRecovery exhausted its retries
                // the song simply stayed stopped mid-track (Nova: berhenti
                // sendiri 0:21). Arm the watchdog for IO/network errors; it
                // only acts if the player is still IDLE (error-stop) after
                // the built-in recovery had its chance — a user pause
                // (READY) or ongoing recovery (BUFFERING) is never touched.
                if (id != null && e != null && Nv258SerakPure.resumableError(e.errorCode))
                    armWatchdog(id);
                // 258 (Nova 19:52/19:53): AUDIO_OUTPUT with 32-bit float or
                // 24-bit float-container active = float AudioTrack path not
                // responding on this phone. Latch the honest PCM16+dither
                // fallback and resume automatically at the same position
                // instead of leaving "tap play to try again" (which would
                // just fail the same way). Once per session; explicit
                // precision re-pick retries float.
                if (e != null && Nv258SerakPure.audioOutputError(e.errorCode)
                        && Nv242Audio.markFloatBroken()) {
                    Log.w(TAG, "258 float output failed (code " + e.errorCode
                            + ") -> PCM16+dither fallback, auto-resume");
                    MAIN.post(new Runnable() { public void run() {
                        try {
                            Nv242Audio.applyNow();
                            ExoPlayerImpl p = Nv119Menu.player();
                            if (p != null) p.setPlayWhenReady(true);
                        } catch (Throwable t) { Log.w(TAG, "258 float fallback resume", t); }
                    } });
                }
            } catch (Throwable ignored) {}
        }
    };

    // 258 stream watchdog (see Nv258SerakPure): bounded auto-resume from the
    // same position after an IO/network error-stop, quality unchanged (same
    // media item/format; prepare() reopens the stream, resolver cache/TTL
    // rules apply as usual).
    static String wdId;
    static int wdTries;
    static long wdPos = -1;

    static void armWatchdog(final String id) {
        if (!id.equals(wdId)) { wdId = id; wdTries = 0; wdPos = -1; }
        final int tries = wdTries;
        MAIN.postDelayed(new Runnable() { public void run() {
            try {
                ExoPlayerImpl p = Nv119Menu.player();
                if (p == null || !id.equals(wdId)) return;
                MediaItem ci = p.getCurrentMediaItem();
                boolean same = ci != null && id.equals(ci.mediaId);
                long pos = Math.max(0, p.getCurrentPosition());
                long dur = p.getDuration();
                // progress since the last check = recovery worked; reset
                if (wdPos >= 0 && pos > wdPos + 3000 && p.getPlaybackState() != Nv258SerakPure.ST_IDLE) {
                    wdTries = 0; wdPos = -1; return;
                }
                if (!Nv258SerakPure.shouldResume(p.getPlaybackState(), same, pos, dur, wdTries)) {
                    // still buffering/recovering: check once more, then stop
                    if (same && p.getPlaybackState() == Nv258SerakPure.ST_BUFFERING && wdTries < Nv258SerakPure.WD_MAX_TRIES) {
                        wdPos = pos;
                        armWatchdog(id);
                    }
                    return;
                }
                wdTries++;
                wdPos = pos;
                Log.w(TAG, "258 watchdog resume " + id + " at " + pos + "ms try " + wdTries);
                p.seekTo(pos);
                p.prepare();
                p.setPlayWhenReady(true);
                armWatchdog(id);   // verify it actually got going
            } catch (Throwable t) { Log.w(TAG, "258 watchdog", t); }
        } }, Nv258SerakPure.watchdogDelayMs(tries));
    }

    /** Main thread: metadata of current + next 2 items, current-source state, prefetch of the next songs. */
    static void scan(ExoPlayerImpl p) {
        int n = p.getMediaItemCount();
        int cur = p.getCurrentMediaItemIndex();
        MediaItem ci = p.getCurrentMediaItem();
        curId = ci == null ? null : ci.mediaId;
        int la = 2; try { la = Nv157Mode.lookahead(); } catch (Throwable ignored) {}   // r6-set: Efisien 0 / Netral 2 / Turbo 3
        java.util.Set<String> keep = new java.util.HashSet<String>();
        for (int i = Math.max(0, cur); i < n && i <= cur + Math.max(la, 1); i++) {
            MediaItem it = p.getMediaItemAt(i);
            if (it == null || it.mediaId == null) continue;
            keep.add(it.mediaId);
            Meta m = metaOf(it);
            if (m != null) META.put(it.mediaId, m);
            if (i > cur && i <= cur + la && m != null) prefetch(it.mediaId, m);   // r6-set
        }
        cancelStalePrefetch(keep);   // 320
        refreshCurrent();
    }

    static void prefetch(final String id, final Meta m) {
        if (id.startsWith("LOCAL_") || id.startsWith("nvl:") || m.dur <= 0) return;
        final int tier = Nv146Aq.currentTier();
        if (tier == Nv146AqPure.MEDIUM) return;
        if (cacheGet(id, tier, System.currentTimeMillis()) != null) return;
        if (!online()) return;
        lookup(id, m, tier, false);   // 320 prefetch prioritas rendah
    }

    static Meta metaOf(MediaItem it) {
        try {
            Object tag = it.localConfiguration != null ? it.localConfiguration.tag : null;
            if (!(tag instanceof MediaMetadata)) return null;
            MediaMetadata md = (MediaMetadata) tag;
            Meta m = new Meta();
            m.title = md.title;
            m.dur = md.duration;
            if (md.artists != null) for (Object o : md.artists) {
                if (o instanceof MediaMetadata.Artist && ((MediaMetadata.Artist) o).name != null) m.artists.add(((MediaMetadata.Artist) o).name);
            }
            return m;
        } catch (Throwable t) { return null; }
    }

    /** Loader thread: metadata from the listener map, else read it on the main thread (≤ 600 ms). */
    static Meta meta(final String id) {
        Meta m = META.get(id);
        if (m != null) return m;
        if (Looper.myLooper() == Looper.getMainLooper()) { ExoPlayerImpl p = Nv119Menu.player(); if (p != null) fill(p, id); return META.get(id); }
        final CountDownLatch l = new CountDownLatch(1);
        MAIN.post(new Runnable() { public void run() { try { ExoPlayerImpl p = Nv119Menu.player(); if (p != null) fill(p, id); } catch (Throwable ignored) {} l.countDown(); } });
        try { l.await(600, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}
        return META.get(id);
    }

    static void fill(ExoPlayerImpl p, String id) {
        int n = p.getMediaItemCount();
        for (int i = 0; i < n; i++) {
            MediaItem it = p.getMediaItemAt(i);
            if (it != null && id.equals(it.mediaId)) { Meta m = metaOf(it); if (m != null) META.put(id, m); return; }
        }
    }

    // ================================================================== current source (badge / Kualitas audio)
    public static final int B_NONE = -1, B_YT = 0, B_JS = 1, B_LOSSLESS = 2, B_LOCALFILE = 3;

    /** Updates bit-exact state (Audio 3D + Nv148Bp bypass) for the current item. Any thread. */
    static void refreshCurrent() {
        boolean be = false;
        try {
            String id = curId;
            Nv152AqPure.Dec d = id == null ? null : DEC.get(id);
            be = d != null && !d.failed && Nv152AqPure.lossless(d.src) && (d.detail == null || !d.detail.contains("DSD"));
        } catch (Throwable ignored) {}
        if (be != bitExact) {
            bitExact = be;
            try { Nv152A3d.setBitExact(be); } catch (Throwable ignored) {}
            MAIN.post(new Runnable() { public void run() { try { Nv119Menu.applyParams(); } catch (Throwable ignored) {} } });
            Log.i(TAG, "bit-exact " + be);
        }
        changed();
    }

    /** True while the current song plays a lossless source untouched (Nv148Bp.bypass, Audio 3D). Cheap. */
    public static boolean bitExactNow() { return bitExact; }

    /** Current song's real source: B_NONE / B_YT / B_JS / B_LOSSLESS / B_LOCALFILE. */
    public static int badgeKind() {
        String id = curId;
        if (id == null) return B_NONE;
        if (id.startsWith("LOCAL_") || id.startsWith("nvl:")) return B_LOCALFILE;
        Nv152AqPure.Dec d = DEC.get(id);
        if (d == null || d.failed) return B_YT;
        if (Nv152AqPure.lossless(d.src)) return B_LOSSLESS;
        return d.src == Nv152AqPure.SRC_JS ? B_JS : B_YT;
    }

    /** Short badge text: "Lossless" (gold, only sources 1/2) / "JioSaavn 320" / "YouTube" / "" (local file or nothing). */
    public static String badge() {
        switch (badgeKind()) {
            case B_LOSSLESS: return "Lossless";
            case B_JS: return "JioSaavn 320";
            case B_YT: return "YouTube";
            default: return "";
        }
    }

    /** Badge colour: gold for Lossless, ice blue for JioSaavn, muted for YouTube. */
    public static int badgeColor() {
        int k = badgeKind();
        return k == B_LOSSLESS ? 0xFFF5C451 : k == B_JS ? 0xFF7FE3FF : 0xFF9DC2E8;
    }

    /** Detail line for Kualitas audio: "Lossless · FLAC · Internet Archive · bit-exact …" etc. */
    public static String detail() {
        String id = curId;
        if (id == null) return t("aq152_none");
        int k = badgeKind();
        Nv152AqPure.Dec d = DEC.get(id);
        if (k == B_LOCALFILE) {
            // 319: file lokal lossless jangan tampil polos/High — sebut format aslinya
            try {
                for (Nv149LmLib.Song sg : Nv149LmLib.SONGS) if (id.equals(sg.id)) {
                    String e = Nv152AqPure.ext(sg.name);
                    if (Nv152AqPure.losslessExt(e)) return "Lossless \u00b7 " + e.toUpperCase(java.util.Locale.ROOT) + " \u00b7 " + t("aq152_src_local");
                    break;
                }
            } catch (Throwable ignored) {}
            return t("aq152_src_local");
        }
        if (lookingUp && (d == null)) return t("aq152_checking");
        if (k == B_LOSSLESS) {
            boolean dsd = d.detail != null && d.detail.contains("DSD");
            String head = "Lossless";
            if (d.tier >= Nv146AqPure.EXTREME)
                head = (Nv146AqPure.tierProven(d.tier, d.detail) ? Nv146Aq.name(d.tier) + " · " : "") + "Lossless"
                        + (Nv146AqPure.tierProven(d.tier, d.detail) ? "" : " · " + Nv146Aq.name(d.tier) + " fallback");
            return head + " · " + d.detail + (dsd ? "" : " · " + t("aq152_bitexact"));
        }
        if (k == B_JS) return "JioSaavn 320 · " + (d.detail == null ? "AAC" : d.detail)
                + (d.tier != Nv146Aq.currentTier() ? " · " + t(Nv152AqPure.W_NEXT) : "")
                + gdLimitNote();
        int cur = Nv146Aq.currentTier();
        if (d == null) return cur == Nv146AqPure.MEDIUM ? "YouTube · " + t(Nv146Aq.onCell(null) ? Nv152AqPure.W_MED_CELL : Nv152AqPure.W_MED_WIFI) : "YouTube";
        if (d.failed) return "YouTube · " + t("aq152_yt_why_fail");
        return "YouTube" + whyText(Nv152AqPure.ytWhy(cur, Nv146Aq.onCell(null), d.tier, d.detail)) + gdLimitNote();
    }

    static String gdLimitNote() {
        return gdBlockedAt > 0 && System.currentTimeMillis() - gdBlockedAt < 10L * 60 * 1000
                ? " · " + t("aq329_gd_limit") : "";
    }

    static String whyText(String[] keys) {
        StringBuilder b = new StringBuilder();
        for (String k : keys) if (k != null && (k.startsWith("aq152_") || k.startsWith("aq153_"))) b.append(" · ").append(t(k));
        return b.toString();
    }

    public static void addListener(Runnable r) { if (r != null && !LISTENERS.contains(r)) LISTENERS.add(r); }
    public static void removeListener(Runnable r) { LISTENERS.remove(r); }

    static void changed() {
        MAIN.post(new Runnable() { public void run() {
            for (Runnable r : LISTENERS) try { r.run(); } catch (Throwable ignored) {}
            try { Nv146Aq.changed(); } catch (Throwable ignored) {}
        } });
    }

    static boolean eq(String a, String b) { return a == null ? b == null : a.equals(b); }
}
