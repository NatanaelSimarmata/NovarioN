package com.novarion.app.nv;

import android.icu.text.Transliterator;
import android.os.SystemClock;
import android.util.Log;

/**
 * 250-F: display-side romanization for the nv lyric surfaces (panel rows,
 * quick line Kartu/Piringan/Clasic, mini line, translation sub-line).
 * Nv250RomPure does the per-segment transliteration; leftover non-Latin
 * segments it has no table for (Hanzi, Ethiopic, Khmer, ...) go through
 * Android ICU "Any-Latin" (API 24+, minSdk 26) one segment at a time, so
 * Latin parts of a mixed line are never touched. Kanji next to kana is NOT
 * sent to ICU (that would give Chinese pinyin for Japanese text); the app's
 * own romanized text, preferred by Nv151LyFx, covers Japanese when enabled.
 * Package-private: only called from the nv package, never from smali.
 */
final class Nv250Rom {
    private Nv250Rom() {}

    static final String TAG = "Nv250Rom";

    private static Transliterator icu;
    private static boolean icuTried;

    /** Romanize one displayed line, segment by segment. Null/blank/Latin pass through. */
    static String romanize(String s) {
        if (s == null || s.isEmpty()) return s;
        try {
            String out = Nv250RomPure.romanize(s);
            if (!Nv250RomPure.hasNonLatin(out)) return out;
            if (hasKana(s)) return out;                 // Japanese: no pinyin for kanji
            return icuLeftover(out);
        } catch (Throwable t) {
            Log.w(TAG, "romanize", t);
            return s;
        }
    }

    /** Romanize only while the per-song "Romanisasi lirik lagu saat ini" toggle is on. */
    static String maybe(String s) {
        return s == null || s.isEmpty() || !on() ? s : romanize(s);
    }

    private static volatile boolean onCache;
    private static volatile long onAt;

    /** Toggle state, cached 800 ms (the quick-line renderer asks every frame). */
    static boolean on() {
        long now = SystemClock.uptimeMillis();
        if (now - onAt < 800) return onCache;
        onAt = now;
        try { onCache = Nv151Ly.romanizeOn(); } catch (Throwable t) { onCache = false; }
        return onCache;
    }

    static boolean hasKana(String s) {
        for (int i = 0; i < s.length(); i++) if (Nv250RomPure.isKana(s.charAt(i))) return true;
        return false;
    }

    /** ICU-transliterate each remaining non-Latin run; Latin text stays verbatim. */
    static String icuLeftover(String s) {
        Transliterator tr = icu();
        if (tr == null) return s;
        StringBuilder out = new StringBuilder(s.length() + 16);
        int i = 0, n = s.length();
        while (i < n) {
            int cp = s.codePointAt(i);
            if (Nv250RomPure.isNonLatinLetter(cp)) {
                int j = i;
                while (j < n) {
                    int c2 = s.codePointAt(j);
                    if (Nv250RomPure.isNonLatinLetter(c2)
                            || Character.getType(c2) == Character.NON_SPACING_MARK) {
                        j += Character.charCount(c2);
                    } else break;
                }
                String seg = s.substring(i, j);
                try {
                    String r = tr.transliterate(seg);
                    out.append(r == null || r.isEmpty() ? seg : r);
                } catch (Throwable t) { out.append(seg); }
                i = j;
            } else {
                out.appendCodePoint(cp);
                i += Character.charCount(cp);
            }
        }
        return out.toString();
    }

    private static Transliterator icu() {
        if (!icuTried) {
            icuTried = true;
            try { icu = Transliterator.getInstance("Any-Latin"); }
            catch (Throwable t) { Log.w(TAG, "icu", t); icu = null; }
        }
        return icu;
    }
}
