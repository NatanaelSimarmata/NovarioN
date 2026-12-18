package com.novarion.app.nv;

/**
 * NovarioN 1.23 r6 #4 (worker set) — pure logic (no android.*) for the two new Pengaturan › Tampilan rows:
 * "Ukuran tampilan" (85 / 100 / 125 / 150 %) and "Mode" (Efisien / Netral / Turbo).
 * r13 recalibration (Nova 2026-12-13, NOTES-164-displaysize.md): what was 125 % is now 100 % (the new
 * normal/default look) and every step shifted by one old step: new 85 = old 100 look, new 100 = old 125,
 * new 125 = old 150, new 150 = a new larger step (old-175 equivalent). Saved choices are migrated one
 * step down so the look does not jump; old 85 (no lower step) is kept via a legacy flag (Nv157Set).
 */
public final class Nv157SetPure {
    private Nv157SetPure() {}

    // ------------------------------------------------------------------ Ukuran tampilan
    /** Task 8 (2026-12-10): density_scale_factor was locked at 0.85; that was old 100 % and is new 85 % since r13. */
    public static final float BASE = 0.85f;
    public static final int[] SIZES = {85, 100, 125, 150};
    /** Fresh install / fresh login default: new 100 % = the old 125 % look (Nova 2026-12-13). */
    public static final int SIZE_DEFAULT = 100;
    /** Density of the pre-r13 85 % step; only kept for migrated old-85 users (legacy flag in Nv157Set). */
    public static final float LEGACY_85_DENSITY = BASE * 85 / 100f;

    public static int sizeOrDefault(int pct) {
        for (int s : SIZES) if (s == pct) return pct;
        return SIZE_DEFAULT;
    }

    /** Actual scale of a label, in pre-r13 percent: labels shifted one old step up (r13 recalibration). */
    public static int actualPct(int pct) {
        switch (sizeOrDefault(pct)) {
            case 85: return 100;
            case 125: return 150;
            case 150: return 175;
            default: return 125;   // 100
        }
    }

    /** Value written to DataStore density_scale_factor (MainActivity: LocalDensity = density × landscape × this). */
    public static float density(int pct) {
        int a = actualPct(pct);
        if (a == 100) return BASE;   // new 85 % = old 100 %, exactly the old constant (no float drift)
        return BASE * a / 100f;      // new 100 % = BASE*125/100, bit-identical to the old 125 % value
    }

    /**
     * r13 migration of a saved pre-r13 choice to the new label with the SAME look (one step down):
     * old 100 -> new 85, old 125 -> new 100, old 150 -> new 125. Old 85 has no lower step: it maps to
     * new 85 plus the legacy flag (migrateOldLegacy), which keeps its exact old density until the user
     * picks a step. An invalid stored value was shown as old 100 % (old sizeOrDefault), so it -> new 85.
     */
    public static int migrateOldSize(int oldPct) {
        switch (oldPct) {
            case 85: return 85;
            case 125: return 100;
            case 150: return 125;
            default: return 85;   // old 100 (and invalid, which displayed as old 100)
        }
    }

    public static boolean migrateOldLegacy(int oldPct) { return oldPct == 85; }

    public static int sizeIndex(int pct) {
        int p = sizeOrDefault(pct);
        for (int i = 0; i < SIZES.length; i++) if (SIZES[i] == p) return i;
        return 1;
    }

    // ------------------------------------------------------------------ Mode
    public static final int EFISIEN = 0, NETRAL = 1, TURBO = 2;
    public static final int MODE_DEFAULT = NETRAL;

    public static int modeOrDefault(int m) { return m == EFISIEN || m == TURBO ? m : NETRAL; }

    /** Redraw delay of our own animated views (DI island): Efisien halves the frame rate, others unchanged. */
    public static long frameDelay(int mode, long base) {
        if (base <= 0) return base;
        if (modeOrDefault(mode) == EFISIEN) return Math.max(base * 2, 66);
        return base;
    }

    /** Own ValueAnimator durations: Efisien = half, others unchanged. */
    public static long animMs(int mode, long base) {
        if (base <= 0) return base;
        return modeOrDefault(mode) == EFISIEN ? base / 2 : base;
    }

    /** Next-songs lookahead of the lossless source prefetch (Nv152Aq.scan; 1.23 = 2). */
    public static int lookahead(int mode) {
        switch (modeOrDefault(mode)) {
            case EFISIEN: return 0;
            case TURBO: return 3;
            default: return 2;
        }
    }

    /**
     * Thumbnail URL for our own image loader (NvUtil.image, View screens only). Netral = unchanged.
     * Idempotent: img(img(u)) == img(u), so a loader that re-enters with the mapped URL stops.
     * Efisien: googleusercontent "=wN-hN" capped to max(px, 120) (never upscaled); i.ytimg hq/sd/maxres -> mqdefault when px <= 320.
     * Turbo: "=wN-hN" below 544 -> 544; i.ytimg default/mqdefault -> hqdefault.
     */
    public static String img(int mode, String url, int px) {
        if (url == null) return null;
        int m = modeOrDefault(mode);
        if (m == NETRAL) return url;
        if (!(url.startsWith("http://") || url.startsWith("https://"))) return url;
        String u = url;
        java.util.regex.Matcher wh = java.util.regex.Pattern.compile("=w(\\d+)-h(\\d+)").matcher(u);
        if (wh.find()) {
            int w, h;
            try { w = Integer.parseInt(wh.group(1)); h = Integer.parseInt(wh.group(2)); } catch (NumberFormatException e) { return url; }
            int big = Math.max(w, h);
            int want = big;
            if (m == EFISIEN) want = Math.min(big, Math.max(px <= 0 ? 226 : px, 120));
            else if (m == TURBO) want = Math.max(big, 544);
            if (want != big && big > 0) {
                int nw = Math.max(1, Math.round(w * (want / (float) big)));
                int nh = Math.max(1, Math.round(h * (want / (float) big)));
                u = u.substring(0, wh.start()) + "=w" + nw + "-h" + nh + u.substring(wh.end());
            }
            return u;
        }
        if (u.contains("i.ytimg.com/vi/")) {
            if (m == EFISIEN && px > 0 && px <= 320) u = u.replaceFirst("/(hqdefault|sddefault|maxresdefault)\\.jpg", "/mqdefault.jpg");
            else if (m == TURBO) u = u.replaceFirst("/(default|mqdefault)\\.jpg", "/hqdefault.jpg");
        }
        return u;
    }

    /**
     * Display mode to request: index into the arrays, or -1 = don't touch (Netral, nothing suitable).
     * Only modes with the current resolution are considered. Efisien: the lowest rate >= 59 Hz (60 Hz),
     * else the lowest available. Turbo: the highest rate.
     */
    public static int pickMode(int mode, int[] w, int[] h, float[] hz, int curW, int curH) {
        int m = modeOrDefault(mode);
        if (m == NETRAL || w == null || h == null || hz == null) return -1;
        int best = -1;
        for (int i = 0; i < hz.length && i < w.length && i < h.length; i++) {
            if (w[i] != curW || h[i] != curH) continue;
            if (best < 0) { best = i; continue; }
            if (m == TURBO) { if (hz[i] > hz[best] + 0.01f) best = i; }
            else {
                boolean okI = hz[i] >= 59f, okB = hz[best] >= 59f;
                if (okI && !okB) best = i;
                else if (okI == okB && hz[i] < hz[best] - 0.01f) best = i;
            }
        }
        return best;
    }
}
