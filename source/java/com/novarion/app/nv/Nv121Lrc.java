package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.21 task 2 + lyric data for the lyric video.
 * The app's own lyrics engine (11 providers, synced > plain ranking, word sync) stays as it is. On top of it:
 * 1.12 vc49: instead of LrcLib alone, all 17 providers are walked in the fixed best-first order (Nv149Ly.walk).
 * when the stored lyrics of the playing song are plain (no timing) or "not found", LrcLib (free, no key) is asked once
 * (per song per 7 days) for time-synced LRC with a matching title / artist / duration (±3 s). A match is stored through
 * the app's Room database, so the lyrics screen switches to synced lyrics live. Hand-made lyrics ("Manual") are never touched.
 */
public final class Nv121Lrc {
    static final String TAG = "Nv121Lrc";
    static final String UA = "NovarioN 1.21 (https://github.com/NatanaelSimarmata/NovarioN)";
    private Nv121Lrc() {}

    // ================================================================== model
    static final class Line {
        long t, end;           // ms
        String text;
        long[] wt;             // word start times (ms) or null
        String[] words;        // words (with their trailing spaces) or null
        long[] we;             // word end times (ms) or null (1.22b)
        // 1.22b karaoke timing cache (real word timing or an estimate), see Nv122K
        long[] ks, ke; int[] kc0, kc1;
    }

    static final class Lyrics {
        final List<Line> lines = new ArrayList<Line>();
        boolean synced, word, estimated;
        String source;
        boolean empty() { return lines.isEmpty(); }

        /** Index of the line playing at ms (-1 before the first line). */
        int at(long ms) {
            int k = -1;
            for (int i = 0; i < lines.size(); i++) { if (lines.get(i).t <= ms) k = i; else break; }
            return k;
        }
    }

    // ================================================================== parsing
    static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
    static final Pattern WORD = Pattern.compile("<(\\d{1,3}):(\\d{2})[.:](\\d{2,3})>");
    static final Pattern TAG_LINE = Pattern.compile("^\\[[a-zA-Z]+:.*\\]\\s*$");

    static long ms(String m, String s, String f) {
        long v = Long.parseLong(m) * 60000L + Long.parseLong(s) * 1000L;
        if (f != null && f.length() > 0) {
            int x = Integer.parseInt(f);
            v += f.length() == 1 ? x * 100 : f.length() == 2 ? x * 10 : x;
        }
        return v;
    }

    static boolean hasTiming(String s) { return s != null && STAMP.matcher(s).find(); }

    static boolean notFound(String s) {
        if (s == null) return true;
        String x = s.trim();
        return x.length() == 0 || x.startsWith("LYRICS_NOT_FOUND") || x.startsWith("STORED_NOT_FOUND");
    }

    static String cleanText(String s) {
        String x = s.replaceAll("\\{[^}]*\\}", "");
        x = x.replaceFirst("^\\s*v\\d+:\\s*", "");
        return x.trim();
    }

