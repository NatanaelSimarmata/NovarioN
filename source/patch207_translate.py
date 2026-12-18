#!/usr/bin/env python3
"""207 (Nova 2026-12-15 15:00, video): Terjemahan lirik AI toggle does
nothing in Kartu/Piringan/Clasic, no .. menerjemahkan animation; toggle
stays OFF in the video. Causes found in code:
1. The sheet switch is checked=hasActiveTranslations, which only flips
   after translate/load runs in fx.poll; if that is delayed/blocked the
   tap looks dead. Fix: latch collector flips _hasActiveTranslations
   immediately on tap (ON and OFF), and ensureStarted retries if the
   first collect threw (started was latched true forever).
2. fx.poll got raw=null whenever lyrics came from the LRCLIB fallback
   (no LyricsEntity) -> clear() and translation never requested, no
   loading episode. Fix: caller rebuilds LRC text from the fallback
   lyrics; fx.poll takes songId so latch/sticky work without an entity;
   raw==null with want still runs the loading/failed episode (honest
   pill, never silent).
3. Kartu/Clasic one-line lyric never showed the translation or the
   loading pill (only Vinyl paths drew them). Fix: both draw the
   translated sub-line and the .. menerjemahkan / failed pill.
Back 204 untouched (Nova: Back 100% NORMAL/T). Run once on build-1.15g."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK207', name)

edit('Nv159Pl.java', [
("""    static void ensureStarted() {
        if (started) return;
        started = true;
        try {
            collect(LyricsTranslationHelper.manualTrigger,
                    LyricsTranslationHelper._manualTrigger.bufferSize > 0, true);
            collect(LyricsTranslationHelper.clearTranslationsTrigger,
                    LyricsTranslationHelper._clearTranslationsTrigger.bufferSize > 0, false);
        } catch (Throwable t) { Log.w(TAG, "collect", t); }
    }""",
 """    static void ensureStarted() {
        if (started) return;
        try {   // 207: retry on later polls if collecting failed once
            collect(LyricsTranslationHelper.manualTrigger,
                    LyricsTranslationHelper._manualTrigger.bufferSize > 0, true);
            collect(LyricsTranslationHelper.clearTranslationsTrigger,
                    LyricsTranslationHelper._clearTranslationsTrigger.bufferSize > 0, false);
            started = true;
        } catch (Throwable t) { Log.w(TAG, "collect", t); }
    }"""),
("""                    if (Nv159PlPure.acceptEmission(seen[0]++, hadReplay)) {
                        String id = curSongId();
                        latchId = Nv159PlPure.latchAfter(latchId, manual, manual ? id : null);
                        clearedId = manual ? null : id;
                        setSticky(manual);   // r28 task 8: ON sticks for the session, OFF clears
                    }""",
 """                    if (Nv159PlPure.acceptEmission(seen[0]++, hadReplay)) {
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
                    }"""),
])

edit('Nv151LyFx.java', [
("""    boolean poll(Context c, String key, String raw, LyricsEntity le) {
        Nv159Pl.ensureStarted();   // r8-pl #6: collect sheet-toggle triggers before the sheet can open
        refreshPrefs(c);
        if (raw == null || Nv121Lrc.notFound(raw)) { boolean ch = rows != null; clear(); return ch; }""",
 """    boolean poll(Context c, String key, String raw, LyricsEntity le, String songId) {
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
            boolean ch = rows != null;
            if (ch) { rows = null; rowsSig = null; }
            loadStep(key + "|" + tLang + "|" + tMode, want0, false);
            return ch;
        }"""),
("""            boolean latched = le != null && Nv159Pl.latchedFor(le.id);
            boolean cleared = le != null && Nv159Pl.clearedFor(le.id);""",
 """            boolean latched = Nv159Pl.latchedFor(songId);   // 207: works without entity too
            boolean cleared = Nv159Pl.clearedFor(songId);"""),
("""                translations(c, le, lines, key, tr);""",
 """                translations(c, le, lines, key, tr, songId);"""),
("""    void translations(Context c, LyricsEntity le, List lines, String key, IdentityHashMap<Object, String> tr) {""",
 """    void translations(Context c, LyricsEntity le, List lines, String key, IdentityHashMap<Object, String> tr, String songId) {"""),
("""            String songId = le != null ? le.id : null;""",
 """            if (le != null) songId = le.id;   // 207"""),
])

edit('Nv145PlView.java', [
("""            LyricsEntity e = lyrEnt;
            boolean had = fx.rows != null;
            int loadWas = fx.loadState();   // r9-lyr S6
            boolean ch = fx.poll(getContext(), lyrKey, e == null || !now.id.equals(e.id) ? null : e.lyrics, e);""",
 """            LyricsEntity e = lyrEnt;
            boolean had = fx.rows != null;
            int loadWas = fx.loadState();   // r9-lyr S6
            String raw = e == null || !now.id.equals(e.id) ? null : e.lyrics;
            String key = lyrKey;
            if (raw == null && lyrL != null && lyrL.synced && !lyrL.empty()) {
                // 207: lyrics from the LRCLIB fallback have no entity; rebuild
                // LRC text so translation can run in Kartu/Piringan/Clasic too
                StringBuilder sb = new StringBuilder();
                for (Nv121Lrc.Line ln : lyrL.lines) {
                    if (ln.text == null) continue;
                    long ms = Math.max(0, ln.t);
                    sb.append('[').append(String.format("%02d:%02d.%02d",
                            ms / 60000, (ms / 1000) % 60, (ms % 1000) / 10))
                      .append(']').append(ln.text).append('\\n');
                }
                if (sb.length() > 0) { raw = sb.toString(); key = now.id + "|fb"; }
            }
            if (key == null) key = now.id;
            boolean ch = fx.poll(getContext(), key, raw,
                    e == null || !now.id.equals(e.id) ? null : e, now.id);"""),
# helper: translated sub-line + loading pill for Kartu/Clasic (207)
("""        // -------------------------------------------------------------- 203 Kartu (layout D, own code)""",
 """        /** 207: current translated line from fx rows, or null. */
        String transLine() {
            try {
                if (fx.rows == null) return null;
                long pos = lyrPos();
                String tr = null;
                for (Nv151LyFx.Row r : fx.rows) {
                    if (r.t > pos) break;
                    if (r.tr != null && r.tr.trim().length() > 0) tr = r.tr;
                }
                return tr;
            } catch (Throwable t) { return null; }
        }
        /** 207: .. menerjemahkan / failed pill + translated sub-line,
         *  drawn by Kartu and Clasic under their one lyric line. */
        void drawTransState(Canvas c, float w, float pad, float yLyric) {
            int ls = fx.loadState();
            if (ls != Nv160LyrPure.HIDE) {
                String lab = Nv160Lyr.appString(getContext(), ls == Nv160LyrPure.FAILED);
                Nv160Lyr.drawPill(c, w - pad, yLyric - dp(4), w * 0.72f, d, ls, lab,
                        SystemClock.uptimeMillis(), Nv157Mode.efisien());
                return;
            }
            String tr = transLine();
            if (tr != null)
                text(c, fit(tr, dp(13), w - pad * 2, false), pad, yLyric + dp(19),
                        dp(13), (gamTint & 0x00FFFFFF) | 0xE6000000, false, Paint.Align.LEFT);
        }

        // -------------------------------------------------------------- 203 Kartu (layout D, own code)"""),
])

# insert drawTransState in drawGambar + drawKartu after lyric hitRect
p = os.path.join(NV, 'Nv145PlView.java'); s = open(p).read()
anchor = '            hitRect("lyrics", pad - dp(8), yLyric - dp(26), w - pad, yLyric + dp(10));\n'
assert s.count(anchor) == 2, s.count(anchor)
s = s.replace(anchor, anchor + '            drawTransState(c, w, pad, yLyric);   // 207\n')
open(p, 'w').write(s); print('OK207 drawTransState x2')
print('patch207 done')
