package com.novarion.app.nv;

/**
 * NovarioN 1.23 r30 pure logic (qa186). No Android classes. Public: cross-package rule.
 *  1 DI "Menempel di atas" expanded panel cap: normal card width in landscape
 *    (was 92% of the long screen edge when the Ukuran pulau sliders were moved)
 *  2 Template "Lirik Multi-UI & Koran Editorial 3D" (1:1, ~38 s): 9 scenes
 *    (player/editing, search typing, file explorer, code editor, maps pin,
 *    quick settings, social/fullscreen lyrics, newspaper headline, outro
 *    zoom-out on a wood table + fade to black), whip-pan/zoom transitions,
 *    chorus headline pick, typing + file-name helpers.
 */
public final class Nv186Pure {
    private Nv186Pure() {}

    // ============================================================ 1: DI top panel
    /**
     * Expanded "Menempel di atas" panel width px. Portrait keeps the old look
     * (92% of the width, capped 340 dp); a wide screen (landscape, > 600 dp)
     * caps at the same 300 dp the other positions' expanded card uses, so it
     * is never full-width huge. "Ukuran pulau" (kw = width slider / 225)
     * still sizes it, gently (0.92..1.12) like the other positions (r29).
     * Never narrower than 260 dp when the screen allows (all buttons visible).
     */
    public static int topExpandedPanelW(int screenW, float d, float kw) {
        if (screenW <= 0 || d <= 0f) return Math.max(1, screenW);
        float k = kw <= 0f || Float.isNaN(kw) ? 1f : Math.max(0.92f, Math.min(1.12f, kw));
        float capDp = (screenW / d > 600f ? 300f : 340f) * k;
        int w = Math.min(Math.round(screenW * 0.92f), Math.round(capDp * d));
        int floor = Math.min(Math.round(260f * d), Math.max(1, screenW - Math.round(28f * d)));
        return Math.max(floor, Math.min(w, Math.max(1, screenW - Math.round(28f * d))));
    }

    // ============================================================ 2: template scenes
    public static final int SC_PLAYER = 0, SC_SEARCH = 1, SC_FILES = 2, SC_CODE = 3, SC_MAPS = 4,
            SC_QUICK = 5, SC_SOCIAL = 6, SC_NEWS = 7, SC_OUTRO = 8, SC_N = 9;
    /** Scene lengths at the reference duration (sum = 38 s, inside Nova's 35-40 s). */
    public static final float[] SC_W = {5f, 4f, 4f, 4.5f, 4.5f, 3.5f, 5f, 4.5f, 3f};
    public static final long REF_DUR = 38000;

    /** Scene bounds {start[], end[]} for a video of dur ms. Outro off = newspaper runs to the end. */
    public static long[][] bounds(long dur, boolean outroOn) {
        long d = Math.max(1000, dur);
        float sum = 0;
        for (int i = 0; i < SC_N; i++) if (outroOn || i != SC_OUTRO) sum += SC_W[i];
        long[] s = new long[SC_N], e = new long[SC_N];
        float acc = 0;
        for (int i = 0; i < SC_N; i++) {
            s[i] = Math.round(d * acc / sum);
            if (outroOn || i != SC_OUTRO) acc += SC_W[i];
            e[i] = Math.round(d * acc / sum);
        }
        e[outroOn ? SC_OUTRO : SC_NEWS] = d;
        if (!outroOn) { s[SC_OUTRO] = d; e[SC_OUTRO] = d; }
        return new long[][]{s, e};
    }

    /** Scene at t (clamped into the video). */
    public static int sceneAt(long t, long dur, boolean outroOn) {
        long[][] b = bounds(dur, outroOn);
        long tt = Math.max(0, Math.min(Math.max(0, dur - 1), t));
        int k = SC_PLAYER;
        for (int i = 0; i < SC_N; i++) if (tt >= b[0][i] && b[1][i] > b[0][i]) k = i;
        return k;
    }

