package com.novarion.app.nv;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import com.metrolist.music.db.entities.LyricsEntity;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.lyrics.LyricsEntry;
import com.metrolist.music.lyrics.LyricsTranslationHelper;
import com.metrolist.music.playback.MusicService;
import com.metrolist.music.ui.component.LyricsListItem;
import com.metrolist.music.viewmodels.LyricsViewModel;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/**
 * NovarioN 1.22 (vc22) task 5 — the lyrics sheet's effects in the vinyl lyrics panel.
 *
 * The panel uses the app's own lyrics processing (com.metrolist.music.viewmodels.LyricsViewModel.processLyrics — the
 * same as the app's lyrics screen) so these sheet settings apply to it too:
 *  - Romanisasi lirik lagu saat ini (SongEntity.romanizeLyrics) + romanization languages / "as main" / Cyrillic by line
 *  - Tampilkan indikator interval (LyricsListItem.Indicator rows -> "• • •" line during long instrumental gaps)
 *  - Terjemahan lirik AI (LyricsTranslationHelper.hasActiveTranslations): the stored translation of the LyricsEntity when
 *    it matches the chosen language + mode, else LyricsTranslationHelper.translateLyrics on the panel's entries (same
 *    provider / key / model prefs as the app; it saves into the database like the lyrics screen does)
 *  - Ubah / Muat ulang / Sumber lirik: the LyricsEntity changes -> the panel reloads (Nv145PlView compares a content key)
 *  - Waktu lirik: offset applied by the caller (Nv151Ly.offsetMs()).
 * "Ikuti posisi agen" is NOT applied: Nova asked for exactly centre-aligned lyrics in this panel.
 */
final class Nv151LyFx {
    static final String TAG = "Nv151LyFx";

    static final class Row { long t; String main; String sub; String tr; boolean ind; } // r14-locklyr: tr = translation only

    LyricsViewModel vm;
    String procSig, transReq, rowsSig;
    String syncKey;   // r8-pl #6: lyrics+language+mode key last synced via loadTranslationsFromDatabase
    long transReqAt;   // r7-pl #13: when the current translation request was sent (retry rule)
    List<Row> rows;
    // r9-lyr S6: translation loading-animation state (Nv160LyrPure), one pending episode per key
    int loadState = Nv160LyrPure.HIDE;
    String loadKey;
    long loadSince, loadLeftAt, loadFailAt;
    boolean loadSawTrans, loadDone;

    /** r9-lyr S6: Nv160LyrPure.HIDE / LOADING / FAILED for the Vinyl surfaces. */
    int loadState() { return loadState; }

    // prefs (refreshed off the main thread)
    volatile boolean interval, cyr, romanAsMain;
    volatile List<String> langs;
    volatile String tLang = "id", tMode = "Literal", aiProvider = "Google", orKey = "", orUrl = "https://openrouter.ai/api/v1/chat/completions",
            orModel = "google/gemini-2.5-flash-lite", dlKey = "", dlForm = "default", prompt = "";
    volatile long prefsGen;
    long prefsAt;
    long usedGen = -1;

    void refreshPrefs(final Context c) {
        long now = SystemClock.uptimeMillis();
        if (now - prefsAt < 2000 || c == null) return;
        prefsAt = now;
        final Context app = c.getApplicationContext();
        NvUtil.IMG.execute(new Runnable() { public void run() {
            try {
                boolean iv = b(app, "showIntervalIndicator", false), cy = b(app, "lyricsRomanizeCyrillicByLine", false), ram = b(app, "lyricsRomanizeAsMain", false);
                List<String> lg = Nv151LyPure.romanizeOn(NvPrefs.string(app, "lyricsRomanizeList"));
                String dl = "id";
                try { dl = com.metrolist.music.constants.PreferenceKeysKt.getDefaultTranslateLanguage(); } catch (Throwable ignored) {}
                String tl = s(app, "translateLanguage", dl), tm = s(app, "translateMode", "Literal"), ap = s(app, "aiProvider", "Google");
                String ok = s(app, "openRouterApiKey", ""), ou = s(app, "openRouterBaseUrl", orUrl), om = s(app, "openRouterModel", orModel);
                String dk = s(app, "deeplApiKey", ""), df = s(app, "deeplFormality", "default"), pr = s(app, "aiSystemPrompt", "");
                String sig = iv + "|" + cy + "|" + ram + "|" + lg + "|" + tl + "|" + tm + "|" + ap + "|" + ok.length() + "|" + ou + "|" + om + "|" + dk.length() + "|" + df + "|" + pr.length();
                String old = interval + "|" + cyr + "|" + romanAsMain + "|" + langs + "|" + tLang + "|" + tMode + "|" + aiProvider + "|" + orKey.length() + "|" + orUrl + "|" + orModel + "|" + dlKey.length() + "|" + dlForm + "|" + prompt.length();
                interval = iv; cyr = cy; romanAsMain = ram; langs = lg;
                tLang = tl; tMode = tm; aiProvider = ap; orKey = ok; orUrl = ou; orModel = om; dlKey = dk; dlForm = df; prompt = pr;
                if (!sig.equals(old)) prefsGen++;
            } catch (Throwable t) { Log.w(TAG, "prefs", t); }
        }});
    }

