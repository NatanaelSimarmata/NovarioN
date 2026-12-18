package com.novarion.app.nv;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.23 r8 #9 (worker qs): microphone foreground service behind the QS tile "Penelusuran Lagu".
 * Declared by patch159_qs.py (exported=false, foregroundServiceType=microphone). No new
 * permission: FOREGROUND_SERVICE + FOREGROUND_SERVICE_MICROPHONE + RECORD_AUDIO already exist.
 *
 * Reuses the exact Kenali lagu engine from Nv146Rc (same package): Ambient (AudioRecord 16 kHz,
 * Shazam attempts at 5/8/12 s) -> no match -> Speech catch-the-lyrics -> LRCLIB chips -> Jelajahi
 * search results; nothing heard -> Jelajahi search page with an honest hint. Never a dead end,
 * never Google. The in-app panel is untouched and keeps its Nyanyikan hand-off chain.
 *
 * Started only from the transparent trampoline activity (tile tap) or from our fallback
 * notification tap — both are contexts where creating a microphone FGS is allowed on
 * Android 14/15 (visible activity / notification interaction). startForeground is called
 * immediately in onStartCommand with the microphone type (API 29+ typed overload).
 */
public final class Nv159QsSvc extends Service {
    static final String ACT_START = "qs159.START";
    static final String ACT_STOP = "qs159.STOP";

    private int gen;                 // generation: stale callbacks from a cancelled run are ignored
    private int origin = Nv159QsPure.ORIGIN_TRAMPOLINE;
    private Nv146Rc.Ambient amb;
    private Nv146Rc.Speech speech;
    private float maxLevel;
    private long capturedMs;
    private boolean finishing;