    /** LRC (optionally enhanced with <mm:ss.xx> word stamps) -> lines. durMs > 0 closes the last line. */
    static Lyrics parse(String raw, long durMs) {
        Lyrics L = new Lyrics();
        if (raw == null) return L;
        List<Line> prev = new ArrayList<Line>();
        String[] rows = raw.replace("\r", "").split("\n");
        for (String row : rows) {
            if (row.trim().length() == 0) continue;
            if (TAG_LINE.matcher(row).matches()) continue;
            if (row.trim().startsWith("[bg:")) continue;
            if (row.trim().startsWith("<") && row.trim().endsWith(">") && !WORD.matcher(row).find()) {
                // 1.22b: the app's own word timing row "<word:start:end|word:start:end>" (seconds) belongs to the line above
                wordRow(row.trim(), prev, L);
                continue;
            }
            Matcher m = STAMP.matcher(row);
            List<Long> ts = new ArrayList<Long>();
            int end = 0;
            while (m.find() && m.start() == end) { ts.add(ms(m.group(1), m.group(2), m.group(3))); end = m.end(); }
            if (ts.isEmpty()) continue;
            String body = row.substring(end);
            // word stamps
            List<Long> wt = new ArrayList<Long>();
            List<String> ws = new ArrayList<String>();
            Matcher w = WORD.matcher(body);
            int last = -1; long lastT = 0;
            StringBuilder plain = new StringBuilder();
            while (w.find()) {
                if (last >= 0) { String word = body.substring(last, w.start()); if (word.length() > 0) { wt.add(lastT); ws.add(word); } }
                lastT = ms(w.group(1), w.group(2), w.group(3));
                last = w.end();
            }
            if (last >= 0) {
                String word = body.substring(last);
                if (word.length() > 0) { wt.add(lastT); ws.add(word); }
                for (String s : ws) plain.append(s);
            } else plain.append(body);
            String text = cleanText(plain.toString());
            prev.clear();
            for (Long t : ts) {
                Line ln = new Line();
                ln.t = t; ln.text = text;
                if (!ws.isEmpty() && ts.size() == 1) {
                    ln.wt = new long[wt.size()]; ln.words = new String[ws.size()];
                    for (int i = 0; i < wt.size(); i++) { ln.wt[i] = wt.get(i); ln.words[i] = cleanWord(ws.get(i)); }
                    L.word = true;
                }
                L.lines.add(ln);
                prev.add(ln);
            }
        }
        java.util.Collections.sort(L.lines, new java.util.Comparator<Line>() {
            public int compare(Line a, Line b) { return a.t < b.t ? -1 : a.t > b.t ? 1 : 0; } });
        // drop empty "gap" lines but use them as ends
        List<Line> out = new ArrayList<Line>();
        for (int i = 0; i < L.lines.size(); i++) {
            Line ln = L.lines.get(i);
            long next = i + 1 < L.lines.size() ? L.lines.get(i + 1).t : (durMs > 0 ? durMs : ln.t + 5000);
            ln.end = Math.max(ln.t + 300, Math.min(next, ln.t + 12000));
            if (ln.wt != null) {
                // word ends: given (app format) or the next word's start; the last word ends with the line
                if (ln.we == null || ln.we.length != ln.wt.length) {
                    ln.we = new long[ln.wt.length];
                    for (int k = 0; k < ln.wt.length; k++) ln.we[k] = k + 1 < ln.wt.length ? ln.wt[k + 1] : Math.min(ln.end, ln.wt[k] + 1500);
                }
                long last = ln.we[ln.we.length - 1];
                if (last > ln.end && last < ln.t + 15000) ln.end = last;
            }
            if (ln.text.length() > 0) out.add(ln);
        }
        L.lines.clear(); L.lines.addAll(out);
        L.synced = !L.lines.isEmpty();
        return L;
    }

    /** 1.22b: "<Hello:12.34:12.80|world:12.80:13.40>" (seconds) -> word timing of the line(s) just parsed. */
    static void wordRow(String row, List<Line> prev, Lyrics L) {
        if (prev == null || prev.isEmpty()) return;
        try {
            String in = row.substring(1, row.length() - 1);
            String[] parts = in.split("\\|");
            List<String> ws = new ArrayList<String>(); List<Long> s0 = new ArrayList<Long>(), s1 = new ArrayList<Long>();
            for (int i = 0; i < parts.length; i++) {
                String q = parts[i];
                int b = q.lastIndexOf(':');
                if (b <= 0) continue;
                int a = q.lastIndexOf(':', b - 1);
                if (a < 0) continue;
                String w = q.substring(0, a);
                double st = Double.parseDouble(q.substring(a + 1, b).trim()), en = Double.parseDouble(q.substring(b + 1).trim());
                ws.add(cleanWord(w) + (i < parts.length - 1 ? " " : ""));
                s0.add(Math.round(st * 1000)); s1.add(Math.round(en * 1000));
            }
            if (ws.isEmpty()) return;
            for (Line ln : prev) {
                if (ln.wt != null) continue;
                ln.words = ws.toArray(new String[0]);
                ln.wt = new long[ws.size()]; ln.we = new long[ws.size()];
                for (int i = 0; i < ws.size(); i++) { ln.wt[i] = s0.get(i); ln.we[i] = Math.max(s0.get(i), s1.get(i)); }
                L.word = true;
            }
        } catch (Throwable t) { Log.w(TAG, "word row", t); }
    }

    static String cleanWord(String w) { return w.replaceAll("\\{[^}]*\\}", ""); }

