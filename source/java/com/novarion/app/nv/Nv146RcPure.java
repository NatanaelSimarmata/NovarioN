package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 1.09 vc46 rc (task 7 "Kenali lagu"): pure logic, no Android classes (unit-tested in qa146/rc with org.json).
 * - Shazam request body / URL / response parsing (same endpoint + JSON shape as Metrolist's com.metrolist.shazamkit.Shazam)
 * - PCM resampling to 16 kHz (VibraSignature.REQUIRED_SAMPLE_RATE)
 * - LRCLIB /api/search parsing + query variants
 * - best-query choice and "Pilihan pencarian suara" chip building
 */
public final class Nv146RcPure {
    private Nv146RcPure() {}

    // ================================================================== text
    public static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
        n = n.replaceAll("[^\\p{L}\\p{N}\\s]", " ");
        return n.replaceAll("\\s+", " ").trim();
    }

    static String clean(String s) {
        if (s == null) return "";
        return s.replaceAll("\\s+", " ").trim();
    }

    static List<String> words(String s) {
        List<String> w = new ArrayList<String>();
        String c = clean(s);
        if (c.isEmpty()) return w;
        for (String x : c.split(" ")) if (!x.isEmpty()) w.add(x);
        return w;
    }

    /** Speech alternatives: trimmed, non-empty, de-duplicated (normalised), longest-first kept in given order, max n. */
    public static List<String> cleanAlts(List<String> in, int max) {
        List<String> out = new ArrayList<String>();
        if (in == null) return out;
        Set<String> seen = new HashSet<String>();
        for (String s : in) {
            String c = clean(s);
            String k = norm(c);
            if (k.isEmpty() || seen.contains(k)) continue;
            seen.add(k);
            out.add(c);
            if (out.size() >= max) break;
        }
        return out;
    }

    /** Partial/final merge: the longest partial can hold words the final result dropped (singing often ends early). */
    public static List<String> mergeSpeech(List<String> finals, List<String> partial) {
        List<String> all = new ArrayList<String>();
        if (finals != null) all.addAll(finals);
        if (partial != null && !partial.isEmpty()) {
            String p = clean(partial.get(0));
            if (!all.isEmpty() && words(p).size() > words(all.get(0)).size() + 1) all.add(0, p); // much longer partial first
            else all.addAll(partial);
        }
        return cleanAlts(all, 5);
    }

    // ================================================================== query choice
    public static final int SRC_NONE = 0, SRC_SHAZAM = 1, SRC_SPEECH = 2, SRC_TYPED = 3;

    /** Result of the decision: query (null = nothing heard -> open search with hint) + source. */
    public static final class Choice {
        public String query; public int src;
        Choice(String q, int s) { query = q; src = s; }
    }

    /**
     * Shazam title + artist when matched; else typed text; else best speech alternative (max 12 words); else null.
     * Never "not found": a null query only means "open the search page with a hint".
     */
    public static Choice choose(String shTitle, String shArtist, String typed, List<String> speech) {
        String t = clean(shTitle);
        if (!t.isEmpty()) {
            String a = clean(shArtist);
            return new Choice(a.isEmpty() ? t : t + " " + a, SRC_SHAZAM);
        }
        String ty = clean(typed);
        if (!ty.isEmpty()) return new Choice(cap(ty, 12), SRC_TYPED);
        List<String> alts = cleanAlts(speech, 5);
        if (!alts.isEmpty()) return new Choice(cap(alts.get(0), 12), SRC_SPEECH);
        return new Choice(null, SRC_NONE);
    }

    static String cap(String s, int maxWords) {
        List<String> w = words(s);
        if (w.size() <= maxWords) return clean(s);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < maxWords; i++) { if (i > 0) b.append(' '); b.append(w.get(i)); }
        return b.toString();
    }

    // ================================================================== LRCLIB
    /** LRCLIB /api/search?q= (a JSON array). Row = {trackName, artistName}; instrumental and empty titles skipped. */
    public static List<String[]> parseLrclib(String body, int max) {
        List<String[]> out = new ArrayList<String[]>();
        if (body == null) return out;
        try {
            String b = body.trim();
            if (!b.startsWith("[")) return out;
            JSONArray a = new JSONArray(b);
            for (int i = 0; i < a.length() && out.size() < max; i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                String tr = o.isNull("trackName") ? "" : clean(o.optString("trackName", ""));
                if (tr.isEmpty() && !o.isNull("name")) tr = clean(o.optString("name", ""));
                String ar = o.isNull("artistName") ? "" : clean(o.optString("artistName", ""));
                if (tr.isEmpty()) continue;
                if (o.optBoolean("instrumental", false)) continue;
                out.add(new String[]{tr, ar});
            }
        } catch (Throwable ignored) {}
        return out;
    }

    /**
     * LRCLIB's q matches title / artist / album words (verified 2026-12-10: a whole lyric line returns [] while
     * "aku yang tersakiti" returns the song), so try the phrase, then short word windows. Max n queries.
     */
    public static List<String> lrcQueries(String text, int n) {
        List<String> out = new ArrayList<String>();
        List<String> w = words(text);
        if (w.isEmpty()) return out;
        addQ(out, join(w, 0, Math.min(w.size(), 8)));
        if (w.size() > 4) {
            addQ(out, join(w, 0, 4));
            addQ(out, join(w, w.size() - 4, w.size()));
            if (w.size() >= 9) addQ(out, join(w, w.size() / 2 - 2, w.size() / 2 + 2));
        }
        while (out.size() > n) out.remove(out.size() - 1);
        return out;
    }

    static void addQ(List<String> out, String q) {
        String k = norm(q);
        if (k.isEmpty()) return;
        for (String o : out) if (norm(o).equals(k)) return;
        out.add(q);
    }

    static String join(List<String> w, int a, int b) {
        StringBuilder s = new StringBuilder();
        for (int i = Math.max(0, a); i < Math.min(w.size(), b); i++) { if (s.length() > 0) s.append(' '); s.append(w.get(i)); }
        return s.toString();
    }

    /** Merge rows of several LRCLIB calls: same title+artist (normalised) counted once, first-seen order. */
    public static List<String[]> mergeRows(List<List<String[]>> lists, int max) {
        List<String[]> out = new ArrayList<String[]>();
        Set<String> seen = new HashSet<String>();
        for (List<String[]> l : lists) {
            if (l == null) continue;
            for (String[] r : l) {
                String k = norm(r[0]) + "|" + norm(r[1]);
                if (seen.contains(k)) continue;
                seen.add(k);
                out.add(r);
                if (out.size() >= max) return out;
            }
        }
        return out;
    }

    // ================================================================== chips
    public static final class Chip {
        public final String label, query;
        Chip(String l, String q) { label = l; query = q; }
    }

    /** "Judul – Artis" (en dash), or just the title. */
    public static String label(String title, String artist) {
        String t = clean(title), a = clean(artist);
        return a.isEmpty() ? t : t + " \u2013 " + a;
    }

    /**
     * "Pilihan pencarian suara": LRCLIB titles first (max 5, query = "title artist"), then the other speech/typed
     * alternatives (max 3). Nothing equal to the main query, nothing twice. Total max 8.
     */
    public static List<Chip> chips(List<String[]> lrc, List<String> alts, String mainQuery) {
        List<Chip> out = new ArrayList<Chip>();
        Set<String> seen = new HashSet<String>();
        String mk = norm(mainQuery);
        if (!mk.isEmpty()) seen.add(mk);
        int n = 0;
        if (lrc != null) for (String[] r : lrc) {
            if (n >= 5) break;
            String q = clean(r[0] + " " + (r.length > 1 ? r[1] : ""));
            String k = norm(q);
            if (k.isEmpty() || seen.contains(k)) continue;
            seen.add(k);
            out.add(new Chip(label(r[0], r.length > 1 ? r[1] : ""), q));
            n++;
        }
        int m = 0;
        if (alts != null) for (String a : alts) {
            if (m >= 3) break;
            String q = cap(a, 12);
            String k = norm(q);
            if (k.isEmpty() || seen.contains(k)) continue;
            seen.add(k);
            out.add(new Chip("\u201C" + q + "\u201D", q));
            m++;
        }
        return out;
    }

    /** Chip row is shown on a results page only for the queries of the current recognizer session (max 15 min). */
    public static boolean showChips(List<String> sessionQueries, String current, long ageMs) {
        if (sessionQueries == null || sessionQueries.isEmpty() || current == null) return false;
        if (ageMs < 0 || ageMs > 15L * 60 * 1000) return false;
        String k = norm(current);
        if (k.isEmpty()) return false;
        for (String q : sessionQueries) if (norm(q).equals(k)) return true;
        return false;
    }

    // ================================================================== audio
    /** Mono 16-bit samples, any rate -> 16 kHz (box-filter average when down-sampling, linear when up-sampling). */
    public static short[] resample(short[] in, int n, int inRate, int outRate) {
        if (in == null || n <= 0) return new short[0];
        if (inRate == outRate) { short[] o = new short[n]; System.arraycopy(in, 0, o, 0, n); return o; }
        int outN = (int) ((long) n * outRate / inRate);
        short[] o = new short[outN];
        double step = inRate / (double) outRate;
        for (int i = 0; i < outN; i++) {
            double c = i * step;
            if (step > 1) {
                int a = (int) Math.floor(c), b = (int) Math.min(n, Math.floor(c + step));
                if (b <= a) b = Math.min(n, a + 1);
                long s = 0;
                for (int k = a; k < b; k++) s += in[k];
                o[i] = (short) (s / Math.max(1, b - a));
            } else {
                int a = (int) c; double f = c - a;
                int b = Math.min(n - 1, a + 1);
                o[i] = (short) Math.round(in[a] * (1 - f) + in[b] * f);
            }
        }
        return o;
    }

    public static byte[] le16(short[] s, int n) {
        byte[] b = new byte[n * 2];
        for (int i = 0; i < n; i++) { b[2 * i] = (byte) (s[i] & 0xFF); b[2 * i + 1] = (byte) ((s[i] >> 8) & 0xFF); }
        return b;
    }

    /** RMS level 0..1 of a block (for the listening orb). */
    public static float level(short[] s, int n) {
        if (n <= 0) return 0;
        double sum = 0;
        for (int i = 0; i < n; i++) sum += (double) s[i] * s[i];
        double r = Math.sqrt(sum / n) / 32768.0;
        return (float) Math.min(1.0, r * 6.0);
    }

    /** Sample windows (seconds of audio) at which a Shazam attempt is sent: 5, 8, 12 s (total budget ~12 s). */
    public static final int[] ATTEMPT_MS = {5000, 8000, 12000};

    // ================================================================== Shazam (same as com.metrolist.shazamkit.Shazam)
    public static final String SH_BASE = "https://amp.shazam.com/discovery/v5/en/US/android/-/tag/";
    public static final String[] SH_UA = {
            "Dalvik/2.1.0 (Linux; U; Android 6.0.1; SM-G920F Build/MMB29K)",
            "Dalvik/2.1.0 (Linux; U; Android 5.0; SM-G900F Build/LRX21T)",
            "Dalvik/2.1.0 (Linux; U; Android 5.0.2; VS980 4G Build/LRX22G)",
            "Dalvik/1.6.0 (Linux; U; Android 4.4.2; SM-T210 Build/KOT49H)",
            "Dalvik/2.1.0 (Linux; U; Android 5.1.1; SM-P905V Build/LMY47X)"};
    public static final String[] SH_TZ = {"Asia/Tokyo", "Asia/Dubai", "Europe/Paris", "Europe/London", "America/New_York", "America/Los_Angeles"};

    public static String shUrl(String uuidA, String uuidB) {
        return SH_BASE + uuidA.toUpperCase(Locale.ROOT) + "/" + uuidB
                + "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&video=v3";
    }

    /** r1..r3 in [0,1): random geolocation exactly like Metrolist (altitude 100..500, lat -90..90, lon -180..180). */
    public static String shBody(String uri, long samplems, long ts, String tz, double r1, double r2, double r3) throws Exception {
        JSONObject geo = new JSONObject();
        geo.put("altitude", r1 * 400.0 + 100.0);
        geo.put("latitude", r2 * 180.0 - 90.0);
        geo.put("longitude", r3 * 360.0 - 180.0);
        JSONObject sig = new JSONObject();
        sig.put("samplems", samplems);
        sig.put("timestamp", ts);
        sig.put("uri", uri);
        JSONObject o = new JSONObject();
        o.put("geolocation", geo);
        o.put("signature", sig);
        o.put("timestamp", ts);
        o.put("timezone", tz);
        return o.toString();
    }

    /** {title, artist} when the response has a match with a track title, else null. */
    public static String[] shParse(String body) {
        if (body == null) return null;
        try {
            JSONObject o = new JSONObject(body);
            JSONArray m = o.optJSONArray("matches");
            if (m == null || m.length() == 0) return null;
            JSONObject t = o.optJSONObject("track");
            if (t == null) return null;
            String title = t.isNull("title") ? "" : clean(t.optString("title", ""));
            if (title.isEmpty()) return null;
            String sub = t.isNull("subtitle") ? "" : clean(t.optString("subtitle", ""));
            return new String[]{title, sub};
        } catch (Throwable e) { return null; }
    }

    // ================================================================== hand-off chain (Nyanyikan)
    /** Order of the singing hand-off: Google hum-to-search, YouTube app search, own speech fallback. */
    public static final String ACT_GOOGLE_MUSIC = "com.google.android.googlequicksearchbox.MUSIC_SEARCH";
    public static final String PKG_GOOGLE = "com.google.android.googlequicksearchbox";
    public static final String PKG_YT = "com.google.android.youtube";
    public static final int STEP_GOOGLE = 0, STEP_YT = 1, STEP_OWN = 2;

    /** Next step after `failed` (STEP_OWN never fails: it always ends in the in-app search). */
    public static int nextStep(int failed) { return failed >= STEP_OWN ? STEP_OWN : failed + 1; }

    /** App-language tag for SpeechRecognizer (Indonesian default). */
    public static String speechTag(String lang) {
        if (lang == null || lang.isEmpty()) return "id-ID";
        String l = lang.toLowerCase(Locale.ROOT);
        if (l.startsWith("id") || l.startsWith("in")) return "id-ID";
        if (l.startsWith("fr")) return "fr-FR";
        if (l.startsWith("hu")) return "hu-HU";
        if (l.startsWith("ja")) return "ja-JP";
        if (l.startsWith("zh")) return "zh-TW";
        if (l.startsWith("en")) return "en-US";
        return "id-ID";
    }
}
