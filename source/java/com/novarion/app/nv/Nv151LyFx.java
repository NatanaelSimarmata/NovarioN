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


final class Nv151LyFx {
    static final String TAG = "Nv151LyFx";

    static final class Row { long t; String main; String sub; String tr; boolean ind; }

    LyricsViewModel vm;
    String procSig, transReq, rowsSig;
    String syncKey;
    long transReqAt;
    List<Row> rows;

    int loadState = Nv160LyrPure.HIDE;
    String loadKey;
    long loadSince, loadLeftAt, loadFailAt;
    boolean loadSawTrans, loadDone;


    int loadState() { return loadState; }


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

    void clear() { rows = null; rowsSig = null; procSig = null; transReq = null; transReqAt = 0; syncKey = null; loadReset(); }

    void loadReset() {
        loadState = Nv160LyrPure.HIDE; loadKey = null; loadSince = 0; loadLeftAt = 0; loadFailAt = 0;
        loadSawTrans = false; loadDone = false;
    }


    void loadStep(String key, boolean want, boolean anyTr) {
        long now = SystemClock.uptimeMillis();
        if (!want || anyTr || key == null) { loadReset(); return; }
        if (!key.equals(loadKey)) { loadReset(); loadKey = key; loadSince = now; }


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
        if (s == Nv160LyrPure.HIDE && loadFailAt != 0) loadDone = true;
        loadState = s;
    }


    boolean poll(Context c, String key, String raw, LyricsEntity le, String songId) {
        Nv159Pl.ensureStarted();
        refreshPrefs(c);
        if (raw == null || Nv121Lrc.notFound(raw)) {


            boolean want0 = Nv159Pl.latchedFor(songId);
            try { want0 = want0 || Boolean.TRUE.equals(
                    LyricsTranslationHelper.hasActiveTranslations.getValue()); }
            catch (Throwable ignored) {}
            if (Nv159Pl.clearedFor(songId)) want0 = false;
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
                return false;
            }
            Object ml = vm.mergedLyricsList.getValue(), ll = vm.lines.getValue();
            if (!(ml instanceof List) || !(ll instanceof List)) return false;
            List merged = (List) ml, lines = (List) ll;
            boolean songRoman = false;
            try { Song s = Nv151Ly.song(); songRoman = s != null && s.song != null && s.song.romanizeLyrics; } catch (Throwable ignored) {}


            IdentityHashMap<Object, String> tr = new IdentityHashMap<Object, String>();
            boolean active = false;
            try { active = Boolean.TRUE.equals(LyricsTranslationHelper.hasActiveTranslations.getValue()); } catch (Throwable ignored) {}


            boolean latched = Nv159Pl.latchedFor(songId);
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
            if (cleared && active) {
                try { LyricsTranslationHelper._hasActiveTranslations.setValue(Boolean.FALSE); } catch (Throwable ignored) {}
                active = false;
            }
            boolean want = !cleared && Nv159PlPure.wantTranslation(active, latched, stored);
            if (want) {


                try { LyricsTranslationHelper.isCompositionActive = true; } catch (Throwable ignored) {}
                translations(c, le, lines, key, tr, songId);
            }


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


                    if (songRoman) main = Nv250Rom.romanize(rom != null ? rom : main);
                    String t = tr.get(e);
                    if (t == null && want) { Object o = e.translatedTextFlow == null ? null : e.translatedTextFlow.getValue(); if (o != null && !o.toString().trim().isEmpty()) t = o.toString(); }


                    if (songRoman && t != null) t = Nv250Rom.romanize(t);
                    r.main = main;
                    r.tr = t;
                    r.sub = t;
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


            boolean anyTr = false;
            for (Object o : lines) {
                if (o instanceof LyricsEntry) {
                    LyricsEntry e = (LyricsEntry) o;
                    Object v = e.translatedTextFlow == null ? null : e.translatedTextFlow.getValue();
                    if (v != null && !v.toString().trim().isEmpty()) { anyTr = true; break; }
                }
            }
            if (lines.isEmpty()) return;

            if (anyTr && req.equals(sharedReq)) { sharedFails = 0; sharedCountedAt = 0; }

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


            if (!Nv258SerakPure.mayRequestTranslation(req, sharedReq, sharedAt,
                    req.equals(sharedReq) ? sharedFails : 0,
                    st258 == Nv160LyrPure.ST_TRANSLATING, SystemClock.uptimeMillis())) return;
            if (req.equals(transReq) && !Nv158PlPure.shouldRetry(transReqAt, SystemClock.uptimeMillis(), anyTr)) return;
            String apiKey = "Google".equals(aiProvider) ? "keyless" : ("DeepL".equals(aiProvider) ? dlKey : orKey);
            MusicService s = Nv119Menu.service();
            com.metrolist.music.db.MusicDatabase db = s == null ? null : s.database;
            if (db == null) return;
            transReq = req;
            transReqAt = SystemClock.uptimeMillis();
            if (!req.equals(sharedReq)) { sharedReq = req; sharedFails = 0; sharedCountedAt = 0; }
            sharedAt = transReqAt;
            if (le != null) songId = le.id;

            LyricsTranslationHelper.isCompositionActive = true;
            LyricsTranslationHelper.translateLyrics(new ArrayList(lines), tLang, apiKey, orUrl, orModel, tMode,
                    androidx.lifecycle.ViewModelKt.getViewModelScope(vm), c, aiProvider, dlKey, dlForm, songId == null ? "" : songId, db, prompt);
        } catch (Throwable t) { Log.w(TAG, "translate", t); }
    }
}