    /** Progress 0..1 inside the scene at t. */
    public static float sceneProg(long t, long dur, boolean outroOn) {
        long[][] b = bounds(dur, outroOn);
        int k = sceneAt(t, dur, outroOn);
        long len = Math.max(1, b[1][k] - b[0][k]);
        float p = (t - b[0][k]) / (float) len;
        return p < 0f ? 0f : p > 1f ? 1f : p;
    }

    public static float ease(float x) {
        x = x < 0f ? 0f : x > 1f ? 1f : x;
        return x < 0.5f ? 4 * x * x * x : 1 - (float) Math.pow(-2 * x + 2, 3) / 2;
    }

    /**
     * Whip-pan at a scene boundary: {dxFrac, streakAlpha} for t near the nearest
     * boundary (320 ms window centred on it). dx sweeps -0.06..+0.06 of the width
     * with a speed ramp (fast in the middle), streaks peak at the cut.
     */
    public static float[] whip(long t, long dur, boolean outroOn) {
        long[][] b = bounds(dur, outroOn);
        long best = Long.MAX_VALUE;
        for (int i = 1; i < SC_N; i++) {
            if (b[1][i] <= b[0][i]) continue;
            long dt = t - b[0][i];
            if (Math.abs(dt) < Math.abs(best)) best = dt;
        }
        if (best == Long.MAX_VALUE || Math.abs(best) > 160) return new float[]{0f, 0f};
        float x = best / 160f;                       // -1..1
        float dx = 0.06f * (x < 0 ? -ease(-x) : ease(x)) * (x < 0 ? 1f : 1f);
        float a = 1f - Math.abs(x);
        return new float[]{dx, a * a};
    }

    /** Match-cut zoom inside a scene: slow push-in; outro pulls back (zoom-out). */
    public static float zoomAt(int scene, float prog, boolean zoomOn) {
        if (!zoomOn) return 1f;
        float p = ease(prog);
        if (scene == SC_OUTRO) return 1.22f - 0.40f * p;
        if (scene == SC_NEWS) return 1.12f - 0.12f * p;   // settle onto the paper
        return 1f + 0.07f * p;
    }

    /** Fade-to-black alpha: outro's last 45% (or the last 700 ms without outro). */
    public static float fadeBlack(long t, long dur, boolean outroOn) {
        if (dur <= 0) return 0f;
        if (outroOn) {
            long[][] b = bounds(dur, true);
            long s = b[0][SC_OUTRO], len = Math.max(1, dur - s);
            float p = (t - s) / (float) len;
            return p <= 0.55f ? 0f : Math.min(1f, (p - 0.55f) / 0.45f);
        }
        long left = dur - t;
        return left >= 700 ? 0f : Math.min(1f, (700 - left) / 700f);
    }

    /** Characters of a lyric line typed by progress p (search / code scenes). */
    public static int typed(String line, float p) {
        if (line == null) return 0;
        int n = line.length();
        float q = Math.max(0f, Math.min(1f, p));
        return Math.min(n, (int) Math.ceil(n * q));
    }

    /**
     * Chorus line for the newspaper headline: the most repeated line
     * (case/punctuation-insensitive); ties keep the first. -1 = no lines.
     */
    public static int chorusIndex(String[] lines) {
        if (lines == null || lines.length == 0) return -1;
        int best = -1, bestN = 0;
        for (int i = 0; i < lines.length; i++) {
            String a = norm(lines[i]);
            if (a.length() == 0) continue;
            int n = 0;
            for (int j = 0; j < lines.length; j++) if (a.equals(norm(lines[j]))) n++;
            if (n > bestN) { bestN = n; best = i; }
        }
        return best;
    }

