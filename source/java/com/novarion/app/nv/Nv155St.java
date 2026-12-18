package com.novarion.app.nv;

import com.metrolist.innertubex.extraction.ContentHints;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlinx.coroutines.AwaitKt;
import kotlinx.coroutines.CompletableDeferredImpl;
import kotlinx.coroutines.GlobalScope;
import kotlinx.coroutines.JobSupport;

/**
 * 1.23 r4 (worker st) — 'Waktu habis' for made-for-kids songs (CQrDAtkTezQ "I Want a Hamburger"), also on the fast TECNO.
 *
 * Root cause (VM evidence, qa155/st): every direct client the app has (VISIONOS*, ANDROID_VR*) answers UNPLAYABLE
 * "Video ini tidak tersedia" for made-for-kids videos, so Metrolist falls into its serial PoToken/cipher web-client chain,
 * which never finishes inside the budget. The IOS_PRODUCER InnerTube identity (client 92, yt-dlp 2026.12.06 'ios_producer')
 * returns direct, cipher-free, n-free audio URLs for kids AND normal videos (HTTP 206 on Range, full file).
 *
 * Hook (patch155_st.py): InnerTubeXPlayer.extractForPlayback: Nv154St.main(...) -> Nv155St.main(...) (same signature and
 * return contract). Here: main extraction (r3 carry-over flight, unchanged) + after GRACE_MS (0 for known kids content,
 * or at once when main fails) a parallel override extraction through Metrolist's own extractOnce with
 * playbackClientOverrideId = "ANDROID_PRODUCER" (the catalog slot whose client constant patch155_st.py turns into the
 * IOS_PRODUCER identity). First usable result wins. Everything else (StreamUrlCache, 401/403/410 rule, retries, rescue,
 * alternative song, 45 s gate) is untouched. Any error in this class -> Nv154St.main (r3 behaviour).
 * All members called from smali are PUBLIC (qa150 access_check).
 */
public final class Nv155St {
    private Nv155St() {}

    /** Test hook: false = r3 behaviour (Nv154St.main only). */
    public static volatile boolean enabled = true;
    /** Test hook (qa155/st): >=0 overrides the grace time. Never set by the app. */
    public static volatile long testGraceMs = -1;
    /** Test hook (qa155/st): replaces the reflective fast-block factory. Never set by the app. */
    public static volatile FastFactory testFactory;

    public interface FastFactory { Function2 make(Function2 mainBlock); }

    static final HashMap<String, Entry> RACES = new HashMap<>();

    static final class Entry {
        final Nv155StPure.Race race; final CompletableDeferredImpl out; final Set<String> ex;
        volatile JobSupport mainJob, fastJob; volatile ScheduledFuture<?> timer;
        volatile Object mainValue; volatile Throwable mainError;
        Entry(Nv155StPure.Race r, CompletableDeferredImpl o, Set<String> ex) { race = r; out = o; this.ex = ex; }
    }

    private static volatile ScheduledThreadPoolExecutor TIMER;
    static ScheduledThreadPoolExecutor timer() {
        ScheduledThreadPoolExecutor t = TIMER;
        if (t == null) {
            synchronized (Nv155St.class) {
                if (TIMER == null) {
                    ScheduledThreadPoolExecutor x = new ScheduledThreadPoolExecutor(1, new ThreadFactory() {
                        @Override public Thread newThread(Runnable r) { Thread th = new Thread(r, "nv155-st"); th.setDaemon(true); return th; }
                    });
                    x.setRemoveOnCancelPolicy(true);
                    TIMER = x;
                }
                t = TIMER;
            }
        }
        return t;
    }

    static void log(String s) { Nv154St.log("155 " + s); }

