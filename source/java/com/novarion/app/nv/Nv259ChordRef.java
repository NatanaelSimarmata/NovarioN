package com.novarion.app.nv;

import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 259 (worker chord) — network half of the pre-AI web reference lookup
 * (Nova: "utamakan cari dulu di web-web resmi, tidak masalah agak lama penting
 * akurasi tinggi"). Runs on the chord generation thread, before the AI call;
 * every failure is swallowed and simply means "no reference" (the AI then
 * answers with the anti-capo self-check only, labelled as an estimate in UI).
 *
 * Official APIs only, no scraping, no API keys:
 *  1. Wikipedia en -> id, MediaWiki Action API (search + plain-text extract).
 *     Text CC BY-SA 4.0; only key/progression/tempo facts are extracted and
 *     Wikipedia is credited in the chord view (Nv259ChordRefPure.parseWiki).
 *  2. Only when Wikipedia states no key: MusicBrainz recording search (core
 *     data CC0, 1 request, descriptive User-Agent per their rate-limit rules)
 *     -> AcousticBrainz low-level tonal key (CC0, frozen 2022, read-only).
 *     That key is an estimate and is never trusted for auto-correction.
 * Timeouts + response size caps keep a slow source from hanging generation;
 * worst case adds roughly half a minute, which Nova explicitly accepted.
 */
public final class Nv259ChordRef {
    private Nv259ChordRef() {}
    static final String TAG = "Nv259ChordRef";
    // Descriptive UA with contact, as Wikimedia + MusicBrainz policies require.
    static final String UA = "NovarioN/1.0 (https://natanaelsimarmata.github.io/) chord-key-reference";

    /** Never throws. Returns a Ref (possibly key-less) for grounding/validation. */
    public static Nv259ChordRefPure.Ref lookup(String title, String artist, int durationSec) {
        Nv259ChordRefPure.Ref wiki = null;
        try { wiki = wikipedia("en", title, artist); } catch (Throwable e) { Log.w(TAG, "wiki en", e); }
        if (wiki == null || !wiki.hasKey()) {
            try {
                Nv259ChordRefPure.Ref id = wikipedia("id", title, artist);
                if (id != null && id.hasKey()) wiki = id;
                else if (wiki == null) wiki = id;
            } catch (Throwable e) { Log.w(TAG, "wiki id", e); }
        }
        if (wiki != null && wiki.hasKey())
            return Nv259ChordRefPure.merge(wiki, null, 0, 0);
        // No stated key anywhere: fall back to the CC0 audio-analysis estimate.
        String abKey = null; double strength = 0; int tempo = 0;
        try {
            Nv259ChordRefPure.Cand cand = musicBrainz(title, artist, durationSec);
            if (cand != null) {
                JSONObject low = getJson("https://acousticbrainz.org/api/v1/"
                        + cand.mbid + "/low-level", 4_000_000);
                if (low != null) {
                    JSONObject tonal = low.optJSONObject("tonal");
                    if (tonal != null) {
                        abKey = Nv259ChordRefPure.abKeyName(
                                tonal.optString("key_key", null),
                                tonal.optString("key_scale", null));
                        strength = tonal.optDouble("key_strength", 0);
                    }
                    JSONObject rhythm = low.optJSONObject("rhythm");
                    if (rhythm != null) tempo = (int) Math.round(rhythm.optDouble("bpm", 0));
                }
            }
        } catch (Throwable e) { Log.w(TAG, "mb/ab", e); }
        return Nv259ChordRefPure.merge(wiki, abKey, strength, tempo);
    }

    // ================================================================== Wikipedia
    static Nv259ChordRefPure.Ref wikipedia(String lang, String title, String artist) throws Exception {
        String clean = Nv259ChordRefPure.cleanTitle(title);
        String art = Nv259ChordRefPure.cleanArtist(artist);
        String q = "intitle:\"" + clean.replace("\"", "") + "\""
                + (art.length() > 0 ? " " + art : "");
        JSONObject search = getJson("https://" + lang + ".wikipedia.org/w/api.php"
                + "?action=query&format=json&formatversion=2&list=search&srnamespace=0&srlimit=5"
                + "&srsearch=" + enc(q), 200_000);
        if (search == null) return null;
        JSONArray hits = search.optJSONObject("query") == null ? null
                : search.optJSONObject("query").optJSONArray("search");
        if (hits == null) return null;
        Nv259ChordRefPure.Ref best = null;
        int tried = 0;
        for (int i = 0; i < hits.length() && tried < 3; i++) {
            String pageTitle = hits.optJSONObject(i) == null ? null
                    : hits.optJSONObject(i).optString("title", null);
            if (pageTitle == null) continue;
            // only spend an extract fetch on plausible song articles
            String at = Nv259ChordRefPure.norm(pageTitle.replaceAll("\\([^)]*\\)", " "));
            if (!at.equals(Nv259ChordRefPure.norm(clean))
                    && !Nv259ChordRefPure.containsWords(at, Nv259ChordRefPure.norm(clean))) continue;
            tried++;
            JSONObject page = getJson("https://" + lang + ".wikipedia.org/w/api.php"
                    + "?action=query&format=json&formatversion=2&redirects=1"
                    + "&prop=extracts&explaintext=1&exsectionformat=plain"
                    + "&titles=" + enc(pageTitle), 400_000);
            if (page == null || page.optJSONObject("query") == null) continue;
            JSONArray pages = page.optJSONObject("query").optJSONArray("pages");
            if (pages == null || pages.length() == 0 || pages.optJSONObject(0) == null) continue;
            JSONObject p0 = pages.optJSONObject(0);
            String extract = p0.optString("extract", null);
            String realTitle = p0.optString("title", pageTitle);
            if (!Nv259ChordRefPure.wikiAccept(realTitle, extract, title, artist)) continue;
            Nv259ChordRefPure.Ref r = Nv259ChordRefPure.parseWiki(realTitle, extract);
            if (r.hasKey()) return r;
            if (best == null) best = r;
        }
        return best;
    }

    // ================================================================== MusicBrainz
    static Nv259ChordRefPure.Cand musicBrainz(String title, String artist, int durationSec)
            throws Exception {
        String clean = Nv259ChordRefPure.cleanTitle(title).replace("\"", "");
        String art = Nv259ChordRefPure.cleanArtist(artist).replace("\"", "");
        String q = "recording:\"" + clean + "\""
                + (art.length() > 0 ? " AND artist:\"" + art + "\"" : "");
        JSONObject o = getJson("https://musicbrainz.org/ws/2/recording/?fmt=json&limit=8&query="
                + enc(q), 300_000);
        if (o == null) return null;
        JSONArray recs = o.optJSONArray("recordings");
        if (recs == null) return null;
        List<Nv259ChordRefPure.Cand> cands = new ArrayList<Nv259ChordRefPure.Cand>();
        for (int i = 0; i < recs.length(); i++) {
            JSONObject rec = recs.optJSONObject(i);
            if (rec == null) continue;
            StringBuilder credit = new StringBuilder();
            JSONArray ac = rec.optJSONArray("artist-credit");
            if (ac != null) for (int j = 0; j < ac.length(); j++) {
                JSONObject a = ac.optJSONObject(j);
                if (a == null) continue;
                if (credit.length() > 0) credit.append(" ");
                credit.append(a.optString("name", ""));
                credit.append(a.optString("joinphrase", ""));
            }
            cands.add(new Nv259ChordRefPure.Cand(
                    rec.optString("id", null), rec.optString("title", ""),
                    credit.toString(), rec.optLong("length", 0), rec.optInt("score", 0)));
        }
        return Nv259ChordRefPure.chooseRecording(cands, title, artist, durationSec);
    }

    // ================================================================== HTTP
    static String enc(String s) throws Exception { return URLEncoder.encode(s, "UTF-8"); }

    /** GET JSON with UA, timeouts and a hard size cap; null on any failure. */
    static JSONObject getJson(String url, int maxBytes) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(9000);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            if (code != 200) { Log.w(TAG, "http " + code + " " + url); return null; }
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[16384];
            int n;
            while ((n = in.read(chunk)) > 0) {
                buf.write(chunk, 0, n);
                if (buf.size() > maxBytes) { Log.w(TAG, "too big " + url); return null; }
            }
            in.close();
            return new JSONObject(buf.toString("UTF-8"));
        } catch (Throwable e) {
            Log.w(TAG, "get " + url, e);
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
