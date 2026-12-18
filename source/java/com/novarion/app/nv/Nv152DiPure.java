package com.novarion.app.nv;


final class Nv152DiPure {
    private Nv152DiPure() {}

    static final String K_MIG = "di152_mig1", K_SIDE = "di152_side", K_SY = "di152_sy";
    static final int SIDE_LEFT = 0, SIDE_RIGHT = 1;
    static final float SY_DEF = 0.62f;


    static int[] migSize() { return new int[]{Nv148DiGeo.W_DEF, Nv148DiGeo.H_DEF}; }

    static String migPreset(String p) { return Nv145DiPure.OLD_MELELEH.equals(p) ? Nv145DiPure.OMBAK : p; }

    static int migSide(int storedPos, int storedSide) {
        if (storedSide == SIDE_LEFT || storedSide == SIDE_RIGHT) return storedSide;
        return SIDE_RIGHT;
    }
    static int side(int v) { return v == SIDE_LEFT ? SIDE_LEFT : SIDE_RIGHT; }


    static float k(float pillHdp) { return clampF(pillHdp / 45f, 0.85f, 1.56f); }
    static float textK(float pillHdp) { return clampF(pillHdp / 45f, 0.89f, 1.30f); }

    static int orb(int pillH) { return Math.round(pillH * 0.80f); }
    static int orbInset(int pillH) { return (pillH - orb(pillH)) / 2; }

    static int padR(int pillH) { return Math.round(pillH * 0.30f); }
    static int waveW(int pillH) { return Math.round(pillH * 0.48f); }
    static int waveH(int pillH) { return Math.round(pillH * 0.56f); }
    static float titleSp(float pillHdp) { return 12.5f * textK(pillHdp); }
    static float remainSp(float pillHdp) { return 11f * textK(pillHdp); }

    static float artUnit(float dp, float pillHdp) { return dp * k(pillHdp); }


    static int sideWdp(int pillWdp) { return Math.max(120, Math.min(210, Math.round(Nv148DiGeo.width(pillWdp) * 0.70f))); }

    static float sideK(int pillHdp) { return clampF(Nv148DiGeo.height(pillHdp, 0) / 45f, 0.9f, 1.3f); }

    static float sideHdp(int pillHdp) { return 111f * sideK(pillHdp); }

    static float sideRadius(int pct, float dp, float k) { return Nv145DiPure.radius(pct, 6f * dp, 24f * dp * k); }


    static int sideY(float frac, int screenH, int cardH, int topMin, int bottomMax) {
        float f = Float.isNaN(frac) ? SY_DEF : clampF(frac, 0f, 1f);
        int y = Math.round(f * screenH) - cardH / 2;
        int hi = Math.max(topMin, bottomMax - cardH);
        return Math.max(topMin, Math.min(hi, y));
    }

    static float fracOf(int y, int cardH, int screenH) {
        if (screenH <= 0) return SY_DEF;
        return clampF((y + cardH / 2f) / screenH, 0f, 1f);
    }


    static boolean dragStarts(float dx, float dy, float slop) { return dx * dx + dy * dy > slop * slop; }


    static int dragX(int side, float dxFinger, int screenW, int cardW) {
        float x = side == SIDE_RIGHT ? -dxFinger : dxFinger;
        return Math.max(0, Math.min(Math.max(0, screenW - cardW), Math.round(x)));
    }

    static int dragY(int startY, float dyFinger, int cardH, int topMin, int bottomMax) {
        int y = Math.round(startY + dyFinger);
        return Math.max(topMin, Math.min(Math.max(topMin, bottomMax - cardH), y));
    }

    static float centreX(int side, int x, int screenW, int cardW) { return side == SIDE_RIGHT ? screenW - x - cardW / 2f : x + cardW / 2f; }

    static int snapSide(float centreX, int screenW) { return centreX >= screenW / 2f ? SIDE_RIGHT : SIDE_LEFT; }

    static int flipX(int x, int screenW, int cardW) { return Math.max(0, screenW - x - cardW); }


    static int cardY(int sideY, int sideH, int cardH, int topMin, int bottomMax) {
        int y = sideY + sideH / 2 - cardH / 2;
        return Math.max(topMin, Math.min(Math.max(topMin, bottomMax - cardH), y));
    }


    static float[] flatExt(int side, float r) { return side == SIDE_RIGHT ? new float[]{0f, r} : new float[]{r, 0f}; }


    static int pct(int level, int scale) {
        if (level < 0 || scale <= 0) return -1;
        return Math.max(0, Math.min(100, Math.round(level * 100f / scale)));
    }

    static int batState(int pct, boolean charging) { return charging ? 2 : pct >= 0 && pct <= 15 ? 1 : 0; }

    static float clampF(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
}