    static boolean b(Context c, String k, boolean d) { try { Boolean v = NvPrefs.bool(c, k); return v == null ? d : v; } catch (Throwable t) { return d; } }
    static String s(Context c, String k, String d) { try { String v = NvPrefs.string(c, k); return v == null ? d : v; } catch (Throwable t) { return d; } }

    List<String> enabledLangs() {
        List<String> l = langs;
        if (l != null) return l;
        List<String> out = new ArrayList<String>();
        try {
            for (Object o : com.metrolist.music.ui.screens.settings.RomanizationSettingsKt.defaultList) {
                if (o instanceof kotlin.Pair && Boolean.TRUE.equals(((kotlin.Pair) o).second)) out.add(String.valueOf(((kotlin.Pair) o).first));
            }
        } catch (Throwable ignored) {}
        return out;
    }

    void clear() { rows = null; rowsSig = null; procSig = null; transReq = null; transReqAt = 0; syncKey = null; loadReset(); }   // r8-pl #6 syncKey

    void loadReset() {   // r9-lyr S6
        loadState = Nv160LyrPure.HIDE; loadKey = null; loadSince = 0; loadLeftAt = 0; loadFailAt = 0;
        loadSawTrans = false; loadDone = false;
    }

    /** r9-lyr S6: advance the loading-animation episode; called from poll() with this poll's facts. */
    void loadStep(String key, boolean want, boolean anyTr) {
        long now = SystemClock.uptimeMillis();
        if (!want || anyTr || key == null) { loadReset(); return; }
        if (!key.equals(loadKey)) { loadReset(); loadKey = key; loadSince = now; }
        // 258: once FAILED is shown for this episode it stays for its full
        // window, then hides for good. Before, a duplicate caller restarting
        // translation flipped status back to Translating and decide() showed
        // "Menerjemahkan…" again seconds after "Terjemahan gagal" — the
        // cycle in Nova's video. A later backoff retry that succeeds still
        // lands via anyTr above; a retry in progress stays silent.
        if (loadFailAt != 0) {
            if (now - loadFailAt < Nv160LyrPure.FAIL_SHOW_MS) { loadState = Nv160LyrPure.FAILED; return; }
            loadDone = true; loadState = Nv160LyrPure.HIDE; return;
        }
        int st = Nv160Lyr.statusKind();
        if (st == Nv160LyrPure.ST_TRANSLATING) { loadSawTrans = true; loadLeftAt = 0; }
        else if (loadSawTrans && loadLeftAt == 0) loadLeftAt = now;
        int s = Nv160LyrPure.decide(true, false, st, now - loadSince, loadSawTrans,
                loadLeftAt == 0 ? -1 : now - loadLeftAt, loadFailAt == 0 ? -1 : now - loadFailAt, loadDone);
        if (s == Nv160LyrPure.FAILED && loadFailAt == 0) loadFailAt = now;
        if (s == Nv160LyrPure.HIDE && loadFailAt != 0) loadDone = true;   // failure shown, now expire for this episode
        loadState = s;
    }

