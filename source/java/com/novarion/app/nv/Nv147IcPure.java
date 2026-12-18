package com.novarion.app.nv;

/**
 * NovarioN 1.10 vc47 task 12 (worker ic): pure logic of "Ikon aplikasi" (no Android types, unit-tested in qa147/ic).
 *  - where the settings row goes (anchor / fallback / never twice)
 *  - crop maths (pan + pinch clamp, source rect)
 *  - adaptive-icon safe zone (108 dp canvas, picture in the 72 dp viewport)
 *  - shortcut action (unsupported / update existing / request new pin)
 */
final class Nv147IcPure {
    private Nv147IcPure() {}

    // ------------------------------------------------------------------ row placement
    /** Row kinds of one settings group, as seen by Nv147Ic.add. */
    static final int K_OTHER = 0, K_ANCHOR = 1, K_FOLLOW = 2, K_THEME = 3, K_PLAYER = 4, K_OURS = 5;
    /** Which group owns the row (sticky for the process: once chosen the row never moves -> never twice). */
    static final int H_NONE = 0, H_THEME = 1, H_PLAYER = 2;

    /** Result of {@link #place}: index to insert at (-1 = not in this group), new home, short reason for the log. */
    static final class Place {
        final int index, home; final String why;
        Place(int index, int home, String why) { this.index = index; this.home = home; this.why = why; }
    }

    /**
     * kinds[i]: K_ANCHOR = "Gelombang musik" switch (preferred anchor), K_FOLLOW = rows that belong right under the anchor
     * (the waves style picker), K_THEME = any other row that marks the Tampilan theme group, K_PLAYER = a row of the
     * Tampilan › Pemutar cover group (where Dynamic Island lives), K_OURS = our row already in the list.
     * anchorBanned = the anchor's title object is in Nv102.banned() (then it can never arrive here).
     */
    static Place place(int[] kinds, int home, boolean anchorBanned) {
        int n = kinds == null ? 0 : kinds.length;
        boolean theme = false, player = false; int anchor = -1;
        for (int i = 0; i < n; i++) {
            int k = kinds[i];
            if (k == K_OURS) return new Place(-1, home, "already present");
            if (k == K_ANCHOR || k == K_FOLLOW || k == K_THEME) theme = true;
            if (k == K_PLAYER) player = true;
            if (k == K_ANCHOR && anchor < 0 && !anchorBanned) anchor = i;
        }
        if (theme && home != H_PLAYER) {
            if (anchor >= 0) {
                int at = anchor + 1;
                while (at < n && kinds[at] == K_FOLLOW) at++;
                return new Place(at, H_THEME, "after anchor");
            }
            return new Place(n, H_THEME, anchorBanned ? "anchor banned -> end of theme group" : "anchor missing -> end of theme group");
        }
        if (player && home != H_THEME) return new Place(n, H_PLAYER, "theme group not seen -> end of Pemutar group");
        return new Place(-1, home, "not a target group");
    }

    // ------------------------------------------------------------------ crop
    /** Smallest scale at which the image still covers the square frame. */
    static float minScale(int imgW, int imgH, float frame) {
        if (imgW <= 0 || imgH <= 0 || frame <= 0) return 1f;
        return Math.max(frame / imgW, frame / imgH);
    }

    /**
     * Clamp scale + translation so the frame [fx, fx+frame] x [fy, fy+frame] is always fully covered by the image drawn at
     * (tx, ty) with size imgW*scale x imgH*scale. Returns {scale, tx, ty}.
     */
    static float[] clamp(int imgW, int imgH, float scale, float tx, float ty, float fx, float fy, float frame, float maxScale) {
        float mn = minScale(imgW, imgH, frame);
        float mx = Math.max(mn, maxScale);
        if (!(scale >= mn)) scale = mn;      // also NaN
        if (scale > mx) scale = mx;
        float w = imgW * scale, h = imgH * scale;
        // image left edge must be <= fx and right edge >= fx + frame
        float txMax = fx, txMin = fx + frame - w;
        float tyMax = fy, tyMin = fy + frame - h;
        if (!(tx == tx)) tx = (txMin + txMax) / 2f;
        if (!(ty == ty)) ty = (tyMin + tyMax) / 2f;
        tx = Math.max(txMin, Math.min(txMax, tx));
        ty = Math.max(tyMin, Math.min(tyMax, ty));
        return new float[]{scale, tx, ty};
    }

    /** Square source rect {l, t, side} in image pixels for the current view state; always inside the image. */
    static int[] srcRect(int imgW, int imgH, float scale, float tx, float ty, float fx, float fy, float frame) {
        int side = Math.round(frame / scale);
        side = Math.max(1, Math.min(side, Math.min(imgW, imgH)));
        int l = Math.round((fx - tx) / scale), t = Math.round((fy - ty) / scale);
        l = Math.max(0, Math.min(imgW - side, l));
        t = Math.max(0, Math.min(imgH - side, t));
        return new int[]{l, t, side};
    }

    // ------------------------------------------------------------------ adaptive icon safe zone
    /** Canvas size for the adaptive bitmap: 108 dp at xxxhdpi (4 px/dp) = 432 px. */
    static final int CANVAS = 432;

    /** {offset, inner}: the cropped picture fills the centred 72/108 square (the launcher viewport). */
    static int[] safeZone(int canvas) {
        int inner = Math.round(canvas * 72f / 108f);
        return new int[]{(canvas - inner) / 2, inner};
    }

    /**
     * Source rect drawn on the WHOLE 108 dp canvas so the 72 dp viewport shows exactly the crop and the 18 dp bleed shows
     * the real surroundings of the crop (parallax / mask). {l, t, r, b} in image pixels, may lie partly outside the image
     * (caller fills the canvas with the crop's average colour first, then draws only the intersecting part).
     */
    static float[] bleedRect(int[] crop) {
        float side = crop[2] * 108f / 72f;
        float cx = crop[0] + crop[2] / 2f, cy = crop[1] + crop[2] / 2f;
        return new float[]{cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f};
    }

    // ------------------------------------------------------------------ shortcut
    static final int A_UNSUPPORTED = 0, A_UPDATE = 1, A_REQUEST = 2;

    /** Pinned shortcut with our id still on a home screen -> update it (no second pin). */
    static int action(boolean supported, boolean pinnedExists) {
        if (pinnedExists) return A_UPDATE;   // update works even if the launcher stopped advertising pin requests
        return supported ? A_REQUEST : A_UNSUPPORTED;
    }

    static boolean containsId(String[] ids, String id) {
        if (ids == null || id == null) return false;
        for (String s : ids) if (id.equals(s)) return true;
        return false;
    }

    /** Decode sample size so the longer side stays <= maxSide. */
    static int sample(int w, int h, int maxSide) {
        int s = 1;
        int m = Math.max(w, h);
        while (maxSide > 0 && m / s > maxSide) s *= 2;
        return s;
    }
}
