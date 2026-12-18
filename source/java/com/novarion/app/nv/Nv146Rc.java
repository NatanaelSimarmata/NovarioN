package com.novarion.app.nv;

import android.app.Activity;
import android.app.SearchManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.navigation.NavHostController;
import com.metrolist.music.recognition.VibraSignature;
import com.metrolist.music.utils.SearchRoutes;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function3;

/**
 * 1.09 vc46 worker rc — task 7 "Kenali lagu" (replaces the Metrolist RecognitionScreen body; patch146_rc.py).
 *
 * Modes (Nova 22:32 + 22:39):
 *  - Dengar sekitar: AudioRecord 16 kHz mono up to 12 s; Shazam attempts at 5 / 8 / 12 s of audio (signature by the
 *    app's own com.metrolist.music.recognition.VibraSignature, request = same amp.shazam.com call as Metrolist's
 *    Shazam.kt, done here with HttpURLConnection so no coroutine interop). Match -> search "title artist".
 *    No match -> mic released -> SpeechRecognizer catches the lyrics still playing (~9 s) -> search with the words +
 *    LRCLIB chips. Nothing at all -> search page with a hint. Never a "not found" screen.
 *  - Nyanyikan / senandung: hand-off chain Google MUSIC_SEARCH (hum to search) -> YouTube app search -> own
 *    SpeechRecognizer on the singing -> in-app search. Every startActivity in try/catch.
 *  - Ketik potongan lirik: LRCLIB /api/search -> in-app search with the typed text + LRCLIB title chips.
 * The results page gets the "Pilihan pencarian suara" chip row (CHIPS item, patch146_rc.py) for this session's queries.
 */
public final class Nv146Rc {
    private Nv146Rc() {}

    static final String TAG = "Nv146Rc";
    static final int REQ_MIC = 19146;

    static void strings() {}

    static {
        try { Nv147Rc.strings(); } catch (Throwable ignored) {} // 1.10: rc147_* keys used by this panel
        Nv105T.p("rc146_title", "Identify a song", "Kenali lagu", "Identifier un titre", "Dal felismerése", "曲を認識", "辨識歌曲");
        Nv105T.p("rc146_sub", "Listen to music around you, sing it, or type a lyric", "Dengar lagu di sekitar, nyanyikan, atau ketik liriknya",
                "Écoutez la musique autour de vous, chantez-la ou tapez des paroles", "Hallgasd a környező zenét, énekeld el vagy írd be a szöveget",
                "周りの音楽を聴く・歌う・歌詞を入力", "聆聽周圍的音樂、唱出來或輸入歌詞");
        Nv105T.p("rc146_ambient", "Listen around", "Dengar sekitar", "Écouter autour", "Környezet hallgatása", "周りを聴く", "聆聽周圍");
        Nv105T.p("rc146_ambient_sub", "A song playing near you", "Lagu yang sedang diputar di dekatmu", "Un titre qui passe près de vous",
                "A közeledben szóló dal", "近くで流れている曲", "附近正在播放的歌曲");
        Nv105T.p("rc146_sing", "Sing / hum", "Nyanyikan / senandung", "Chanter / fredonner", "Éneklés / dúdolás", "歌う／ハミング", "唱歌／哼唱");
        Nv105T.p("rc146_sing_sub", "Uses Google / YouTube song search", "Pakai pencarian lagu Google / YouTube", "Utilise la recherche de titres Google / YouTube",
                "A Google / YouTube dalkeresőjével", "Google／YouTube の曲検索を使用", "使用 Google／YouTube 歌曲搜尋");
        Nv105T.p("rc146_type_hint", "Type a piece of the lyrics…", "Ketik potongan lirik…", "Tapez un bout des paroles…", "Írj be egy dalszöveg-részletet…",
                "歌詞の一部を入力…", "輸入一段歌詞…");
        Nv105T.p("rc146_type_btn", "Search", "Cari", "Rechercher", "Keresés", "検索", "搜尋");
        Nv105T.p("rc146_or", "or", "atau", "ou", "vagy", "または", "或");
        Nv105T.p("rc146_ready", "Tap a mode to start", "Ketuk salah satu mode untuk mulai", "Touchez un mode pour commencer", "Koppints egy módra az indításhoz",
                "モードをタップして開始", "點選一個模式開始");
        Nv105T.p("rc146_listening", "Listening… %d s", "Mendengarkan… %d d", "Écoute… %d s", "Hallgatás… %d mp", "聴いています… %d 秒", "聆聽中… %d 秒");
        Nv105T.p("rc146_catch", "No match yet — now catching the lyrics…", "Belum cocok — sekarang menangkap liriknya…", "Pas encore trouvé — j'écoute les paroles…",
                "Még nincs találat — most a szöveget figyelem…", "まだ一致なし — 歌詞を聞き取っています…", "尚未比對成功 — 正在聽取歌詞…");
        Nv105T.p("rc146_sing_now", "Sing now…", "Nyanyikan sekarang…", "Chantez maintenant…", "Énekelj most…", "歌ってください…", "請開始唱…");
        Nv105T.p("rc146_found", "Found: %s", "Ketemu: %s", "Trouvé : %s", "Megvan: %s", "見つかりました：%s", "找到了：%s");
        Nv105T.p("rc146_heard", "Heard: “%s”", "Terdengar: “%s”", "Entendu : « %s »", "Hallottam: „%s”", "聞き取り：「%s」", "聽到：「%s」");
        Nv105T.p("rc146_opening", "Opening search…", "Membuka pencarian…", "Ouverture de la recherche…", "Keresés megnyitása…", "検索を開いています…", "正在開啟搜尋…");
        Nv105T.p("rc146_stop", "Stop & search", "Berhenti & cari", "Arrêter et chercher", "Leállítás és keresés", "停止して検索", "停止並搜尋");
        Nv105T.p("rc146_mic", "Allow the microphone to identify songs (typing a lyric works without it)",
                "Izinkan mikrofon untuk mengenali lagu (ketik lirik tetap bisa tanpa mikrofon)",
                "Autorisez le micro pour identifier des titres (la saisie de paroles fonctionne sans)",
                "Engedélyezd a mikrofont a felismeréshez (szöveg beírása nélküle is megy)",
                "曲を認識するにはマイクを許可してください（歌詞入力はマイクなしで使えます）",
                "請允許麥克風以辨識歌曲（不用麥克風也能輸入歌詞）");
        Nv105T.p("rc146_hint_none", "Nothing heard yet — type the title or a lyric in the search box", "Belum ada yang terdengar — ketik judul atau potongan lirik di kolom cari",
                "Rien entendu — tapez le titre ou des paroles dans la recherche", "Még semmit sem hallottam — írd be a címet vagy egy szövegrészt a keresőbe",
                "まだ何も聞こえません — 検索欄にタイトルか歌詞を入力してください", "還沒聽到聲音 — 請在搜尋欄輸入歌名或歌詞");
        Nv105T.p("rc146_google", "Google song search opened — hum or sing the song there", "Pencarian lagu Google dibuka — senandungkan/nyanyikan lagunya di sana",
                "Recherche de titres Google ouverte — fredonnez-y le titre", "Megnyílt a Google dalkereső — ott dúdold el a dalt",
                "Google の曲検索を開きました — そこでハミングしてください", "已開啟 Google 歌曲搜尋 — 請在那裡哼唱");
        Nv105T.p("rc146_yt", "YouTube opened — tap the mic, then search with your song", "YouTube dibuka — ketuk mic, lalu cari dengan lagumu",
                "YouTube ouvert — touchez le micro puis cherchez avec votre chanson", "Megnyílt a YouTube — koppints a mikrofonra, majd keress a dalod alapján",
                "YouTube を開きました — マイクをタップして曲で検索", "已開啟 YouTube — 點麥克風再用歌曲搜尋");
        Nv105T.p("rc146_own", "Google/YouTube not available — NovarioN is listening to your singing…", "Google/YouTube tidak tersedia — NovarioN mendengarkan nyanyianmu…",
                "Google/YouTube indisponible — NovarioN écoute votre chant…", "Google/YouTube nem érhető el — a NovarioN hallgatja az énekedet…",
                "Google/YouTube が使えません — NovarioN が歌を聞いています…", "無法使用 Google/YouTube — NovarioN 正在聽你唱…");
        Nv105T.p("rc146_back_hint", "Know the title now? Type it below.", "Sudah tahu judulnya? Ketik di bawah.", "Vous connaissez le titre ? Tapez-le ci-dessous.",
                "Már tudod a címet? Írd be lent.", "タイトルがわかったら下に入力してください。", "知道歌名了嗎？在下方輸入。");
        Nv105T.p("rc146_chips", "Voice search suggestions", "Pilihan pencarian suara", "Suggestions de recherche vocale", "Hangalapú keresési javaslatok",
                "音声検索の候補", "語音搜尋建議");
        Nv105T.p("rc298_prompt", "Play, sing, or hum a song...", "Putar, nyanyikan, atau senandungkan lagu...",
                "Jouez, chantez ou fredonnez un titre...", "Játssz le, énekelj vagy dúdolj egy dalt...",
                "曲を再生・歌唱・ハミング...", "播放、唱出或哼唱一首歌...");
        Nv105T.p("rc146_searching", "Looking for matching titles…", "Mencari judul yang cocok…", "Recherche de titres correspondants…", "Egyező címek keresése…",
                "一致するタイトルを検索中…", "正在尋找相符的歌名…");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== Compose entry (replaces RecognitionScreen body)
    static volatile WeakReference<NavHostController> NAV = new WeakReference<NavHostController>(null);
    static volatile boolean AUTO;
    static volatile WeakReference<Panel> LIVE = new WeakReference<Panel>(null); // r7-qs: tile re-tap restarts this panel

    static final Function1 FACTORY = new Function1() { public Object invoke(Object o) { return new Panel((Context) o, AUTO); } };
    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };

