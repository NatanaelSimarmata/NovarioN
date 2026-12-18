package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayerImpl;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.playback.MusicService;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.12 vc49 task 13 (worker mix): Smart AutoMix (Pengaturan › Suara, row right after the Crossfade rows;
 * 265 Nova 2026-12-16: DEFAULT ON at Seimbang level when mix149_on was never set; a stored choice always wins).
 * Reuses Metrolist's own crossfade engine (MusicService.scheduleCrossfade -> PlayerMessage -> second ExoPlayer ->
 * performCrossfadeSwap$6 volume ramp, 20 steps). Smali hooks (patch149_mix.py) only steer it:
 *   onPrefs  (onCreate$62, after the 3 crossfade prefs are copied) : snapshot of the user's Crossfade settings
 *   pre      (start of scheduleCrossfade)                          : AutoMix on -> crossfade on + plan; off -> user values back
 *   pos      (scheduleCrossfade, message position)                 : planned transition start (outro / after last vocal, bar grid)
 *   entry    (Lambda23 handleMessage, incoming seekTo)             : incoming start = its first downbeat at the intro
 *   rampMs   (performCrossfadeSwap$6, ramp length)                 : overlap = 8/16 beats (3–12 s)
 *   gOut/gIn (performCrossfadeSwap$6, per step)                    : curve by character; step 0 = beat-phase correction
 * With AutoMix OFF every hook returns the original value -> Crossfade behaves exactly as in 1.11.
 * Bit-perfect active -> AutoMix gives plain gapless (no crossfade). Analysis missing -> plain crossfade (user length or 6 s).
 * Analysis: Nv149MixTap (PCM tap in Nv119Fx) -> Nv149MixPure.analyse -> cache filesDir/nv149mix/<md5(mediaId)> (~2 KB).
 */
public final class Nv149Mix {
    private Nv149Mix() {}

    static final String TAG = "Nv149Mix";
    static final String K_ON = "mix149_on";
    static final long FB_MS = 6000;

    static {
        Nv105T.p("mix149_t", "Smart AutoMix", "Smart AutoMix", "Smart AutoMix", "Smart AutoMix", "Smart AutoMix", "Smart AutoMix");
        Nv105T.p("mix149_d", "DJ-style transitions: tempo, beats and vocals are analysed, the next song starts in the outro without cutting vocals",
                "Transisi ala DJ: tempo, ketukan dan vokal dianalisis, lagu berikutnya masuk di outro tanpa memotong vokal",
                "Transitions façon DJ : tempo, temps et voix analysés, le titre suivant entre dans l'outro sans couper la voix",
                "DJ-stílusú átmenetek: tempó, ütemek és ének elemezve, a következő dal a kifutásnál indul, az ének vágása nélkül",
                "DJ風のつなぎ：テンポ・拍・ボーカルを解析し、ボーカルを切らずにアウトロで次の曲へ",
                "DJ 風格轉場：分析速度、節拍與人聲，下一首在尾奏進入，不切斷人聲");
        Nv105T.p("mix149_on", "On · songs are analysed while they play (first play: basic mix)",
                "Aktif · lagu dianalisis saat diputar (putaran pertama: mix dasar)",
                "Activé · titres analysés pendant la lecture (1re écoute : mix simple)",
                "Be · a dalok lejátszás közben elemződnek (első lejátszás: alap mix)",
                "オン · 再生中に解析（初回は基本ミックス）", "開啟 · 播放時分析歌曲（首次播放：基本混音）");
        Nv105T.p("mix149_bp", "Bit-perfect is active: songs play gapless without mixing",
                "Bit-perfect aktif: lagu diputar tanpa jeda, tanpa mix",
                "Bit-perfect actif : lecture sans blanc, sans mixage", "Bit-perfect aktív: szünetmentes lejátszás keverés nélkül",
                "ビットパーフェクト有効：ミックスせずギャップレス再生", "Bit-perfect 已啟用：無縫播放、不混音");
        Nv105T.p("mix149_xf_off", "Off while Smart AutoMix is on", "Nonaktif selama Smart AutoMix aktif",
                "Désactivé tant que Smart AutoMix est activé", "Kikapcsolva, amíg a Smart AutoMix be van kapcsolva",
                "Smart AutoMix がオンの間は無効", "Smart AutoMix 開啟時停用");
    }

    static String t(String k) { return Nv105T.t(k); }