    /** Plain text spread evenly over the song (estimate). */
    static Lyrics even(String raw, long durMs) {
        Lyrics L = new Lyrics();
        if (raw == null) return L;
        List<String> rows = new ArrayList<String>();
        for (String r : raw.replace("\r", "").split("\n")) { String x = cleanText(r); if (x.length() > 0 && !TAG_LINE.matcher(x).matches()) rows.add(x); }
        if (rows.isEmpty()) return L;
        long d = durMs > 0 ? durMs : 180000L;
        long start = Math.min(8000L, d / 12), span = Math.max(1000L, (d - start - Math.min(8000L, d / 12)) / rows.size());
        for (int i = 0; i < rows.size(); i++) {
            Line ln = new Line(); ln.text = rows.get(i); ln.t = start + i * span; ln.end = ln.t + span; L.lines.add(ln);
        }
        L.estimated = true;
        return L;
    }

    // ================================================================== DB
    /** {lyrics, provider} or null. */
    static String[] stored(String id) {
        List<String[]> r = Nv120.q("SELECT lyrics, provider FROM lyrics WHERE id = ?", id);
        return r.isEmpty() ? null : r.get(0);
    }

    /** {title, artist, durationSec} from the song table (artist may be null). */
    static String[] songMeta(String id) {
        List<String[]> r = Nv120.q("SELECT s.title, (SELECT a.name FROM song_artist_map m JOIN artist a ON a.id = m.artistId WHERE m.songId = s.id ORDER BY m.position LIMIT 1), s.duration FROM song s WHERE s.id = ?", id);
        return r.isEmpty() ? null : r.get(0);
    }

    static boolean store(String id, String lrc) { return store(id, lrc, "LrcLib"); }

    static boolean store(String id, String lrc, String provider) {
        try {
            com.metrolist.music.db.MusicDatabase db = Nv120.db();
            if (db == null) return false;
            db.upsert(new com.metrolist.music.db.entities.LyricsEntity(id, lrc, provider == null || provider.length() == 0 ? "LrcLib" : provider, "", "", ""));
            Log.i(TAG, "synced lyrics stored " + id);
            return true;
        } catch (Throwable t) { Log.w(TAG, "store " + id, t); return false; }
    }

    // ================================================================== LrcLib (free, no key)
    static String cleanTitle(String t) {
        if (t == null) return "";
        String x = t.replaceAll("(?i)[\\(\\[][^\\)\\]]*(official|video|lyric|lirik|audio|visuali[sz]er|mv|m/v|remaster|live|hd|4k)[^\\)\\]]*[\\)\\]]", "");
        x = x.replaceAll("(?i)\\s+-\\s+(official|lyric|lirik|audio).*$", "");
        return x.replaceAll("\\s+", " ").trim();
    }

    static String cleanArtist(String a) {
        if (a == null) return "";
        String x = a.replaceAll("(?i)\\s*-\\s*topic$", "");
        x = x.split("(?i)\\s*(,|&| x | feat\\.? | ft\\.? |;)\\s*")[0];
        return x.trim();
    }

    static String get(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(12000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Lrclib-Client", UA);
            int code = c.getResponseCode();
            if (code != 200) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) { Log.w(TAG, "get", t); return null; }
        finally { if (c != null) c.disconnect(); }
    }

    static String enc(String s) { try { return URLEncoder.encode(s, "UTF-8"); } catch (Throwable t) { return s; } }

    static boolean titleOk(String want, String got) {
        String a = Nv105LyricsCore.norm(cleanTitle(want)), b = Nv105LyricsCore.norm(cleanTitle(got));
        if (a.length() == 0 || b.length() == 0) return false;
        return a.equals(b) || a.contains(b) || b.contains(a);
    }