    /** Patched as the whole body of RecognitionScreen(NavHostController, boolean autoStart, Composer, int). */
    public static void screen(NavHostController nav, boolean autoStart, Composer composer) {
        if (nav != null) NAV = new WeakReference<NavHostController>(nav);
        AUTO = autoStart;
        // r7-qs: QS tile tapped while this panel is already open (launchSingleTop keeps it): listen again
        if (autoStart) { try { Panel p = LIVE.get(); if (p != null && p.isAttachedToWindow() && Nv158QsPure.shouldRestart(p.state)) { AUTO = false; p.postDelayed(new Runnable() { public void run() { Panel q = LIVE.get(); if (q != null && q.isAttachedToWindow() && Nv158QsPure.shouldRestart(q.state)) q.start(1); } }, 350); } } catch (Throwable ignored) {} }
        AndroidView_androidKt.AndroidView(FACTORY, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, composer, 0, 0);
    }

    static NavHostController nav() {
        NavHostController n = NAV.get();
        if (n == null) { try { n = Nv110Lib.NAV.get(); } catch (Throwable ignored) {} }
        if (n == null) { try { n = Nv106Sp.NAV.get(); } catch (Throwable ignored) {} }
        if (n == null) { try { n = Nv120Pg.navc(); } catch (Throwable ignored) {} }
        return n;
    }

    // ================================================================== session + navigation
    static final Object LOCK = new Object();
    static volatile List<Nv146RcPure.Chip> S_CHIPS = new ArrayList<Nv146RcPure.Chip>();
    static volatile List<String> S_QUERIES = new ArrayList<String>();
    static volatile long S_AT;