    /**
     * Main thread, from the panel (~every 300 ms while it is open). raw = LyricsEntity text (null = none / not from the
     * app's lyrics). Returns true if the rows changed (the panel relayouts). rows == null -> caller keeps its own plain model.
     */
    boolean poll(Context c, String key, String raw, LyricsEntity le, String songId) {
        Nv159Pl.ensureStarted();   // r8-pl #6: collect sheet-toggle triggers before the sheet can open
        refreshPrefs(c);
        if (raw == null || Nv121Lrc.notFound(raw)) {
            // 207: wanted but no lyrics text yet — still run the loading /
            // failed episode so the tap is never silent (.. menerjemahkan,
            // then an honest failure pill), instead of clear() hiding it
            boolean want0 = Nv159Pl.latchedFor(songId);
            try { want0 = want0 || Boolean.TRUE.equals(
                    LyricsTranslationHelper.hasActiveTranslations.getValue()); }
            catch (Throwable ignored) {}
            if (Nv159Pl.clearedFor(songId)) want0 = false;   // 238 explicit OFF
            boolean ch = rows != null;
            if (ch) { rows = null; rowsSig = null; }
            loadStep(key + "|" + tLang + "|" + tMode, want0, false);
            return ch;
        }
        try {
            if (vm == null) vm = new LyricsViewModel();
            boolean iv = interval, cy = cyr;
            List<String> lg = enabledLangs();
            String ps = key + "|" + iv + "|" + cy + "|" + lg;
            if (!ps.equals(procSig)) {
                procSig = ps; transReq = null;
                vm.processLyrics(raw, lg, cy, iv);
                return false;   // results arrive asynchronously
            }
            Object ml = vm.mergedLyricsList.getValue(), ll = vm.lines.getValue();
            if (!(ml instanceof List) || !(ll instanceof List)) return false;
            List merged = (List) ml, lines = (List) ll;
            boolean songRoman = false;
            try { Song s = Nv151Ly.song(); songRoman = s != null && s.song != null && s.song.romanizeLyrics; } catch (Throwable ignored) {}
            // 250-F: lyricsRomanizeAsMain no longer splits main/sub here; the
            // toggle itself decides (main romanized, translation below it).
            // translations
            IdentityHashMap<Object, String> tr = new IdentityHashMap<Object, String>();
            boolean active = false;
            try { active = Boolean.TRUE.equals(LyricsTranslationHelper.hasActiveTranslations.getValue()); } catch (Throwable ignored) {}
            // r8-pl #6: hasActiveTranslations alone is a chicken-and-egg in Vinyl — it only turns true
            // after translateLyrics/loadTranslationsFromDatabase runs, and the sheet toggle ON only
            // emits manualTrigger, whose only collectors are the original lyrics compositions (absent
            // under the Vinyl overlay). So also want translation when the user tapped the toggle for
            // this song (Nv159Pl latch) or a stored translation exists, and sync the DB state once
            // per key like the original view (keeps the sheet toggle + per-line flows honest).
            boolean latched = Nv159Pl.latchedFor(songId);   // 207: works without entity too
            boolean cleared = Nv159Pl.clearedFor(songId);
            boolean stored = le != null && Nv159PlPure.storedUsable(Nv159PlPure.storedMatches(le.translatedLyrics,
                    le.translationLanguage, le.translationMode, tLang, tMode), cleared);
            String sk = key + "|" + tLang + "|" + tMode;
            if (le != null && Nv159PlPure.shouldSyncDb(syncKey, sk, latched, cleared)) {
                syncKey = sk;
                try {
                    LyricsTranslationHelper.loadTranslationsFromDatabase(new ArrayList(lines), le, tLang, tMode);
                    active = Boolean.TRUE.equals(LyricsTranslationHelper.hasActiveTranslations.getValue());
                } catch (Throwable t) { Log.w(TAG, "loadTr", t); }
            }
            if (cleared && active) {   // 238: auto-load flipped it on after OFF; flip back, menu stays honest
                try { LyricsTranslationHelper._hasActiveTranslations.setValue(Boolean.FALSE); } catch (Throwable ignored) {}
                active = false;
            }
            boolean want = !cleared && Nv159PlPure.wantTranslation(active, latched, stored);   // 238
            if (want) {
                // r7-pl #13: the original lyrics composition sets this false on dispose (e.g. leaving the
                // Audio lyrics page for Vinyl), which makes the helper drop in-flight results. The vinyl
                // panel/quick lyrics are a lyrics view too, so keep it asserted while translation is on.
                try { LyricsTranslationHelper.isCompositionActive = true; } catch (Throwable ignored) {}
                translations(c, le, lines, key, tr, songId);
            }
            // r9-lyr S6: loading animation while wanted and nothing has arrived yet (honest stop
            // on Error / empty result / never-started / cap, via Nv160LyrPure)
            boolean anyTr = !tr.isEmpty();
            if (!anyTr && want) {
                for (Object o : lines) {
                    if (o instanceof LyricsEntry) {
                        LyricsEntry e = (LyricsEntry) o;
                        Object v = e.translatedTextFlow == null ? null : e.translatedTextFlow.getValue();
                        if (v != null && !v.toString().trim().isEmpty()) { anyTr = true; break; }
                    }
                }
            }
            loadStep(key + "|" + tLang + "|" + tMode, want, anyTr);
            // rows
            List<Row> out = new ArrayList<Row>();
            StringBuilder sig = new StringBuilder();
            for (Object it : merged) {
                if (it instanceof LyricsListItem.Line) {
                    LyricsEntry e = ((LyricsListItem.Line) it).entry;
                    if (e == null || e == LyricsEntry.HEAD_LYRICS_ENTRY) continue;
                    Row r = new Row();
                    r.t = e.time;
                    String main = e.text == null ? "" : e.text;
                    String rom = null;
                    if (songRoman) { Object o = e.romanizedTextFlow == null ? null : e.romanizedTextFlow.getValue(); if (o != null && !o.toString().trim().isEmpty()) rom = o.toString(); }
                    // 250-F (Nova 14:37): the main line follows the romanization
                    // toggle, per line and per segment. The app's romanizer has
                    // no Arabic/Greek/Hebrew/Thai and detects per song, so a
                    // Darija+French line kept its Arabic script (rom == null)
                    // and even a present rom can leave mixed segments behind.
                    // Prefer the app's rom (Japanese/Chinese readings), then
                    // romanize whatever non-Latin segments remain in it.
                    if (songRoman) main = Nv250Rom.romanize(rom != null ? rom : main);
                    String t = tr.get(e);
                    if (t == null && want) { Object o = e.translatedTextFlow == null ? null : e.translatedTextFlow.getValue(); if (o != null && !o.toString().trim().isEmpty()) t = o.toString(); }   // r8-pl #6: want, not only active
                    // 250-F: a translation may keep original-script words
                    // (mixed Darija/French source); with the toggle on it must
                    // not leave the original script behind either. Display
                    // only — the stored translation is not modified.
                    if (songRoman && t != null) t = Nv250Rom.romanize(t);
                    r.main = main;
                    r.tr = t; // r14-locklyr
                    r.sub = t;   // 250-F: main is already romanized; no duplicate rom sub-line
                    out.add(r);
                    sig.append(r.t).append(main.hashCode()).append(r.sub == null ? 0 : r.sub.hashCode()).append(',');
                } else if (it instanceof LyricsListItem.Indicator) {
                    Row r = new Row();
                    r.t = ((LyricsListItem.Indicator) it).gapStartMs;
                    r.main = "\u2022 \u2022 \u2022"; r.ind = true;
                    out.add(r);
                    sig.append('i').append(r.t).append(',');
                }
            }
            if (out.isEmpty()) return false;
            String s = sig.toString();
            if (s.equals(rowsSig)) return false;
            rowsSig = s; rows = out;
            return true;
        } catch (Throwable t) { Log.w(TAG, "poll", t); return false; }
    }

