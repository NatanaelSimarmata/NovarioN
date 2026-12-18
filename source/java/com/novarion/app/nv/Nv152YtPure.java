package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1.23 vc23 worker "yt": pure logic (no android.*) of C3/C4/C5/C6, unit-tested in qa152/yt/.
 *  - C4 playback speeds + the live speed rules (Nova 21:48: <1x anytime, >1x only behind the live edge, back to 1x at the edge)
 *  - C4 caption choice persistence + YouTube timedtext auto-translate (&tlang=)
 *  - C5 live DVR: HLS media-playlist parsing, YouTube "/sq/N/" segment template, the proxy's EVENT playlist, oldest-segment
 *    binary search, timeline <-> bar mapping
 *  - C5b floating tile position (clamp inside the screen, stored as fractions so rotation / size changes keep it on screen)
 *  - C6 restore decision for the last mode
 */
public final class Nv152YtPure {
    private Nv152YtPure() {}

    // ================================================================== C4 speed
    public static final float[] SPEEDS = {0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f};

    /** "0.25×" / "0,25×" (comma languages) / normal label for 1. */
    public static String speedLabel(float s, String normal, boolean comma) {
        if (Math.abs(s - 1f) < 0.001f) return normal;
        String t;
        if (Math.abs(s - Math.round(s)) < 0.001f) t = String.valueOf(Math.round(s));
        else {
            t = String.valueOf(s);
            if (t.endsWith("0") && t.indexOf('.') >= 0 && t.length() > 3) t = t.substring(0, t.length() - 1);
        }
        if (comma) t = t.replace('.', ',');
        return t + "\u00D7";
    }

    /** Nearest allowed speed (sanitises stored / odd values). */
    public static float snapSpeed(float s) {
        float best = 1f, d = Float.MAX_VALUE;
        for (float x : SPEEDS) { float e = Math.abs(x - s); if (e < d) { d = e; best = x; } }
        return best;
    }

    /**
     * Edge threshold, measured from the END of the newest segment: the platform player starts a live HLS stream 3 segments
     * before the newest one (= ~4 segments behind its end) and drifts a little; anything closer counts as "at the live edge".
     */
    public static long edgeMs(long segMs) { return Math.max(10000L, segMs * 5 + 3000L); }

    public static boolean atEdge(long behindMs, long segMs) { return behindMs <= edgeMs(segMs); }

    /**
     * Live speed rule. 0 = allowed, 1 = refused (>1x while at the live edge / no DVR), never refuses VOD.
     */
    public static int liveSpeedCheck(float s, boolean live, boolean dvr, long behindMs, long segMs) {
        if (!live || s <= 1.0001f) return 0;
        if (!dvr) return 1;
        return atEdge(behindMs, segMs) ? 1 : 0;
    }

    // ================================================================== C4 captions
    /** Stored caption choice: "off", or lang|asr(0/1)|tlang (tlang may be empty). null/"" = never chosen. */
    public static String ccEncode(String lang, boolean asr, String tlang) {
        if (lang == null) return "off";
        return lang.replace("|", "") + "|" + (asr ? "1" : "0") + "|" + (tlang == null ? "" : tlang.replace("|", ""));
    }

    /** {lang, asr("1"/"0"), tlang} or null when off / never chosen / malformed. */
    public static String[] ccDecode(String s) {
        if (s == null || s.length() == 0 || "off".equals(s)) return null;
        String[] p = s.split("\\|", -1);
        if (p.length != 3 || p[0].length() == 0) return null;
        return p;
    }

    /** Adds (or replaces) &tlang= on a timedtext URL. code null/"" removes it. */
    public static String withTlang(String url, String code) {
        if (url == null) return null;
        String u = url.replaceAll("([?&])tlang=[^&]*&?", "$1");
        if (u.endsWith("&") || u.endsWith("?")) u = u.substring(0, u.length() - 1);
        if (code == null || code.length() == 0) return u;
        return u + (u.contains("?") ? "&" : "?") + "tlang=" + code;
    }

    /** Java Locale tag for a YouTube language code ("zh-Hant" ok, "iw" -> "he" handled by Locale itself). */
    public static String localeTag(String code) {
        if (code == null) return "";
        return code.replace('_', '-');
    }

