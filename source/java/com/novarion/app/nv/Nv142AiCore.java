package com.novarion.app.nv;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * NovarioN 1.05 vc42 (+1.06 vc43 overload = busy) — pure part of NovarioN AI (Java + org.json only, no Android): request bodies, function
 * declarations, response / function-call parsing, error classification, timestamps. Also compiled by qa142/ai (VM test).
 */
final class Nv142AiCore {
    private Nv142AiCore() {}

    static String str(JSONObject f, String k) { JSONObject v = f == null ? null : f.optJSONObject(k); return v == null ? null : v.optString("stringValue", null); }

    static void addModels(List<String> out, String s) {
        if (s == null) return;
        for (String x : s.split("[,;\\s]+")) {
            x = x.trim();
            if (x.startsWith("models/")) x = x.substring(7);
            if (x.length() > 0 && !out.contains(x)) out.add(x);
        }
    }

    // ================================================================== error classification (pure, VM-tested)
    static final int E_OK = 0, E_OFF = 1, E_QUOTA = 2, E_MODEL = 3, E_AUTH = 4, E_NET = 5, E_BUSY = 6, E_BADREQ = 7, E_OTHER = 8;

    static int classify(JSONObject r) {
        if (r == null) return E_OTHER;
        if (r.optBoolean("_net", false)) return E_NET;
        int code = r.optInt("_code", 0);
        if (code >= 200 && code < 300) return E_OK;
        String s = r.toString().toLowerCase(Locale.US);
        // 1.06 vc43: "Gemini Developer API is overloaded" comes as 429 RESOURCE_EXHAUSTED (reason GEMINI_DEVELOPER_OVERLOADED,
        // domain firebasevertexai) -> busy (next model), not quota and not "API off".
        if (s.contains("overloaded")) return E_BUSY;
        if (code == 429 || s.contains("resource_exhausted") || s.contains("quota")) return E_QUOTA;
        if (s.contains("service_disabled") || s.contains("has not been used") || s.contains("api_key_service_blocked")
                || s.contains("is disabled") || s.contains("not been enabled") || s.contains("firebasevertexai")
                || s.contains("generativelanguage") || s.contains("ai logic") || s.contains("vertex ai in firebase")) return E_OFF;
        if (code == 404 || s.contains("not_found") || s.contains("is not found") || s.contains("not supported for generatecontent")) return E_MODEL;
        if (code == 401 || code == 403) return E_AUTH;
        if (code == 500 || code == 503 || code == 504 || s.contains("unavailable") || s.contains("overloaded")) return E_BUSY;
        if (code == 400) return E_BADREQ;
        return E_OTHER;
    }

    // ================================================================== request building (pure, VM-tested)
    static JSONObject textPart(String s) throws Exception { return new JSONObject().put("text", s); }

    static JSONObject userText(String s) throws Exception {
        return new JSONObject().put("role", "user").put("parts", new JSONArray().put(textPart(s)));
    }

