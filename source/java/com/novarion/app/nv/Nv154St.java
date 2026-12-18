package com.novarion.app.nv;

import com.metrolist.innertubex.extraction.ContentHints;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import kotlin.ResultKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.intrinsics.CoroutineSingletons;
import kotlin.jvm.functions.Function2;
import kotlinx.coroutines.AwaitKt;
import kotlinx.coroutines.GlobalScope;
import kotlinx.coroutines.JobSupport;

/**
 * 1.23 r3 (worker st, item 5) — "Waktu habis" / "stream extraction took longer than 25 s" on slow phones (Samsung A12).
 * Hooks (patch154_st.py, InnerTubeXPlayer):
 *  (m) extractForPlayback: AwaitKt.withTimeoutOrNull(25 s, failure$data$1, cont) -> main(block, videoId, hints, excluded, cont)
 *      = budget MAIN_MS (36 s instead of 25 s) + carry-over flight (see Nv154StPure). Returns exactly what withTimeoutOrNull
 *      returned: PlaybackData, null (= budget over -> Metrolist's own rescue / alternative / timeout path), COROUTINE_SUSPENDED,
 *      or throws the extraction's own exception (same catch blocks as before).
 *  (a) playAlternative: 25 s -> altMs() = what is left of the 45 s gate (8..25 s).
 * Any problem in our own code -> the original call (withTimeoutOrNull(25 s, block)) runs unchanged.
 * All members called from smali are PUBLIC (qa150 access_check).
 */
public final class Nv154St {
    private Nv154St() {}

    static final Nv154StPure.Marks MARKS = new Nv154StPure.Marks();
    static final HashMap<String, Nv154StPure.Flight> FLIGHTS = new HashMap<>();
    /** Test hook: false = never detach (original behaviour except budget). */
    public static volatile boolean carryOver = true;
    /** Test hook (qa154/st): >0 overrides the main budget. Never set by the app. */
    public static volatile long testMainMs = 0;

    static long now() { return System.currentTimeMillis(); }

    static void log(String s) {
        try { android.util.Log.i("NovarioN", "154 st " + s); } catch (Throwable ignored) { if (testMainMs > 0) System.out.println("log: " + s); }
    }

    // note: AwaitKt.async$default is declared to return DeferredCoroutine but (R8) creates an AbstractCoroutine -> never cast
    // to DeferredCoroutine, only use JobSupport.
    /** (m) Main extraction, see class doc. */
    public static Object main(Function2 block, String videoId, Object hints, Set excluded, Continuation cont) {
        long budget = Nv154StPure.OLD_MAIN_MS;
        Function2 run = block;
        try {
            budget = testMainMs > 0 ? testMainMs : Nv154StPure.mainMs();
            MARKS.mark(videoId, now());
            if (carryOver && !wantsVideo(hints)) {
                JobSupport d = flight(block, videoId, hints, excluded, dispatcher(cont));
                if (d != null) run = new Join(d);
            }
        } catch (Throwable t) {
            run = block;
            log("main fallback " + t);
        }
        return AwaitKt.withTimeoutOrNull(budget, run, cont);
    }

    /** (a) Alternative-song budget. */
    public static long altMs() {
        try { long n = now(); return Nv154StPure.altMs(MARKS.lastStart(n), n); }
        catch (Throwable t) { return Nv154StPure.ALT_MAX_MS; }
    }

    /** Test visibility only. */
    public static volatile boolean lastDispatcherFound;
    private static volatile Object INTERCEPTOR_KEY;
    private static volatile java.lang.reflect.Method GET;
    /** The caller's dispatcher only (no Job), so the detached extraction runs on the same thread pool as before. */
    static CoroutineContext dispatcher(Continuation cont) {
        try {
            if (INTERCEPTOR_KEY == null) {
                Class<?> k = Class.forName("kotlin.coroutines.CoroutineContext$Key");
                GET = CoroutineContext.class.getMethod("get", k);
                Object key;
                try { key = Class.forName("kotlin.coroutines.ContinuationInterceptor$Key").getField("$$INSTANCE").get(null); } // app (R8)
                catch (NoSuchFieldException e) { key = Class.forName("kotlin.coroutines.ContinuationInterceptor").getField("Key").get(null); } // stock stdlib
                INTERCEPTOR_KEY = key;
            }
            Object e = GET.invoke(cont.getContext(), INTERCEPTOR_KEY);
            lastDispatcherFound = e != null;
            return e instanceof CoroutineContext ? (CoroutineContext) e : null;
        } catch (Throwable t) { log("dispatcher " + t); return null; }
    }

    static boolean wantsVideo(Object hints) {
        try { return hints instanceof ContentHints && ((ContentHints) hints).wantVideo; } catch (Throwable t) { return false; }
    }

    @SuppressWarnings("unchecked")
    static Set<String> snap(Set excluded) {
        if (excluded == null || excluded.isEmpty()) return Collections.emptySet();
        HashSet<String> s = new HashSet<>();
        for (Object o : excluded) s.add(String.valueOf(o));
        return s;
    }