    // ================================================================== C5 HLS / DVR
    public static final class Seg { public double dur; public String url; public long sq; public boolean disc; }   // disc: #EXT-X-DISCONTINUITY before it (1.23 r2)
    public static final class Media {
        public long mediaSeq = -1; public double target; public final List<Seg> segs = new ArrayList<Seg>();
        public long discSeq;                // #EXT-X-DISCONTINUITY-SEQUENCE of the source playlist (1.23 r2)
        public long firstSq() { return segs.isEmpty() ? -1 : segs.get(0).sq; }
        /** Span of the playlist itself (ms): YouTube DVR playlists (ANDROID_VR 1.65, "playlist_type/DVR") list the whole window. */
        public long spanMs() { return segs.isEmpty() ? 0 : (headSq() - firstSq() + 1) * segMs(); }
        public boolean ended;
        public long headSq() { return segs.isEmpty() ? -1 : segs.get(segs.size() - 1).sq; }
        public long segMs() {
            if (segs.isEmpty()) return target > 0 ? Math.round(target * 1000) : 5000;
            double t = 0; for (Seg s : segs) t += s.dur;
            long v = Math.round(t * 1000 / segs.size());
            return v < 500 ? 500 : v;
        }
    }

    /** Parses a media playlist (relative URIs resolved against base by the caller-provided resolver = simple prefix rule). */
    public static Media parseMedia(String text, String baseUrl) {
        Media m = new Media();
        if (text == null) return m;
        String[] ls = text.split("\n");
        double pending = -1; boolean disc = false;
        long sq = 0; boolean seqSet = false;
        for (String raw : ls) {
            String l = raw.trim();
            if (l.length() == 0) continue;
            if (l.startsWith("#EXT-X-MEDIA-SEQUENCE:")) { try { sq = Long.parseLong(l.substring(22).trim()); m.mediaSeq = sq; seqSet = true; } catch (Throwable ignored) {} }
            else if (l.startsWith("#EXT-X-TARGETDURATION:")) { try { m.target = Double.parseDouble(l.substring(22).trim()); } catch (Throwable ignored) {} }
            else if (l.startsWith("#EXTINF:")) {
                String v = l.substring(8); int c = v.indexOf(',');
                if (c >= 0) v = v.substring(0, c);
                try { pending = Double.parseDouble(v.trim()); } catch (Throwable t) { pending = -1; }
            }
            else if (l.startsWith("#EXT-X-ENDLIST")) m.ended = true;
            else if (l.startsWith("#EXT-X-DISCONTINUITY-SEQUENCE:")) { try { m.discSeq = Long.parseLong(l.substring(30).trim()); } catch (Throwable ignored) {} }
            else if (l.equals("#EXT-X-DISCONTINUITY")) disc = true;
            else if (!l.startsWith("#")) {
                Seg s = new Seg();
                s.dur = pending > 0 ? pending : (m.target > 0 ? m.target : 5);
                s.url = resolve(baseUrl, l);
                Long fromUrl = sqOf(s.url);
                s.sq = fromUrl != null ? fromUrl : sq;
                s.disc = disc; disc = false;
                m.segs.add(s);
                sq = s.sq + 1;
                pending = -1;
            }
        }
        if (!seqSet && !m.segs.isEmpty()) m.mediaSeq = m.segs.get(0).sq;
        return m;
    }

    static String resolve(String base, String u) {
        if (u.startsWith("http://") || u.startsWith("https://")) return u;
        if (base == null) return u;
        if (u.startsWith("/")) {
            int i = base.indexOf("://"); int j = i < 0 ? -1 : base.indexOf('/', i + 3);
            return j < 0 ? base + u : base.substring(0, j) + u;
        }
        int q = base.indexOf('?'); String b = q >= 0 ? base.substring(0, q) : base;
        int k = b.lastIndexOf('/');
        return (k >= 0 ? b.substring(0, k + 1) : b + "/") + u;
    }

    static final Pattern SQ = Pattern.compile("/sq/(\\d+)/");