    static JSONObject body(String system, List<JSONObject> contents, JSONArray tools) throws Exception {
        JSONObject b = new JSONObject();
        if (system != null) b.put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(textPart(system))));
        JSONArray cs = new JSONArray();
        for (JSONObject o : contents) cs.put(o);
        b.put("contents", cs);
        if (tools != null) {
            b.put("tools", new JSONArray().put(new JSONObject().put("functionDeclarations", tools)));
            b.put("toolConfig", new JSONObject().put("functionCallingConfig", new JSONObject().put("mode", "AUTO")));
        }
        b.put("generationConfig", new JSONObject().put("temperature", 0.4).put("maxOutputTokens", 2048));
        return b;
    }

    static final String[] EQ = {"flat", "rock", "pop", "bass", "room", "concert", "jazz", "classic", "dangdut", "vocal", "off"};
    static final String[] STYLES = {"normal", "nightcore", "daycore", "lofi", "3d", "concert", "bass_boosted", "next_room", "vinyl", "vocal_boost"};

    static JSONObject fn(String name, String desc, JSONObject props, String... req) throws Exception {
        JSONObject p = new JSONObject().put("type", "OBJECT").put("properties", props);
        if (req.length > 0) { JSONArray r = new JSONArray(); for (String x : req) r.put(x); p.put("required", r); }
        return new JSONObject().put("name", name).put("description", desc).put("parameters", p);
    }

    static JSONObject prop(String type, String desc) throws Exception { return new JSONObject().put("type", type).put("description", desc); }

    static JSONObject enumProp(String desc, String[] vals) throws Exception {
        JSONArray a = new JSONArray(); for (String v : vals) a.put(v);
        return new JSONObject().put("type", "STRING").put("description", desc).put("enum", a);
    }

    static JSONArray musicTools() throws Exception {
        JSONArray a = new JSONArray();
        a.put(fn("playSong", "Search NovarioN Music and play the best matching song right away (song + artist).",
                new JSONObject().put("query", prop("STRING", "Song title and artist, e.g. 'Faded Alan Walker'")), "query"));
        // r7-ai #5: user's own collections (never a title search for these)
        // r8-ai #10: + watchlater/subscriptions (YouTube) and mymix; favorites/history follow the layer (see system prompt)
        a.put(fn("playCollection", "Play one of the user's OWN collections as a queue: favorites (Favorit/My Favorite Music; in the YouTube layer: liked videos), weekly (Mingguan), monthly (Bulanan), top70 (Teratas 70), downloads (Unduhan), local (Musik lokal), history (Riwayat; in the YouTube layer: watch history), uploaded, library, playlist (their own playlist; put its name in 'name'), watchlater (Tonton nanti, YouTube), subscriptions (Langganan, YouTube), or mymix (My Mix). Use this whenever the user names such a collection or their own playlist.",
                new JSONObject().put("kind", enumProp("Collection", new String[]{"favorites", "weekly", "monthly", "top70", "downloads", "local", "history", "uploaded", "library", "playlist", "watchlater", "subscriptions", "mymix"}))
                        .put("name", prop("STRING", "Own playlist name, only for kind=playlist"))
                        .put("shuffle", prop("BOOLEAN", "true to shuffle")), "kind"));
        a.put(fn("setVolume", "Set NovarioN's own music volume in percent.",
                new JSONObject().put("percent", prop("INTEGER", "0 to 100")), "percent"));
        a.put(fn("setEq", "Choose an equalizer preset of the NovarioN equalizer, or 'off' to turn the equalizer off.",
                new JSONObject().put("preset", enumProp("Preset", EQ)), "preset"));
        a.put(fn("setTempo", "Set playback tempo (speed). 1.0 = normal.",
                new JSONObject().put("value", prop("NUMBER", "0.3 to 3.0, step 0.1")), "value"));
        a.put(fn("setPitch", "Set pitch in semitones. 0 = normal.",
                new JSONObject().put("semitones", prop("INTEGER", "-7 to 7")), "semitones"));
        a.put(fn("setStyle", "Choose a NovarioN Sound Style (genre-like sound): normal, nightcore (1.4x), daycore (0.8x), lofi, 3d (sound circles around the head), concert, bass_boosted, next_room, vinyl, vocal_boost.",
                new JSONObject().put("style", enumProp("Sound style", STYLES)), "style"));
        a.put(fn("playback", "Pause, resume, skip to next or previous song.",
                new JSONObject().put("action", enumProp("Action", new String[]{"pause", "resume", "next", "previous"})), "action"));
        return a;
    }

    /** functionCall parts of the first candidate (empty list = none). */
    static List<JSONObject> calls(JSONObject resp) {
        List<JSONObject> out = new ArrayList<JSONObject>();
        JSONObject c = content(resp);
        JSONArray ps = c == null ? null : c.optJSONArray("parts");
        if (ps != null) for (int i = 0; i < ps.length(); i++) {
            JSONObject p = ps.optJSONObject(i);
            if (p != null && p.optJSONObject("functionCall") != null) out.add(p.optJSONObject("functionCall"));
        }
        return out;
    }

    static JSONObject content(JSONObject resp) {
        JSONArray cs = resp == null ? null : resp.optJSONArray("candidates");
        JSONObject c0 = cs == null ? null : cs.optJSONObject(0);
        return c0 == null ? null : c0.optJSONObject("content");
    }

    static String text(JSONObject resp) {
        JSONObject c = content(resp);
        JSONArray ps = c == null ? null : c.optJSONArray("parts");
        if (ps == null) return null;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ps.length(); i++) {
            JSONObject p = ps.optJSONObject(i);
            if (p == null || p.optBoolean("thought", false)) continue;
            String s = p.optString("text", null);
            if (s != null) b.append(s);
        }
        String s = b.toString().trim();
        return s.length() == 0 ? null : s;
    }

    static String join(List<String> l) { StringBuilder b = new StringBuilder(); for (String s : l) { if (b.length() > 0) b.append('\n'); b.append(s); } return b.toString(); }

    static int styleIndex(String s) {
        if (s == null) return -1;
        String k = s.toLowerCase(Locale.US).replace("-", "").replace(" ", "_");
        if (k.equals("lo_fi")) k = "lofi";
        if (k.equals("8d") || k.equals("spatial")) k = "3d";
        if (k.equals("bass") || k.equals("bassboost") || k.equals("bassboosted")) k = "bass_boosted";
        for (int i = 0; i < STYLES.length; i++) if (STYLES[i].equals(k)) return i;
        return -1;
    }

    /** First turn content for a public video URL (Gemini reads the video itself). */
    static JSONObject videoUrlTurn(String videoId, String question) throws Exception {
        JSONObject fd = new JSONObject().put("mimeType", "video/mp4").put("fileUri", "https://www.youtube.com/watch?v=" + videoId);
        return new JSONObject().put("role", "user").put("parts", new JSONArray().put(new JSONObject().put("fileData", fd)).put(textPart(question)));
    }

    /** Fallback first turn: title, channel, description, transcript (timestamped). */
    static JSONObject videoTextTurn(String title, String channel, String desc, String transcript, String question) throws Exception {
        StringBuilder b = new StringBuilder();
        b.append("Video title: ").append(title == null ? "-" : title).append('\n');
        if (channel != null) b.append("Channel: ").append(channel).append('\n');
        if (desc != null && desc.length() > 0) b.append("Description:\n").append(cut(desc, 6000)).append('\n');
        if (transcript != null && transcript.length() > 0) b.append("Transcript (timestamps MM:SS):\n").append(cut(transcript, 30000)).append('\n');
        else b.append("(No transcript available; answer from title and description only and say so if needed.)\n");
        b.append("\nQuestion: ").append(question);
        return userText(b.toString());
    }

    static String cut(String s, int n) { return s.length() <= n ? s : s.substring(0, n) + "…"; }

    static String ts(long ms) {
        long s = ms / 1000, h = s / 3600, m = (s % 3600) / 60, ss = s % 60;
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, ss) : String.format(Locale.US, "%02d:%02d", m, ss);
    }

    /** Transcript text "[MM:SS] line" from caption cues (grouped every ~10 s). */
    static String transcript(List<Nv140WtCc.Cue> cues) {
        if (cues == null || cues.isEmpty()) return null;
        StringBuilder b = new StringBuilder();
        long blockStart = -100000;
        for (Nv140WtCc.Cue c : cues) {
            if (c == null || c.t == null) continue;
            String line = c.t.replace('\n', ' ').trim();
            if (line.length() == 0) continue;
            if (c.s - blockStart >= 10000) { if (b.length() > 0) b.append('\n'); b.append('[').append(ts(c.s)).append("] "); blockStart = c.s; }
            else b.append(' ');
            b.append(line);
        }
        return b.toString();
    }

    // ================================================================== timestamps in answers (pure, VM-tested)
    static final java.util.regex.Pattern TS = java.util.regex.Pattern.compile("(?<![\\d:])(?:(\\d{1,2}):)?(\\d{1,2}):(\\d{2})(?![\\d:])");

    /** [start, end, ms] triples for every timestamp in s. */
    static List<long[]> stamps(String s) {
        List<long[]> out = new ArrayList<long[]>();
        if (s == null) return out;
        java.util.regex.Matcher m = TS.matcher(s);
        while (m.find()) {
            int h = m.group(1) == null ? 0 : Integer.parseInt(m.group(1));
            int mi = Integer.parseInt(m.group(2)), se = Integer.parseInt(m.group(3));
            if (se >= 60 || (m.group(1) != null && mi >= 60)) continue;
            out.add(new long[]{m.start(), m.end(), ((h * 3600L) + mi * 60L + se) * 1000L});
        }
        return out;
    }

    /** Light markdown cleanup for display: **bold** / headings / bullets -> plain text with • . */
    static String plain(String s) {
        if (s == null) return "";
        String[] ls = s.replace("\r", "").split("\n");
        StringBuilder b = new StringBuilder();
        for (String l : ls) {
            String x = l;
            while (x.startsWith("#")) x = x.substring(1);
            x = x.trim().length() == 0 ? "" : x;
            if (x.startsWith("* ") || x.startsWith("- ")) x = "• " + x.substring(2);
            else if (x.trim().startsWith("* ") || x.trim().startsWith("- ")) x = "   • " + x.trim().substring(2);
            x = x.replace("**", "").replace("__", "");
            if (b.length() > 0) b.append('\n');
            b.append(x.startsWith(" ") && !x.startsWith("   •") ? x.trim() : x);
        }
        return b.toString().trim();
    }

}
