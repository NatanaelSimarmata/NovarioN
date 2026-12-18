package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * NovarioN 1.23 r25 pure logic (qa181). No Android classes. Public: cross-package rule.
 * Own implementation only (page/API parsing written for NovarioN; no Seal/yt-dlp code).
 *  1 DI portrait-lock geometry (window surface must be the swapped rect, child drawn rotated inside)
 *  2 merged/flush expanded shrink in landscape
 *  3 chat media pinch-zoom clamps
 *  4 Import v2: Gemini plan + Alight XML -> editor slots
 *  5 social downloader extraction parsers (TikTok/IG/YouTube/CapCut/generic)
 */
public final class Nv181Pure {
    private Nv181Pure() {}

    // ============================================================ 1: DI portrait lock
    /**
     * r24 root cause of the tiny sliver: the WINDOW was pw x ph and the root view rotated
     * +-90 inside it, so the window surface clipped the rotated pill to a ph-tall strip.
     * r25: window = swapped rect ph x pw flush to the camera short edge, vertically centred;
     * the view keeps portrait coordinates and rotates its canvas inside the window, so the
     * full portrait pill is visible. rotation 3 = camera edge RIGHT, else LEFT.
     * Returns {x, y, winW, winH, canvasDeg}.
     */
    public static int[] lockWindow(int rotation, int pw, int ph, int screenW, int screenH) {
        boolean right = rotation == 3;
        int winW = Math.max(1, ph), winH = Math.max(1, pw);
        int x = right ? Math.max(0, screenW - winW) : 0;
        int y = clamp((screenH - winH) / 2, 0, Math.max(0, screenH - winH));
        return new int[]{x, y, winW, winH, right ? 90 : -90};
    }
    /** Portrait pill size for the lock: full portrait size, only capped so it fits the short edge. */
    public static int lockPw(int wantPw, int screenH, int marginPx, int minPw) {
        int cap = Math.max(minPw, screenH - Math.max(0, marginPx));
        return clamp(wantPw, Math.min(minPw, cap), cap);
    }

    // ============================================================ 2: expanded shrink (landscape)
    /**
     * Merged/flush expanded card in landscape must stay portrait-proportioned: at most
     * 300 dp wide and at most 42% of the landscape height (was 320 dp wide, full card
     * height ~180 dp = over half of a ~360 dp landscape screen).
     */
    public static float expandedScale(int cardW, int cardH, int screenH, float density) {
        if (cardW <= 0 || cardH <= 0 || screenH <= 0) return 1f;
        float s = Math.min(1f, Math.min(300f * density / cardW, 0.42f * screenH / cardH));
        return Math.max(0.45f, Math.min(1f, s));
    }
    public static int scaledPx(int px, float scale) { return Math.max(1, Math.round(px * scale)); }

    // ============================================================ 3: chat zoom
    public static float zoomClamp(float z) { return Math.max(1f, Math.min(5f, z)); }
    /** Pan clamp so the zoomed media cannot be dragged fully off screen. */
    public static float panClamp(float pan, float zoom, int viewPx) {
        float max = Math.max(0f, (zoomClamp(zoom) - 1f) * viewPx / 2f);
        return Math.max(-max, Math.min(max, pan));
    }
    public static float doubleTapZoom(float z) { return z > 1.05f ? 1f : 2.5f; }

