package com.novarion.app.nv;

import android.util.Log;
import com.metrolist.music.lyrics.LyricsTranslationHelper;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.flow.FlowCollector;
import kotlinx.coroutines.flow.ReadonlySharedFlow;


public final class Nv159Pl {
    private Nv159Pl() {}
    static final String TAG = "Nv159Pl";

    static volatile String latchId;
    static volatile String clearedId;
    static boolean started;


    static final String K_TR_ON = "nv184_tr_on", K_TR_ID = "nv184_tr_id", K_TR_OFF_ID = "nv184_tr_off_id";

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
                    .putString(K_TR_OFF_ID, on ? "" : sessionId()).apply();
        } catch (Throwable t) { Log.w(TAG, "sticky", t); }
    }


    static boolean stickyOn() {
        try {
            android.content.SharedPreferences p = NvCtx.prefs();
            return Nv184Pure.stickyTranslate(p.getBoolean(K_TR_ON, false),
                    p.getString(K_TR_ID, ""), sessionId());
        } catch (Throwable t) { return false; }
    }


    static boolean stickyOff() {
        try {
            return Nv184Pure.stickyOff(NvCtx.prefs().getString(K_TR_OFF_ID, ""), sessionId());
        } catch (Throwable t) { return false; }
    }


    public static boolean translationOff() { return stickyOff(); }


    static void ensureStarted() {
        if (started) return;
        try {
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
                        setSticky(manual);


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


    static String curSongId() {
        try {
            String id = Nv152Aq.curId;
            if (id == null && Nv119Menu.player() != null && Nv119Menu.player().getCurrentMediaItem() != null)
                id = Nv119Menu.player().getCurrentMediaItem().mediaId;
            return id == null ? "*" : id;
        } catch (Throwable t) { return "*"; }
    }


    static boolean latchedFor(String songId) {
        if (stickyOff()) return false;
        boolean on = Nv159PlPure.latchedFor(latchId, songId);
        if (on && "*".equals(latchId)) latchId = songId;
        if (!on && songId != null && !Nv159PlPure.latchedFor(clearedId, songId)) on = stickyOn();
        return on;
    }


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


    static boolean clearedFor(String songId) {
        if (stickyOff()) return true;
        boolean off = Nv159PlPure.latchedFor(clearedId, songId);
        if (off && "*".equals(clearedId)) clearedId = songId;
        return off;
    }
}
