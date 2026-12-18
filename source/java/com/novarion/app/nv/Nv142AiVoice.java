package com.novarion.app.nv;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;

import androidx.media3.exoplayer.ExoPlayerImpl;

import java.util.ArrayList;
import java.util.Locale;

/**
 * NovarioN 1.05 vc42 — voice for NovarioN AI (B + C).
 *  - Mic only on demand: the ✦ sheet's mic button, or a tap on the Dynamic Island. No wake word, no always-on mic.
 *  - RECORD_AUDIO (already declared in the manifest) is asked at first use with an explanation first.
 *  - Recognition: android.speech.SpeechRecognizer pinned to the app language (r8-ai #11: id-ID when the app is Indonesian, no language detection/switch) when a recognition service is visible to
 *    the app; otherwise the system voice dialog (RecognizerIntent) through a headless fragment for the result.
 *  - Dynamic Island (shown only while NovarioN is in the background): Android does not let a background app use the
 *    mic, so a tap pauses the music, brings NovarioN to the front with the AI sheet already listening, and after the
 *    answer the music resumes (unless the command changed it) and NovarioN goes back to the background.
 */
public final class Nv142AiVoice {
    private Nv142AiVoice() {}

    static final String TAG = "Nv142AiVoice";

    static {
        try {
            Nv105T.p("ai142_mic_t", "Microphone for NovarioN AI", "Mikrofon untuk AI NovarioN", "Micro pour NovarioN AI", "Mikrofon a NovarioN AI-hoz", "NovarioN AI のマイク", "NovarioN AI 的麥克風");
            Nv105T.p("ai142_mic_m", "NovarioN uses the microphone ONLY while you talk to NovarioN AI (after you tap the mic or the Dynamic Island), to turn your voice into a command. Nothing is recorded in the background.",
                    "NovarioN memakai mikrofon HANYA saat kamu bicara ke AI NovarioN (setelah kamu menekan tombol mic atau Dynamic Island), untuk mengubah suaramu jadi perintah. Tidak ada rekaman di latar belakang.",
                    "NovarioN utilise le micro UNIQUEMENT quand vous parlez à NovarioN AI (après avoir touché le micro ou la Dynamic Island), pour transformer votre voix en commande. Rien n'est enregistré en arrière-plan.",
                    "A NovarioN CSAK akkor használja a mikrofont, amikor a NovarioN AI-hoz beszélsz (a mikrofon vagy a Dynamic Island megérintése után). A háttérben semmit nem rögzít.",
                    "NovarioN は NovarioN AI に話しかけるとき(マイクまたは Dynamic Island をタップした後)だけマイクを使い、声をコマンドに変換します。バックグラウンドで録音はしません。",
                    "NovarioN 只在你對 NovarioN AI 說話時(點擊麥克風或 Dynamic Island 之後)使用麥克風,把語音轉成指令。不會在背景錄音。");
            Nv105T.p("ai142_mic_ok", "Allow", "Izinkan", "Autoriser", "Engedélyezés", "許可", "允許");
            Nv105T.p("ai142_mic_no", "Not now", "Nanti saja", "Pas maintenant", "Most nem", "後で", "稍後");
            Nv105T.p("ai142_mic_denied", "Microphone permission is off. Turn it on in Settings › Apps › NovarioN › Permissions.",
                    "Izin mikrofon mati. Nyalakan di Setelan › Aplikasi › NovarioN › Izin.",
                    "L'autorisation du micro est désactivée. Activez-la dans Paramètres › Applications › NovarioN › Autorisations.",
                    "A mikrofonengedély ki van kapcsolva. Kapcsold be: Beállítások › Alkalmazások › NovarioN › Engedélyek.",
                    "マイクの権限がオフです。設定 › アプリ › NovarioN › 権限 でオンにしてください。",
                    "麥克風權限已關閉,請到 設定 › 應用程式 › NovarioN › 權限 開啟。");
            Nv105T.p("ai142_mic_nomatch", "I didn't catch that. Tap the mic and try again.", "Suaranya tidak terdengar jelas. Tekan mic lalu coba lagi.",
                    "Je n'ai pas compris. Touchez le micro et réessayez.", "Nem értettem. Érintsd meg a mikrofont, és próbáld újra.",
                    "聞き取れませんでした。マイクをタップしてもう一度どうぞ。", "沒聽清楚,請點擊麥克風再試一次。");
            Nv105T.p("ai142_mic_none", "Voice input is not available on this phone.", "Input suara tidak tersedia di HP ini.",
                    "La saisie vocale n'est pas disponible sur ce téléphone.", "A hangbevitel nem érhető el ezen a telefonon.",
                    "この端末では音声入力を利用できません。", "這支手機無法使用語音輸入。");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    interface L {
        void ready();
        void partial(String s);
        void result(String s);
        void error(String msg);
        void level(float rmsDb);
    }

    // ================================================================== permission
    static boolean has(Context c) {
        try { return c.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED; } catch (Throwable t) { return false; }
    }

    /** In-sheet explanation card (themed, not a plain white dialog). */
    interface Explain { void show(Runnable allow, Runnable deny); }

    /** Explains first, then asks; done.run() only when granted. */
    static void ensure(final Activity a, final Runnable done, final L l, Explain ex) {
        if (has(a)) { done.run(); return; }
        Runnable allow = new Runnable() { public void run() { ask(a, done, l); } };
        Runnable deny = new Runnable() { public void run() { l.error(null); } };
        if (ex != null) { try { ex.show(allow, deny); return; } catch (Throwable t) { Log.w(TAG, "explain", t); } }
        try {
            int th = Build.VERSION.SDK_INT >= 22 ? android.R.style.Theme_DeviceDefault_Dialog_Alert : 0;
            final Runnable fa = allow, fd = deny;
            new AlertDialog.Builder(a, th).setTitle(t("ai142_mic_t")).setMessage(t("ai142_mic_m"))
                .setPositiveButton(t("ai142_mic_ok"), new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) { fa.run(); } })
                .setNegativeButton(t("ai142_mic_no"), new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) { fd.run(); } })
                .setOnCancelListener(new android.content.DialogInterface.OnCancelListener() { public void onCancel(android.content.DialogInterface d) { fd.run(); } })
                .show();
        } catch (Throwable t) { ask(a, done, l); }
    }

    static void ask(final Activity a, final Runnable done, final L l) {
        try { a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 0x4E42); } catch (Throwable t) { l.error(t("ai142_mic_denied")); return; }
        final long end = SystemClock.uptimeMillis() + 60000;
        final boolean[] paused = {false};
        Nv142Ai.MAIN.postDelayed(new Runnable() { public void run() {
            if (has(a)) { done.run(); return; }
            // the permission dialog pauses the activity; back in front without the grant = denied
            if (!a.hasWindowFocus()) paused[0] = true;
            else if (paused[0] || SystemClock.uptimeMillis() > end) { l.error(t("ai142_mic_denied")); return; }
            if (a.isFinishing() || SystemClock.uptimeMillis() > end) { l.error(t("ai142_mic_denied")); return; }
            Nv142Ai.MAIN.postDelayed(this, 300);
        }}, 400);
    }

    // ================================================================== recognition
    static SpeechRecognizer sr;

    static Intent intent(Context c) {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        // r8-ai #11: recogniser follows the APP language (id-ID when the app is Indonesian), pinned to
        // that ONE language. Before: only en/id were mapped (other app languages fell back to id-ID) and
        // API 34+ language DETECTION was enabled with [id-ID, en-US], so Indonesian speech was flipped
        // to English mid-sentence. No detection, no switch, no additional languages now.
        String lang = Nv159Ai.speechTag();
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, c.getPackageName());
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "NovarioN AI");
        if (Build.VERSION.SDK_INT >= 34) {
            try {
                i.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, false);
                ArrayList<String> al = new ArrayList<String>(); al.add(lang);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES, al);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES, al);
                i.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true);
            } catch (Throwable ignored) {}
        }
        return i;
    }

    /** Main thread. Asks the permission if needed, then listens once. */
    static void listen(final Activity a, final L l, Explain ex) {
        ensure(a, new Runnable() { public void run() { start(a, l); } }, l, ex);
    }

    static void start(final Activity a, final L l) {
        stop();
        boolean avail = false;
        try { avail = SpeechRecognizer.isRecognitionAvailable(a); } catch (Throwable ignored) {}
        if (!avail) { dialog(a, l); return; }
        try {
            final SpeechRecognizer r = SpeechRecognizer.createSpeechRecognizer(a);
            sr = r;
            final boolean[] gotSomething = {false};
            r.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle b) { gotSomething[0] = true; l.ready(); }
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) { l.level(v); }
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onError(int e) {
                    stop();
                    if (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) l.error(t("ai142_mic_nomatch"));
                    else if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) l.error(t("ai142_mic_denied"));
                    else if (!gotSomething[0]) dialog(a, l);      // service not usable -> system voice dialog
                    else l.error(t("ai142_mic_nomatch"));
                }
                public void onResults(Bundle b) {
                    stop();
                    String s = first(b);
                    if (s == null) l.error(t("ai142_mic_nomatch")); else l.result(s);
                }
                public void onPartialResults(Bundle b) { String s = first(b); if (s != null) l.partial(s); }
                public void onEvent(int type, Bundle b) {}
            });
            r.startListening(intent(a));
        } catch (Throwable t) { Log.w(TAG, "sr", t); stop(); dialog(a, l); }
    }

    // ---------------------------------------------------------------- 1.10 vc47: overlay panel (no Activity)
    static int ovGen;

    /**
     * Listening from the AI panel that floats over another app (Nv147Di). No Activity = no permission dialog and no system
     * voice dialog: SpeechRecognizer from the application context only. Android 11+ normally refuses the mic to an app whose
     * only visible UI is an overlay (while-in-use rule) -> the error says so and the panel keeps the text field (never NovarioN).
     * A recognizer that stays silent for 6 s is treated the same way.
     */
    static void listenOv(final Context c, final L l) {
        if (!has(c)) { l.error(t("di147_mic_perm")); return; }
        stop();
        boolean avail = false;
        try { avail = SpeechRecognizer.isRecognitionAvailable(c); } catch (Throwable ignored) {}
        if (!avail) { l.error(t("ai142_mic_none")); return; }
        final int gen = ++ovGen;
        final boolean[] ready = {false}, done = {false};
        try {
            final SpeechRecognizer r = SpeechRecognizer.createSpeechRecognizer(c);
            sr = r;
            r.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle b) { ready[0] = true; try { Nv147Di.setMicBlocked(false); } catch (Throwable ignored) {} l.ready(); }
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) { l.level(v); }
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onError(int e) {
                    if (done[0]) return;
                    done[0] = true;
                    stop();
                    int k = Nv147DiPure.micError(e, ready[0]);
                    if (k == Nv147DiPure.MIC_BLOCKED) { try { Nv147Di.setMicBlocked(true); } catch (Throwable ignored) {} l.error(t("di147_mic_bg")); }
                    else l.error(t("ai142_mic_nomatch"));
                }
                public void onResults(Bundle b) {
                    if (done[0]) return;
                    done[0] = true;
                    stop();
                    String s = first(b);
                    if (s == null) l.error(t("ai142_mic_nomatch")); else l.result(s);
                }
                public void onPartialResults(Bundle b) { String s = first(b); if (s != null) l.partial(s); }
                public void onEvent(int type, Bundle b) {}
            });
            r.startListening(intent(c));
            Nv142Ai.MAIN.postDelayed(new Runnable() { public void run() {
                if (gen != ovGen || ready[0] || done[0] || sr != r) return;
                done[0] = true;
                stop();
                try { Nv147Di.setMicBlocked(true); } catch (Throwable ignored) {}
                l.error(t("di147_mic_bg"));
            }}, 6000);
        } catch (Throwable t) {
            Log.w(TAG, "sr ov", t);
            stop();
            l.error(t("di147_mic_bg"));
        }
    }

    static String first(Bundle b) {
        if (b == null) return null;
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r == null || r.isEmpty() || r.get(0) == null || r.get(0).trim().length() == 0) return null;
        return r.get(0).trim();
    }

    static void stop() {
        SpeechRecognizer r = sr; sr = null;
        if (r != null) { try { r.cancel(); } catch (Throwable ignored) {} try { r.destroy(); } catch (Throwable ignored) {} }
    }

    // ---------------------------------------------------------------- system voice dialog (RecognizerIntent) via headless fragment
    static volatile L pendingL;

    static void dialog(Activity a, L l) {
        try {
            pendingL = l;
            android.app.FragmentManager fm = a.getFragmentManager();
            android.app.Fragment old = fm.findFragmentByTag("nv142voice");
            if (old != null) fm.beginTransaction().remove(old).commitAllowingStateLoss();
            F f = new F();
            fm.beginTransaction().add(f, "nv142voice").commitAllowingStateLoss();
            l.ready();
        } catch (Throwable t) { Log.w(TAG, "dialog", t); pendingL = null; l.error(t("ai142_mic_none")); }
    }

    /** Headless fragment: starts the system speech dialog and receives its result. */
    public static final class F extends android.app.Fragment {
        public F() {}
        boolean started;
        @Override public void onResume() {
            super.onResume();
            if (started) return;
            started = true;
            try { startActivityForResult(intent(getActivity()), 0x4E43); }
            catch (Throwable t) { Log.w(TAG, "intent", t); done(null, t("ai142_mic_none")); }
        }
        @Override public void onActivityResult(int req, int res, Intent data) {
            String s = null;
            try {
                if (res == Activity.RESULT_OK && data != null) {
                    ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (r != null && !r.isEmpty() && r.get(0) != null && r.get(0).trim().length() > 0) s = r.get(0).trim();
                }
            } catch (Throwable ignored) {}
            done(s, s == null ? (res == Activity.RESULT_CANCELED ? null : t("ai142_mic_nomatch")) : null);
        }
        void done(String s, String err) {
            L l = pendingL; pendingL = null;
            try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {}
            if (l == null) return;
            if (s != null) l.result(s); else l.error(err);
        }
    }

    // ================================================================== Dynamic Island (C)
    static volatile long pendingIslandAt;
    static volatile boolean musicWasPlaying;
    static volatile boolean registered;

    public static void init(Context c) {
        if (registered) return;
        try {
            Application ap = (Application) c.getApplicationContext();
            ap.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityResumed(final Activity a) {
                    if (pendingIslandAt == 0 || !(a instanceof com.metrolist.music.MainActivity)) return;
                    if (SystemClock.uptimeMillis() - pendingIslandAt > 15000) { pendingIslandAt = 0; return; }
                    pendingIslandAt = 0;
                    Nv142Ai.MAIN.postDelayed(new Runnable() { public void run() {
                        try { Nv142AiUi.openMusic(a, true, true); } catch (Throwable t) { Log.w(TAG, "island sheet", t); resumeMusic(); }
                    }}, 350);
                }
                public void onActivityCreated(Activity a, Bundle b) {}
                public void onActivityStarted(Activity a) {}
                public void onActivityPaused(Activity a) {}
                public void onActivityStopped(Activity a) {}
                public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                public void onActivityDestroyed(Activity a) {}
            });
            registered = true;
        } catch (Throwable t) { Log.w(TAG, "init", t); }
    }

    /**
     * From Nv137Di: single tap on the collapsed island. true = handled (voice mode), false = old behaviour (expand).
     * Guests keep the old behaviour (AI is Google-only).
     */
    public static boolean fromIsland(Context c) {
        try {
            if (Nv137Guest.isGuest()) return false;
            ExoPlayerImpl p = Nv119Menu.player();
            musicWasPlaying = p != null && p.getPlayWhenReady();
            if (musicWasPlaying) p.pause();
            pendingIslandAt = SystemClock.uptimeMillis();
            Intent i = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            if (i == null) { pendingIslandAt = 0; resumeMusic(); return false; }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            c.startActivity(i);
            return true;
        } catch (Throwable t) { Log.w(TAG, "island", t); pendingIslandAt = 0; resumeMusic(); return false; }
    }

    /** Called when the island voice session ends. */
    static void resumeMusic() {
        if (!musicWasPlaying) return;
        musicWasPlaying = false;
        try { ExoPlayerImpl p = Nv119Menu.player(); if (p != null && !p.getPlayWhenReady()) p.play(); } catch (Throwable t) { Log.w(TAG, "resume", t); }
    }

    static String lower(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT); }
}