    /** (m) Replaces Nv154St.main at the extractForPlayback call site. */
    public static Object main(Function2 block, String videoId, Object hints, Set excluded, Continuation cont) {
        CompletableDeferredImpl out;
        long budget;
        try {
            if (!enabled || !Nv154St.carryOver) return Nv154St.main(block, videoId, hints, excluded, cont);
            ContentHints h = hints instanceof ContentHints ? (ContentHints) hints : null;
            boolean fastAllowed = h != null && Nv155StPure.eligible(h.wantVideo, h.playbackClientOverrideId, Nv155StPure.fastExcluded(excluded));
            if (!fastAllowed) return Nv154St.main(block, videoId, hints, excluded, cont);
            budget = Nv154St.testMainMs > 0 ? Nv154St.testMainMs : Nv154StPure.mainMs();
            out = race(block, videoId, h, excluded, Nv154St.dispatcher(cont));
            if (out == null) return Nv154St.main(block, videoId, hints, excluded, cont);
            Nv154St.MARKS.mark(videoId, Nv154St.now());
        } catch (Throwable t) {
            log("main fallback " + t);
            return Nv154St.main(block, videoId, hints, excluded, cont);
        }
        return AwaitKt.withTimeoutOrNull(budget, new Nv154St.Join(out), cont);
    }

    /** Join / reuse / start the race for this song; null = use r3 path. */
    static CompletableDeferredImpl race(final Function2 block, String videoId, ContentHints h, Set excluded, final CoroutineContext disp) {
        final String key = Nv154StPure.key(videoId, String.valueOf(h));
        Set<String> ex = Nv154St.snap(excluded);
        long n = Nv154St.now();
        final Entry e;
        synchronized (RACES) {
            Iterator<Map.Entry<String, Entry>> it = RACES.entrySet().iterator();
            while (it.hasNext()) {
                Entry x = it.next().getValue();
                boolean active = x.out.isActive();
                if (!Nv155StPure.reusable(x.race.started, n, active, Nv154St.okDone(x.out))) {
                    if (active) cancelAll(x);
                    it.remove();
                }
            }
            Entry old = RACES.get(key);
            if (old != null && old.ex.equals(ex)) {
                log((old.out.isActive() ? "join " : "reuse ") + videoId);
                return old.out;
            }
            if (old != null) { if (old.out.isActive()) cancelAll(old); RACES.remove(key); }
            JobSupport mj = Nv154St.flight(block, videoId, h, excluded, disp);
            if (mj == null) return null;                       // r3 cap reached -> inline r3 path
            e = new Entry(new Nv155StPure.Race(true, n), new CompletableDeferredImpl(), ex);
            e.mainJob = mj;
            RACES.put(key, e);
        }
        final String vid = videoId;
        e.mainJob.invokeOnCompletion(new Function1() {
            @Override public Object invoke(Object cause) {
                Object v = null; Throwable err = null;
                try { v = Nv154St.outcome(e.mainJob); } catch (Throwable t) { err = t; }
                e.mainValue = v; e.mainError = err;
                act(e, e.race.onMain(err == null && v != null), block, disp, vid);
                return Unit.INSTANCE;
            }
        });
        long g = Nv155StPure.grace(h.isKidsContent);
        if (g > 0 && testGraceMs >= 0) g = testGraceMs;
        Runnable grace = new Runnable() {
            @Override public void run() {
                try { act(e, e.race.onGrace(), block, disp, vid); } catch (Throwable t) { log("grace " + t); }
            }
        };
        if (g <= 0) grace.run();
        else e.timer = timer().schedule(grace, g, TimeUnit.MILLISECONDS);
        return e.out;
    }