    public static Long sqOf(String url) {
        if (url == null) return null;
        Matcher m = SQ.matcher(url);
        Long r = null;
        while (m.find()) { try { r = Long.parseLong(m.group(1)); } catch (Throwable ignored) {} }
        return r;
    }

    /** Segment URL template {prefix, suffix} around the sequence number (YouTube live: ".../sq/3911/goap/..."), null if absent. */
    public static String[] template(String segUrl) {
        if (segUrl == null) return null;
        Matcher m = SQ.matcher(segUrl);
        int s = -1, e = -1;
        while (m.find()) { s = m.start(1); e = m.end(1); }
        if (s < 0) return null;
        return new String[]{segUrl.substring(0, s), segUrl.substring(e)};
    }

    public static String segUrl(String[] tpl, long sq) { return tpl[0] + sq + tpl[1]; }

    /**
     * The proxy's media playlist: EVENT type (so the platform player starts at the FIRST listed segment), from
     * max(startSq, playSq - back) to min(headSq, max(playSq, startSq) + ahead). Real segment URLs / durations are used for the
     * segments still in the live window, the template for older ones. No ENDLIST (stays live, refreshed by the player).
     */
    public static String eventPlaylist(Media live, String[] tpl, long startSq, long playSq, long headSq, int back, int ahead) {
        long segMs = live.segMs();
        long from = Math.max(startSq, playSq - back);
        long to = Math.min(headSq, Math.max(playSq, startSq) + ahead);
        if (to < from) to = from;
        double maxDur = segMs / 1000.0;
        StringBuilder b = new StringBuilder(4096);
        StringBuilder body = new StringBuilder(4096);
        // 1.23 r2: real discontinuities are carried over (count before 'from' -> DISCONTINUITY-SEQUENCE, stays consistent while sliding)
        long discBefore = live.discSeq;
        for (Seg s : live.segs) { if (s.sq > from) break; if (s.disc) discBefore++; }
        for (long sq = from; sq <= to; sq++) {
            Seg real = null;
            int i = live.segs.isEmpty() ? -1 : (int) (sq - live.segs.get(0).sq);
            if (i >= 0 && i < live.segs.size() && live.segs.get(i).sq == sq) real = live.segs.get(i);
            else for (Seg s : live.segs) if (s.sq == sq) { real = s; break; }
            double d = real != null ? real.dur : segMs / 1000.0;
            if (d > maxDur) maxDur = d;
            if (real != null && real.disc && sq > from) body.append("#EXT-X-DISCONTINUITY\n");
            body.append("#EXTINF:").append(fmt(d)).append(",\n").append(real != null ? real.url : segUrl(tpl, sq)).append('\n');
        }
        b.append("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-PLAYLIST-TYPE:EVENT\n");
        b.append("#EXT-X-TARGETDURATION:").append((long) Math.ceil(maxDur)).append('\n');
        b.append("#EXT-X-MEDIA-SEQUENCE:").append(from).append('\n');
        if (discBefore > 0) b.append("#EXT-X-DISCONTINUITY-SEQUENCE:").append(discBefore).append('\n');
        b.append(body);
        return b.toString();
    }

    static String fmt(double d) {
        String s = String.format(java.util.Locale.US, "%.3f", d);
        return s;
    }

    /** Variant URLs of a master playlist (in order) + the master rewritten to "prefix + i + .m3u8". */
    public static List<String> masterVariants(String master, String baseUrl) {
        List<String> out = new ArrayList<String>();
        if (master == null) return out;
        String[] ls = master.split("\n");
        boolean want = false;
        for (String raw : ls) {
            String l = raw.trim();
            if (l.startsWith("#EXT-X-STREAM-INF")) want = true;
            else if (want && l.length() > 0 && !l.startsWith("#")) { out.add(resolve(baseUrl, l)); want = false; }
        }
        return out;
    }

