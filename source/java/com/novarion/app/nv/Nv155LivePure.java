package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1.23 r4 (vc23, fix build 4) worker "live" — item 1: live DVR "video plays but NO AUDIO after seeking back".
 * Pure logic (no android.*), unit-tested in qa155/live/.
 *
 * REAL root cause (proven on the VM 2026-12-12, qa155/live/evidence.py + align.py, NOTES-155-live.md):
 * Nv140PlRes.resolve() tries ANDROID_VR 1.61.48 first (live -> LOGIN_REQUIRED), then VISIONOS, which returns the live
 * hlsManifestUrl -> the app plays the VISIONOS master. That master has VIDEO-ONLY variants (segments: H.264 only, no audio
 * stream) and the sound in separate #EXT-X-MEDIA TYPE=AUDIO renditions (packed ADTS AAC + ID3 timestamp; groups "233" HE-AAC,
 * "234" AAC-LC; same sq numbers and timestamps as the video). The live edge plays YouTube's own master -> the platform player
 * loads the audio rendition -> sound. The DVR proxy (r1-r3) rewrote the master WITHOUT the #EXT-X-MEDIA lines and without
 * AUDIO="…" (r2 fix for the undefined SUBTITLES group) -> only the video-only variants were left -> picture, no sound.
 * Same for a manually chosen live quality (the bare variant playlist = video only).
 *
 * Fix: the proxy keeps the AUDIO renditions (served as time-shifted playlists with exactly the same sq window as the video),
 * single-variant / chosen-quality playback goes through a one-variant master that still carries its audio rendition.
 * Muxed masters (ANDROID_VR 1.65, no audio renditions) produce exactly the r3 output.
 */
public final class Nv155LivePure {
    private Nv155LivePure() {}

    static final Pattern GROUP_ID = Pattern.compile("GROUP-ID=\"([^\"]*)\"");
    static final Pattern URI = Pattern.compile("URI=\"([^\"]*)\"");
    static final Pattern AUDIO_REF = Pattern.compile("(?:^|,)AUDIO=\"([^\"]*)\"");

    /** One proxied audio rendition: group id + absolute source URL. */
    public static final class Audio { public String group, url; public boolean dflt; }

    static boolean isAudioMedia(String l) { return l.startsWith("#EXT-X-MEDIA:") && l.contains("TYPE=AUDIO"); }

    /**
     * Audio renditions of a master (one per GROUP-ID: DEFAULT=YES wins, else the first), in first-appearance order. Only renditions
     * with a URI (a rendition without URI = audio muxed in the variant, nothing to proxy).
     */
    public static List<Audio> audioGroups(String master, String baseUrl) {
        List<Audio> out = new ArrayList<Audio>();
        if (master == null) return out;
        for (String raw : master.split("\n")) {
            String l = raw.trim();
            if (!isAudioMedia(l)) continue;
            Matcher g = GROUP_ID.matcher(l), u = URI.matcher(l);
            if (!g.find() || !u.find()) continue;
            boolean d = l.contains("DEFAULT=YES");
            Audio a = find(out, g.group(1));
            if (a == null) { a = new Audio(); a.group = g.group(1); out.add(a); }
            else if (a.dflt || !d) continue;
            a.url = Nv152YtPure.resolve(baseUrl, u.group(1)); a.dflt = d;
        }
        return out;
    }

    static Audio find(List<Audio> l, String g) { for (Audio a : l) if (a.group.equals(g)) return a; return null; }
    static int indexOf(List<Audio> l, String g) { for (int i = 0; i < l.size(); i++) if (l.get(i).group.equals(g)) return i; return -1; }

    /** AUDIO group referenced by an #EXT-X-STREAM-INF line, or null. */
    public static String audioRef(String streamInf) {
        if (streamInf == null) return null;
        int c = streamInf.indexOf(':');
        Matcher m = AUDIO_REF.matcher(c < 0 ? streamInf : streamInf.substring(c + 1));
        return m.find() ? m.group(1) : null;
    }

    /** #EXT-X-STREAM-INF lines in order (index = variant index of Nv152YtPure.masterVariants). */
    public static List<String> streamInfs(String master) {
        List<String> out = new ArrayList<String>();
        if (master == null) return out;
        String[] ls = master.split("\n");
        boolean want = false; String cur = null;
        for (String raw : ls) {
            String l = raw.trim();
            if (l.startsWith("#EXT-X-STREAM-INF")) { want = true; cur = l; }
            else if (want && l.length() > 0 && !l.startsWith("#")) { out.add(cur); want = false; }
        }
        return out;
    }

    /** True when the variants of this master carry no sound themselves (they reference an AUDIO rendition with a URI). */
    public static boolean separateAudio(String master, String baseUrl) {
        List<Audio> a = audioGroups(master, baseUrl);
        if (a.isEmpty()) return false;
        for (String inf : streamInfs(master)) { String r = audioRef(inf); if (r != null && find(a, r) != null) return true; }
        return false;
    }

    /** STREAM-INF without VIDEO/SUBTITLES/CLOSED-CAPTIONS="…" groups; AUDIO="…" kept only when keepAudio (its group is served). */
    public static String cleanInf(String streamInf, boolean keepAudio) {
        int c = streamInf.indexOf(':');
        if (c < 0) return streamInf;
        StringBuilder b = new StringBuilder(streamInf.substring(0, c + 1));
        int n = 0;
        for (String a : Nv152YtPure.splitAttrs(streamInf.substring(c + 1))) {
            if (Nv152YtPure.GROUP_ATTR.matcher(a).matches() && !(keepAudio && a.startsWith("AUDIO="))) continue;
            if (n++ > 0) b.append(',');
            b.append(a);
        }
        return b.toString();
    }

