package com.novarion.app.nv;


public final class Nv188Pure {
    private Nv188Pure() {}


    public static long diSig(int realW, int realH, int pos, int storedWdp, int storedHdp, boolean follow) {
        long s = realW * 1000003L ^ realH * 9176L ^ pos * 131L ^ storedWdp * 17L ^ storedHdp * 7L;
        return follow ? s ^ 0x5A5AL : s;
    }


    public static float expScale(float userScale, int cardW, int cardH, int headerH,
                                 int screenW, int screenH, float d) {
        if (cardW <= 0 || cardH <= 0 || screenW <= 0 || screenH <= 0 || d <= 0f) return 1f;
        float fitW = (screenW - 12f * d) / cardW;
        float fitH = (screenH - 12f * d) / Math.max(1, cardH + Math.max(0, headerH));
        float landF = Math.min(1f, Math.min(fitW, fitH));
        float sc = Nv185Pure.cardScale(userScale, landF);

        sc = Math.min(sc, Math.min(fitW, fitH));
        return Math.max(0.40f, sc);
    }


    public static int expVisualW(int cardW, float scale) {
        return Math.max(1, Math.round(cardW * scale));
    }


    public static float[] cam(int scene, int occ, float prog, boolean zoomOn) {
        float p = Nv186Pure.ease(Math.max(0f, Math.min(1f, prog)));
        if (!zoomOn) return new float[]{1.06f, 0f, 0f, 0f, 0f};

        float[] m;
        switch (scene) {
            case Nv186Pure.SC_PLAYER:  m = new float[]{1.22f, 1.46f, -0.05f, 0.04f, -0.03f, 0.03f, -1.6f, 0.8f, 0.035f}; break;
            case Nv186Pure.SC_SEARCH:  m = new float[]{1.58f, 1.28f, 0.03f, -0.02f, 0.10f, -0.02f, 1.2f, -0.6f, -0.03f}; break;
            case Nv186Pure.SC_FILES:   m = new float[]{1.30f, 1.52f, 0.06f, -0.04f, -0.04f, 0.04f, -2.0f, 1.0f, 0.04f}; break;
            case Nv186Pure.SC_CODE:    m = new float[]{1.24f, 1.55f, -0.04f, 0.05f, 0.02f, -0.05f, 1.4f, -0.8f, -0.045f}; break;
            case Nv186Pure.SC_MAPS:    m = new float[]{1.18f, 1.48f, 0.05f, -0.03f, 0.05f, -0.04f, -2.4f, 1.2f, 0.03f}; break;
            case Nv186Pure.SC_QUICK:   m = new float[]{1.42f, 1.24f, -0.03f, 0.03f, -0.06f, 0.02f, 2.0f, -1.0f, -0.035f}; break;
            case Nv186Pure.SC_SOCIAL:  m = new float[]{1.12f, 1.30f, 0.02f, -0.02f, 0.03f, -0.03f, -1.0f, 0.6f, 0.02f}; break;
            case Nv186Pure.SC_NEWS:    m = new float[]{1.38f, 1.10f, -0.02f, 0.01f, 0.06f, -0.01f, 1.8f, -0.4f, -0.025f}; break;
            case Nv186Pure.SC_OUTRO:   m = new float[]{1.05f, 1.00f, 0f, 0f, 0f, 0f, 0f, 0f, 0f}; break;
            default: {
                int k = Math.abs(scene + occ) % 4;
                if (k == 0)      m = new float[]{1.26f, 1.50f, -0.05f, 0.04f, 0.03f, -0.03f, -1.8f, 0.9f, 0.04f};
                else if (k == 1) m = new float[]{1.52f, 1.26f, 0.04f, -0.03f, -0.05f, 0.03f, 1.6f, -0.8f, -0.04f};
                else if (k == 2) m = new float[]{1.20f, 1.44f, 0.06f, -0.05f, -0.02f, 0.05f, -2.2f, 1.1f, 0.03f};
                else             m = new float[]{1.46f, 1.22f, -0.04f, 0.03f, 0.06f, -0.02f, 2.0f, -1.0f, -0.03f};
                break;
            }
        }
        float dir = occ % 2 == 0 ? 1f : -1f;
        return new float[]{
                m[0] + (m[1] - m[0]) * p,
                dir * (m[2] + (m[3] - m[2]) * p),
                m[4] + (m[5] - m[4]) * p,
                dir * (m[6] + (m[7] - m[6]) * p),
                dir * m[8] * (1f - 0.55f * p)};
    }


    public static float[] whip(long[][] plan, long t) {
        long best = Long.MAX_VALUE;
        for (int i = 1; i < plan[0].length; i++) {
            if (plan[2][i] <= plan[1][i]) continue;
            long dt = t - plan[1][i];
            if (Math.abs(dt) < Math.abs(best)) best = dt;
        }
        if (best == Long.MAX_VALUE || Math.abs(best) > 220) return new float[]{0f, 0f};
        float x = best / 220f;
        float dx = 0.17f * (x < 0 ? -Nv186Pure.ease(-x) : Nv186Pure.ease(x));
        float a = 1f - Math.abs(x);
        return new float[]{dx, a * a};
    }


    public static int exportFloor(int w, int h) {
        int s = Math.min(w, h);
        boolean square = w > 0 && h > 0 && Math.abs(w - h) <= Math.max(2, s / 50);
        return square && s >= 1080 ? 1080 : 0;
    }
}
