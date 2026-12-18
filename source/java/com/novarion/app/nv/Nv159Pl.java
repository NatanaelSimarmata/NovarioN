package com.novarion.app.nv;

import android.util.Log;
import com.metrolist.music.lyrics.LyricsTranslationHelper;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.flow.FlowCollector;
import kotlinx.coroutines.flow.ReadonlySharedFlow;

/**
 * NovarioN 1.23 r8 (worker pl) #6 — Vinyl quick-lyrics / panel translation trigger latch.
 *
 * Root cause of the r7 F (evidence in NOTES-159-pl.md): the lyrics sheet's "AI lyrics translation"
 * switch is backed by LyricsTranslationHelper.hasActiveTranslations, and tapping it ON only emits
 * manualTrigger. The only collectors of manualTrigger are the original lyrics compositions
 * (OriginalLyrics / ExperimentalLyrics), which do not exist while the Vinyl overlay replaces the
 * player — so in Vinyl the tap went nowhere, hasActiveTranslations stayed false, and Nv151LyFx
 * (gated on it) never requested or loaded a translation. The same held for a stored translation:
 * loadTranslationsFromDatabase is only called by the original composition.
 *
 * This class collects manualTrigger / clearTranslationsTrigger once (started from the first Vinyl
 * fx poll, i.e. before the sheet can be opened over Vinyl) and latches the user's tap per song.
 * Nv151LyFx then wants translation when active OR latched OR stored (Nv159PlPure.wantTranslation)
 * and syncs the database state once per song like the original view. Collecting from Java: emit()
 * only records the tap and returns Unit (never suspends), so the SharedFlow collect loop parks
 * waiting for the next tap; the continuation context is empty and resumeWith is never expected.
 * The flows replay their last value to a new collector — that stale first emission is ignored
 * (Nv159PlPure.acceptEmission; hadReplay is read from the impl's public bufferSize before
 * collecting, verified in cp.jar and work smali).
 */
public final class Nv159Pl {
    private Nv159Pl() {}
    static final String TAG = "Nv159Pl";

    static volatile String latchId;      // song the user tapped translation ON for ("*" = unknown yet)
    static volatile String clearedId;    // song the user last tapped translation OFF for
    static boolean started;

    // r28 task 8: sticky translate for the login session. Stored in app prefs keyed
    // by the login identity (Firebase uid + YouTube-login flag): logout / account
    // switch changes the identity so it resets; clearing app data wipes the prefs.
    static final String K_TR_ON = "nv184_tr_on", K_TR_ID = "nv184_tr_id", K_TR_OFF_ID = "nv184_tr_off_id";   // 238

    static String sessionId() {
        try {
            String uid = NvFb.p().getString("uid", "");
            boolean yt = false;
            try { android.content.Context c = NvCtx.ctx(); yt = c != null && Nv105.loggedIn(c); }
            catch (Throwable ignored) {}
            return (uid == null ? "" : uid) + "|" + (yt ? "yt" : "guest");
        } catch (Throwable t) { return ""; }
    }

    static void setSticky(boolean on) {
        try {
            NvCtx.prefs().edit().putBoolean(K_TR_ON, Nv184Pure.stickyAfter(on))
                    .putString(K_TR_ID, on ? sessionId() : "")
                    .putString(K_TR_OFF_ID, on ? "" : sessionId()).apply();   // 238 explicit OFF sticks too
        } catch (Throwable t) { Log.w(TAG, "sticky", t); }
    }

    /** Sticky translate active for the current login session? */
    static boolean stickyOn() {
        try {
            android.content.SharedPreferences p = NvCtx.prefs();
            return Nv184Pure.stickyTranslate(p.getBoolean(K_TR_ON, false),
                    p.getString(K_TR_ID, ""), sessionId());
        } catch (Throwable t) { return false; }
    }

    /** 238: user explicitly toggled translation OFF this login session. */
    static boolean stickyOff() {
        try {
            return Nv184Pure.stickyOff(NvCtx.prefs().getString(K_TR_OFF_ID, ""), sessionId());
        } catch (Throwable t) { return false; }
    }

    /** 238: public gate for patched smali (Original/Experimental lyrics
     *  auto-load must not resurrect translation after an explicit OFF). */
    public static boolean translationOff() { return stickyOff(); }