    /**
     * The proxy's master: variant i -> prefix + "v" + i + ".m3u8", audio rendition j -> prefix + "a" + j + ".m3u8" (j = index in
     * audioGroups()). Subtitle/other renditions are dropped together with their references (r2 rule: Android's M3UParser rejects a
     * variant that names an undefined group). only >= 0: just that variant (+ its audio rendition) = single-variant playback.
     */
    public static String rewriteMaster(String master, String baseUrl, String prefix, int only) {
        List<Audio> aud = audioGroups(master, baseUrl);
        List<String> infs = streamInfs(master);
        List<String> used = new ArrayList<String>();
        for (int i = 0; i < infs.size(); i++) {
            if (only >= 0 && i != only) continue;
            String r = audioRef(infs.get(i));
            if (r != null && find(aud, r) != null && !used.contains(r)) used.add(r);
        }
        StringBuilder b = new StringBuilder();
        String[] ls = master.split("\n");
        boolean want = false, skip = false; int i = 0;
        List<String> written = new ArrayList<String>();
        for (String raw : ls) {
            String l = raw.trim();
            if (l.length() == 0) continue;
            if (l.startsWith("#EXT-X-STREAM-INF")) {
                want = true; skip = only >= 0 && i != only;
                if (!skip) { String r = audioRef(l); b.append(cleanInf(l, r != null && used.contains(r))).append('\n'); }
            } else if (want && !l.startsWith("#")) {
                if (!skip) b.append(prefix).append('v').append(i).append(".m3u8\n");
                i++; want = false; skip = false;
            } else if (l.startsWith("#EXT-X-MEDIA")) {
                if (!isAudioMedia(l) || !l.contains("URI=")) continue;   // subtitles / CC / URI-less renditions: references are stripped too
                Matcher g = GROUP_ID.matcher(l);
                if (!g.find()) continue;
                String grp = g.group(1);
                if (!used.contains(grp) || written.contains(grp)) continue;   // one rendition per group (the one audioGroups picked)
                written.add(grp);
                int j = indexOf(aud, grp);
                b.append(URI.matcher(l).replaceFirst(Matcher.quoteReplacement("URI=\"" + prefix + "a" + j + ".m3u8\""))).append('\n');
            } else b.append(l).append('\n');
        }
        return b.toString();
    }

    /**
     * Live edge with a manually chosen quality: one-variant master with absolute source URLs (variant + its audio rendition) —
     * the bare variant playlist of a separate-audio master is VIDEO ONLY. null when the variant has no separate audio
     * (then the variant URL itself is fine, as before).
     */
    public static String singleMaster(String master, String baseUrl, String variantUrl) {
        if (master == null || variantUrl == null) return null;
        List<Audio> aud = audioGroups(master, baseUrl);
        if (aud.isEmpty()) return null;
        List<String> infs = streamInfs(master), urls = Nv152YtPure.masterVariants(master, baseUrl);
        int vi = urls.indexOf(variantUrl);
        if (vi < 0 || vi >= infs.size()) return null;
        // same URL listed twice (YouTube: 240p with HE-AAC and with AAC-LC) -> prefer the AAC-LC/highest bandwidth one
        long bw = -1;
        for (int i = 0; i < urls.size(); i++) if (urls.get(i).equals(variantUrl)) { long b = bandwidth(infs.get(i)); if (b > bw) { bw = b; vi = i; } }
        String r = audioRef(infs.get(vi));
        Audio a = r == null ? null : find(aud, r);
        if (a == null) return null;
        StringBuilder b = new StringBuilder("#EXTM3U\n");
        b.append("#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\"").append(a.group).append("\",NAME=\"Default\",DEFAULT=YES,AUTOSELECT=YES,URI=\"").append(a.url).append("\"\n");
        b.append(cleanInf(infs.get(vi), true)).append('\n').append(variantUrl).append('\n');
        return b.toString();
    }

    static long bandwidth(String inf) {
        Matcher m = Pattern.compile("(?:^|[:,])BANDWIDTH=(\\d+)").matcher(inf);
        return m.find() ? Long.parseLong(m.group(1)) : 0;
    }

    // ================================================================== audio watchdog (extends r3)
    /**
     * Combined "is sound playing" state. metrics: r3 MediaPlayer.getMetrics() reading (1 audio decoder, 0 video only, -1 unknown).
     * expectAudioPl: the proxy serves an audio rendition for this session; audioReqs: how often the player fetched it.
     * Separate audio expected but its playlist never requested = the player is not playing sound (works without metrics,
     * e.g. on players that report none). Otherwise the metrics decide; an audio playlist that IS being fetched with unknown
     * metrics counts as sound.
     */
    public static int combined(int metrics, boolean expectAudioPl, int audioReqs) {
        if (expectAudioPl && audioReqs <= 0) return 0;
        if (metrics < 0 && expectAudioPl) return 1;
        return metrics;
    }

    /** One short diagnostic line (logcat tag Nv155Live). */
    public static String diag(String client, boolean sepAudio, int variant, String audioGroup, int masterReqs, int videoReqs, int audioReqs, int metrics, int tracksAudio) {
        return "live155 client=" + client + " sepAudio=" + sepAudio + " var=" + variant + " aGroup=" + audioGroup
                + " req m/v/a=" + masterReqs + "/" + videoReqs + "/" + audioReqs + " metrics=" + metrics + " trackAudio=" + tracksAudio;
    }
}
