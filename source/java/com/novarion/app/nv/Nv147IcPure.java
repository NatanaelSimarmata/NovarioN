package com.novarion.app.nv;


final class Nv147IcPure {
    private Nv147IcPure() {}


    static final int K_OTHER = 0, K_ANCHOR = 1, K_FOLLOW = 2, K_THEME = 3, K_PLAYER = 4, K_OURS = 5;

    static final int H_NONE = 0, H_THEME = 1, H_PLAYER = 2;


    static final class Place {
        final int index, home; final String why;
        Place(int index, int home, String why) { this.index = index; this.home = home; this.why = why; }
    }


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


    static float minScale(int imgW, int imgH, float frame) {
        if (imgW <= 0 || imgH <= 0 || frame <= 0) return 1f;
        return Math.max(frame / imgW, frame / imgH);
    }


    static float[] clamp(int imgW, int imgH, float scale, float tx, float ty, float fx, float fy, float frame, float maxScale) {
        float mn = minScale(imgW, imgH, frame);
        float mx = Math.max(mn, maxScale);
        if (!(scale >= mn)) scale = mn;
        if (scale > mx) scale = mx;
        float w = imgW * scale, h = imgH * scale;

        float txMax = fx, txMin = fx + frame - w;
        float tyMax = fy, tyMin = fy + frame - h;
        if (!(tx == tx)) tx = (txMin + txMax) / 2f;
        if (!(ty == ty)) ty = (tyMin + tyMax) / 2f;
        tx = Math.max(txMin, Math.min(txMax, tx));
        ty = Math.max(tyMin, Math.min(tyMax, ty));
        return new float[]{scale, tx, ty};
    }


    static int[] srcRect(int imgW, int imgH, float scale, float tx, float ty, float fx, float fy, float frame) {
        int side = Math.round(frame / scale);
        side = Math.max(1, Math.min(side, Math.min(imgW, imgH)));
        int l = Math.round((fx - tx) / scale), t = Math.round((fy - ty) / scale);
        l = Math.max(0, Math.min(imgW - side, l));
        t = Math.max(0, Math.min(imgH - side, t));
        return new int[]{l, t, side};
    }


    static final int CANVAS = 432;


    static int[] safeZone(int canvas) {
        int inner = Math.round(canvas * 72f / 108f);
        return new int[]{(canvas - inner) / 2, inner};
    }


    static float[] bleedRect(int[] crop) {
        float side = crop[2] * 108f / 72f;
        float cx = crop[0] + crop[2] / 2f, cy = crop[1] + crop[2] / 2f;
        return new float[]{cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f};
    }


    static final int A_UNSUPPORTED = 0, A_UPDATE = 1, A_REQUEST = 2;


    static int action(boolean supported, boolean pinnedExists) {
        if (pinnedExists) return A_UPDATE;
        return supported ? A_REQUEST : A_UNSUPPORTED;
    }

    static boolean containsId(String[] ids, String id) {
        if (ids == null || id == null) return false;
        for (String s : ids) if (id.equals(s)) return true;
        return false;
    }


    static int sample(int w, int h, int maxSide) {
        int s = 1;
        int m = Math.max(w, h);
        while (maxSide > 0 && m / s > maxSide) s *= 2;
        return s;
    }
}