    /** Start collecting the sheet-toggle triggers (once; main thread, from Nv151LyFx.poll). */
    static void ensureStarted() {
        if (started) return;
        try {   // 207: retry on later polls if collecting failed once
            collect(LyricsTranslationHelper.manualTrigger,
                    LyricsTranslationHelper._manualTrigger.bufferSize > 0, true);
            collect(LyricsTranslationHelper.clearTranslationsTrigger,
                    LyricsTranslationHelper._clearTranslationsTrigger.bufferSize > 0, false);
            started = true;
        } catch (Throwable t) { Log.w(TAG, "collect", t); }
    }

    static void collect(ReadonlySharedFlow flow, final boolean hadReplay, final boolean manual) {
        final int[] seen = new int[1];
        FlowCollector collector = new FlowCollector() {
            public Object emit(Object value, Continuation cont) {
                try {
                    if (Nv159PlPure.acceptEmission(seen[0]++, hadReplay)) {
                        String id = curSongId();
                        latchId = Nv159PlPure.latchAfter(latchId, manual, manual ? id : null);
                        clearedId = manual ? null : id;
                        setSticky(manual);   // r28 task 8: ON sticks for the session, OFF clears
                        // 207: flip the sheet switch NOW (it is checked=
                        // hasActiveTranslations, which otherwise only turns
                        // true after fx.poll runs translate/load — Nova's
                        // video showed the toggle staying OFF, taps dead)
                        try {
                            LyricsTranslationHelper._hasActiveTranslations
                                    .setValue(Boolean.valueOf(manual));
                            if (manual) LyricsTranslationHelper.isCompositionActive = true;
                        } catch (Throwable ignored) {}
                    }
                } catch (Throwable t) { Log.w(TAG, "emit", t); }
                return Unit.INSTANCE;
            }
        };
        Continuation cont = new Continuation() {
            public CoroutineContext getContext() { return EmptyCoroutineContext.INSTANCE; }
            public void resumeWith(Object result) { Log.w(TAG, "collect ended manual=" + manual); }
        };
        flow.collect(collector, cont);
    }

    /** Song playing at tap time; "*" when it cannot be read (binds at the next fx poll). */
    static String curSongId() {
        try {
            String id = Nv152Aq.curId;
            if (id == null && Nv119Menu.player() != null && Nv119Menu.player().getCurrentMediaItem() != null)
                id = Nv119Menu.player().getCurrentMediaItem().mediaId;
            return id == null ? "*" : id;
        } catch (Throwable t) { return "*"; }
    }

    /** Latched for this song? Binds a "*" latch to this song.
     *  r28 task 8: also true for every later song while sticky translate is on
     *  for this login session (unless the user just toggled OFF for this song). */
    static boolean latchedFor(String songId) {
        if (stickyOff()) return false;   // 238 explicit OFF wins over latch/sticky/stored
        boolean on = Nv159PlPure.latchedFor(latchId, songId);
        if (on && "*".equals(latchId)) latchId = songId;
        if (!on && songId != null && !Nv159PlPure.latchedFor(clearedId, songId)) on = stickyOn();
        return on;
    }

    /** 261: globe toggle in the wide-lyrics mode — same latch/sticky/helper
     *  state as a tap on the lyrics-sheet switch (collect() above), so the
     *  sheet, panel, quick lyrics and wide mode never disagree. */
    static void toggleTranslation(boolean on, String songId) {
        try {
            ensureStarted();
            latchId = Nv159PlPure.latchAfter(latchId, on, on ? songId : null);
            clearedId = on ? null : songId;
            setSticky(on);
            try {
                LyricsTranslationHelper._hasActiveTranslations.setValue(Boolean.valueOf(on));
                if (on) LyricsTranslationHelper.isCompositionActive = true;
            } catch (Throwable ignored) {}
        } catch (Throwable t) { Log.w(TAG, "toggleTranslation", t); }
    }

    /** User last tapped translation OFF for this song (stale stored text must not resurrect it). */
    static boolean clearedFor(String songId) {
        if (stickyOff()) return true;   // 238 explicit OFF: no stored/sync/panel resurrection
        boolean off = Nv159PlPure.latchedFor(clearedId, songId);
        if (off && "*".equals(clearedId)) clearedId = songId;
        return off;
    }
}