    public Nv159QsSvc() {}

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        String act = i == null ? null : i.getAction();
        if (ACT_STOP.equals(act)) { cancelRun(); stopSelf(); return START_NOT_STICKY; }
        if (Nv159Qs.svcRunning && !finishing) { Nv159Qs.serviceForeground(); return START_NOT_STICKY; } // one capture only
        origin = i == null ? Nv159QsPure.ORIGIN_TRAMPOLINE
                : i.getIntExtra(Nv159Qs.X_ORIGIN, Nv159QsPure.ORIGIN_TRAMPOLINE);
        finishing = false;
        final int g = ++gen;
        Nv159Qs.ensureChannels(this);
        try {
            Notification n = listenNotification(Nv159Qs.t("qs159_listening"));
            if (Nv159QsPure.typedForeground(Build.VERSION.SDK_INT)) {
                startForeground(Nv159QsPure.NOTIF_LISTEN, n, Nv159QsPure.FGS_TYPE_MICROPHONE);
            } else {
                startForeground(Nv159QsPure.NOTIF_LISTEN, n);
            }
        } catch (Throwable e) {
            // Android 14/15 while-in-use refusal (SecurityException) or FGS-start refusal:
            // never crash, hand over to the notification/panel fallback.
            Log.w(Nv159Qs.TAG, "startForeground blocked origin=" + origin, e);
            Nv159Qs.svcRunning = false;
            Nv159Qs.serviceForeground(); // release the trampoline either way
            Nv159Qs.startFailed(this, origin, null);
            stopSelf();
            return START_NOT_STICKY;
        }
        Nv159Qs.svcRunning = true;
        Nv159Qs.serviceForeground();
        // 301: listens that never passed the trampoline (direct tile start, a
        // pre-301 notification tap) previously had no animation at all, even
        // with the overlay grant. Show the same overlay here; the trampoline
        // path already decided its surface (overlay up, or panel instead).
        if (origin != Nv159QsPure.ORIGIN_TRAMPOLINE && !Nv169Qs.isShowing()) {
            Log.i(Nv159Qs.TAG, "301 service overlay origin=" + origin
                    + " shown=" + Nv169Qs.show(this));
        }
        Nv158Qs.notifyListening(this, true);
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            if (g == gen && Nv159Qs.svcRunning && !finishing) {
                Log.w(Nv159Qs.TAG, "watchdog: finishing honestly");
                finishOpen(null, null, null);
            }
        } }, Nv159QsPure.WATCHDOG_MS);
        startAmbient(g);
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        cancelRun();
        super.onDestroy();
    }

    private void cancelRun() {
        gen++;
        finishing = true;
        if (amb != null) { amb.cancel = true; amb = null; }
        if (speech != null) { speech.cancel(); speech = null; }
        Nv159Qs.svcRunning = false;
        try { stopForeground(true); } catch (Throwable ignored) {}
        Nv158Qs.notifyListening(this, false);
    }

    // ------------------------------------------------------------------ phases
    private void startAmbient(final int g) {
        maxLevel = 0f;
        capturedMs = 0;
        Nv146Rc.Ambient a = new Nv146Rc.Ambient(new Nv146Rc.AmbientCb() {
            public void level(float l, long ms) {
                if (l > maxLevel) maxLevel = l;
                capturedMs = ms;
                Nv169Qs.setLevel(l); // 298: bars follow real mic amplitude
            }
            public void done(String[] m, boolean cut) { ambientDone(g, m, cut); }
        });
        amb = a;
        Thread th = new Thread(a, "nv159-qs");
        th.setDaemon(true);
        th.start();
    }

    private void ambientDone(final int g, String[] m, boolean cut) {
        if (g != gen || finishing) return;
        amb = null;
        int next = Nv159QsPure.ambientNext(m != null, maxLevel, capturedMs);
        Log.i(Nv159Qs.TAG, "ambient next=" + next + " maxLevel=" + maxLevel + " ms=" + capturedMs + " cut=" + cut);
        if (next == Nv159QsPure.AMB_FOUND) {
            String label = Nv146RcPure.label(m[0], m[1]);
            Nv146RcPure.Choice ch = Nv146RcPure.choose(m[0], m[1], null, null);
            finishOpen(ch.query, label, null);
            return;
        }
        if (next == Nv159QsPure.AMB_BLOCKED) {
            // OS handed us a silenced mic: do not fake a listen, use the fallback route.
            finishing = true;
            Nv159Qs.svcRunning = false;
            try { stopForeground(true); } catch (Throwable ignored) {}
            Nv159Qs.startFailed(this, origin, null);
            stopSelf();
            return;
        }
        // No Shazam match: mic is free now, catch the lyrics still playing (never-reject).
        updateNotification(Nv159Qs.t("qs159_catch"));
        speech = new Nv146Rc.Speech(this);
        boolean ok = speech.start(false, new Nv146Rc.SpeechCb() {
            public void partial(String s) {}
            public void done(List<String> alts) {
                speech = null;
                if (g != gen || finishing) return;
                speechDone(g, alts);
            }
        });
        if (!ok) { speech = null; speechDone(g, new ArrayList<String>()); }
    }

    private void speechDone(final int g, final List<String> alts) {
        if (Nv159QsPure.catchNext(alts == null ? 0 : alts.size()) == Nv159QsPure.CATCH_EXPLORE) {
            finishOpen(null, null, null);
            return;
        }
        updateNotification(Nv159Qs.t("qs159_catch"));
        NvUtil.NET.execute(new Runnable() { public void run() {
            List<String[]> rows = new ArrayList<String[]>();
            try { rows = Nv146Rc.lrclib(alts.get(0)); } catch (Throwable e) { Log.w(Nv159Qs.TAG, "lrclib", e); }
            final List<String[]> fr = rows;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (g != gen || finishing) return;
                Nv146RcPure.Choice ch = Nv146RcPure.choose(null, null, null, alts);
                List<Nv146RcPure.Chip> chips = Nv146RcPure.chips(fr, alts, ch.query);
                String label = ch.query == null ? null : "“" + ch.query + "”";
                finishOpen(ch.query, label, chips);
            }});
        }});
    }

    /**
     * 1.23 (Nova 10:06): result stays OUTSIDE the app. Root cause of "tile drags me
     * into Search": this method auto-launched MainActivity search on every finish.
     * Now the found song shows as an overlay card over the user's app (Nv169Qs);
     * only tapping it opens NovarioN search. No overlay grant -> heads-up result
     * notification, tap opens the same search. The app never opens by itself.
     */
    private void finishOpen(final String query, final String label, final List<Nv146RcPure.Chip> chips) {
        if (finishing) return;
        finishing = true;
        if (amb != null) { amb.cancel = true; amb = null; }
        if (speech != null) { speech.cancel(); speech = null; }
        Nv159Qs.svcRunning = false;
        if (query != null && label != null) Nv158Qs.notifyResult(this, label);
        else Nv158Qs.notifyListening(this, false);
        final long token = System.currentTimeMillis();
        final Intent i = Nv159Qs.resultIntent(this, query, label, chips, token);
        try { stopForeground(true); } catch (Throwable ignored) {}
        String title = query != null
                ? Nv105T.f("qs159_found", label == null ? query : label)
                : Nv159Qs.t("qs159_none_t");
        String sub = query != null ? Nv159Qs.t("qs159_open_sub") : Nv159Qs.t("qs159_none_m");
        // 298 (Nova video3; reverses 10:06 outside-card): a FOUND song
        // automatically opens NovarioN Search, title+artist pre-typed,
        // results shown -- user just taps play. BAL-blocked launch is
        // verified via openedToken and falls back to the result
        // notification (tap = same search). Nothing found keeps the
        // outside card/notification, no empty drag into the app.
        if (query != null) {
            Nv169Qs.hide();
            Nv159Qs.launchResult(this, i);
            final android.content.Context self = this;
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                if (Nv159Qs.openedToken != token) {
                    Log.w(Nv159Qs.TAG, "298 auto-open blocked, notification fallback");
                    Nv159Qs.resultNotification(self, i, query, label);
                }
            } }, 1400L);
            Log.i(Nv159Qs.TAG, "298 auto-open Search query=" + query);
        } else {
            boolean card = Nv169Qs.showResult(this, title, sub, i);
            Log.i(Nv159Qs.TAG, "result outside app query=null card=" + card);
            if (!card) Nv159Qs.resultNotification(this, i, null, label);
        }
        stopSelf();
    }

    // ------------------------------------------------------------------ notifications
    private Notification listenNotification(String title) {
        Intent stop = new Intent(this, Nv159QsSvc.class);
        stop.setAction(ACT_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 15924, stop, Nv158QsPure.PI_FLAGS);
        return new Notification.Builder(this, Nv159Qs.CH_LISTEN)
                .setSmallIcon(Nv159Qs.icon(this))
                .setContentTitle(title)
                .setContentText(Nv159Qs.t("qs159_listening_sub"))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(stopPi)
                .addAction(Nv159Qs.icon(this), Nv159Qs.t("qs159_stop"), stopPi)
                .build();
    }

    private Notification outcomeNotification(String query, String label, Intent i) {
        PendingIntent pi = PendingIntent.getActivity(this, 15925, i, Nv158QsPure.PI_FLAGS);
        Notification.Builder b = new Notification.Builder(this, Nv159Qs.CH_LISTEN)
                .setSmallIcon(Nv159Qs.icon(this))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(pi);
        if (query != null) {
            b.setContentTitle(Nv105T.f("qs159_found", label == null ? query : label))
                    .setContentText(Nv159Qs.t("qs159_open_sub"));
        } else {
            b.setContentTitle(Nv159Qs.t("qs159_none_t")).setContentText(Nv159Qs.t("qs159_none_m"));
        }
        return b.build();
    }

    private void updateNotification(String title) {
        try {
            Notification n = listenNotification(title);
            if (Nv159QsPure.typedForeground(Build.VERSION.SDK_INT)) {
                startForeground(Nv159QsPure.NOTIF_LISTEN, n, Nv159QsPure.FGS_TYPE_MICROPHONE);
            } else {
                startForeground(Nv159QsPure.NOTIF_LISTEN, n);
            }
        } catch (Throwable e) { Log.w(Nv159Qs.TAG, "updateNotification", e); }
    }
}