    /** Perform a Race action. */
    static void act(final Entry e, int action, Function2 block, CoroutineContext disp, final String vid) {
        try {
            switch (action) {
                case Nv155StPure.START_FAST: {
                    Function2 fb = null;
                    try { fb = testFactory != null ? testFactory.make(block) : fastBlock(block); } catch (Throwable t) { log("fast block " + t); }
                    if (fb == null) { act(e, e.race.onFast(false), block, disp, vid); return; }
                    log("fast start " + vid + " +" + (Nv154St.now() - e.race.started) + "ms");
                    final JobSupport fj = AwaitKt.async$default(GlobalScope.INSTANCE, disp, fb, disp == null ? 3 : 2);
                    e.fastJob = fj;
                    final Function2 b = block; final CoroutineContext d = disp;
                    fj.invokeOnCompletion(new Function1() {
                        @Override public Object invoke(Object cause) {
                            Object v = null; boolean ok;
                            try { v = Nv154St.outcome(fj); ok = v != null; } catch (Throwable t) { ok = false; log("fast fail " + t); }
                            int a = e.race.onFast(ok);
                            if (a == Nv155StPure.WIN_FAST) { complete(e, v); log("fast won " + vid + " +" + (Nv154St.now() - e.race.started) + "ms"); cancelMain(e); }
                            else act(e, a, b, d, vid);
                            return Unit.INSTANCE;
                        }
                    });
                    return;
                }
                case Nv155StPure.WIN_MAIN: {
                    cancelTimer(e);
                    complete(e, e.mainValue);
                    JobSupport f = e.fastJob;   // normal song resolved by its usual client: drop the spare direct request
                    if (f != null && f.isActive()) try { f.cancel(null); } catch (Throwable ignored) {}
                    return;
                }
                case Nv155StPure.FAIL_MAIN:
                    cancelTimer(e);
                    if (e.mainError != null) e.out.completeExceptionally(e.mainError);
                    else complete(e, e.mainValue);
                    return;
                case Nv155StPure.WIN_FAST: // only reached from onMain when fast had already finished ok (value kept by its handler)
                default:
                    return;
            }
        } catch (Throwable t) {
            log("act " + action + " " + t);
            // never leave the waiter hanging: fall back to main's outcome when known
            if (e.race.decided() && e.out.isActive()) {
                if (e.mainError != null) e.out.completeExceptionally(e.mainError); else complete(e, e.mainValue);
            }
        }
    }

    static void complete(Entry e, Object v) {
        try { e.out.makeCompleting$kotlinx_coroutines_core(v); } catch (Throwable t) { log("complete " + t); }
    }

    static void cancelTimer(Entry e) {
        ScheduledFuture<?> t = e.timer;
        if (t != null) try { t.cancel(false); } catch (Throwable ignored) {}
    }

    static void cancelMain(Entry e) {
        cancelTimer(e);
        JobSupport m = e.mainJob;
        if (m != null && m.isActive()) try { m.cancel(null); } catch (Throwable ignored) {}
    }

    static void cancelAll(Entry e) {
        cancelMain(e);
        JobSupport f = e.fastJob;
        if (f != null && f.isActive()) try { f.cancel(null); } catch (Throwable ignored) {}
        try { e.out.completeExceptionally(new java.util.concurrent.CancellationException("nv155 race expired")); } catch (Throwable ignored) {}
    }

    private static volatile Constructor<?> CTOR;
    private static volatile Field F_VID, F_HINTS, F_EX, F_Q;

    /** Same lambda class as Metrolist's main block (InnerTubeXPlayer$extractForPlayback$failure$data$1), hints with the override. */
    static Function2 fastBlock(Function2 main) throws Exception {
        Class<?> c = main.getClass();
        if (CTOR == null || CTOR.getDeclaringClass() != c) {
            Constructor<?> k = null;
            for (Constructor<?> x : c.getDeclaredConstructors()) if (x.getParameterTypes().length == 5) k = x;
            if (k == null) return null;
            k.setAccessible(true);
            F_VID = acc(c, "$videoId"); F_HINTS = acc(c, "$hints"); F_EX = acc(c, "$excludedClients"); F_Q = acc(c, "$quality");
            CTOR = k;
        }
        Object hints = F_HINTS.get(main);
        if (!(hints instanceof ContentHints)) return null;
        // mask 0x17: keep isExplicit(1) isKids(2) isAgeRestricted(4) isUploaded(0x10); bit 0x100 clear -> override = FAST_PROFILE.
        ContentHints h2 = ContentHints.copy$default((ContentHints) hints, null, null, null, Nv155StPure.FAST_PROFILE, 0x17);
        return (Function2) CTOR.newInstance(F_VID.get(main), h2, F_EX.get(main), F_Q.get(main), null);
    }

    private static Field acc(Class<?> c, String n) throws Exception { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; }
}