    /** Synced LRC from LrcLib or null. Network thread. */
    static String lrclib(String title, String artist, int durSec) {
        String tt = cleanTitle(title), ar = cleanArtist(artist);
        if (tt.length() == 0) return null;
        try {
            if (ar.length() > 0 && durSec > 0) {
                String js = get("https://lrclib.net/api/get?track_name=" + enc(tt) + "&artist_name=" + enc(ar) + "&duration=" + durSec);
                if (js != null) {
                    JSONObject o = new JSONObject(js);
                    String s = o.optString("syncedLyrics", "");
                    if (s.length() > 0 && hasTiming(s) && Math.abs(o.optDouble("duration", durSec) - durSec) <= 3) return s;
                }
            }
            String q = "https://lrclib.net/api/search?track_name=" + enc(tt) + (ar.length() > 0 ? "&artist_name=" + enc(ar) : "");
            String js = get(q);
            if (js == null) return null;
            JSONArray arr = new JSONArray(js);
            String best = null; double bestD = 99;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String s = o.optString("syncedLyrics", "");
                if (s.length() == 0 || !hasTiming(s)) continue;
                if (!titleOk(tt, o.optString("trackName", ""))) continue;
                if (ar.length() > 0) {
                    String oa = Nv105LyricsCore.norm(o.optString("artistName", "")), na = Nv105LyricsCore.norm(ar);
                    if (oa.length() > 0 && na.length() > 0 && !oa.contains(na) && !na.contains(oa)) continue;
                }
                double d = durSec > 0 ? Math.abs(o.optDouble("duration", 0) - durSec) : 0;
                if (durSec > 0 && d > 3) continue;
                if (d < bestD) { bestD = d; best = s; }
            }
            return best;
        } catch (Throwable t) { Log.w(TAG, "lrclib", t); return null; }
    }

    /**
     * 1.12 vc49 (task 7): TIMED lyrics from the app's providers walked in the fixed best-first order (Nv149Ly.walk,
     * ~7 s each, first timed result wins). 254: podcast/long-form walks YouTube Subtitle (caption transcript)
     * first with 30 s, so load()/upgrade() really try the transcript and store it like synced lyrics.
     * If the provider registry can't be used, LrcLib is asked directly as before.
     * {lrc, providerName} or null. Network thread.
     */
    static String[] fetch(String id, String title, String artist, int durSec) {
        try {
            android.content.Context app = NvCtx.ctx();
            boolean reg = false;
            for (Nv147LySrc.Src s : Nv147LySrc.list()) if (s.prov != null) { reg = true; break; }
            if (app != null && reg) {
                String[] w = Nv149Ly.walk(app, Nv147LySrc.req(id, title, artist, durSec, null), true);
                return w != null && hasTiming(w[0]) ? w : null;
            }
        } catch (Throwable t) { Log.w(TAG, "fetch walk", t); }
        String lrc = lrclib(title, artist, durSec);
        return lrc == null ? null : new String[]{lrc, "LrcLib"};
    }

    // ================================================================== lyric video: best lyrics for one song
    /** Network/IO thread. Never null. */
    static Lyrics load(String id, String title, String artist, int durSec) {
        long durMs = durSec > 0 ? durSec * 1000L : 0;
        String[] st = null;
        try { st = stored(id); } catch (Throwable ignored) {}
        String raw = st == null ? null : st[0];
        boolean manual = st != null && "Manual".equals(st[1]);
        if (raw != null && hasTiming(raw)) {
            Lyrics L = parse(raw, durMs);
            if (!L.empty()) { L.source = st[1]; return L; }
        }
        if (!manual) {
            String[] w = fetch(id, title, artist, durSec);   // 1.12 vc49: all 17 providers, fixed best-first order
            if (w != null) {
                Lyrics L = parse(w[0], durMs);
                if (!L.empty()) {
                    L.source = w[1];
                    if (st != null) { store(id, w[0], w[1]); markTried(id); }
                    return L;
                }
            }
        }
        if (raw != null && !notFound(raw)) { Lyrics L = even(raw, durMs); L.source = st[1]; return L; }
        return new Lyrics();
    }

    // ================================================================== Top Part (239, shared player + Recap 258)
    /**
     * 239 Top Part (Nova 21:17), moved here 258 so the player button and the Recap
     * music use ONE detection: the best part from honest data we have = the most
     * repeated chorus block of the synced lyrics. No repetition / no synced
     * lyrics / unknown duration -> -1 (honest "not found", never a random jump,
     * never a fake label). Estimated (even-spread) lyrics are rejected: their
     * timestamps are invented, so a Top Part from them would be too.
     */
    static long topPartMs(Lyrics L, long durMs) {
        try {
            if (L == null || !L.synced || L.estimated || L.lines.size() < 8 || durMs <= 0)
                return -1;
            java.util.HashMap<String, Integer> cnt =
                    new java.util.HashMap<String, Integer>();
            String[] norm = new String[L.lines.size()];
            for (int i = 0; i < norm.length; i++) {
                String t = L.lines.get(i).text;
                t = t == null ? "" : t.toLowerCase(Locale.US)
                        .replaceAll("[^a-z0-9 ]", " ").replaceAll(" +", " ").trim();
                norm[i] = t;
                if (t.split(" ").length >= 3) {
                    Integer v = cnt.get(t);
                    cnt.put(t, v == null ? 1 : v + 1);
                }
            }
            int bestScore = 1; long bestT = -1;
            for (int i = 0; i < norm.length; i++) {
                long t = L.lines.get(i).t;
                if (t < durMs * 0.08 || t > durMs * 0.82) continue;
                int score = 0;
                for (int j = i; j < Math.min(norm.length, i + 5); j++) {
                    Integer v = cnt.get(norm[j]);
                    if (v != null && v > 1) score += v - 1;
                }
                if (score > bestScore) { bestScore = score; bestT = t; }
            }
            return bestT >= 0 ? Math.max(0, bestT - 400) : -1;
        } catch (Throwable t) { return -1; }
    }

    /**
     * Top Part from the STORED lyrics only (no network). DB/IO thread.
     * >= 0: Top Part ms. -1: definitively none (stored synced lyrics without a
     * repeated chorus, hand-made plain lyrics load() would never replace, or
     * unknown duration). -2: stored lyrics missing / plain / not-found, so a
     * timed fetch (load) may still find one.
     */
    static long topPartStored(String id, int durSec) {
        try {
            if (id == null || durSec <= 0) return -1;
            String[] st = stored(id);
            if (st == null) return -2;
            if (hasTiming(st[0])) {
                Lyrics L = parse(st[0], durSec * 1000L);
                return L.empty() ? -2 : topPartMs(L, durSec * 1000L);
            }
            return "Manual".equals(st[1]) ? -1 : -2;
        } catch (Throwable t) { return -2; }
    }

    // ================================================================== task 2: background upgrade of the playing song
    static volatile String lastId;
    static volatile long since;
    static final java.util.Set<String> DONE = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    static SharedPreferences prefs() { return NvCtx.prefs(); }

    static boolean recentlyTried(String id) {
        try { return System.currentTimeMillis() - prefs().getLong("lrc121_" + id, 0) < 7L * 24 * 3600000L; } catch (Throwable t) { return false; }
    }
    static void markTried(String id) { try { prefs().edit().putLong("lrc121_" + id, System.currentTimeMillis()).apply(); } catch (Throwable ignored) {} }

    static final Runnable TICK = new Runnable() { public void run() {
        boolean pending = false;
        try { pending = tick(); } catch (Throwable t) { Log.w(TAG, "tick", t); }
        // r19-perf: 4 s while a song awaits its upgrade check (unchanged);
        // 10 s heartbeat with no song / already checked (was 4 s forever).
        NvUtil.MAIN.postDelayed(this, Nv170PerfPure.lrcTickMs(pending));
    }};

    static volatile boolean watching;
    static void startWatch(Context c) {
        if (watching) return;
        watching = true;
        NvUtil.MAIN.postDelayed(TICK, 6000);
    }

    /** Main thread: once a song has played 10 s, check its stored lyrics (once per song per session).
     *  Returns true while a song is pending its check (r19-perf cadence). */
    static boolean tick() {
        com.metrolist.music.playback.PlayerConnection p = Nv120.pc();
        if (p == null) return false;
        androidx.media3.exoplayer.ExoPlayer pl = p.getPlayerOrNull();
        if (pl == null) return false;
        androidx.media3.common.MediaItem it = pl.getCurrentMediaItem();
        final String id = it == null ? null : it.mediaId;
        if (id == null) return false;
        long now = System.currentTimeMillis();
        if (!id.equals(lastId)) { lastId = id; since = now; return true; }
        if (DONE.contains(id)) return false;
        if (now - since < 10000) return true;
        DONE.add(id);
        NvUtil.NET.execute(new Runnable() { public void run() { upgrade(id); } });
        return false;
    }

    static void upgrade(String id) {
        try {
            String[] st = stored(id);
            if (st == null) return;                       // the app has not looked this song up yet
            if ("Manual".equals(st[1])) return;          // hand-made lyrics: never replaced
            if (hasTiming(st[0])) return;                 // already synced
            if (recentlyTried(id)) return;
            String[] m = songMeta(id);
            if (m == null) return;
            markTried(id);
            int dur = 0;
            try { dur = Integer.parseInt(m[2]); } catch (Throwable ignored) {}
            String[] w = fetch(id, m[0], m[1], dur);   // 1.12 vc49: all 17 providers, fixed best-first order
            if (w != null && !parse(w[0], dur * 1000L).empty()) store(id, w[0], w[1]);
        } catch (Throwable t) { Log.w(TAG, "upgrade " + id, t); }
    }

    static String mmss(long ms) { long s = Math.max(0, ms / 1000); return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60); }
}