    /** Main thread. query null = nothing heard -> search page + hint. Pops the current page (recognizer / results). */
    static void go(final String query, final List<Nv146RcPure.Chip> chips, final String firstLabel) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            NvUtil.MAIN.post(new Runnable() { public void run() { go(query, chips, firstLabel); } });
            return;
        }
        NavHostController n = nav();
        Nv163Search.arm(Nv163SearchPure.SRC_YOUTUBE, query == null);   // r12: recognition result = Search menu
        if (query == null) {
            try { NvUtil.toast(t("rc146_hint_none")); } catch (Throwable ignored) {}
            try {
                if (n != null) {
                    n.popBackStack();
                    // opened from Cari/Jelajahi -> popping already shows the search page (no second copy on the stack)
                    if (!"search_input".equals(curRoute(n))) NavHostController.navigate$default(n, "search_input", null, 6);
                } else Nv110Lib.go("search_input");
            } catch (Throwable e) { Log.w(TAG, "hint nav", e); }
            return;
        }
        synchronized (LOCK) {
            List<Nv146RcPure.Chip> all = new ArrayList<Nv146RcPure.Chip>();
            all.add(new Nv146RcPure.Chip(firstLabel == null ? query : firstLabel, query));
            if (chips != null) all.addAll(chips);
            List<String> qs = new ArrayList<String>();
            for (Nv146RcPure.Chip c : all) qs.add(c.query);
            S_CHIPS = all; S_QUERIES = qs; S_AT = System.currentTimeMillis();
        }
        openResults(n, query);
    }

    /** Current route ("search_input", "search/{query}", …) or null; NavDestination.toString() keeps " route=…" (R8). */
    static String curRoute(NavHostController n) {
        try {
            androidx.navigation.NavBackStackEntry e = n.impl.getCurrentBackStackEntry$navigation_runtime_release();
            return e == null ? null : Nv144OfPure.routeOf(String.valueOf(e.destination));
        } catch (Throwable t) { return null; }
    }

    static void openResults(NavHostController n, String q) {
        String route;
        try { route = SearchRoutes.resultRoute(q); } catch (Throwable e) { Log.w(TAG, "route", e); return; }
        try {
            if (n != null) { n.popBackStack(); NavHostController.navigate$default(n, route, null, 6); }
            else Nv110Lib.go(route);
        } catch (Throwable e) {
            Log.w(TAG, "nav results", e);
            try { Nv110Lib.go(route); } catch (Throwable ignored) {}
        }
    }

    // ================================================================== network helpers (background threads)
    static String http(String url, String postJson, String ua, int connectMs, int readMs) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(connectMs); c.setReadTimeout(readMs);
            c.setRequestProperty("User-Agent", ua);
            c.setRequestProperty("Accept", "application/json");
            if (postJson != null) {
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                c.setRequestProperty("Content-Language", "en_US");
                OutputStream os = c.getOutputStream();
                os.write(postJson.getBytes("UTF-8"));
                os.close();
            }
            int code = c.getResponseCode();
            if (code == 429) { RATE_LIMITED = true; return null; }
            if (code < 200 || code >= 300) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int r;
            while ((r = in.read(buf)) > 0) b.write(buf, 0, r);
            in.close();
            return b.toString("UTF-8");
        } catch (Throwable e) {
            Log.w(TAG, "http " + e);
            return null;
        } finally { try { if (c != null) c.disconnect(); } catch (Throwable ignored) {} }
    }

    /** Shazam's 429 = stop sending for this app session (no retry loop). */
    static volatile boolean RATE_LIMITED;
    static final Random RND = new Random();

    /** Blocking. PCM 16 kHz mono little-endian -> {title, artist} or null. */
    static String[] shazam(byte[] pcm16k, long ms) {
        if (RATE_LIMITED || pcm16k == null || pcm16k.length < 32000) return null;
        try {
            String uri = VibraSignature.fromI16(pcm16k);
            if (uri == null) return null;
            long ts = System.currentTimeMillis();
            String body = Nv146RcPure.shBody(uri, ms, ts, Nv146RcPure.SH_TZ[RND.nextInt(Nv146RcPure.SH_TZ.length)],
                    RND.nextDouble(), RND.nextDouble(), RND.nextDouble());
            String url = Nv146RcPure.shUrl(UUID.randomUUID().toString(), UUID.randomUUID().toString());
            String res = http(url, body, Nv146RcPure.SH_UA[RND.nextInt(Nv146RcPure.SH_UA.length)], 8000, 12000);
            return Nv146RcPure.shParse(res);
        } catch (Throwable e) { Log.w(TAG, "shazam", e); return null; }
    }

    /** Blocking. LRCLIB titles for the text (max 3 calls, merged, max 6 rows). */
    static List<String[]> lrclib(String text) {
        List<List<String[]>> lists = new ArrayList<List<String[]>>();
        for (String q : Nv146RcPure.lrcQueries(text, 3)) {
            try {
                String body = http("https://lrclib.net/api/search?q=" + URLEncoder.encode(q, "UTF-8"), null, "NovarioN/1.09", 7000, 9000);
                List<String[]> rows = Nv146RcPure.parseLrclib(body, 8);
                lists.add(rows);
                if (rows.size() >= 3) break;
            } catch (Throwable e) { Log.w(TAG, "lrclib", e); }
        }
        return Nv146RcPure.mergeRows(lists, 6);
    }

    // ================================================================== ambient engine
    interface AmbientCb { void level(float l, long ms); void done(String[] match, boolean cut); }

    static final class Ambient implements Runnable {
        final AmbientCb cb;
        volatile boolean cancel, cut;
        volatile String[] match;
        volatile boolean inFlight;
        volatile int sentSamples;
        Ambient(AmbientCb cb) { this.cb = cb; }

        static AudioRecord open(int rate) {
            try {
                int min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                if (min <= 0) return null;
                AudioRecord r = new AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT, Math.max(min * 2, rate));
                if (r.getState() != AudioRecord.STATE_INITIALIZED) { r.release(); return null; }
                return r;
            } catch (Throwable e) { return null; }
        }

        void send(final short[] buf, final int n, final int rate) {
            inFlight = true;
            sentSamples = n;
            NvUtil.NET.execute(new Runnable() { public void run() {
                try {
                    short[] s16 = Nv146RcPure.resample(buf, n, rate, 16000);
                    String[] m = shazam(Nv146RcPure.le16(s16, s16.length), n * 1000L / rate);
                    if (m != null && match == null) match = m;
                } catch (Throwable e) { Log.w(TAG, "attempt", e); }
                inFlight = false;
            }});
        }

        public void run() {
            AudioRecord rec = null;
            int rate = 16000;
            try {
                rec = open(16000);
                if (rec == null) { rate = 44100; rec = open(44100); }
                if (rec == null) { rate = 48000; rec = open(48000); }
                if (rec == null) { finish(false); return; }
                final int total = rate * 12;
                short[] all = new short[total + rate];
                short[] chunk = new short[Math.max(512, rate / 20)];
                int n = 0, attempt = 0;
                rec.startRecording();
                long lastUi = 0;
                while (!cancel && !cut && match == null && n < total) {
                    int r = rec.read(chunk, 0, Math.min(chunk.length, all.length - n));
                    if (r <= 0) { if (r < 0) break; continue; }
                    System.arraycopy(chunk, 0, all, n, r);
                    n += r;
                    long now = SystemClock.uptimeMillis();
                    if (now - lastUi > 50) { lastUi = now; cb.level(Nv146RcPure.level(chunk, r), n * 1000L / rate); }
                    if (attempt < Nv146RcPure.ATTEMPT_MS.length - 1 && !inFlight
                            && n >= (long) rate * Nv146RcPure.ATTEMPT_MS[attempt] / 1000) {
                        short[] snap = new short[n];
                        System.arraycopy(all, 0, snap, 0, n);
                        send(snap, n, rate);
                        attempt++;
                    }
                }
                try { rec.stop(); } catch (Throwable ignored) {}
                rec.release(); rec = null; // mic free for SpeechRecognizer
                if (cancel) return;
                waitFlight(12000);
                if (match == null && !cancel && n > sentSamples + rate && n >= rate * 3) {
                    // final (longest) sample, blocking
                    short[] s16 = Nv146RcPure.resample(all, n, rate, 16000);
                    String[] m = shazam(Nv146RcPure.le16(s16, s16.length), n * 1000L / rate);
                    if (m != null) match = m;
                }
                finish(cut);
            } catch (Throwable e) {
                Log.w(TAG, "ambient", e);
                try { if (rec != null) rec.release(); } catch (Throwable ignored) {}
                if (!cancel) finish(cut);
            }
        }

        void waitFlight(long maxMs) {
            long end = SystemClock.uptimeMillis() + maxMs;
            while (inFlight && !cancel && SystemClock.uptimeMillis() < end) {
                try { Thread.sleep(80); } catch (InterruptedException e) { return; }
            }
        }

        void finish(final boolean wasCut) {
            final String[] m = match;
            NvUtil.MAIN.post(new Runnable() { public void run() { if (!cancel) cb.done(m, wasCut); } });
        }
    }

    // ================================================================== speech engine (main thread)
    interface SpeechCb { void partial(String s); void done(List<String> alts); }

    static final class Speech {
        SpeechRecognizer sr;
        ArrayList<String> partial;
        boolean finished;
        final Runnable timeout = new Runnable() { public void run() { finishWith(null); } };
        SpeechCb cb;
        final Context c;
        Speech(Context c) { this.c = c; }

        boolean start(boolean singing, SpeechCb cb) {
            this.cb = cb;
            finished = false; partial = null;
            try {
                if (!SpeechRecognizer.isRecognitionAvailable(c)) return false;
                android.content.ComponentName g = null;
                try { g = Nv105Lyrics.NoMatch.googleService(c); } catch (Throwable ignored) {}
                sr = g != null ? SpeechRecognizer.createSpeechRecognizer(c, g) : SpeechRecognizer.createSpeechRecognizer(c);
                sr.setRecognitionListener(new RecognitionListener() {
                    public void onReadyForSpeech(Bundle b) {}
                    public void onBeginningOfSpeech() {}
                    public void onRmsChanged(float v) {
                        // 298: real speech amplitude drives the QS bars too
                        // 301: and the in-app panel Orb (catch/sing/say phases),
                        // so the panel bars never decay to idle while sound plays
                        try {
                            float lvl = (float) Nv168QsPure.clampLevel((v + 2f) / 12f);
                            Nv169Qs.setLevel(lvl);
                            Panel p = LIVE.get();
                            if (p != null && p.isAttachedToWindow()
                                    && (p.state == ST_CATCH || p.state == ST_SING || p.state == ST_SAY)) {
                                p.orb.setLevel(lvl);
                            }
                        } catch (Throwable ignored) {}
                    }
                    public void onBufferReceived(byte[] b) {}
                    public void onEndOfSpeech() {}
                    public void onError(int e) { finishWith(null); }
                    public void onPartialResults(Bundle b) {
                        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if (r != null && !r.isEmpty() && r.get(0) != null && r.get(0).trim().length() > 0) {
                            if (partial == null || r.get(0).length() >= partial.get(0).length()) partial = new ArrayList<String>(r);
                            try { Speech.this.cb.partial(r.get(0)); } catch (Throwable ignored) {}
                        }
                    }
                    public void onEvent(int t, Bundle b) {}
                    public void onResults(Bundle b) { finishWith(b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)); }
                });
                String app = Nv146RcPure.speechTag(lang());
                Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, app);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, app);
                i.putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", new String[]{"en-US", "id-ID"});
                if (android.os.Build.VERSION.SDK_INT >= 34) {
                    i.putExtra("android.speech.extra.ENABLE_LANGUAGE_DETECTION", true);
                    ArrayList<String> allowed = new ArrayList<String>();
                    allowed.add(app); if (!"en-US".equals(app)) allowed.add("en-US"); if (!"id-ID".equals(app)) allowed.add("id-ID");
                    i.putStringArrayListExtra("android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES", allowed);
                    i.putExtra("android.speech.extra.ENABLE_LANGUAGE_SWITCH", "balanced");
                }
                i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, singing ? 5000L : 4000L);
                i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
                i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L);
                i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, c.getPackageName());
                sr.startListening(i);
                NvUtil.MAIN.postDelayed(timeout, singing ? 12000 : 9000);
                return true;
            } catch (Throwable e) {
                Log.w(TAG, "speech", e);
                destroy();
                return false;
            }
        }

        void finishWith(List<String> finals) {
            if (finished) return;
            finished = true;
            NvUtil.MAIN.removeCallbacks(timeout);
            List<String> alts = Nv146RcPure.mergeSpeech(finals, partial);
            destroy();
            try { if (cb != null) cb.done(alts); } catch (Throwable e) { Log.w(TAG, "speech cb", e); }
        }

        /** "Berhenti & cari": use what was heard so far. */
        void stopNow() { if (!finished) finishWith(null); }

        void cancel() { finished = true; NvUtil.MAIN.removeCallbacks(timeout); destroy(); }

        void destroy() { try { if (sr != null) { sr.cancel(); sr.destroy(); } } catch (Throwable ignored) {} sr = null; }
    }

    static String lang() { try { return NvCtx.lang(); } catch (Throwable t) { return "id"; } }

    // ================================================================== the panel
    static final int ST_IDLE = 0, ST_AMBIENT = 1, ST_CATCH = 2, ST_SING = 3, ST_BUSY = 4, ST_HANDOFF = 5, ST_SAY = 6; // 6 = 1.11 "Sebut judulnya"

    static final class Panel extends FrameLayout {
        final Nv120.Th th;
        final LinearLayout col;
        final Orb orb;
        final TextView status, heard;
        final TextView stopBtn;
        final TextView cancelBtn;   // 1.11: only while "Sebut judulnya"
        final EditText field;
        final View ambientCard, singCard;
        int state = ST_IDLE;
        int pendingMode;      // mode waiting for the mic permission
        boolean auto;
        Ambient amb;
        Speech speech;
        int insetTop, insetBot;

        Panel(final Context c, boolean autoStart) {
            super(c);
            try { NvCtx.init(c); } catch (Throwable ignored) {}
            strings();
            auto = autoStart;
            th = Nv120.th(c);
            setBackgroundColor(th.bg);
            setClickable(true);
            ScrollView sv = new ScrollView(c);
            sv.setVerticalScrollBarEnabled(false);
            sv.setFillViewport(true);
            col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
            addView(sv, new FrameLayout.LayoutParams(-1, -1));

            // header
            LinearLayout head = new LinearLayout(c);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setPadding(dp(c, 8), dp(c, 4), dp(c, 16), dp(c, 4));
            Glyph back = new Glyph(c, Glyph.BACK, th.fg);
            back.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
            back.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (state == ST_SAY) { cancelSay(); return; } stopAll(); goBack(); } });
            head.addView(back, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
            TextView title = Nv120.tv(c, t("rc146_title"), 21f, th.fg, true);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(c, 4);
            head.addView(title, tl);
            col.addView(head, new LinearLayout.LayoutParams(-1, -2));

            TextView sub = Nv120.tv(c, t("rc146_sub"), 14f, th.fg2, false);
            sub.setGravity(Gravity.CENTER);
            sub.setPadding(dp(c, 28), dp(c, 2), dp(c, 28), 0);
            col.addView(sub, new LinearLayout.LayoutParams(-1, -2));

            orb = new Orb(c, th);
            orb.setOnClickListener(new OnClickListener() { public void onClick(View v) {
                if (state == ST_IDLE || state == ST_HANDOFF) start(1);
            }});
            LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(dp(c, 236), dp(c, 236));
            ol.gravity = Gravity.CENTER_HORIZONTAL; ol.topMargin = dp(c, 8);
            col.addView(orb, ol);

            status = Nv120.tv(c, t("rc146_ready"), 17f, th.fg, true);
            status.setGravity(Gravity.CENTER);
            status.setPadding(dp(c, 24), 0, dp(c, 24), 0);
            col.addView(status, new LinearLayout.LayoutParams(-1, -2));
            heard = Nv120.tv(c, "", 14f, th.fg2, false);
            heard.setGravity(Gravity.CENTER);
            heard.setPadding(dp(c, 28), dp(c, 6), dp(c, 28), 0);
            heard.setMaxLines(6); heard.setEllipsize(TextUtils.TruncateAt.END);   // 1.11: room for the Salin hint
            col.addView(heard, new LinearLayout.LayoutParams(-1, -2));

            stopBtn = Nv120Pl.pill(c, th, t("rc146_stop"), false);
            stopBtn.setVisibility(GONE);
            stopBtn.setOnClickListener(new OnClickListener() { public void onClick(View v) { stopAndSearch(); } });
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
            sl.gravity = Gravity.CENTER_HORIZONTAL; sl.topMargin = dp(c, 12);
            col.addView(stopBtn, sl);
            cancelBtn = Nv120Pl.pill(c, th, Nv147Rc.t("rc148_cancel"), false);
            cancelBtn.setVisibility(GONE);
            cancelBtn.setOnClickListener(new OnClickListener() { public void onClick(View v) { cancelSay(); } });
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
            cl.gravity = Gravity.CENTER_HORIZONTAL; cl.topMargin = dp(c, 8);
            col.addView(cancelBtn, cl);

            ambientCard = modeCard(c, Glyph.WAVES, t("rc146_ambient"), t("rc146_ambient_sub"), true, new OnClickListener() {
                public void onClick(View v) { start(1); } });
            singCard = modeCard(c, Glyph.MIC, t("rc146_sing"), t("rc147_sing_sub"), false, new OnClickListener() {
                public void onClick(View v) { start(2); } });
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
            al.leftMargin = al.rightMargin = dp(c, 20); al.topMargin = dp(c, 20);
            col.addView(ambientCard, al);
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2);
            gl.leftMargin = gl.rightMargin = dp(c, 20); gl.topMargin = dp(c, 10);
            col.addView(singCard, gl);

            // "atau" divider
            LinearLayout or = new LinearLayout(c);
            or.setGravity(Gravity.CENTER_VERTICAL);
            or.addView(line(c), new LinearLayout.LayoutParams(0, dp(c, 1), 1f));
            TextView ot = Nv120.tv(c, t("rc146_or"), 13f, th.fg2, false);
            ot.setPadding(dp(c, 12), 0, dp(c, 12), 0);
            or.addView(ot);
            or.addView(line(c), new LinearLayout.LayoutParams(0, dp(c, 1), 1f));
            LinearLayout.LayoutParams orl = new LinearLayout.LayoutParams(-1, -2);
            orl.leftMargin = orl.rightMargin = dp(c, 28); orl.topMargin = dp(c, 18);
            col.addView(or, orl);

            // typed lyric field
            LinearLayout fr = new LinearLayout(c);
            fr.setGravity(Gravity.CENTER_VERTICAL);
            fr.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
            fr.setBackground(Nv120.box(th.card2, dp(c, 28), th.line, dp(c, 1)));
            Glyph sg = new Glyph(c, Glyph.SEARCH, th.fg2);
            LinearLayout.LayoutParams sgl = new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)); sgl.leftMargin = dp(c, 10);
            fr.addView(sg, sgl);
            field = new EditText(c);
            field.setSingleLine(true);
            field.setHint(t("rc146_type_hint"));
            field.setTextColor(th.fg); field.setHintTextColor(th.fg2);
            field.setTextSize(15f);
            field.setBackground(null);
            field.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            field.setPadding(dp(c, 10), dp(c, 8), dp(c, 6), dp(c, 8));
            field.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                    if (id == EditorInfo.IME_ACTION_SEARCH || id == EditorInfo.IME_ACTION_DONE
                            || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER && e.getAction() == KeyEvent.ACTION_DOWN)) { typed(); return true; }
                    return false;
                }
            });
            fr.addView(field, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView go = Nv120Pl.pill(c, th, t("rc146_type_btn"), true);
            go.setOnClickListener(new OnClickListener() { public void onClick(View v) { typed(); } });
            fr.addView(go);
            LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-1, -2);
            fl.leftMargin = fl.rightMargin = dp(c, 20); fl.topMargin = dp(c, 14);
            col.addView(fr, fl);

            setOnApplyWindowInsetsListener(new OnApplyWindowInsetsListener() {
                public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets in) {
                    insetTop = in.getSystemWindowInsetTop(); insetBot = in.getSystemWindowInsetBottom(); pad(); return in;
                }
            });
            pad();
        }

        void pad() {
            Context c = getContext();
            int top = insetTop > 0 ? insetTop : Nv110Lib.statusBar(c);
            col.setPadding(0, top, 0, Math.max(insetBot, 0) + dp(c, 160));
        }

        View line(Context c) { View v = new View(c); v.setBackgroundColor(th.line); return v; }

        View modeCard(Context c, int glyph, String title, String sub, boolean primary, OnClickListener l) {
            LinearLayout r = new LinearLayout(c);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
            r.setBackground(primary ? Nv120.box(th.card2, dp(c, 22), th.acc, dp(c, 1.5f)) : Nv120.box(th.card, dp(c, 22), th.line, dp(c, 1)));
            FrameLayout ic = new FrameLayout(c);
            ic.setBackground(Nv120.box(primary ? th.acc : th.card2, dp(c, 22), 0, 0));
            Glyph g = new Glyph(c, glyph, primary ? th.onAcc : th.fg);
            FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(dp(c, 24), dp(c, 24)); gp.gravity = Gravity.CENTER;
            ic.addView(g, gp);
            r.addView(ic, new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)));
            LinearLayout tx = Nv120Pl.col(c);
            tx.addView(Nv120.tv(c, title, 16.5f, th.fg, true));
            TextView s = Nv120.tv(c, sub, 13f, th.fg2, false);
            tx.addView(s);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(c, 14);
            r.addView(tx, tl);
            Glyph ch = new Glyph(c, Glyph.CHEV, th.fg2);
            r.addView(ch, new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18)));
            r.setOnClickListener(l);
            return r;
        }

        // ---------------------------------------------------------- lifecycle
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            LIVE = new WeakReference<Panel>(this); // r7-qs
            requestApplyInsets();
            if (auto) {
                auto = false;
                postDelayed(new Runnable() { public void run() { if (isAttachedToWindow() && state == ST_IDLE) start(1); } }, 350);
            }
        }

        @Override protected void onDetachedFromWindow() { stopAll(); super.onDetachedFromWindow(); }

        @Override public void onWindowFocusChanged(boolean has) {
            super.onWindowFocusChanged(has);
            try { Nv147Rc.focus(this, has); } catch (Throwable ignored) {} // 1.10: back from Google/YouTube -> search
            if (has && pendingMode != 0) {
                int m = pendingMode;
                if (micOk()) { pendingMode = 0; start(m); }
            }
        }

        boolean micOk() {
            try { return getContext().checkSelfPermission("android.permission.RECORD_AUDIO") == PackageManager.PERMISSION_GRANTED; }
            catch (Throwable e) { return false; }
        }

        void goBack() {
            try { NavHostController n = nav(); if (n != null) { n.popBackStack(); return; } } catch (Throwable ignored) {}
            try { Activity a = NvCtx.activity(); if (a != null) a.onBackPressed(); } catch (Throwable ignored) {}
        }

        void stopAll() {
            try { Nv158Qs.notifyListening(getContext(), false); } catch (Throwable ignored) {} // r7-qs: tile state
            if (amb != null) { amb.cancel = true; amb = null; }
            if (speech != null) { speech.cancel(); speech = null; }
            orb.setActive(false);
            stopBtn.setVisibility(GONE);
            cancelBtn.setVisibility(GONE);
            if (state != ST_HANDOFF) state = ST_IDLE;
        }

        void setStatus(String s, String h) {
            status.setText(s);
            heard.setText(h == null ? "" : h);
        }

        // ---------------------------------------------------------- modes
        /** mode 1 = Dengar sekitar, 2 = Nyanyikan. */
        void start(int mode) {
            if (state == ST_AMBIENT || state == ST_CATCH || state == ST_SING || state == ST_BUSY || state == ST_SAY) return;
            if (mode == 2) { singChain(Nv146RcPure.STEP_GOOGLE); return; }
            if (mode == 3) { sayTitle(); return; }   // 1.11: after the mic permission prompt
            try { if (Nv159Qs.svcRunning) Nv159Qs.stopListening(getContext()); } catch (Throwable ignored) {} // r8-qs: panel takes the mic from the tile service
            if (!askMic(mode)) { try { Nv158Qs.notifyListening(getContext(), false); } catch (Throwable ignored) {} return; } // r7-qs: tile -> permission flow
            stopAll();
            state = ST_AMBIENT;
            orb.setActive(true);
            stopBtn.setVisibility(VISIBLE);
            setStatus(t("rc298_prompt"), Nv105T.f("rc146_listening", 0)); // 298 Google-style prompt
            final Ambient a = new Ambient(new AmbientCb() {
                public void level(final float l, final long ms) {
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        if (state != ST_AMBIENT) return;
                        orb.setLevel(l);
                        heard.setText(Nv105T.f("rc146_listening", (int) Math.min(12, ms / 1000 + 1)));
                    }});
                }
                public void done(String[] m, boolean cut) { ambientDone(m, cut); }
            });
            amb = a;
            Thread th = new Thread(a, "nv146-rc");
            th.setDaemon(true);
            th.start();
            try { Nv158Qs.notifyListening(getContext(), true); } catch (Throwable ignored) {} // r7-qs: tile state
        }

        boolean askMic(int mode) {
            if (micOk()) return true;
            pendingMode = mode;
            setStatus(t("rc146_mic"), null);
            try { Activity a = NvCtx.activity(); if (a != null) a.requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, REQ_MIC); } catch (Throwable ignored) {}
            return false;
        }

        void ambientDone(String[] m, boolean cut) {
            amb = null;
            if (!isAttachedToWindow()) return;
            if (m != null) {
                final String lbl = Nv146RcPure.label(m[0], m[1]);
                setStatus(Nv105T.f("rc146_found", lbl), t("rc146_opening"));
                orb.setActive(false);
                Nv146RcPure.Choice ch = Nv146RcPure.choose(m[0], m[1], null, null);
                finishSearch(ch.query, lbl, null, null);
                return;
            }
            if (cut) { finishSearch(null, null, null, null); return; }
            // no match: the mic is free now -> catch the lyrics still playing
            state = ST_CATCH;
            setStatus(t("rc298_prompt"), t("rc146_catch")); // 298
            runSpeech(false);
        }

        void runSpeech(final boolean singing) {
            speech = new Speech(getContext());
            boolean ok = speech.start(singing, new SpeechCb() {
                public void partial(String s) {
                    heard.setText(Nv105T.f("rc146_heard", s));
                    orb.setLevel(0.55f);
                }
                public void done(List<String> alts) {
                    speech = null;
                    if (!isAttachedToWindow()) return;
                    speechDone(alts);
                }
            });
            if (!ok) { speech = null; speechDone(new ArrayList<String>()); }
        }

        void speechDone(final List<String> alts) {
            if (alts == null || alts.isEmpty()) { finishSearch(null, null, null, null); return; }
            setStatus(t("rc146_searching"), Nv105T.f("rc146_heard", alts.get(0)));
            lookup(alts.get(0), alts, null);
        }

        /** Background LRCLIB, then search. text = best words, alts = speech alternatives (chips). */
        void lookup(final String text, final List<String> alts, final String typed) {
            state = ST_BUSY;
            orb.setActive(true);
            stopBtn.setVisibility(GONE);
            NvUtil.NET.execute(new Runnable() { public void run() {
                List<String[]> rows = new ArrayList<String[]>();
                try { rows = lrclib(text); } catch (Throwable e) { Log.w(TAG, "lookup", e); }
                final List<String[]> fr = rows;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    Nv146RcPure.Choice ch = Nv146RcPure.choose(null, null, typed, alts);
                    List<String> others = new ArrayList<String>();
                    if (alts != null) others.addAll(alts);
                    List<Nv146RcPure.Chip> chips = Nv146RcPure.chips(fr, others, ch.query);
                    String lbl = ch.query == null ? null : "\u201C" + ch.query + "\u201D";
                    finishSearch(ch.query, lbl, chips, null);
                }});
            }});
        }

        void finishSearch(String query, String label, List<Nv146RcPure.Chip> chips, String unused) {
            try { if (query != null && label != null) Nv158Qs.notifyResult(getContext(), label); else Nv158Qs.notifyListening(getContext(), false); } catch (Throwable ignored) {} // r7-qs: tile result/idle
            if (query != null) setStatus(t("rc146_opening"), heard.getText().toString());
            if (amb != null) { amb.cancel = true; amb = null; }
            if (speech != null) { speech.cancel(); speech = null; }
            orb.setActive(false);
            stopBtn.setVisibility(GONE);
            state = ST_IDLE;
            hideKb();
            go(query, chips, label);
        }

        void stopAndSearch() {
            if (state == ST_AMBIENT && amb != null) { amb.cut = true; stopBtn.setVisibility(GONE); setStatus(t("rc146_opening"), null); return; }
            if ((state == ST_CATCH || state == ST_SING || state == ST_SAY) && speech != null) { speech.stopNow(); return; }
        }

        // ---------------------------------------------------------- 1.11 (C): back from Google/YouTube, nothing copied
        /** In-app mic "Sebut judulnya": the spoken title goes straight to NovarioN search (no LRCLIB detour).
         *  Nothing heard / Batal / Back -> the empty Cari page with the field focused. */
        void sayTitle() {
            if (!isAttachedToWindow()) { Nv147Rc.searchPage(Nv147Rc.t("rc148_type")); return; }
            if (state == ST_AMBIENT || state == ST_CATCH || state == ST_SING || state == ST_BUSY || state == ST_SAY) return;
            if (!askMic(3)) return;
            stopAll();
            state = ST_SAY;
            orb.setActive(true);
            stopBtn.setVisibility(VISIBLE);
            cancelBtn.setVisibility(VISIBLE);
            setStatus(Nv147Rc.t("rc148_say"), Nv147Rc.t("rc148_say_ex"));
            speech = new Speech(getContext());
            boolean ok = speech.start(false, new SpeechCb() {
                public void partial(String s) {
                    if (state != ST_SAY) return;
                    heard.setText(Nv105T.f("rc146_heard", s));
                    orb.setLevel(0.55f);
                }
                public void done(List<String> alts) {
                    speech = null;
                    if (state != ST_SAY) return;          // cancelled meanwhile
                    sayDone(alts);
                }
            });
            if (!ok) { speech = null; sayDone(new ArrayList<String>()); }
        }

        void sayDone(List<String> alts) {
            String q = Nv147RcPure.sayQuery(alts);
            orb.setActive(false);
            stopBtn.setVisibility(GONE);
            cancelBtn.setVisibility(GONE);
            state = ST_IDLE;
            if (q == null) { Nv147Rc.searchPage(Nv147Rc.t("rc148_type")); return; }
            setStatus(t("rc146_opening"), "\u201C" + q + "\u201D");
            Nv147Rc.results(q, "\u201C" + q + "\u201D", Nv147RcPure.sayChips(alts, q));
        }

        void cancelSay() {
            if (speech != null) { speech.cancel(); speech = null; }
            orb.setActive(false);
            stopBtn.setVisibility(GONE);
            cancelBtn.setVisibility(GONE);
            state = ST_IDLE;
            Nv147Rc.searchPage(Nv147Rc.t("rc148_type"));
        }

        // ---------------------------------------------------------- Nyanyikan: hand-off chain
        void singChain(int step) {
            stopAll();
            Context c = getContext();
            if (step == Nv146RcPure.STEP_GOOGLE) {
                Intent i = new Intent(Nv146RcPure.ACT_GOOGLE_MUSIC);
                if (launch(i)) { handedOff(t("rc147_google")); return; }
                step = Nv146RcPure.nextStep(step);
            }
            if (step == Nv146RcPure.STEP_YT) {
                Intent i = new Intent(Intent.ACTION_SEARCH);
                i.setPackage(Nv146RcPure.PKG_YT);
                i.putExtra(SearchManager.QUERY, "");
                i.putExtra("query", "");
                if (launch(i)) { handedOff(t("rc147_yt")); return; }
                Intent j = c.getPackageManager().getLaunchIntentForPackage(Nv146RcPure.PKG_YT);
                if (j != null && launch(j)) { handedOff(t("rc147_yt")); return; }
                step = Nv146RcPure.nextStep(step);
            }
            // STEP_OWN: our own speech-to-text on the singing -> in-app search (never rejects)
            if (!askMic(2)) return;
            state = ST_SING;
            orb.setActive(true);
            stopBtn.setVisibility(VISIBLE);
            setStatus(t("rc146_own"), t("rc146_sing_now"));
            runSpeech(true);
        }

        /** startActivity guarded by try/catch (works without <queries>: no resolveActivity needed). */
        boolean launch(Intent i) {
            try {
                Activity a = NvCtx.activity();
                if (a != null) a.startActivity(i);
                else { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); getContext().startActivity(i); }
                return true;
            } catch (ActivityNotFoundException e) {
                return false;
            } catch (Throwable e) {
                Log.w(TAG, "launch " + i.getAction(), e);
                return false;
            }
        }

        void handedOff(String msg) {
            state = ST_HANDOFF;
            try { Nv147Rc.markHandoff(getContext()); } catch (Throwable ignored) {}
            setStatus(msg, t("rc147_share_hint"));
        }

        // ---------------------------------------------------------- typed lyrics
        void typed() {
            String s = field.getText() == null ? "" : field.getText().toString().trim();
            if (s.isEmpty()) { field.requestFocus(); return; }
            if (state == ST_BUSY) return;
            stopAll();
            hideKb();
            setStatus(t("rc146_searching"), "\u201C" + s + "\u201D");
            lookup(s, new ArrayList<String>(), s);
        }

        void hideKb() {
            try {
                InputMethodManager im = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                if (im != null) im.hideSoftInputFromWindow(field.getWindowToken(), 0);
            } catch (Throwable ignored) {}
        }
    }

    // ================================================================== listening orb (Canvas, ~30 fps only while active)
    static final class Orb extends View {
        final Nv120.Th th;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean active;
        float level, shown;
        long t0 = SystemClock.uptimeMillis();
        long lastFrame;

        Orb(Context c, Nv120.Th th) { super(c); this.th = th; setClickable(true); setLayerType(LAYER_TYPE_SOFTWARE, null); } // 298 shadow glow

        void setActive(boolean a) { active = a; if (!a) level = 0; invalidate(); }
        void setLevel(float l) { level = l; if (!active) invalidate(); }

        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f, R = Math.min(w, h) / 2f;
            float tm = (SystemClock.uptimeMillis() - t0) / 1000f;
            shown = (float) Nv168QsPure.smoothLevel(shown, level);
            if (active) { drawBars298(cv, cx, cy, R); return; } // 298 Google-style bars
            int acc = th.acc;
            // expanding rings
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(getContext(), 2));
            int rings = 3;
            for (int i = 0; i < rings; i++) {
                float ph = active ? ((tm * 0.55f + i / (float) rings) % 1f) : (i + 1) / (float) (rings + 1);
                float r = R * (0.42f + 0.56f * ph);
                int a = (int) ((active ? (1f - ph) * 150 : 40) * (0.6f + 0.4f * shown));
                p.setColor((acc & 0x00FFFFFF) | (Math.max(0, Math.min(255, a)) << 24));
                cv.drawCircle(cx, cy, r, p);
            }
            // glow
            float core = R * (0.40f + (active ? 0.05f * (float) Math.sin(tm * 3.2f) + 0.10f * shown : 0f));
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(cx, cy, core * 1.7f, new int[]{(acc & 0x00FFFFFF) | 0x66000000, (acc & 0x00FFFFFF)},
                    null, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, core * 1.7f, p);
            p.setShader(new RadialGradient(cx - core * 0.3f, cy - core * 0.35f, core * 1.3f,
                    new int[]{Nv120.mix(acc, 0xFFFFFFFF, 0.35f), acc, Nv120.mix(acc, 0xFF000000, 0.35f)}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, core, p);
            p.setShader(null);
            // mic glyph
            int on = th.onAcc;
            Glyph.draw(cv, p, Glyph.MIC, on, cx - core * 0.45f, cy - core * 0.45f, core * 0.9f);
            // level bars under the mic while active
            if (active) {
                p.setStyle(Paint.Style.FILL);
                p.setColor((on & 0x00FFFFFF) | 0xCC000000);
                float bw = core * 0.07f, gap = core * 0.06f, base = cy + core * 0.62f;
                for (int i = -2; i <= 2; i++) {
                    float k = 0.35f + 0.65f * (float) Math.abs(Math.sin(tm * 6f + i * 1.3f)) * (0.3f + shown);
                    float bh = core * 0.22f * k;
                    float x = cx + i * (bw + gap) - bw / 2f;
                    cv.drawRoundRect(new RectF(x, base - bh, x + bw, base), bw / 2f, bw / 2f, p);
                }
                long now = SystemClock.uptimeMillis();
                long wait = Math.max(0, Nv157Mode.frameDelay(33) - (now - lastFrame));   // r19-perf: Efisien half
                lastFrame = now + wait;
                postInvalidateDelayed(wait);
            }
        }
        /** 298: blue glow + vertical bars, length = real mic amplitude
         *  (Ambient RMS via setLevel; speech partials bump it). */
        void drawBars298(Canvas cv, float cx, float cy, float R) {
            long t = SystemClock.uptimeMillis() - t0;
            float glowR = R * (0.72f + 0.28f * shown);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(cx, cy, glowR,
                    new int[]{0x662E7CF6, 0x334D9FFF, 0x00000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, glowR, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFFFFFFFF);
            float dens = getResources().getDisplayMetrics().density;
            float barW = 9f * dens, gap = 17f * dens, maxH = R * 1.05f;
            p.setStrokeWidth(barW);
            p.setShadowLayer(22f, 0f, 0f, 0xCC4D9FFF);
            float total = gap * (Nv168QsPure.BARS - 1);
            for (int i = 0; i < Nv168QsPure.BARS; i++) {
                float x = cx - total / 2f + gap * i;
                float half = (float) (maxH * Nv168QsPure.levelBarHeight(i, t, shown)) / 2f;
                if (half < barW / 2f) half = barW / 2f;
                cv.drawLine(x, cy - half, x, cy + half, p);
            }
            p.clearShadowLayer();
            level *= 0.92f; // decay between real updates, never stuck loud
            long now = SystemClock.uptimeMillis();
            long wait = Math.max(0, Nv157Mode.frameDelay(33) - (now - lastFrame));
            lastFrame = now + wait;
            postInvalidateDelayed(wait);
        }
    }

    // ================================================================== small vector glyphs (no emoji)
    static final class Glyph extends View {
        static final int BACK = 0, MIC = 1, WAVES = 2, SEARCH = 3, CHEV = 4;
        final int kind; final int color;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(Context c, int kind, int color) { super(c); this.kind = kind; this.color = color; }

        @Override protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth() - getPaddingLeft() - getPaddingRight(), getHeight() - getPaddingTop() - getPaddingBottom());
            draw(cv, p, kind, color, getPaddingLeft(), getPaddingTop(), s);
        }

        /** 24-unit grid scaled to s px at (x, y). */
        static void draw(Canvas cv, Paint p, int kind, int color, float x, float y, float s) {
            float u = s / 24f;
            p.setShader(null);
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.5f, 2.1f * u));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            Path path = new Path();
            switch (kind) {
                case BACK:
                    path.moveTo(x + 15 * u, y + 5 * u); path.lineTo(x + 8 * u, y + 12 * u); path.lineTo(x + 15 * u, y + 19 * u);
                    cv.drawPath(path, p); break;
                case CHEV:
                    path.moveTo(x + 9 * u, y + 5 * u); path.lineTo(x + 16 * u, y + 12 * u); path.lineTo(x + 9 * u, y + 19 * u);
                    cv.drawPath(path, p); break;
                case MIC:
                    cv.drawRoundRect(new RectF(x + 9 * u, y + 3 * u, x + 15 * u, y + 15 * u), 3 * u, 3 * u, p);
                    cv.drawArc(new RectF(x + 5.5f * u, y + 7.5f * u, x + 18.5f * u, y + 18.5f * u), 0, 180, false, p);
                    cv.drawLine(x + 12 * u, y + 18.5f * u, x + 12 * u, y + 21.5f * u, p);
                    cv.drawLine(x + 8.5f * u, y + 21.5f * u, x + 15.5f * u, y + 21.5f * u, p);
                    break;
                case WAVES:
                    float[] hs = {5, 10, 16, 10, 5};
                    for (int i = 0; i < 5; i++) {
                        float cx = x + (4 + i * 4) * u, hh = hs[i] * u / 2f;
                        cv.drawLine(cx, y + 12 * u - hh, cx, y + 12 * u + hh, p);
                    }
                    break;
                case SEARCH:
                    cv.drawCircle(x + 10.5f * u, y + 10.5f * u, 6 * u, p);
                    cv.drawLine(x + 15 * u, y + 15 * u, x + 20 * u, y + 20 * u, p);
                    break;
                default: break;
            }
        }
    }

    // ================================================================== results page: "Pilihan pencarian suara" chip row
    static final Function1 CHIP_FACTORY = new Function1() { public Object invoke(Object o) { ChipRow r = new ChipRow((Context) o); r.bind(Nv105Lyrics.query); return r; } };
    static final Function1 CHIP_UPDATE = new Function1() { public Object invoke(Object o) { try { ((ChipRow) o).bind(Nv105Lyrics.query); } catch (Throwable ignored) {} return Unit.INSTANCE; } };

    /** LazyList item "nv146_rc_chips" in OnlineSearchResult (patch146_rc.py), always added; empty (0 px) outside a session. */
    public static final ComposableLambdaImpl CHIPS = new ComposableLambdaImpl(true, 0x4e5d1146, new Function3() {
        public Object invoke(Object scope, Object composer, Object flags) {
            AndroidView_androidKt.AndroidView(CHIP_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), CHIP_UPDATE, (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    });

    static final class ChipRow extends LinearLayout {
        String boundQ; long boundAt = -1;
        ChipRow(Context c) { super(c); setOrientation(VERTICAL); }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); boundAt = -1; bind(Nv105Lyrics.query); }

        void bind(String q) {
            long at = S_AT;
            if (q != null && q.equals(boundQ) && at == boundAt) return;
            boundQ = q; boundAt = at;
            removeAllViews();
            setPadding(0, 0, 0, 0);
            List<Nv146RcPure.Chip> chips = S_CHIPS;
            if (!Nv146RcPure.showChips(S_QUERIES, q, System.currentTimeMillis() - at) || chips == null || chips.size() < 1) return;
            Context c = getContext();
            Nv120.Th th = Nv120.th(c);
            setPadding(dp(c, 16), dp(c, 10), 0, dp(c, 6));
            TextView h = Nv120.tv(c, t("rc146_chips"), 13.5f, th.accFg, true);
            addView(h);
            HorizontalScrollView hs = new HorizontalScrollView(c);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout row = new LinearLayout(c);
            row.setPadding(0, dp(c, 8), dp(c, 16), dp(c, 4));
            String cur = Nv146RcPure.norm(q);
            for (final Nv146RcPure.Chip ch : chips) {
                boolean sel = Nv146RcPure.norm(ch.query).equals(cur);
                TextView b = Nv120.tv(c, ch.label, 14f, sel ? th.onAcc : th.fg, sel);
                b.setSingleLine(true); b.setEllipsize(TextUtils.TruncateAt.END);
                b.setMaxWidth(dp(c, 260));
                b.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
                b.setBackground(sel ? Nv120.box(th.acc, dp(c, 18), 0, 0) : Nv120.box(th.card2, dp(c, 18), th.line, dp(c, 1)));
                if (!sel) b.setOnClickListener(new OnClickListener() { public void onClick(View v) { openResults(nav(), ch.query); } });
                LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.rightMargin = dp(c, 8);
                row.addView(b, l);
            }
            hs.addView(row);
            addView(hs, new LayoutParams(-1, -2));
        }
    }
}