    // 258: shared request guard across ALL Nv151LyFx instances (Vinyl player
    // fx + lock-pill fx each have their own transReq, so both sent requests;
    // LyricsTranslationHelper.translateLyrics cancels the previous job and
    // clears every translated line on each call, so the two callers kept
    // killing each other's request — repeated failure, pill cycling, and
    // wasted network on the same weak link the stream was starving on).
    static String sharedReq;
    static long sharedAt, sharedCountedAt;
    static int sharedFails;

    void translations(Context c, LyricsEntity le, List lines, String key, IdentityHashMap<Object, String> tr, String songId) {
        try {
            List<String> texts = new ArrayList<String>();
            for (Object o : lines) texts.add(o instanceof LyricsEntry ? ((LyricsEntry) o).text : null);
            String[] st = null;
            if (le != null && tLang.equals(le.translationLanguage) && tMode.equals(le.translationMode))
                st = Nv151LyPure.mapStored(texts, le.translatedLyrics);
            if (st != null) {
                for (int i = 0; i < st.length && i < lines.size(); i++) if (st[i] != null) tr.put(lines.get(i), st[i]);
                return;
            }
            String req = key + "|" + tLang + "|" + tMode + "|" + aiProvider + "|" + prefsGen;
            // r7-pl #13: a request whose results never arrived (dropped by the helper, see poll) is retried
            // after 45 s instead of being blocked forever by the one-shot guard.
            boolean anyTr = false;
            for (Object o : lines) {
                if (o instanceof LyricsEntry) {
                    LyricsEntry e = (LyricsEntry) o;
                    Object v = e.translatedTextFlow == null ? null : e.translatedTextFlow.getValue();
                    if (v != null && !v.toString().trim().isEmpty()) { anyTr = true; break; }
                }
            }
            if (lines.isEmpty()) return;
            // 258: success resets the shared failure count for this request.
            if (anyTr && req.equals(sharedReq)) { sharedFails = 0; sharedCountedAt = 0; }
            // 258: count a finished-with-error attempt once, for backoff.
            int st258 = Nv160Lyr.statusKind();
            if (req.equals(sharedReq) && sharedAt > 0 && sharedCountedAt != sharedAt
                    && (st258 == Nv160LyrPure.ST_ERROR
                        || (st258 != Nv160LyrPure.ST_TRANSLATING && !anyTr
                            && SystemClock.uptimeMillis() - sharedAt > 20000L))) {
                sharedCountedAt = sharedAt;
                sharedFails++;
                Log.w(TAG, "258 translation failed x" + sharedFails
                        + ", next retry in " + Nv258SerakPure.translationBackoffMs(sharedFails) + "ms");
            }
            // 258: shared gate — never cancel an in-flight request, never
            // resend inside the backoff window (45s -> 90s -> 180s -> 300s).
            // The stored-translation path above is unaffected (cache hit
            // returns before here), and a different song/language/mode/
            // provider is a different req and goes immediately.
            if (!Nv258SerakPure.mayRequestTranslation(req, sharedReq, sharedAt,
                    req.equals(sharedReq) ? sharedFails : 0,
                    st258 == Nv160LyrPure.ST_TRANSLATING, SystemClock.uptimeMillis())) return;
            if (req.equals(transReq) && !Nv158PlPure.shouldRetry(transReqAt, SystemClock.uptimeMillis(), anyTr)) return;
            String apiKey = "Google".equals(aiProvider) ? "keyless" : ("DeepL".equals(aiProvider) ? dlKey : orKey);
            MusicService s = Nv119Menu.service();
            com.metrolist.music.db.MusicDatabase db = s == null ? null : s.database;
            if (db == null) return;   // r7-pl #13: do not mark the request sent when nothing was sent
            transReq = req;
            transReqAt = SystemClock.uptimeMillis();
            if (!req.equals(sharedReq)) { sharedReq = req; sharedFails = 0; sharedCountedAt = 0; }
            sharedAt = transReqAt;
            if (le != null) songId = le.id;   // 207
            // the helper only publishes results while a lyrics view is composed; the vinyl panel is our lyrics view
            LyricsTranslationHelper.isCompositionActive = true;
            LyricsTranslationHelper.translateLyrics(new ArrayList(lines), tLang, apiKey, orUrl, orModel, tMode,
                    androidx.lifecycle.ViewModelKt.getViewModelScope(vm), c, aiProvider, dlKey, dlForm, songId == null ? "" : songId, db, prompt);
        } catch (Throwable t) { Log.w(TAG, "translate", t); }
    }
}
