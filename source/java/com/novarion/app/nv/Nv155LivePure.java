package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class Nv155LivePure {
    private Nv155LivePure() {}

    static final Pattern GROUP_ID = Pattern.compile("GROUP-ID=\"([^\"]*)\"");
    static final Pattern URI = Pattern.compile("URI=\"([^\"]*)\"");
    static final Pattern AUDIO_REF = Pattern.compile("(?:^|,)AUDIO=\"([^\"]*)\"");


    public static final class Audio { public String group, url; public boolean dflt; }

    static boolean isAudioMedia(String l) { return l.startsWith("#EXT-X-MEDIA:") && l.contains("TYPE=AUDIO"); }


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


    public static String audioRef(String streamInf) {
        if (streamInf == null) return null;
        int c = streamInf.indexOf(':');
        Matcher m = AUDIO_REF.matcher(c < 0 ? streamInf : streamInf.substring(c + 1));
        return m.find() ? m.group(1) : null;
    }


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


    public static boolean separateAudio(String master, String baseUrl) {
        List<Audio> a = audioGroups(master, baseUrl);
        if (a.isEmpty()) return false;
        for (String inf : streamInfs(master)) { String r = audioRef(inf); if (r != null && find(a, r) != null) return true; }
        return false;
    }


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
                if (!isAudioMedia(l) || !l.contains("URI=")) continue;
                Matcher g = GROUP_ID.matcher(l);
                if (!g.find()) continue;
                String grp = g.group(1);
                if (!used.contains(grp) || written.contains(grp)) continue;
                written.add(grp);
                int j = indexOf(aud, grp);
                b.append(URI.matcher(l).replaceFirst(Matcher.quoteReplacement("URI=\"" + prefix + "a" + j + ".m3u8\""))).append('\n');
            } else b.append(l).append('\n');
        }
        return b.toString();
    }


    public static String singleMaster(String master, String baseUrl, String variantUrl) {
        if (master == null || variantUrl == null) return null;
        List<Audio> aud = audioGroups(master, baseUrl);
        if (aud.isEmpty()) return null;
        List<String> infs = streamInfs(master), urls = Nv152YtPure.masterVariants(master, baseUrl);
        int vi = urls.indexOf(variantUrl);
        if (vi < 0 || vi >= infs.size()) return null;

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


    public static int combined(int metrics, boolean expectAudioPl, int audioReqs) {
        if (expectAudioPl && audioReqs <= 0) return 0;
        if (metrics < 0 && expectAudioPl) return 1;
        return metrics;
    }


    public static String diag(String client, boolean sepAudio, int variant, String audioGroup, int masterReqs, int videoReqs, int audioReqs, int metrics, int tracksAudio) {
        return "live155 client=" + client + " sepAudio=" + sepAudio + " var=" + variant + " aGroup=" + audioGroup
                + " req m/v/a=" + masterReqs + "/" + videoReqs + "/" + audioReqs + " metrics=" + metrics + " trackAudio=" + tracksAudio;
    }
}