    public static String rewriteMaster(String master, String prefix) {
        StringBuilder b = new StringBuilder();
        String[] ls = master.split("\n");
        boolean want = false; int i = 0;
        for (String raw : ls) {
            String l = raw.trim();
            if (l.length() == 0) continue;
            if (l.startsWith("#EXT-X-STREAM-INF")) { want = true; b.append(stripGroups(l)).append('\n'); }
            else if (want && !l.startsWith("#")) { b.append(prefix).append(i++).append(".m3u8\n"); want = false; }
            else if (l.startsWith("#EXT-X-MEDIA") && l.contains("URI=")) continue;   // alternate renditions are not proxied
            else b.append(l).append('\n');
        }
        return b.toString();
    }

    static final Pattern GROUP_ATTR = Pattern.compile("(AUDIO|VIDEO|SUBTITLES|CLOSED-CAPTIONS)=\"[^\"]*\"");

    /**
     * 1.23 r2 (phone test 6 "Couldn't go back in this live stream"): the rewritten master dropped the #EXT-X-MEDIA renditions
     * (YouTube: GROUP-ID="vtt" subtitles) but every #EXT-X-STREAM-INF still said SUBTITLES="vtt". Android's HLS parser
     * (libstagefright httplive M3UParser) refuses a variant that references an undefined media group -> ERROR_MALFORMED ->
     * MediaPlayer error -> the DVR toast. Group references are removed together with the renditions (quoted values only;
     * CLOSED-CAPTIONS=NONE stays). The YouTube live variants are muxed TS (audio + video), so nothing playable is lost.
     */
    public static String stripGroups(String streamInf) {
        int c = streamInf.indexOf(':');
        if (c < 0) return streamInf;
        String head = streamInf.substring(0, c + 1);
        List<String> keep = new ArrayList<String>();
        for (String a : splitAttrs(streamInf.substring(c + 1))) if (!GROUP_ATTR.matcher(a).matches()) keep.add(a);
        StringBuilder b = new StringBuilder(head);
        for (int i = 0; i < keep.size(); i++) { if (i > 0) b.append(','); b.append(keep.get(i)); }
        return b.toString();
    }