    /** Join / reuse / start the detached job for this song; null = run inline (cap reached). */
    static JobSupport flight(Function2 block, String videoId, Object hints, Set excluded, CoroutineContext disp) {
        String key = Nv154StPure.key(videoId, String.valueOf(hints));
        Set<String> ex = snap(excluded);
        long n = now();
        synchronized (FLIGHTS) {
            int live = 0;
            Iterator<Map.Entry<String, Nv154StPure.Flight>> it = FLIGHTS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Nv154StPure.Flight> e = it.next();
                JobSupport j = (JobSupport) e.getValue().job;
                long age = n - e.getValue().started;
                if (j.isActive()) {
                    if (age > Nv154StPure.FLIGHT_MAX_MS) { try { j.cancel(null); } catch (Throwable ignored) {} it.remove(); continue; }
                    if (!e.getKey().equals(key)) live++;
                } else if (!okDone(j) || age > Nv154StPure.REUSE_MS) it.remove();
            }
            Nv154StPure.Flight f = FLIGHTS.get(key);
            boolean active = false, ok = false;
            if (f != null) { JobSupport j = (JobSupport) f.job; active = j.isActive(); ok = okDone(j); }
            int what = Nv154StPure.decide(f, ex, n, active, ok, live);
            if (testMainMs > 0) log("decide " + videoId + " what=" + what + " live=" + live + " f=" + (f != null) + " active=" + active);
            if (what == Nv154StPure.JOIN) { log("join " + videoId); return (JobSupport) f.job; }
            if (what == Nv154StPure.REUSE) { log("reuse " + videoId); return (JobSupport) f.job; }
            if (what == Nv154StPure.INLINE) return null;
            Nv154StPure.Flight nf = new Nv154StPure.Flight(key, ex, n);
            JobSupport nj = AwaitKt.async$default(GlobalScope.INSTANCE, disp, block, disp == null ? 3 : 2);
            nf.job = nj;
            FLIGHTS.put(key, nf);
            return (JobSupport) nf.job;
        }
    }

    static boolean okDone(JobSupport j) {
        try { return j.isCompleted() && !j.isCancelled() && !(j.getCompletedInternal$kotlinx_coroutines_core() instanceof kotlinx.coroutines.CompletedExceptionally); }
        catch (Throwable t) { return false; }
    }

    /** Result of a finished job: value, null when it was cancelled, else its exception is thrown. */
    static Object outcome(JobSupport d) throws Throwable {
        Object s;
        try { s = d.getCompletedInternal$kotlinx_coroutines_core(); }
        catch (CancellationException c) { return null; }
        if (s instanceof kotlinx.coroutines.CompletedExceptionally) {
            Throwable cause = ((kotlinx.coroutines.CompletedExceptionally) s).cause;
            if (cause == null || cause instanceof CancellationException) return null;
            throw cause;
        }
        return s;
    }

    private static volatile java.lang.reflect.Constructor<?> FAILURE;
    /** kotlin.Result.Failure(t) — the boxed failure a Continuation expects (reflection: works with the app's R8 stdlib and stock). */
    public static Object failure(Throwable t) {
        try {
            java.lang.reflect.Constructor<?> c = FAILURE;
            if (c == null) { c = Class.forName("kotlin.Result$Failure").getDeclaredConstructor(Throwable.class); c.setAccessible(true); FAILURE = c; }
            return c.newInstance(t);
        } catch (Throwable e) {
            return ResultKt.createFailure(t);
        }
    }

    @SuppressWarnings("unchecked")
    static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T { throw (T) t; }

    /** Suspend block for withTimeoutOrNull: waits for the shared job WITHOUT cancelling it when the budget ends. */
    public static final class Join implements Function2 {
        final JobSupport d;
        public Join(JobSupport d) { this.d = d; }

        @Override public Object invoke(Object scope, Object c) {
            final Continuation outer = (Continuation) c;
            try {
                if (d.isCompleted()) return outcome(d);
                Object r = d.join(new Bridge(outer, d));
                if (r == CoroutineSingletons.COROUTINE_SUSPENDED) return r;
                return outcome(d);
            } catch (Throwable t) {
                throw Nv154St.<RuntimeException>sneaky(t);
            }
        }
    }

    /** Continuation for join(): on normal completion hand the job's outcome to the waiter; waiter cancelled -> pass it on. */
    public static final class Bridge implements Continuation {
        final Continuation outer; final JobSupport d;
        public Bridge(Continuation outer, JobSupport d) { this.outer = outer; this.d = d; }
        @Override public CoroutineContext getContext() { return outer.getContext(); }
        @Override public void resumeWith(Object res) {
            try { ResultKt.throwOnFailure(res); } catch (Throwable waiterGone) { outer.resumeWith(res); return; }
            Object v;
            try { v = outcome(d); } catch (Throwable t) { v = failure(t); }
            outer.resumeWith(v);
        }
    }
}