    // =================================================================== state
    static volatile Boolean onCache;
    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);

    static SharedPreferences sp() { try { return NvCtx.prefs(); } catch (Throwable t) { return null; } }

    public static boolean on() {
        Boolean b = onCache;
        if (b == null) {
            SharedPreferences p = sp();
            b = p == null || p.getBoolean(K_ON, true);   // 265: default ON (unset only)
            onCache = b;
            Nv149MixTap.on = b;
        }
        return b;
    }

    static boolean bp() { try { return Nv148Bp.bypass(); } catch (Throwable t) { return false; } }
    static boolean active() { return on() && !bp(); }

    static MusicService svc() { try { return Nv119Menu.service(); } catch (Throwable t) { return null; } }

    static void set(boolean v) {
        try { SharedPreferences p = sp(); if (p != null) p.edit().putBoolean(K_ON, v).apply(); } catch (Throwable ignored) {}
        onCache = v;
        Nv149MixTap.on = v;
        bump();
        final MusicService s = svc();
        if (s != null) NvUtil.MAIN.post(new Runnable() { public void run() {
            try { cur = null; cutId = null; clearArmed(); armTryAt = 0; s.scheduleCrossfade(); } catch (Throwable t) { Log.w(TAG, "set", t); }   // pre() applies / restores
        }});
        if (v) ensureTick();
        Log.i(TAG, "Smart AutoMix " + (v ? "on" : "off"));
    }

    static void bump() { try { NvUtil.MAIN.post(new Runnable() { public void run() { VER.setFloatValue(VER.getFloatValue() + 1f); } }); } catch (Throwable ignored) {} }

    // user's own Crossfade values (snapshot taken right after Metrolist copies them from DataStore)
    static volatile boolean snap, overridden, uOn, uGap;
    static volatile float uDur;

    static volatile Nv149MixPure.Plan cur;           // plan for the current song -> next
    static volatile Nv149MixPure.Plan lock;          // transition in progress (from entry() to the last ramp step)
    static volatile long lockAt;
    static volatile Nv149MixPure.Result lockA, lockB;
    static volatile String cutId; static volatile long cutMs;   // online outro cut (first play)
    // 1.32 re-arm state (Nova tes 1.31: AutoMix hanya aktif sekali). Metrolist's
    // scheduleCrossfade cancels the previous PlayerMessage first and then bails out
    // without scheduling when the planned start is not in the future, when the songs
    // are gapless-album, etc.; and after a crossfade swap nothing in Metrolist calls
    // scheduleCrossfade for the new song (its listeners are attached after it is
    // already prepared/playing). So arming must be explicit and verified per song:
    // armedFrom/armedNext/armedStart = the transition pos() actually handed to
    // scheduleCrossfade; tick()/entry()/gIn() re-arm whenever the current song has
    // no armed transition. armTry* throttles retries when scheduling legitimately
    // bails (gapless album / no next song), so we do not reschedule every second.
    static volatile String armedFrom, armedNext;
    static volatile long armedStart;
    static volatile String armTryFrom, armTryNext;
    static volatile long armTryAt;

    static void clearArmed() { armedFrom = null; armedNext = null; armedStart = 0; }

    /** Main thread: schedule the transition for the current song if none is armed for it. */
    static void rearm(final MusicService s, boolean force) {
        try {
            if (s == null || s.player == null || !active() || s.isCrossfading) return;
            String id = idOf(s.player);
            if (id == null) return;
            int ni;
            try { ni = s.player.getRepeatMode() == 1 ? s.player.getCurrentMediaItemIndex() : s.player.getNextMediaItemIndex(); }
            catch (Throwable t) { ni = -1; }
            String nid = idAt(s.player, ni);
            if (id.equals(armedFrom) && Nv149MixPure.Plan.eq(nid, armedNext)) return;   // already armed
            long now = SystemClock.uptimeMillis();
            if (!force && id.equals(armTryFrom) && Nv149MixPure.Plan.eq(nid, armTryNext)
                    && now - armTryAt < 5000) return;                                     // bailed recently: retry in 5 s
            armTryFrom = id; armTryNext = nid; armTryAt = now;
            Log.i(TAG, "re-arm transition " + id + " -> " + nid);
            s.scheduleCrossfade();   // pre() plans, pos() records armed* when it hands over a future start
        } catch (Throwable t) { Log.w(TAG, "rearm", t); }
    }

    /** Delayed re-arm after a transition (entry/ramp end), when Metrolist itself never reschedules. */
    static void rearmDelayed(long delayMs) {
        try {
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                MusicService s = svc();
                if (s != null) rearm(s, true);
            } }, Math.max(300, delayMs));
        } catch (Throwable ignored) {}
    }

    /** Level changed in Audio Lanjutan: replan + re-arm so it applies to this song too. */
    static void levelChanged() {
        final MusicService s = svc();
        if (s == null) return;
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try { cur = null; clearArmed(); armTryAt = 0; rearm(s, true); }
            catch (Throwable t) { Log.w(TAG, "levelChanged", t); }
        }});
    }

    // =================================================================== smali hooks (all wrapped: never throw into MusicService)
    /** onCreate$62 after crossfadeEnabled / crossfadeDuration / crossfadeGapless were set from the prefs. */
    public static void onPrefs(MusicService s) {
        try {
            uOn = s.crossfadeEnabled; uDur = s.crossfadeDuration; uGap = s.crossfadeGapless; snap = true;
            overridden = false;
            apply(s);
        } catch (Throwable t) { Log.w(TAG, "onPrefs", t); }
    }

    static void apply(MusicService s) {
        if (bp()) {   // 1.23 r20: bit-perfect = no crossfade/AutoMix at all (also plain crossfade, AutoMix off)
            if (!snap) { uOn = s.crossfadeEnabled; uDur = s.crossfadeDuration; uGap = s.crossfadeGapless; snap = true; }
            overridden = true; s.crossfadeEnabled = false; cur = null; clearArmed(); return;
        }
        if (on()) {
            if (!snap) { uOn = s.crossfadeEnabled; uDur = s.crossfadeDuration; uGap = s.crossfadeGapless; snap = true; }
            overridden = true;
            if (bp()) { s.crossfadeEnabled = false; cur = null; clearArmed(); return; }   // bit-perfect: plain gapless
            s.crossfadeEnabled = true;
            s.crossfadeGapless = true;   // consecutive tracks of one album stay gapless (live / classical albums)
        } else if (overridden && snap) {
            s.crossfadeEnabled = uOn; s.crossfadeDuration = uDur; s.crossfadeGapless = uGap;
            overridden = false; cur = null; clearArmed();
        }
    }

    /** 1.23 r20: bit-perfect engaged/cleared mid-song -> re-run scheduling so a queued crossfade is dropped/restored. */
    static void reschedule() {
        final MusicService s = svc();
        if (s != null) NvUtil.MAIN.post(new Runnable() { public void run() {
            try { s.scheduleCrossfade(); } catch (Throwable t) { Log.w(TAG, "reschedule", t); }
        }});
    }

    /** First instruction of MusicService.scheduleCrossfade(). */
    public static void pre(MusicService s) {
        try {
            if (on()) ensureTick();
            apply(s);
            if (!active()) return;
            Nv149MixPure.Plan p = planNow(s);
            // 1.32: never keep a stale plan from the previous song. planNow returns
            // null while the new player's duration is unknown; the old code kept cur,
            // so pos() handed scheduleCrossfade the previous song's start position,
            // which is usually already past -> it cancelled the message and scheduled
            // nothing ("only active once"). With cur=null pos() falls back to the
            // plain crossfade position and tick()/rearm() retries with a real plan.
            cur = p;
            s.crossfadeDuration = p != null ? p.overlapMs : fallbackMs();
        } catch (Throwable t) { Log.w(TAG, "pre", t); }
    }

    /** scheduleCrossfade: v = duration - crossfadeDuration (message position). */
    public static long pos(MusicService s, long v) {
        try {
            if (Nv149Ab.holdsCrossfade(s)) { clearArmed(); return Long.MIN_VALUE / 4; }   // A-B loop: no transition
            if (!active()) return v;
            long nowPos = s.player == null ? 0 : s.player.getCurrentPosition();
            long dur = s.player == null ? 0 : s.player.getDuration();
            Nv149MixPure.Plan p = cur;
            String id = idOf(s.player);
            boolean mine = p != null && (p.fromId == null || p.fromId.equals(id));
            long start = mine ? p.startMs : v;
            // 1.32: scheduleCrossfade bails out (after cancelling the previous
            // message) when start <= current position. A musical exit discovered
            // late is therefore clamped just into the future so the transition
            // still happens now, instead of never / at the very end of the song.
            if (start <= nowPos) {
                if (dur > 0 && dur - nowPos < 2000) return v;   // song basically over: let it end
                start = nowPos + 400;
            }
            armedFrom = id;
            armedNext = mine ? p.nextId : null;
            armedStart = start;
            return start;
        } catch (Throwable t) { Log.w(TAG, "pos", t); }
        return v;
    }

    static volatile WeakReference<ExoPlayerImpl> anchorPlayer = new WeakReference<ExoPlayerImpl>(null);
    static volatile String anchorId;
    static volatile long anchorMs, anchorAt;

    /** Lambda23.handleMessage: start position (ms) of the incoming song in the new player (original: 0). */
    public static long entry(MusicService s, int idx) {
        try {
            if (!active()) return 0;
            String nid = idAt(s.player, idx);
            Nv149MixPure.Plan p = cur;
            if (p == null || !Nv149MixPure.Plan.eq(p.nextId, nid)) p = planNow(s);
            if (p == null) {   // plain transition still consumes the armed state
                cur = null; clearArmed(); armTryAt = 0;
                rearmDelayed(fallbackMs() + 1500);
                return 0;
            }
            long e = Math.max(0, p.entryMs);
            lock = p; lockAt = SystemClock.uptimeMillis();
            lockA = best(idOf(s.player)); lockB = best(nid);
            anchorPlayer = new WeakReference<ExoPlayerImpl>(s.secondaryPlayer);
            anchorId = nid; anchorMs = e; anchorAt = System.currentTimeMillis();
            // 1.32: this transition is consumed. Clear cur/armed so the incoming
            // song starts unarmed, then explicitly re-arm its transition after the
            // ramp (Metrolist does not reschedule after a swap; tick() is the backup).
            cur = null; clearArmed(); armTryAt = 0;
            rearmDelayed(p.overlapMs + 1500);
            Log.i(TAG, "transition " + p + " -> " + nid);
            return e;
        } catch (Throwable t) { Log.w(TAG, "entry", t); return 0; }
    }

    static Nv149MixPure.Plan lockNow() {
        Nv149MixPure.Plan l = lock;
        if (l == null) return null;
        if (SystemClock.uptimeMillis() - lockAt > 30000) { lock = null; return null; }
        return l;
    }

    /** performCrossfadeSwap$6: ramp length in ms (before the speed division). */
    public static float rampMs(MusicService s, float f) {
        try { Nv149MixPure.Plan l = lockNow(); if (l != null && active()) return (float) l.overlapMs; } catch (Throwable ignored) {}
        return f;
    }

    /** Outgoing gain for ramp step i of n (original: (1 - i/n)^2). */
    public static float gOut(int i, int n) {
        try { Nv149MixPure.Plan l = lockNow(); if (l != null && active()) return Nv149MixPure.gains(i, n, l.curve)[0]; } catch (Throwable ignored) {}
        return Nv149MixPure.gains(i, n, Nv149MixPure.C_ORIG)[0];
    }

    /** Incoming gain (original: 1 - (1 - i/n)^2). Step 0 (incoming silent) = beat-phase correction; last step ends the lock. */
    public static float gIn(int i, int n) {
        try {
            Nv149MixPure.Plan l = lockNow();
            if (l != null && active()) {
                if (i == 0) align();
                float g = Nv149MixPure.gains(i, n, l.curve)[1];
                if (i >= n) { lock = null; rearmDelayed(700); }   // 1.32: arm the next transition
                return g;
            }
        } catch (Throwable ignored) {}
        return Nv149MixPure.gains(i, n, Nv149MixPure.C_ORIG)[1];
    }

    static void align() {
        try { if (!Nv242Audio.alignOn()) return; } catch (Throwable ignored) {}   // 1.20 task 242: smart alignment off = no beat correction
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {   // players live on the main looper
            NvUtil.MAIN.post(new Runnable() { public void run() { try { align(); } catch (Throwable ignored) {} } });
            return;
        }
        MusicService s = svc();
        if (s == null || s.player == null || s.fadingPlayer == null) return;
        long pa = s.fadingPlayer.getCurrentPosition(), pb = s.player.getCurrentPosition();
        long d = Nv149MixPure.alignDelta(lockA, pa, lockB, pb);
        if (d == 0 || pb + d < 0) return;
        anchorPlayer = new WeakReference<ExoPlayerImpl>(s.player);
        anchorId = idOf(s.player); anchorMs = pb + d; anchorAt = System.currentTimeMillis();
        s.player.seekTo(pb + d);
        Log.i(TAG, "beat align " + d + " ms");
    }

    // =================================================================== planning
    static String idOf(ExoPlayerImpl p) {
        try { MediaItem m = p == null ? null : p.getCurrentMediaItem(); return m == null ? null : m.mediaId; } catch (Throwable t) { return null; }
    }
    static String idAt(ExoPlayerImpl p, int i) {
        try { if (p == null || i < 0 || i >= p.getMediaItemCount()) return null; return p.getMediaItemAt(i).mediaId; } catch (Throwable t) { return null; }
    }

    static long fallbackMs() { return snap && uDur >= 500 ? (long) uDur : FB_MS; }

    /** Main thread. Uses only in-memory results (cache prefetched by the tick). */
    static Nv149MixPure.Plan planNow(MusicService s) {
        ExoPlayerImpl p = s.player;
        if (p == null) return null;
        long dur = p.getDuration(), pos = p.getCurrentPosition();
        if (dur <= 0) return null;
        String id = idOf(p);
        int ni;
        try { ni = p.getRepeatMode() == 1 ? p.getCurrentMediaItemIndex() : p.getNextMediaItemIndex(); } catch (Throwable t) { ni = -1; }
        String nid = idAt(p, ni);
        int lvl = 0;
        try { lvl = Nv242Audio.mixLevel(); } catch (Throwable ignored) {}
        prefetch(id); prefetch(nid);
        // 1.32 Ultra pra-analisis lagu berikut: load the next-next song's cached
        // analysis now so the following transition can already use it. This reads
        // only the local analysis cache; no extra stream is fetched here.
        if (lvl >= 2) { try { prefetch(idAt(p, ni + 1)); } catch (Throwable ignored) {} }
        Nv149MixPure.Result a = best(id), b = best(nid);
        Nv149MixPure.Plan pl = Nv149MixPure.plan(a, dur, b, fallbackMs(), pos, lvl);
        pl.fromId = id;
        pl.nextId = nid;
        if (id != null && id.equals(cutId) && cutMs > 0 && cutMs < pl.startMs) {   // online outro (first play)
            pl.startMs = Math.max(pos + 300, cutMs);
            pl.overlapMs = Math.max(1500, Math.min(pl.overlapMs, dur - pl.startMs));
            pl.curve = Nv149MixPure.C_FAST_IN;
            pl.why += " online-fade";
        }
        // 1.20 task 242: Automix length/style preferences (defaults Otomatis = plan unchanged).
        // rampMs/gOut/gIn read overlapMs/curve from the locked plan, so applying here covers all.
        try {
            long ov = Nv242AudioPure.mixOverlapMs(pl.overlapMs, Nv242Audio.mixLen());
            if (ov > pl.overlapMs) pl.startMs = Math.max(pos + 300, pl.startMs - (ov - pl.overlapMs));
            pl.overlapMs = Math.min(ov, Math.max(1500, dur - pl.startMs));
            pl.curve = Nv242AudioPure.mixCurve(Nv242Audio.mixStyle(), pl.curve);
        } catch (Throwable ignored) {}
        // 1.32: level refinement lives in Nv149MixPure.plan(..., lvl) above
        // (Tinggi vocal+energy, Ultra structure+phrase). The old block here only
        // tweaked the overlap when BOTH songs had analysis and snapped Ultra to
        // startMs % phrase (phrases anchored at 0:00, not at the downbeat), so
        // on a first play all levels were identical.
        return pl;
    }

    // =================================================================== analysis cache
    static final ExecutorService EX = Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv149mix"); t.setPriority(Thread.MIN_PRIORITY); t.setDaemon(true); return t; }
    });
    static final Map<String, Nv149MixPure.Result> MEM = new LinkedHashMap<String, Nv149MixPure.Result>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Nv149MixPure.Result> e) { return size() > 64; }
    };
    static final Map<String, Nv149MixPure.Result> LIVE = new LinkedHashMap<String, Nv149MixPure.Result>();
    static final Map<String, Nv149MixPure.Track> TRACKS = new LinkedHashMap<String, Nv149MixPure.Track>();
    // 1.32: prefetch attempts expire after 30 s. The old permanent ASKED set meant
    // a song prefetched before its cache file existed (first play) was never loaded
    // again in that session, so its analysis stayed missing and levels fell back.
    static final Map<String, Long> ASKED_AT = new LinkedHashMap<String, Long>();

    static File dir() {
        try { Context c = NvCtx.ctx(); File d = new File(c.getFilesDir(), "nv149mix"); d.mkdirs(); return d; } catch (Throwable t) { return null; }
    }
    static File file(String id) { File d = dir(); return d == null ? null : new File(d, NvUtil.md5(id)); }

    static synchronized Nv149MixPure.Result best(String id) {
        if (id == null) return null;
        Nv149MixPure.Result c = MEM.get(id), l = LIVE.get(id);
        if (c == null) return l;
        if (l == null) return c;
        if (c.tailOk && !l.tailOk) return c;
        if (l.tailOk && !c.tailOk) return l;
        return l.coverage >= c.coverage ? l : c;
    }

    static void prefetch(final String id) {
        if (id == null) return;
        synchronized (Nv149Mix.class) {
            if (MEM.containsKey(id)) return;
            long now = SystemClock.uptimeMillis();
            Long at = ASKED_AT.get(id);
            if (at != null && now - at < 30000) return;
            ASKED_AT.put(id, now);
            if (ASKED_AT.size() > 400) ASKED_AT.clear();
        }
        EX.execute(new Runnable() { public void run() {
            try {
                File f = file(id);
                if (f == null || !f.exists()) return;
                byte[] b = new byte[(int) Math.min(64 * 1024, f.length())];
                FileInputStream in = new FileInputStream(f);
                try { int n = 0; while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } } finally { in.close(); }
                Nv149MixPure.Result r = Nv149MixPure.Result.de(new String(b, "UTF-8"));
                if (r != null && id.equals(r.id)) synchronized (Nv149Mix.class) { MEM.put(id, r); }
            } catch (Throwable t) { Log.w(TAG, "load", t); }
        }});
    }

    /** Background: analyse a live track; keep in LIVE, and store it if it beats the cached one. */
    static void analyse(final Nv149MixPure.Track t, final boolean save) {
        EX.execute(new Runnable() { public void run() {
            try {
                Nv149MixPure.Result r = Nv149MixPure.analyse(t, t.durMs);
                if (r.bpm <= 0 && r.coverage < 0.1f) return;
                Nv149MixPure.Result old;
                synchronized (Nv149Mix.class) { LIVE.put(t.id, r); old = MEM.get(t.id); }
                // 259: a later DSP pass must not erase a Beat This! grid/key already merged
                if (old != null && old.modelKind > 0 && r.modelKind == 0) {
                    r.bpm = old.bpm; r.periodMs = old.periodMs; r.beat0Ms = old.beat0Ms;
                    r.down0Ms = old.down0Ms; r.conf = old.conf; r.modelKind = old.modelKind;
                    r.keyRoot = old.keyRoot; r.keyMinor = old.keyMinor; r.keyConf = old.keyConf;
                }
                if (!save) return;
                boolean better = old == null || (r.tailOk && !old.tailOk) || (r.tailOk == old.tailOk && r.coverage >= old.coverage - 0.02f);
                if (!better || r.coverage < 0.25f) return;
                File f = file(t.id);
                if (f == null) return;
                FileOutputStream o = new FileOutputStream(f);
                try { o.write(r.ser().getBytes("UTF-8")); } finally { o.close(); }
                synchronized (Nv149Mix.class) { MEM.put(t.id, r); LIVE.remove(t.id); }
                trim();
                Log.i(TAG, "analysed " + t.id + " bpm=" + r.bpm + " cov=" + r.coverage + " tail=" + r.tailOk);
            } catch (Throwable e) { Log.w(TAG, "analyse", e); }
        }});
    }

    /** At most 3000 cached songs (~6 MB); oldest removed. */
    static void trim() {
        try {
            File d = dir();
            File[] fs = d == null ? null : d.listFiles();
            if (fs == null || fs.length <= 3000) return;
            java.util.Arrays.sort(fs, new java.util.Comparator<File>() { public int compare(File a, File b) { return Long.compare(a.lastModified(), b.lastModified()); } });
            for (int i = 0; i < fs.length - 2500; i++) fs[i].delete();
        } catch (Throwable ignored) {}
    }

    static synchronized Nv149MixPure.Track trackFor(String id, long dur) {
        Nv149MixPure.Track t = TRACKS.get(id);
        if (t != null && Math.abs(t.durMs - dur) < 2000) return t;
        t = new Nv149MixPure.Track(id, dur);
        TRACKS.put(id, t);
        while (TRACKS.size() > 3) { String k = TRACKS.keySet().iterator().next(); TRACKS.remove(k); }
        return t;
    }

    // =================================================================== tick (main thread, 1 Hz, only while AutoMix is on)
    static volatile boolean ticking;
    static float latMs = 400f;     // decode-ahead latency (learned from anchored streams)
    static int tickN;
    static String lastCurId;
    static final Runnable TICK = new Runnable() { public void run() {
        ticking = false;
        if (!on()) return;
        try { tick(); } catch (Throwable t) { Log.w(TAG, "tick", t); }
        ensureTick();
    }};

    static void ensureTick() {
        if (ticking || !on()) return;
        ticking = true;
        NvUtil.MAIN.postDelayed(TICK, 1000);
    }

    static void tick() {
        MusicService s = svc();
        if (s == null) return;
        tickN++;
        ExoPlayerImpl[] ps = {s.player, s.fadingPlayer, s.secondaryPlayer};
        Set<Thread> live = new HashSet<Thread>();
        for (ExoPlayerImpl p : ps) {
            if (p == null) continue;
            Thread th;
            try { th = p.internalPlayer.playbackLooper.getThread(); } catch (Throwable t) { continue; }
            live.add(th);
            Nv149MixTap.St st = Nv149MixTap.ST.get(th);
            if (st == null) continue;
            String id = idOf(p);
            long dur = p.getDuration(), pos = p.getCurrentPosition();
            if (id == null || dur <= 0) continue;
            map(st, p, id, dur, pos);
        }
        // streams of released players: final analysis + store, then forget
        for (Map.Entry<Thread, Nv149MixTap.St> e : Nv149MixTap.ST.entrySet()) {
            if (live.contains(e.getKey())) continue;
            Nv149MixPure.Track t = e.getValue().track;
            Nv149MixTap.ST.remove(e.getKey());
            if (t != null) analyse(t, true);
        }
        // live analysis of the current song; online outro on a first play; re-plan + re-arm
        ExoPlayerImpl p = s.player;
        String id = idOf(p);
        if (id != null && !id.equals(lastCurId)) {
            // 1.32: new song = new transition to arm. The previous song's plan/armed
            // state must not leak into it (root cause of "only active once").
            lastCurId = id; cutId = null; cur = null; clearArmed(); armTryAt = 0;
        }
        if (p == null || id == null || s.isCrossfading) return;
        int lvl = 0;
        try { lvl = Nv242Audio.mixLevel(); } catch (Throwable ignored) {}
        Nv149MixPure.Track t;
        synchronized (Nv149Mix.class) { t = TRACKS.get(id); }
        // Analysis cadence is a real level difference (battery): Seimbang 5 s,
        // Tinggi 3 s, Ultra 2 s, so higher levels react sooner to the outro.
        int analyseEvery = lvl >= 2 ? 2 : lvl >= 1 ? 3 : 5;
        if (t != null && tickN % analyseEvery == 0) analyse(t, false);
        maybeModelAnalyse(s, id, p.getDuration(), p.getCurrentPosition(), lvl);   // 259 Beat This! when captured + downloaded
        long dur = p.getDuration(), pos = p.getCurrentPosition();
        Nv149MixPure.Result r = best(id);
        if (active() && t != null && (r == null || !r.tailOk) && !id.equals(cutId)) {
            Nv149MixTap.St st = null;
            try { st = Nv149MixTap.ST.get(p.internalPlayer.playbackLooper.getThread()); } catch (Throwable ignored) {}
            int upto = st == null ? -1 : st.lastSlotMedia;
            boolean onlineCut = upto > 0 && Nv149MixPure.tailDrop(t, upto, dur);
            if (!onlineCut && lvl >= 1 && r != null && dur > 0
                    && pos > dur / 2 && pos >= dur - 60000 && dur - pos > 4000) {
                // Tinggi/Ultra live vocal-end (first play, no cached tail): the vocal
                // ended a while ago in the live analysis, nothing vocal since, and the
                // level is no longer loud. Only in the last minute, so an instrumental
                // break mid-song is not cut. Based on the real live curves, not guessed.
                long lv = Math.max(r.lastVocalMs, Nv149MixPure.lastSustainedVocal(r));
                long quietFor = lvl >= 2 ? 6000 : 8000;
                int vNow = Nv149MixPure.avgCurve(r.vocal, Math.max(0, r.analysedToMs - 2000), r.analysedToMs);
                int eNow = Nv149MixPure.avgCurve(r.energy, Math.max(0, r.analysedToMs - 2000), r.analysedToMs);
                if (lv > 0 && r.analysedToMs - lv >= quietFor
                        && (vNow < 0 || vNow < 110) && (eNow < 0 || eNow < 216)) onlineCut = true;
            }
            if (onlineCut) {
                long c = pos + 300;
                if (r != null && r.periodMs > 0) c = Nv149MixPure.nextGrid(r.beat0Ms, r.periodMs, c);
                cutId = id; cutMs = c;
                Log.i(TAG, "online outro detected at " + pos + " lvl=" + lvl);
            }
        }
        if (!active()) return;
        // 1.32: every tick, make sure this song's transition is armed at all.
        if (!id.equals(armedFrom)) { rearm(s, false); return; }
        int replanEvery = lvl >= 2 ? 2 : lvl >= 1 ? 3 : 5;
        if (tickN % replanEvery != 0 && !id.equals(cutId)) return;
        Nv149MixPure.Plan np = planNow(s), c = cur;
        if (np == null || np.same(c)) return;
        // Reschedule when the new plan is comfortably ahead, or when it moves the
        // exit much earlier than the armed one (late-discovered musical exit):
        // pos() clamps a near/past start into the future, so this cannot cancel
        // the transition into nothing like the old >1200 ms gate did.
        if (np.startMs - pos > 1200 || np.startMs < armedStart - 2000) {
            clearArmed();
            s.scheduleCrossfade();
        }
    }

    // =================================================================== 259 model packs (Beat This! + DSP key)
    /**
     * Tinggi = Beat This! small0 ONNX + DSP key, Ultra = Beat This! final0 ONNX +
     * DSP key + Ultra DSP structure/phrase refinement (Nv259Beat / Nv259BeatPure).
     * S-KEY / SongFormer / Demucs are not used (non-commercial weights, NOTES-250);
     * stem/structure AI and Rubber Band are not claimed. Without the downloaded
     * model the level honestly runs the built-in DSP refinement only.
     */
    static final int MODEL_BUILTIN = 0, MODEL_UNAVAILABLE = 1, MODEL_READY = 2, MODEL_DOWNLOADING = 3;
    static int modelStatus(int level) {
        if (level <= 0) return MODEL_BUILTIN;
        try {
            Context c = NvCtx.ctx();
            if (c == null) return MODEL_UNAVAILABLE;
            int st = Nv259Beat.status(c, level);
            if (st == Nv259Beat.ST_READY) return MODEL_READY;
            if (st == Nv259Beat.ST_DOWNLOADING) return MODEL_DOWNLOADING;
            return MODEL_UNAVAILABLE;
        } catch (Throwable t) { return MODEL_UNAVAILABLE; }
    }
    static File modelDir(int level) {
        try {
            Context c = NvCtx.ctx();
            return c == null ? null : Nv259Beat.dir(c);
        } catch (Throwable t) { return null; }
    }

    // 259: one model analysis attempt per song+level per session; failure keeps DSP.
    static final java.util.Set<String> MODEL_TRIED = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    /**
     * Main-thread tick hook: when enough of the current song is captured (45 s, or
     * 25 s with the end approaching) and this level's model is really downloaded,
     * run Beat This! in the :nvai process on a side thread and merge the grid/key
     * into the song's Result, then replan. First play before that point (and any
     * failure) stays DSP — the UI label says exactly that.
     */
    static void maybeModelAnalyse(MusicService s, String id, long dur, long pos, int lvl) {
        try {
            if (lvl < 1 || id == null || dur <= 0 || !active()) return;
            Nv149MixPure.Result cur = best(id);
            if (cur != null && cur.modelKind >= lvl) return;   // already have this level's grid
            String key = id + "@" + lvl;
            if (MODEL_TRIED.contains(key)) return;
            Context c = NvCtx.ctx();
            if (c == null || !Nv259Beat.ready(c, lvl)) return;
            Nv149MixTap.St st = Nv149MixTap.ST.get(s.player.internalPlayer.playbackLooper.getThread());
            if (st == null || st.track == null || !id.equals(st.track.id) || st.mapGen != st.flushGen) return;
            int capSec = st.capN / 22050;
            if (capSec < 45 && !(capSec >= 25 && dur - pos < 60000)) return;
            final short[] mono = st.capSnapshot();
            if (mono == null) return;
            final long startMs = Math.max(0, st.offset * (long) Nv149MixPure.SLOT_MS
                    + (st.capStartFrame < 0 ? 0 : st.capStartFrame * 1000L / Math.max(1, st.rate)));
            MODEL_TRIED.add(key);
            final Context ac = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            final String fid = id;
            final long fdur = dur;
            final int flvl = lvl;
            new Thread(new Runnable() { public void run() {
                String res = Nv259Beat.analyse(ac, flvl, mono, startMs, null);
                if (res == null) { Log.i(TAG, "model analysis unavailable for " + fid + " lvl=" + flvl + " (DSP stays)"); return; }
                mergeModelResult(fid, fdur, flvl, res);
            }}, "nv259-analyse").start();
        } catch (Throwable t) { Log.w(TAG, "maybeModelAnalyse", t); }
    }

    /** Background: fold a Beat This! result text into the song's Result + cache, then replan. */
    static void mergeModelResult(String id, long dur, int lvl, String res) {
        try {
            java.util.Map<String, String> kv = new java.util.HashMap<String, String>();
            for (String p : res.split(";")) {
                int e = p.indexOf('=');
                if (e > 0) kv.put(p.substring(0, e), p.substring(e + 1));
            }
            float bpm = Float.parseFloat(kv.get("bpm")), per = Float.parseFloat(kv.get("per"));
            float conf = Float.parseFloat(kv.get("conf"));
            if (bpm <= 0 || per <= 0 || conf < 0.5f) {
                Log.i(TAG, "model grid too weak conf=" + conf + " (DSP stays)");
                return;
            }
            Nv149MixPure.Result r;
            synchronized (Nv149Mix.class) {
                r = MEM.get(id);
                if (r == null) r = LIVE.get(id);
                if (r == null) {
                    r = new Nv149MixPure.Result();
                    r.id = id; r.durMs = dur;
                }
                r.bpm = bpm; r.periodMs = per;
                r.beat0Ms = Float.parseFloat(kv.get("b0"));
                r.down0Ms = Float.parseFloat(kv.get("d0"));
                r.conf = conf;
                r.modelKind = lvl;
                r.keyRoot = Integer.parseInt(kv.get("kroot"));
                r.keyMinor = "1".equals(kv.get("kmin"));
                r.keyConf = Float.parseFloat(kv.get("kconf"));
                MEM.put(id, r);
                LIVE.remove(id);
            }
            // persist beside the DSP cache so the next play starts with the model grid
            try {
                File f = file(id);
                if (f != null && r.coverage >= 0.25f) {
                    FileOutputStream o = new FileOutputStream(f);
                    try { o.write(r.ser().getBytes("UTF-8")); } finally { o.close(); }
                }
            } catch (Throwable ignored) {}
            Log.i(TAG, "model grid " + id + " lvl=" + lvl + " bpm=" + bpm + " conf=" + conf
                    + " key=" + r.keyRoot + (r.keyMinor ? "m" : "") + "/" + r.keyConf);
            levelChanged();   // replan + re-arm with the model grid for this transition
        } catch (Throwable t) { Log.w(TAG, "mergeModelResult", t); }
    }

    static void map(Nv149MixTap.St st, ExoPlayerImpl p, String id, long dur, long pos) {
        Nv149MixPure.Track t = st.track;
        boolean sameGen = st.mapGen == st.flushGen;
        int since = st.slotsSinceFlush;
        int est = Math.round((pos + latMs) / Nv149MixPure.SLOT_MS) - since;
        if (t != null && id.equals(t.id) && sameGen) {
            if (st.anchored) {
                if (p.isPlaying() && since > 100) {
                    float obs = (since + st.offset) * (float) Nv149MixPure.SLOT_MS - pos;
                    if (obs > 0 && obs < 3000) latMs = latMs * 0.8f + obs * 0.2f;
                }
            } else if (Math.abs(est - st.offset) > 25) st.map(t, est, false);
            return;
        }
        if (t != null && !id.equals(t.id)) analyse(t, true);   // song changed in this player
        Nv149MixPure.Track nt = trackFor(id, dur);
        ExoPlayerImpl ap = anchorPlayer.get();
        boolean anch = ap == p && id.equals(anchorId) && st.flushAt >= anchorAt - 50 && System.currentTimeMillis() - anchorAt < 15000;
        if (anch) { st.map(nt, (int) (anchorMs / Nv149MixPure.SLOT_MS), true); anchorPlayer = new WeakReference<ExoPlayerImpl>(null); }
        else st.map(nt, est, false);
    }

    // =================================================================== settings row (Pengaturan › Suara, after Crossfade)
    static final String XF = "lambda$583408540", XF_DUR = "lambda$833684342", XF_GAP = "lambda$992295597";
    private static Material3SettingsItem row;
    private static final Map<Object, Material3SettingsItem> GREY = new java.util.IdentityHashMap<Object, Material3SettingsItem>();

    /**
     * Coordinator hook (Nv137Hub.filterPlayer, before the MODE_SAMPUL line): inserts the Smart AutoMix row once, right after
     * the Crossfade rows (whatever screen they are in), and greys/locks the Crossfade rows while AutoMix is on.
     */
    static void addRows(List<Object> out) {
        if (out == null || out.isEmpty()) return;
        try { VER.getFloatValue(); } catch (Throwable ignored) {}   // snapshot read -> this group recomposes after a toggle
        Object xf = Nv109.field(Nv137Hub.PS, XF), xd = Nv109.field(Nv137Hub.PS, XF_DUR), xg = Nv109.field(Nv137Hub.PS, XF_GAP);
        if (xf == null) return;
        int at = -1, lastXf = -1;
        androidx.compose.ui.graphics.painter.Painter icon = null;
        for (int i = 0; i < out.size(); i++) {
            Object o = out.get(i);
            if (o == row && row != null) return;   // never twice
            if (!(o instanceof Material3SettingsItem)) continue;
            Material3SettingsItem it = (Material3SettingsItem) o;
            Object ti = it.title;
            if (ti == xf) { at = i; icon = it.icon; }
            if (ti == xf || ti == xd || ti == xg) lastXf = i;
            Material3SettingsItem g = GREY.get(ti);
            if (g != null && o == g) { lastXf = i; if (at < 0 && ti == xf) at = i; }
        }
        if (at < 0) return;
        boolean onNow = on();
        if (onNow) {   // grey + lock the Crossfade rows (user values kept, restored when AutoMix goes off)
            for (int i = 0; i < out.size(); i++) {
                Object o = out.get(i);
                if (!(o instanceof Material3SettingsItem)) continue;
                Material3SettingsItem it = (Material3SettingsItem) o;
                if (it.title != xf && it.title != xd && it.title != xg) continue;
                out.set(i, grey(it, it.title == xf));
            }
        }
        if (row == null) row = new Material3SettingsItem(icon, title(), desc(), trailing(), false, false, true, click(), 0);
        out.add(lastXf + 1, row);
    }

    static Material3SettingsItem grey(Material3SettingsItem it, boolean main) {
        Material3SettingsItem g = GREY.get(it.title);
        if (g != null) return g;
        Function2 d = main ? text("mix149_xf_off") : it.description;
        g = new Material3SettingsItem(it.icon, it.title, d, main ? offSwitch() : null, false, false, false,
                new Function0() { public Object invoke() { return Unit.INSTANCE; } }, 0);
        GREY.put(it.title, g);
        return g;
    }

    static Function2 title() { return text("mix149_t"); }
    static Function2 text(final String k) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(k), (Composer) c); return Unit.INSTANCE; } };
    }
    static Function2 desc() {
        return new Function2() { public Object invoke(Object c, Object i) {
            try { VER.getFloatValue(); } catch (Throwable ignored) {}
            String s = !on() ? t("mix149_d") : bp() ? t("mix149_bp") : t("mix149_on");
            com.novarion.app.nvc.NvC.text(s, (Composer) c);
            return Unit.INSTANCE;
        } };
    }
    static Function0 click() {
        return new Function0() { public Object invoke() { try { set(!on()); } catch (Throwable t) { Log.w(TAG, "click", t); } return Unit.INSTANCE; } };
    }

    static ComposableLambdaImpl trailing() { return switchView(0x4e5a1490, true); }
    static ComposableLambdaImpl offSwitch() { return switchView(0x4e5a1491, false); }

    static ComposableLambdaImpl switchView(int key, final boolean live) {
        final Function1 factory = new Function1() { public Object invoke(Object o) {
            Context c = (Context) o;
            LinearLayout v = new LinearLayout(c);
            v.setGravity(Gravity.CENTER_VERTICAL);
            Sw sw = new Sw(c, live);
            v.addView(sw, new LinearLayout.LayoutParams(Nv120.dp(c, 46), Nv120.dp(c, 28)));
            if (live) v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { set(!on()); } });
            sw.refresh();
            return v;
        } };
        final Function1 update = new Function1() { public Object invoke(Object o) {
            try { VER.getFloatValue(); } catch (Throwable ignored) {}
            try { View c = ((LinearLayout) o).getChildAt(0); if (c instanceof Sw) ((Sw) c).refresh(); } catch (Throwable ignored) {}
            return Unit.INSTANCE;
        } };
        return new ComposableLambdaImpl(true, key, new Function2() { public Object invoke(Object composer, Object flags) {
            AndroidView_androidKt.AndroidView(factory, androidx.compose.ui.Modifier$Companion.$$INSTANCE, update, (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        } });
    }

    /** Small switch: live = Smart AutoMix state; !live = locked "off" look for the greyed Crossfade row. */
    static final class Sw extends View {
        final boolean live; boolean v; int acc = 0xFF8A5CFF, off = 0x55888888;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        Sw(Context c, boolean live) { super(c); this.live = live; }
        void refresh() {
            try { Nv120.Th th = Nv120.th(getContext()); acc = th.acc; off = Nv120.alpha(th.fg2, 0x66); } catch (Throwable ignored) {}
            v = live && on();
            setAlpha(live ? 1f : 0.38f);
            invalidate();
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), pad = h * 0.08f;
            r.set(pad, pad, w - pad, h - pad);
            p.setStyle(Paint.Style.FILL);
            p.setColor(v ? acc : off);
            c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
            float kr = r.height() / 2 - h * 0.09f, cx = v ? r.right - r.height() / 2 : r.left + r.height() / 2;
            p.setColor(0xFFFFFFFF);
            c.drawCircle(cx, h / 2, kr, p);
        }
    }
}