    /** Splits an HLS attribute list on commas outside quotes. */
    public static List<String> splitAttrs(String s) {
        List<String> out = new ArrayList<String>();
        StringBuilder cur = new StringBuilder(); boolean q = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"') q = !q;
            if (ch == ',' && !q) { if (cur.length() > 0) out.add(cur.toString()); cur.setLength(0); }
            else cur.append(ch);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    /** Strict check like Android's M3UParser: group ids referenced by a variant but not defined by an #EXT-X-MEDIA (must be empty). */
    public static List<String> undefinedGroups(String master) {
        List<String> defined = new ArrayList<String>(), bad = new ArrayList<String>();
        Pattern gid = Pattern.compile("GROUP-ID=\"([^\"]*)\"");
        for (String raw : master.split("\n")) {
            String l = raw.trim();
            if (l.startsWith("#EXT-X-MEDIA:")) { Matcher m = gid.matcher(l); if (m.find()) defined.add(m.group(1)); }
        }
        for (String raw : master.split("\n")) {
            String l = raw.trim();
            if (!l.startsWith("#EXT-X-STREAM-INF")) continue;
            Matcher m = GROUP_ATTR.matcher(l);
            while (m.find()) {
                String v = m.group(); v = v.substring(v.indexOf('"') + 1, v.length() - 1);
                if (!defined.contains(v) && !bad.contains(v)) bad.add(v);
            }
        }
        return bad;
    }

    /** Index of the single variant used when the adaptive (master) DVR path fails: highest height <= maxH, else the lowest. */
    public static int pickVariant(String master, int maxH) {
        if (master == null) return 0;
        int i = -1, best = -1, bestH = -1, low = 0, lowH = Integer.MAX_VALUE;
        Pattern res = Pattern.compile("RESOLUTION=(\\d+)x(\\d+)");
        for (String raw : master.split("\n")) {
            String l = raw.trim();
            if (!l.startsWith("#EXT-X-STREAM-INF")) continue;
            i++;
            Matcher m = res.matcher(l);
            int h = m.find() ? Integer.parseInt(m.group(2)) : 0;
            if (h <= maxH && h > bestH) { bestH = h; best = i; }
            if (h < lowH) { lowH = h; low = i; }
        }
        return best >= 0 ? best : i < 0 ? 0 : low;
    }

    public interface Exists { boolean at(long sq); }

    /**
     * Oldest available sequence number in [lo, head] assuming availability is contiguous up to head
     * (YouTube DVR window). Returns head when nothing older exists. ~log2(head-lo) probes.
     */
    public static long oldest(long lo, long head, Exists ex) {
        if (lo < 0) lo = 0;
        if (lo >= head) return head;
        if (ex.at(lo)) return lo;
        long bad = lo, good = head;           // invariant: bad missing, good present (head assumed present)
        while (good - bad > 1) {
            long mid = bad + (good - bad) / 2;
            if (ex.at(mid)) good = mid; else bad = mid;
        }
        return good;
    }

    /** Bar progress 0..1000 of an absolute timeline position. */
    public static int barOf(long posMs, long oldestMs, long headMs) {
        if (headMs <= oldestMs) return 1000;
        long p = (posMs - oldestMs) * 1000 / (headMs - oldestMs);
        return (int) Math.max(0, Math.min(1000, p));
    }

    public static long posOfBar(int bar, long oldestMs, long headMs) {
        bar = Math.max(0, Math.min(1000, bar));
        return oldestMs + (headMs - oldestMs) * bar / 1000;
    }

    /** Sequence number to start the proxy at for an absolute timeline position (clamped to [oldest, head - 3]). */
    public static long sqForPos(long posMs, long segMs, long oldestSq, long headSq) {
        long sq = segMs <= 0 ? headSq : posMs / segMs;
        long max = Math.max(oldestSq, headSq - 3);
        return Math.max(oldestSq, Math.min(max, sq));
    }

    /** "-1:02:03" style behind-live text (whole seconds). */
    public static String behindText(long ms) {
        if (ms < 0) ms = 0;
        long s = ms / 1000, h = s / 3600, m = (s % 3600) / 60, x = s % 60;
        return h > 0 ? String.format(java.util.Locale.US, "-%d:%02d:%02d", h, m, x) : String.format(java.util.Locale.US, "-%d:%02d", m, x);
    }

    // ================================================================== C5b floating tile
    /** Clamp v into [lo, hi] (hi < lo -> lo). */
    public static int clamp(int v, int lo, int hi) { return hi < lo ? lo : Math.max(lo, Math.min(hi, v)); }

    /** Stored fraction (0..1) of the free range -> px; frac < 0 = never dragged (caller uses its default). */
    public static int fromFrac(float f, int lo, int hi) {
        if (hi <= lo) return lo;
        f = Math.max(0f, Math.min(1f, f));
        return lo + Math.round((hi - lo) * f);
    }

    public static float toFrac(int v, int lo, int hi) {
        if (hi <= lo) return 0f;
        return Math.max(0f, Math.min(1f, (v - lo) / (float) (hi - lo)));
    }

    /** true once the finger moved further than slop (a drag, not a tap). */
    public static boolean isDrag(float dx, float dy, float slop) { return dx * dx + dy * dy > slop * slop; }

    // ================================================================== C6 last mode
    public static final String MODE_YT = "yt", MODE_MUSIC = "music";

    /**
     * Restore YouTube mode on a cold start? Only for a plain launcher start (MAIN + LAUNCHER, no data, no "don't restore"
     * extra), last mode = yt, a Google (non-guest) user, and no in-app launch (Dynamic Island / AI) in flight.
     */
    public static boolean shouldRestore(String last, String action, boolean launcherCat, boolean hasData, boolean noRestore, boolean guest, boolean internal) {
        if (!MODE_YT.equals(last)) return false;
        if (!"android.intent.action.MAIN".equals(action) || !launcherCat) return false;
        if (hasData || noRestore || guest || internal) return false;
        return true;
    }

    /** onNewIntent while YouTube mode is up: should it step aside so the intent's target is visible? */
    public static boolean leaveForIntent(String action, boolean launcherCat, boolean hasData, boolean noRestore) {
        if (noRestore) return true;
        if (hasData) return true;
        if (action == null) return true;                                   // component intents (media notification, widget, DI)
        if ("android.intent.action.MAIN".equals(action)) return !launcherCat;
        return true;                                                       // VIEW / SEND / SEARCH ... = a target
    }
}
