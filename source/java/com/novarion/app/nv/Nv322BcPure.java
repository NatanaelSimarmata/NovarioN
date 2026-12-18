package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 322 (1.30 vc30, Nova 2026-12-17 23:06 "Dukung addon BitChord lokal"):
 * BitChord HTTP addon protocol (manifest.json + /search?q= + /stream/{id}),
 * pure parsing/matching only (no android.* -> unit-tested in qa322).
 *
 * NovarioN does NOT bundle any addon or pool: the user pastes their own addon
 * root/manifest URL in Pengaturan > Sumber (existing addon field, patch 248).
 * Addons declaring "bitchordAuth": true may refuse non-BitChord clients with
 * 401 (hardware attestation bound to BitChord's signing key) — that refusal is
 * honoured honestly, never forged/bypassed. Quality labels still come from
 * the proven file header in Nv152Aq, never from addon metadata claims.
 */
final class Nv322BcPure {
    private Nv322BcPure() {}

    static final class Manifest {
        String id = "", name = "", version = "";
        boolean auth, hasSearch, hasStream;
        int allowDownloads = 1;
        /** quality option values in manifest order (best first per protocol). */
        final List<String> qualityValues = new ArrayList<String>();
        final List<String> qualityLabels = new ArrayList<String>();
        /** scalar setting defaults (except quality) sent as query params. */
        final Map<String, String> defaults = new LinkedHashMap<String, String>();
    }

    static final class Track {
        String id = "", title = "", artist = "", format = "", streamUrl = "";
        double duration = -1;
        boolean atmos;
    }

    /** User input -> addon base (no trailing slash, no /manifest.json suffix), or "" when unusable.
     *  HTTPS anywhere; plain HTTP only for loopback/emulator dev hosts and LAN self-hosted addons
     *  the user explicitly pasted (same trust as the existing own-addon field). */
    static String baseUrl(String input) {
        if (input == null) return "";
        String u = input.trim();
        if (u.length() == 0) return "";
        if (u.endsWith("/manifest.json")) u = u.substring(0, u.length() - "/manifest.json".length());
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        String low = u.toLowerCase(Locale.ROOT);
        if (!low.startsWith("https://") && !low.startsWith("http://")) return "";
        if (u.indexOf(' ') >= 0 || u.indexOf('\n') >= 0) return "";
        return u;
    }

    /** Split the Sumber field into addon bases, in user order (comma/newline separated). */
    static List<String> bases(String input) {
        List<String> out = new ArrayList<String>();
        if (input == null) return out;
        for (String part : input.split("[,\\n;]+")) {
            String b = baseUrl(part);
            if (b.length() > 0 && !out.contains(b)) out.add(b);
        }
        return out;
    }

    static Manifest manifest(String body) {
        Map<String, Object> m = Nv152AqPure.obj(Nv152AqPure.json(body));
        if (m == null) return null;
        Manifest mf = new Manifest();
        mf.id = str(m, "id");
        if (mf.id.length() == 0) return null;   // protocol: empty id is rejected
        mf.name = str(m, "name");
        mf.version = str(m, "version");
        mf.auth = truthy(m.get("bitchordAuth"));
        Object ad = m.get("allowDownloads");
        if (ad instanceof Number) mf.allowDownloads = ((Number) ad).intValue();
        else if (ad instanceof Boolean) mf.allowDownloads = (Boolean) ad ? 1 : 0;
        List<Object> res = Nv152AqPure.arr(m.get("resources"));
        if (res != null) for (Object r : res) {
            String s = String.valueOf(r).toLowerCase(Locale.ROOT);
            if (s.equals("search")) mf.hasSearch = true;
            if (s.equals("stream")) mf.hasStream = true;
        }
        List<Object> settings = Nv152AqPure.arr(m.get("settings"));
        if (settings != null) for (Object so : settings) {
            Map<String, Object> s = Nv152AqPure.obj(so);
            if (s == null) continue;
            String key = str(s, "key");
            if (key.length() == 0) continue;
            if (key.equals("quality")) {
                List<Object> opts = Nv152AqPure.arr(s.get("options"));
                if (opts != null) for (Object oo : opts) {
                    Map<String, Object> o = Nv152AqPure.obj(oo);
                    if (o == null) continue;
                    Object v = o.get("value");
                    if (v == null) continue;   // options without value are skipped
                    String val = scalar(v);
                    if (val.length() == 0 || mf.qualityValues.contains(val)) continue;
                    mf.qualityValues.add(val);
                    String lab = str(o, "label");
                    mf.qualityLabels.add(lab.length() > 0 ? lab : val);
                }
            } else {
                Object d = s.get("default");
                if (d instanceof String || d instanceof Number || d instanceof Boolean)
                    mf.defaults.put(key, scalar(d));
            }
        }
        return mf;
    }

    /** quality= value for a NovarioN tier. Manifest options: user pick (lossless tiers),
     *  else first option (best first); High/Low match an option named like the tier.
     *  No options: native BitChord tiers LOSSLESS / HIGH / LOW. */
    static String qualityFor(Manifest mf, int tier, String userPick) {
        if (mf == null || mf.qualityValues.isEmpty())
            return tier >= Nv146AqPure.ULTRA ? "LOSSLESS" : tier == Nv146AqPure.HIGH ? "HIGH" : "LOW";
        if (tier >= Nv146AqPure.ULTRA) {
            if (userPick != null && mf.qualityValues.contains(userPick)) return userPick;
            return mf.qualityValues.get(0);
        }
        String[] want = tier == Nv146AqPure.HIGH
                ? new String[]{"high", "320", "normal", "aac"}
                : new String[]{"low", "96", "128", "min"};
        for (String w : want)
            for (int i = 0; i < mf.qualityValues.size(); i++) {
                String v = mf.qualityValues.get(i).toLowerCase(Locale.ROOT);
                String l = mf.qualityLabels.get(i).toLowerCase(Locale.ROOT);
                if (v.equals(w) || l.contains(w)) return mf.qualityValues.get(i);
            }
        return mf.qualityValues.get(0);
    }

    static List<Track> tracks(String body) {
        List<Track> out = new ArrayList<Track>();
        Map<String, Object> m = Nv152AqPure.obj(Nv152AqPure.json(body));
        if (m == null) return out;
        List<Object> arr = Nv152AqPure.arr(m.get("tracks"));
        if (arr == null) arr = Nv152AqPure.arr(m.get("results"));
        if (arr == null) return out;
        for (Object to : arr) {
            Map<String, Object> t = Nv152AqPure.obj(to);
            if (t == null) continue;
            Track tr = new Track();
            tr.id = str(t, "id");
            tr.title = str(t, "title");
            if (tr.id.length() == 0 || tr.title.length() == 0) continue;   // protocol: id+title required
            tr.artist = str(t, "artist");
            if (tr.artist.length() == 0) tr.artist = str(t, "artists");
            tr.format = str(t, "format");
            tr.streamUrl = str(t, "streamURL");
            if (tr.streamUrl.length() == 0) tr.streamUrl = str(t, "streamUrl");
            Object d = t.get("duration");
            if (d instanceof Number) tr.duration = ((Number) d).doubleValue();
            tr.atmos = truthy(t.get("atmos")) || str(t, "audioMode").toUpperCase(Locale.ROOT).contains("ATMOS");
            out.add(tr);
            if (out.size() >= 25) break;
        }
        return out;
    }

    /** Strict recording match (same rules as GD/JioSaavn): title core equal, artist matches,
     *  duration within tolerance when both known, no version word the reference lacks.
     *  Returns index of the best candidate or -1. Atmos rows are deprioritised (not lossless). */
    static int pick(List<Track> tracks, String title, String artist, int durSec, int tolSec) {
        if (tracks == null || title == null) return -1;
        List<String> refArtists = new ArrayList<String>();
        if (artist != null && artist.length() > 0) refArtists.add(artist);
        int best = -1; double bestDiff = 1e9;
        for (int i = 0; i < tracks.size(); i++) {
            Track t = tracks.get(i);
            if (!Nv152AqPure.titleMatch(title, refArtists, t.title)) continue;
            if (Nv152AqPure.badWord(t.title, title) != null) continue;
            if (!refArtists.isEmpty() && t.artist.length() > 0) {
                List<String> cand = new ArrayList<String>(); cand.add(t.artist);
                if (!Nv152AqPure.artistMatch(refArtists, cand)) continue;
            }
            double diff = 0;
            if (t.duration > 0 && durSec > 0) {
                diff = Math.abs(t.duration - durSec);
                if (diff > Math.max(1, tolSec)) continue;
            }
            if (t.atmos) diff += 1000;   // stereo lossless beats an Atmos mix for Ultra/Extreme
            if (diff < bestDiff) { bestDiff = diff; best = i; }
        }
        return best;
    }

    /** Stream response -> {url, format} or null. Encrypted renditions and HLS/DASH manifests
     *  are refused here: NovarioN labels quality only from a proven direct-file header,
     *  so a manifest URL must fall through honestly instead of faking a badge. */
    static String[] stream(String body) {
        Map<String, Object> m = Nv152AqPure.obj(Nv152AqPure.json(body));
        if (m == null) return null;
        if (truthy(m.get("encrypted"))) return null;
        String manifest = str(m, "manifest").toLowerCase(Locale.ROOT);
        if (manifest.equals("hls") || manifest.equals("dash")) return null;
        String url = str(m, "url");
        if (url.length() == 0) url = str(m, "streamURL");
        if (url.length() == 0) url = str(m, "streamUrl");
        if (!url.startsWith("https://") && !url.startsWith("http://")) return null;
        String low = url.toLowerCase(Locale.ROOT);
        if (low.contains(".m3u8") || low.contains(".mpd")) return null;
        String fmt = str(m, "codec");
        if (fmt.length() == 0) fmt = str(m, "format");
        if (fmt.length() == 0) fmt = str(m, "container");
        return new String[]{url, fmt};
    }

    static boolean truthy(Object o) {
        if (o instanceof Boolean) return (Boolean) o;
        if (o instanceof Number) return ((Number) o).doubleValue() != 0;
        if (o instanceof String) {
            String s = ((String) o).trim().toLowerCase(Locale.ROOT);
            return s.equals("true") || s.equals("1") || s.equals("yes");
        }
        return false;
    }

    static String scalar(Object o) {
        if (o instanceof Double) {
            double d = (Double) o;
            return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
        }
        return o == null ? "" : String.valueOf(o);
    }

    static String str(Map<String, Object> m, String k) {
        String s = Nv152AqPure.s(m, k);
        return s == null ? "" : s.trim();
    }
}