    public static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(Math.max(lo, hi), v)); }
    public static float clampF(float v, float lo, float hi) {
        if (Float.isNaN(v)) return lo;
        return Math.max(lo, Math.min(hi, v));
    }

    // ============================================================ 5: downloader classification
    /** First http(s) URL inside pasted share text, or "" . */
    public static String cleanUrl(String s) {
        if (s == null) return "";
        Matcher m = Pattern.compile("https?://[^\\s\"'<>]+").matcher(s.trim());
        if (!m.find()) return "";
        String u = m.group();
        while (u.length() > 0 && ".,;:!?)]".indexOf(u.charAt(u.length() - 1)) >= 0) u = u.substring(0, u.length() - 1);
        return u;
    }
    public static String host(String url) {
        String u = cleanUrl(url).toLowerCase(Locale.ROOT);
        int i = u.indexOf("://"); if (i < 0) return "";
        u = u.substring(i + 3);
        int j = u.indexOf('/'); if (j >= 0) u = u.substring(0, j);
        j = u.indexOf('?'); if (j >= 0) u = u.substring(0, j);
        j = u.indexOf(':'); if (j >= 0) u = u.substring(0, j);
        return u.startsWith("www.") ? u.substring(4) : u;
    }
    /** Site key for a link, "" when not a link at all. */
    public static String site(String url) {
        String h = host(url);
        if (h.length() == 0) return "";
        if (h.contains("tiktok")) return "tiktok";
        if (h.contains("instagram")) return "instagram";
        if (h.contains("youtube") || h.equals("youtu.be")) return "youtube";
        if (h.contains("capcut")) return "capcut";
        if (h.contains("alight")) return "alight";
        if (h.contains("facebook") || h.equals("fb.watch")) return "facebook";
        if (h.contains("twitter") || h.equals("x.com")) return "twitter";
        if (h.contains("reddit")) return "reddit";
        if (h.contains("pinterest") || h.equals("pin.it")) return "pinterest";
        if (h.contains("templateviral")) return "templateviral";
        return "generic";
    }
    public static String siteLabel(String site) {
        if ("tiktok".equals(site)) return "TikTok";
        if ("instagram".equals(site)) return "Instagram";
        if ("youtube".equals(site)) return "YouTube";
        if ("capcut".equals(site)) return "CapCut";
        if ("alight".equals(site)) return "Alight Motion";
        if ("facebook".equals(site)) return "Facebook";
        if ("twitter".equals(site)) return "X / Twitter";
        if ("reddit".equals(site)) return "Reddit";
        if ("pinterest".equals(site)) return "Pinterest";
        if ("templateviral".equals(site)) return "TemplateViral";
        return "Link";
    }
    /** YouTube video id from watch/shorts/youtu.be/embed/live links, else "". */
    public static String youtubeId(String url) {
        String u = cleanUrl(url);
        Matcher m = Pattern.compile("(?:youtube\\.com/(?:watch\\?[^#]*v=|shorts/|embed/|live/|v/)|youtu\\.be/)([A-Za-z0-9_-]{6,20})").matcher(u);
        return m.find() ? m.group(1) : "";
    }
    public static boolean youtubeShorts(String url) { return cleanUrl(url).contains("/shorts/"); }

    /** One downloadable format. kind: video (muxed) / videoOnly / audio / image. */
    public static final class Fmt {
        public String label = "", url = "", mime = "video/mp4", kind = "video", ref = "";   // r27: page referer for CDN
        public int w, h; public long br; public boolean noWm;
        public Fmt() {}
        public Fmt(String label, String url, String mime, String kind, boolean noWm) {
            this.label = label; this.url = url; this.mime = mime; this.kind = kind; this.noWm = noWm;
        }
        public String ext() {
            if (mime.contains("webm")) return "webm";
            if (mime.contains("audio") || "audio".equals(kind)) return mime.contains("mp4") || mime.contains("m4a") ? "m4a" : "mp3";
            if (mime.contains("jpeg") || mime.contains("jpg")) return "jpg";
            if (mime.contains("png")) return "png";
            if (mime.contains("mpegurl") || url.contains(".m3u8")) return "mp4";
            return "mp4";
        }
    }

    /** JSON string unescape (\\uXXXX, \\/, \\", \\\\, \\n ...). */
    public static String unjson(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                switch (n) {
                    case 'u':
                        if (i + 4 < s.length()) {
                            try { b.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16)); i += 4; }
                            catch (Throwable e) { b.append('u'); }
                        } else b.append('u');
                        break;
                    case 'n': b.append('\n'); break;
                    case 't': b.append('\t'); break;
                    case 'r': b.append('\r'); break;
                    default: b.append(n); break;
                }
            } else b.append(c);
        }
        return b.toString().replace("&amp;", "&").trim();
    }

    static final Pattern P_JSONSTR = Pattern.compile("\"([A-Za-z0-9_]+)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    /** All values of a JSON string key in a page blob, unescaped, in order. */
    public static List<String> jsonVals(String blob, String key) {
        List<String> out = new ArrayList<String>();
        if (blob == null) return out;
        Matcher m = P_JSONSTR.matcher(blob);
        while (m.find()) if (key.equals(m.group(1))) {
            String v = unjson(m.group(2));
            if (v.length() > 0 && !out.contains(v)) out.add(v);
        }
        return out;
    }
    public static String jsonVal(String blob, String key) {
        List<String> v = jsonVals(blob, key);
        return v.isEmpty() ? "" : v.get(0);
    }
    static long jsonNumNear(String blob, int from, int to, String key) {
        if (blob == null) return 0;
        int a = Math.max(0, from), z = Math.min(blob.length(), to);
        if (z <= a) return 0;
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)").matcher(blob.substring(a, z));
        return m.find() ? Long.parseLong(m.group(1)) : 0;
    }
    static boolean looksMedia(String u) {
        if (u == null || !u.startsWith("http")) return false;
        String l = u.toLowerCase(Locale.ROOT);
        return l.contains(".mp4") || l.contains(".m3u8") || l.contains(".webm") || l.contains("mime=video")
                || l.contains("videoplayback") || l.contains("/video/") || l.contains("playaddr")
                || l.contains("mime_type=video") || l.contains(".mov");
    }
    static void addFmt(List<Fmt> out, Fmt f) {
        if (f == null || f.url == null || !f.url.startsWith("http")) return;
        for (Fmt x : out) if (x.url.equals(f.url)) return;
        out.add(f);
    }
    static String resLabel(int w, int h) {
        int r = Math.min(w, h);
        return r > 0 ? r + "p" : "";
    }

    /**
     * TikTok formats from the share page blob. playAddr / bitrate PlayAddr = the clean
     * (no-watermark) source TikTok itself plays; downloadAddr carries the watermark and
     * is only offered labelled as such, never preferred.
     */
    public static List<Fmt> tiktokFormats(String blob) {
        List<Fmt> out = new ArrayList<Fmt>();
        if (blob == null) return out;
        // bitrate variants first (quality choice): each PlayAddr UrlList near a Bitrate/Width
        Matcher bm = Pattern.compile("\"(?:PlayAddr|playAddr)\"\\s*:\\s*\\{[^}]*?\"UrlList\"\\s*:\\s*\\[\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(blob);
        while (bm.find()) {
            String u = unjson(bm.group(1));
            int a = Math.max(0, bm.start() - 700);
            long br = jsonNumNear(blob, a, bm.start(), "Bitrate");
            if (br == 0) br = jsonNumNear(blob, bm.start(), bm.end() + 700, "Bitrate");
            int w = (int) jsonNumNear(blob, a, bm.end() + 700, "Width");
            int h = (int) jsonNumNear(blob, a, bm.end() + 700, "Height");
            String lab = resLabel(w, h);
            if (lab.length() == 0 && br > 0) lab = Math.round(br / 1000f) + " kbps";
            Fmt f = new Fmt("Tanpa watermark" + (lab.length() > 0 ? " · " + lab : ""), u, "video/mp4", "video", true);
            f.w = w; f.h = h; f.br = br;
            addFmt(out, f);
        }
        for (String u : jsonVals(blob, "playAddr")) {
            if (looksMedia(u)) addFmt(out, new Fmt("Tanpa watermark", u, "video/mp4", "video", true));
        }
        for (String u : jsonVals(blob, "play_addr")) {
            if (looksMedia(u)) addFmt(out, new Fmt("Tanpa watermark", u, "video/mp4", "video", true));
        }
        for (String u : jsonVals(blob, "downloadAddr")) {
            if (looksMedia(u)) addFmt(out, new Fmt("Dengan watermark", u, "video/mp4", "video", false));
        }
        // music / audio track when exposed
        Matcher mm = Pattern.compile("\"music\"\\s*:\\s*\\{.{0,1200}?\"playUrl\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"", Pattern.DOTALL).matcher(blob);
        if (mm.find()) addFmt(out, new Fmt("Audio saja", unjson(mm.group(1)), "audio/mp4", "audio", true));
        sortFormats(out);
        return out;
    }

    /** Instagram / Facebook / generic embedded JSON formats. */
    public static List<Fmt> socialFormats(String blob, String site) {
        List<Fmt> out = new ArrayList<Fmt>();
        if (blob == null) return out;
        String[][] keys = {
                {"browser_native_hd_url", "HD"}, {"browser_native_sd_url", "SD"},
                {"playable_url_quality_hd", "HD"}, {"playable_url", "Video"},
                {"video_url", "Video"}, {"videoUrl", "Video"}, {"contentUrl", "Video"},
        };
        for (String[] k : keys) for (String u : jsonVals(blob, k[0])) {
            if (looksMedia(u)) addFmt(out, new Fmt(k[1] + " · tanpa watermark", u, "video/mp4", "video", true));
        }
        // video_versions: [{url,width,height}...] quality choice
        Matcher vm = Pattern.compile("\"url\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"\\s*,\\s*\"width\"\\s*:\\s*(\\d+)\\s*,\\s*\"height\"\\s*:\\s*(\\d+)").matcher(blob);
        while (vm.find()) {
            String u = unjson(vm.group(1));
            if (!looksMedia(u)) continue;
            int w = Integer.parseInt(vm.group(2)), h = Integer.parseInt(vm.group(3));
            Fmt f = new Fmt(resLabel(w, h) + " · tanpa watermark", u, "video/mp4", "video", true);
            f.w = w; f.h = h;
            addFmt(out, f);
        }
        addOgVideo(out, blob);
        sortFormats(out);
        return out;
    }

    static void addOgVideo(List<Fmt> out, String blob) {
        Matcher m = Pattern.compile("(?is)<meta[^>]+(?:property|name)=\"(?:og:video(?::secure_url|:url)?|twitter:player:stream)\"[^>]+content=\"([^\"]+)\"").matcher(blob);
        while (m.find()) {
            String u = unjson(m.group(1));
            if (looksMedia(u)) addFmt(out, new Fmt("Video · tanpa watermark", u, u.contains(".m3u8") ? "application/x-mpegURL" : "video/mp4", "video", true));
        }
        Matcher m2 = Pattern.compile("(?is)<meta[^>]+content=\"([^\"]+)\"[^>]+(?:property|name)=\"(?:og:video(?::secure_url|:url)?|twitter:player:stream)\"").matcher(blob);
        while (m2.find()) {
            String u = unjson(m2.group(1));
            if (looksMedia(u)) addFmt(out, new Fmt("Video · tanpa watermark", u, "video/mp4", "video", true));
        }
    }

    /** CapCut / TemplateViral / generic page: og:video + embedded mp4/m3u8 URLs. */
    public static List<Fmt> genericFormats(String blob) {
        List<Fmt> out = new ArrayList<Fmt>();
        if (blob == null) return out;
        addOgVideo(out, blob);
        for (String key : new String[]{"video_url", "videoUrl", "playUrl", "play_url", "downloadUrl", "contentUrl", "src"}) {
            for (String u : jsonVals(blob, key)) {
                if (looksMedia(u)) addFmt(out, new Fmt("Video · tanpa watermark", u, u.contains(".m3u8") ? "application/x-mpegURL" : "video/mp4", "video", true));
            }
        }
        Matcher m = Pattern.compile("https?://[^\\s\"'<>\\\\]+\\.(?:mp4|m3u8|webm)(?:\\?[^\\s\"'<>\\\\]*)?").matcher(blob);
        while (m.find() && out.size() < 8) {
            String u = unjson(m.group());
            addFmt(out, new Fmt("Video · tanpa watermark", u, u.contains(".m3u8") ? "application/x-mpegURL" : "video/mp4", "video", true));
        }
        sortFormats(out);
        return out;
    }

    /**
     * YouTube formats from an Innertube player response (own parsing). Only entries with a
     * direct url are offered; signatureCipher-only entries are skipped (honest limit: some
     * videos/formats need cipher deciphering and are not offered).
     */
    public static List<Fmt> youtubeFormats(String playerJson) {
        List<Fmt> out = new ArrayList<Fmt>();
        if (playerJson == null) return out;
        Matcher m = Pattern.compile("\"url\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(playerJson);
        while (m.find()) {
            String u = unjson(m.group(1));
            if (!u.contains("videoplayback")) continue;
            int a = Math.max(0, m.start() - 900), z = Math.min(playerJson.length(), m.end() + 900);
            String ctx = playerJson.substring(a, z);
            String mime = jsonVal(ctx, "mimeType");
            String q = jsonVal(ctx, "qualityLabel");
            int w = (int) jsonNumNear(ctx, 0, ctx.length(), "width");
            int h = (int) jsonNumNear(ctx, 0, ctx.length(), "height");
            long br = jsonNumNear(ctx, 0, ctx.length(), "bitrate");
            boolean audio = mime.startsWith("audio");
            boolean muxed = !audio && (mime.contains("mp4a") || mime.contains("opus") && mime.contains("vp9") && ctx.contains("audioQuality"));
            // muxed entries live in "formats", adaptive (video-only) in "adaptiveFormats"
            int fi = playerJson.lastIndexOf("\"adaptiveFormats\"", m.start());
            int fj = playerJson.lastIndexOf("\"formats\"", m.start());
            if (!audio) muxed = fj > fi;
            String kind = audio ? "audio" : muxed ? "video" : "videoOnly";
            String lab;
            if (audio) lab = "Audio saja" + (br > 0 ? " · " + Math.round(br / 1000f) + " kbps" : "");
            else lab = (q.length() > 0 ? q : resLabel(w, h)) + (muxed ? " · video+audio" : " · video saja (tanpa suara)");
            Fmt f = new Fmt(lab, u, mime.length() > 0 ? mime : "video/mp4", kind, true);
            f.w = w; f.h = h; f.br = br;
            addFmt(out, f);
        }
        sortFormats(out);
        return out;
    }

    /** Best first: muxed no-watermark, then resolution/bitrate; watermark + audio last. */
    public static void sortFormats(List<Fmt> out) {
        java.util.Collections.sort(out, new java.util.Comparator<Fmt>() {
            public int compare(Fmt a, Fmt b) {
                int sa = score(a), sb = score(b);
                if (sa != sb) return sb - sa;
                long ra = (long) Math.min(a.w, a.h) * 100000 + a.br;
                long rb = (long) Math.min(b.w, b.h) * 100000 + b.br;
                return rb > ra ? 1 : rb < ra ? -1 : 0;
            }
        });
    }
    static int score(Fmt f) {
        int s = 0;
        if ("video".equals(f.kind)) s += 40;
        if ("videoOnly".equals(f.kind)) s += 20;
        if (f.noWm) s += 10;
        return s;
    }
    /** Dedupe near-identical labels keeping the best (first after sort). */
    public static List<Fmt> dedupeLabels(List<Fmt> in) {
        List<Fmt> out = new ArrayList<Fmt>();
        for (Fmt f : in) {
            boolean dup = false;
            for (Fmt x : out) if (x.label.equals(f.label)) { dup = true; break; }
            if (!dup) out.add(f);
        }
        return out;
    }

    public static String pageTitle(String blob) {
        if (blob == null) return "";
        String t = jsonVal(blob, "desc");
        Matcher m = Pattern.compile("(?is)<meta[^>]+(?:property|name)=\"(?:og:title|twitter:title)\"[^>]+content=\"([^\"]+)\"").matcher(blob);
        if (m.find()) t = unjson(m.group(1));
        if (t.length() == 0) {
            m = Pattern.compile("(?is)<title[^>]*>([^<]+)</title>").matcher(blob);
            if (m.find()) t = unjson(m.group(1));
        }
        return t.replaceAll("\\s+", " ").trim();
    }
    public static long pageDurMs(String blob) {
        if (blob == null) return 0;
        long d = jsonNumNear(blob, 0, blob.length(), "duration");
        if (d > 0 && d < 10000) return d * 1000L;          // seconds
        if (d >= 10000) return d;                           // already ms
        d = jsonNumNear(blob, 0, blob.length(), "lengthSeconds");
        return d > 0 ? d * 1000L : 0;
    }
    public static String safeName(String title, String fallback) {
        String t = title == null ? "" : title.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").trim();
        if (t.length() > 60) t = t.substring(0, 60).trim();
        return t.length() == 0 ? fallback : t;
    }

    // ============================================================ 4: Import v2 plan
    /** One replaceable slot from Gemini / Alight. kind: photo/video/text/music. */
    public static final class Slot {
        public String kind = "photo", text = "", label = "";
        public float cx = 0.5f, cy = 0.5f, s = 0.7f, rot = 0f;
        public int anim = -1;              // Nv131Anim type, -1 = none
        public long startMs, endMs;
        // r31 fidelity: per-slot recreation enums (Nv187Pure L_*/MO_*/GR_*/TR_*)
        public int layout = Nv187Pure.L_FULL, motion = Nv187Pure.MO_NONE;
        public int grade = Nv187Pure.GR_NONE, trans = Nv187Pure.TR_NONE;
        public float textCx = 0.5f, textCy = 0.5f;   // overlay text centre (frame fractions)
    }
    public static final class Plan {
        public long durMs;
        public int ratio = 0;              // editor ratio: 0=9:16, 2=16:9, 1=1:1
        public final List<Long> parts = new ArrayList<Long>();
        public final List<Slot> slots = new ArrayList<Slot>();
        public final List<String> texts = new ArrayList<String>();
        public final List<String> effects = new ArrayList<String>();
        public String note = "";
        public boolean ok() { return !parts.isEmpty() || !slots.isEmpty(); }
    }

    /** Animation name (Gemini/Alight wording) -> Nv131Anim type index, -1 unknown. */
    public static int animIndex(String name) {
        if (name == null) return -1;
        String n = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (n.contains("fade") || n.contains("pudar")) return 0;
        if (n.contains("slideleft") || n.contains("geserkiri")) return 1;
        if (n.contains("slideright") || n.contains("geserkanan")) return 2;
        if (n.contains("rise") || n.contains("slideup") || n.contains("naik")) return 3;
        if (n.contains("drop") || n.contains("slidedown") || n.contains("turun")) return 4;
        if (n.contains("zoomin") || n.contains("grow") || n.contains("membesar") || n.contains("scaleup")) return 5;
        if (n.contains("zoomout") || n.contains("shrink") || n.contains("mengecil")) return 6;
        if (n.contains("spin") || n.contains("rotate") || n.contains("putar")) return 7;
        if (n.contains("bounce") || n.contains("memantul")) return 8;
        if (n.contains("flash") || n.contains("kilat")) return 9;
        if (n.contains("glow") || n.contains("bright") || n.contains("pendar")) return 10;
        if (n.contains("flicker") || n.contains("kedip")) return 11;
        if (n.contains("glitch")) return 12;
        if (n.contains("shake") || n.contains("getar")) return 13;
        if (n.contains("flipx") || n.contains("flipup")) return 15;
        if (n.contains("flipy") || n.contains("flip")) return 16;
        if (n.contains("swing") || n.contains("ayun")) return 17;
        return -1;
    }

    static String section(String s, String key) {
        if (s == null) return "";
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\\[").matcher(s);
        if (!m.find()) return "";
        int depth = 1, i = m.end();
        boolean str = false;
        while (i < s.length() && depth > 0) {
            char c = s.charAt(i);
            if (str) { if (c == '\\') i++; else if (c == '"') str = false; }
            else if (c == '"') str = true;
            else if (c == '[' || c == '{') depth++;
            else if (c == ']' || c == '}') depth--;
            i++;
        }
        return s.substring(m.end(), Math.max(m.end(), i - 1));
    }
    static List<String> objects(String arr) {
        List<String> out = new ArrayList<String>();
        int depth = 0, start = -1; boolean str = false;
        for (int i = 0; i < arr.length(); i++) {
            char c = arr.charAt(i);
            if (str) { if (c == '\\') i++; else if (c == '"') str = false; continue; }
            if (c == '"') str = true;
            else if (c == '{') { if (depth == 0) start = i; depth++; }
            else if (c == '}') { depth--; if (depth == 0 && start >= 0) { out.add(arr.substring(start, i + 1)); start = -1; } }
        }
        return out;
    }
    static double numVal(String obj, String key, double def) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").matcher(obj == null ? "" : obj);
        if (!m.find()) return def;
        try { return Double.parseDouble(m.group(1)); } catch (Throwable e) { return def; }
    }

    /**
     * Parse Gemini's JSON plan (tolerant: code fences / surrounding prose allowed).
     * Everything clamped to editor ranges; unknown fields ignored.
     */
    public static Plan parsePlan(String text, long fallbackDurMs) {
        Plan p = new Plan();
        if (text == null) return p;
        String s = text;
        int a = s.indexOf('{'), z = s.lastIndexOf('}');
        if (a < 0 || z <= a) return p;
        s = s.substring(a, z + 1);
        p.durMs = (long) numVal(s, "durationMs", 0);
        if (p.durMs <= 0) p.durMs = (long) (numVal(s, "durationSec", 0) * 1000);
        if (p.durMs <= 0) p.durMs = fallbackDurMs;
        p.durMs = Math.max(3000L, Math.min(300000L, p.durMs > 0 ? p.durMs : 15000L));   // 297: satu bagian lagu maks 5 menit
        String ratio = jsonVal(s, "ratio");
        p.ratio = "16:9".equals(ratio) ? 2 : "1:1".equals(ratio) ? 1 : 0;
        p.note = jsonVal(s, "note");
        for (String o : objects(section(s, "parts"))) {
            long len = (long) numVal(o, "lenMs", 0);
            if (len <= 0) len = (long) (numVal(o, "lenSec", 0) * 1000);
            if (len > 0 && p.parts.size() < 12) p.parts.add(Math.max(500L, Math.min(60000L, len)));
        }
        if (p.parts.isEmpty()) {
            Matcher m = Pattern.compile("-?\\d+(?:\\.\\d+)?").matcher(section(s, "parts"));
            while (m.find() && p.parts.size() < 12) {
                double v = Double.parseDouble(m.group());
                if (v > 0) p.parts.add(Math.max(500L, Math.min(60000L, v < 200 ? (long) (v * 1000) : (long) v)));
            }
        }
        for (String o : objects(section(s, "slots"))) {
            if (p.slots.size() >= 40) break;   // r31: beat edits have many slots
            Slot sl = new Slot();
            String kind = jsonVal(o, "kind").toLowerCase(Locale.ROOT);
            sl.kind = kind.contains("video") ? "video" : kind.contains("text") ? "text"
                    : kind.contains("music") || kind.contains("audio") || kind.contains("song") ? "music" : "photo";
            sl.cx = clampF((float) numVal(o, "cx", 0.5), 0.05f, 0.95f);
            sl.cy = clampF((float) numVal(o, "cy", 0.5), 0.05f, 0.95f);
            sl.s = clampF((float) numVal(o, "s", numVal(o, "scale", 0.7)), 0.15f, 1.1f);
            sl.rot = clampF((float) numVal(o, "rot", numVal(o, "rotation", 0)), -180f, 180f);
            sl.anim = animIndex(jsonVal(o, "anim"));
            sl.layout = Nv187Pure.layoutOf(jsonVal(o, "layout"));
            sl.motion = Nv187Pure.motionOf(jsonVal(o, "motion"));
            sl.grade = Nv187Pure.gradeOf(jsonVal(o, "grade"));
            sl.trans = Nv187Pure.transOf(jsonVal(o, "transition"));
            if (sl.motion == Nv187Pure.MO_NONE) sl.motion = Nv187Pure.motionForTrans(sl.trans);
            sl.textCx = clampF((float) numVal(o, "textCx", sl.cx), 0.05f, 0.95f);
            sl.textCy = clampF((float) numVal(o, "textCy", sl.cy), 0.05f, 0.95f);
            sl.text = jsonVal(o, "text");
            sl.label = jsonVal(o, "label");
            // r31: Gemini timestamps are validated/clamped to the real duration
            // (DSP cut/beat times own timing; hallucinated times never widen slots)
            sl.startMs = Math.min(p.durMs, Math.max(0L, (long) numVal(o, "startMs", 0)));
            sl.endMs = Math.min(p.durMs, Math.max(sl.startMs, (long) numVal(o, "endMs", 0)));
            p.slots.add(sl);
            if (sl.text.length() > 0 && !p.texts.contains(sl.text)) p.texts.add(sl.text);
        }
        Matcher tm = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"").matcher(section(s, "texts"));
        while (tm.find() && p.texts.size() < 12) {
            String t = unjson(tm.group(1));
            if (t.length() > 0 && t.length() <= 120 && !p.texts.contains(t)) p.texts.add(t);
        }
        Matcher em = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"").matcher(section(s, "effects"));
        while (em.find() && p.effects.size() < 8) {
            String t = unjson(em.group(1)).toLowerCase(Locale.ROOT);
            if (t.length() > 0 && !p.effects.contains(t)) p.effects.add(t);
        }
        return p;
    }

    /** Normalise part lengths so they sum to the plan duration (last part absorbs drift). */
    public static long[] normParts(Plan p) {
        if (p == null || p.parts.isEmpty()) {
            long d = p == null ? 15000L : p.durMs;
            long a = d / 3, b = d / 3;
            return new long[]{a, b, d - a - b};
        }
        long sum = 0;
        for (long v : p.parts) sum += v;
        long[] out = new long[p.parts.size()];
        long acc = 0;
        for (int i = 0; i < out.length; i++) {
            if (i == out.length - 1) out[i] = Math.max(500L, p.durMs - acc);
            else { out[i] = Math.max(500L, Math.round(p.parts.get(i) * (double) p.durMs / Math.max(1L, sum))); acc += out[i]; }
        }
        return out;
    }

    /**
     * Alight Motion project XML -> plan, best effort with a tolerant reader (own code):
     * layers with start/end times, text layers, transform location/scale/rotation and
     * keyframe counts are translated to editor slots; media itself is never copied.
     * Times may be ms or seconds (values < 1000 treated as seconds when fractional).
     */
    public static Plan parseAlight(String xml) {
        Plan p = new Plan();
        if (xml == null || xml.length() < 20) return p;
        String s = xml;
        long dur = 0;
        Matcher dm = Pattern.compile("(?i)(?:duration|totalTime|length)\\s*=\\s*\"(\\d+(?:\\.\\d+)?)\"").matcher(s);
        if (dm.find()) dur = timeMs(dm.group(1));
        Matcher wm = Pattern.compile("(?i)(?:width|canvasWidth)\\s*=\\s*\"(\\d+)\"[^>]{0,80}?(?:height|canvasHeight)\\s*=\\s*\"(\\d+)\"").matcher(s);
        if (wm.find()) {
            int w = Integer.parseInt(wm.group(1)), h = Integer.parseInt(wm.group(2));
            p.ratio = w > h * 1.2f ? 2 : Math.abs(w - h) < w * 0.15f ? 1 : 0;
        }
        // layer-ish elements: <layer ...>...</layer>, <text ...>, <media ...>, <shape ...>
        Matcher lm = Pattern.compile("(?is)<(layer|text|media|image|video|shape|group)\\b([^>]*)>(.*?)</\\1>").matcher(s);
        while (lm.find() && p.slots.size() < 40) {
            String tag = lm.group(1).toLowerCase(Locale.ROOT), attrs = lm.group(2), body = lm.group(3);
            Slot sl = new Slot();
            sl.kind = "text".equals(tag) || body.toLowerCase(Locale.ROOT).contains("<text") ? "text"
                    : "video".equals(tag) ? "video" : "photo";
            sl.startMs = attrTime(attrs, "startTime", "start", "in", "begin");
            sl.endMs = attrTime(attrs, "endTime", "end", "out", "finish");
            if (sl.endMs > dur) dur = sl.endMs;
            String txt = attr(attrs, "text");
            if (txt.length() == 0) {
                Matcher tm = Pattern.compile("(?is)<text[^>]*>([^<]{1,120})").matcher(body);
                if (tm.find()) txt = unxml(tm.group(1));
                else if ("text".equals(tag) && body.trim().length() > 0 && !body.contains("<")) txt = unxml(body);
            }
            sl.text = txt.trim();
            // transform: location x/y (normalised or px), scale, rotation; keyframes counted
            double x = attrNum(body + attrs, "x", Double.NaN), y = attrNum(body + attrs, "y", Double.NaN);
            if (!Double.isNaN(x)) sl.cx = clampF((float) (x > 2 ? x / 1080.0 : x), 0.05f, 0.95f);
            if (!Double.isNaN(y)) sl.cy = clampF((float) (y > 2 ? y / 1920.0 : y), 0.05f, 0.95f);
            double sc = attrNum(body + attrs, "scale", Double.NaN);
            if (!Double.isNaN(sc) && sc > 0) sl.s = clampF((float) (sc > 3 ? sc / 100.0 : sc) * 0.7f, 0.15f, 1.1f);
            double rot = attrNum(body + attrs, "rotation", Double.NaN);
            if (!Double.isNaN(rot)) sl.rot = clampF((float) rot, -180f, 180f);
            int kf = countOcc(body, "keyframe") + countOcc(body, "<kf");
            String eff = (attrs + body).toLowerCase(Locale.ROOT);
            sl.anim = eff.contains("fade") ? 0 : eff.contains("scale") || kf > 1 ? 5
                    : eff.contains("rotate") || eff.contains("rotation") ? 7 : kf > 0 ? 0 : -1;
            sl.label = attr(attrs, "name");
            // r31: Alight layer size/pos -> layout (big centred = full frame, else centre tile)
            sl.layout = sl.s >= 0.95f ? Nv187Pure.L_FULL : sl.s <= 0.45f ? Nv187Pure.L_PIP : Nv187Pure.L_CENTER;
            sl.motion = kf > 1 ? Nv187Pure.MO_ZOOM_IN : Nv187Pure.MO_NONE;
            sl.textCx = sl.cx; sl.textCy = sl.cy;
            p.slots.add(sl);
            if (sl.text.length() > 0 && !p.texts.contains(sl.text)) p.texts.add(sl.text);
        }
        p.durMs = Math.max(3000L, Math.min(300000L, dur > 0 ? dur : 15000L));   // 297: satu bagian lagu maks 5 menit
        // parts from slot boundaries (unique cut points), else thirds
        List<Long> cuts = new ArrayList<Long>();
        for (Slot sl : p.slots) {
            if (sl.startMs > 500 && sl.startMs < p.durMs - 500 && !cuts.contains(sl.startMs)) cuts.add(sl.startMs);
        }
        java.util.Collections.sort(cuts);
        long prev = 0;
        for (long c : cuts) { if (p.parts.size() < 11) { p.parts.add(c - prev); prev = c; } }
        if (!cuts.isEmpty()) p.parts.add(p.durMs - prev);
        p.note = "alight";
        return p;
    }
    static int countOcc(String s, String sub) {
        int n = 0, i = 0;
        while ((i = s.indexOf(sub, i)) >= 0) { n++; i += sub.length(); }
        return n;
    }
    static String attr(String attrs, String name) {
        Matcher m = Pattern.compile("(?i)\\b" + name + "\\s*=\\s*\"([^\"]*)\"").matcher(attrs == null ? "" : attrs);
        return m.find() ? unxml(m.group(1)) : "";
    }
    static double attrNum(String s, String name, double def) {
        Matcher m = Pattern.compile("(?i)\\b" + name + "\\s*=\\s*\"(-?\\d+(?:\\.\\d+)?)\"").matcher(s == null ? "" : s);
        if (!m.find()) return def;
        try { return Double.parseDouble(m.group(1)); } catch (Throwable e) { return def; }
    }
    static long attrTime(String attrs, String... names) {
        for (String n : names) {
            String v = attr(attrs, n);
            if (v.length() > 0) return timeMs(v);
        }
        return 0;
    }
    static long timeMs(String v) {
        try {
            double d = Double.parseDouble(v.trim());
            if (d <= 0) return 0;
            return d < 1000 && v.contains(".") ? Math.round(d * 1000) : Math.round(d);
        } catch (Throwable e) { return 0; }
    }
    public static String unxml(String s) {
        if (s == null) return "";
        return s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&").trim();
    }
    public static boolean looksAlightXml(String s) {
        if (s == null) return false;
        String l = s.substring(0, Math.min(s.length(), 4000)).toLowerCase(Locale.ROOT);
        return l.contains("<") && (l.contains("alight") || l.contains("<scene") || l.contains("<project")
                || (l.contains("<layer") && l.contains("starttime")));
    }
}