    static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toLowerCase(s.charAt(i));
            if (Character.isLetterOrDigit(c) || c == ' ') b.append(c);
        }
        return b.toString().trim().replaceAll(" +", " ");
    }

    /** Headline text: user override, else chorus line, else title; upper-case, capped. */
    public static String headline(String override, String[] lines, String title) {
        String h = override == null ? "" : override.trim();
        if (h.length() == 0) {
            int i = chorusIndex(lines);
            if (i >= 0) h = lines[i].trim();
        }
        if (h.length() == 0) h = title == null ? "" : title.trim();
        if (h.length() == 0) h = "NovarioN";
        h = h.toUpperCase(java.util.Locale.ROOT);
        return h.length() > 64 ? h.substring(0, 64).trim() : h;
    }

    /** File-explorer name from a lyric/title: safe chars, .mp3, capped. */
    public static String fileName(String s, int idx) {
        String base = s == null ? "" : s.trim();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < base.length() && b.length() < 34; i++) {
            char c = base.charAt(i);
            if (Character.isLetterOrDigit(c) || c == ' ' || c == '-' || c == '_') b.append(c);
        }
        String n = b.toString().trim().replaceAll(" +", " ");
        if (n.length() == 0) n = "lagu " + (idx + 1);
        return n + ".mp3";
    }

    /** Media slot index for a scene (rotates the user's series), -1 = none. */
    public static int mediaPick(int scene, int n) {
        if (n <= 0) return -1;
        int[] order = {0, 1, 2, 3, 4, 5, 6, 7, 7};
        int k = scene >= 0 && scene < order.length ? order[scene] : 0;
        return k % n;
    }

    /** Active lyric line at t, else nearest upcoming, else last; -1 = none. */
    public static int lineAt(long[] ls, long[] le, long t) {
        if (ls == null || ls.length == 0) return -1;
        int k = -1;
        for (int i = 0; i < ls.length; i++) if (ls[i] <= t && (le == null || i >= le.length || t < le[i])) k = i;
        if (k >= 0) return k;
        for (int i = 0; i < ls.length; i++) if (ls[i] > t) return i;
        return ls.length - 1;
    }

    /** Word progress 0..1 of the active line (karaoke fill / typing sync). */
    public static float lineProg(long[] ls, long[] le, int i, long t) {
        if (ls == null || i < 0 || i >= ls.length) return 0f;
        long s = ls[i], e = le != null && i < le.length && le[i] > s ? le[i] : s + 3000;
        float p = (t - s) / (float) Math.max(1, e - s);
        return p < 0f ? 0f : p > 1f ? 1f : p;
    }

    // ============================================================ 3: Import pick -> open (r30)
    /** Editor segment limits: min 5 s, per lagu maks 5 menit (297, Nova; dulu 3 menit). Literal agar berkas murni ini berdiri sendiri; sumber angka: Nv297ProjPure.MAX_SONG_MS. */
    public static final long IMP_MIN_LEN = 5000, IMP_MAX_LEN = 300000;
    /**
     * One imported template = ONE song part of the whole template duration
     * (cuts become timed media slots, not song parts). Clamped to the editor's
     * segment limits so picking a song can never produce a sub-minimum clip
     * that silently vanishes / looks like nothing happened (r29 bug).
     */
    public static long importPartLen(long durMs) {
        if (durMs <= 0) return 20000;
        return Math.max(IMP_MIN_LEN, Math.min(IMP_MAX_LEN, durMs));
    }
    /** A gallery part length made safe for the editor (same clamp). */
    public static long safePartLen(long lenMs) { return importPartLen(lenMs); }

    public static final int IMP_FAIL = 0, IMP_PICK_SONG = 1, IMP_READY = 2;
    /**
     * Import flow state after each step (QA-simulated pick -> open):
     * no parts/slots = FAIL (must show an honest error, never silent);
     * parts waiting = PICK_SONG; every part filled = READY (slots open).
     */
    public static int importState(int parts, int slots, int songsPicked) {
        if (parts <= 0 && slots <= 0) return IMP_FAIL;
        if (parts <= 0) return IMP_READY;
        return songsPicked >= parts ? IMP_READY : IMP_PICK_SONG;
    }
    /** Slot time window made safe: t1 > t0, inside [0, dur], at least 200 ms. */
    public static long[] slotWindow(long t0, long t1, long durMs) {
        long d = Math.max(1000, durMs);
        long a = Math.max(0, Math.min(d - 200, t0));
        long b = Math.max(a + 200, Math.min(d, t1));
        return new long[]{a, b};
    }
}
