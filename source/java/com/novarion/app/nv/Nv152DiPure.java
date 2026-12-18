package com.novarion.app.nv;

/**
 * NovarioN 1.23 vc23 (worker di) — pure rules (no android.*, VM-tested in qa152/di) for:
 *  C19 "Menempel di samping" (Tempel samping): a compact card docked to the LEFT or RIGHT screen edge, flat on the edge side,
 *      rounded inside; dragged up/down along the edge, dragged across to switch side, snaps to the nearest edge, remembered.
 *  C20 default size 225 x 45 dp + one-time set for existing users (pref di152_mig1); C20b proportional pill metrics.
 *  C22 Meleleh -> Ombak migration.
 * All sizes in px unless the name says dp.
 */
final class Nv152DiPure {
    private Nv152DiPure() {}

    static final String K_MIG = "di152_mig1", K_SIDE = "di152_side", K_SY = "di152_sy";
    static final int SIDE_LEFT = 0, SIDE_RIGHT = 1;
    static final float SY_DEF = 0.62f;   // centre of the side card at 62 % of the screen height (thumb reach)

    // ================================================================== migration (runs once per install, pref K_MIG)
    /** {width dp, height dp} written by the one-time migration (new installs and existing users alike). */
    static int[] migSize() { return new int[]{Nv148DiGeo.W_DEF, Nv148DiGeo.H_DEF}; }
    /** Preset after the migration: Meleleh -> Ombak, everything else unchanged (null stays null = default). */
    static String migPreset(String p) { return Nv145DiPure.OLD_MELELEH.equals(p) ? Nv145DiPure.OMBAK : p; }
    /** Side after the migration: users who had "Menempel di bawah" (stored value 2) get the side card on the RIGHT. */
    static int migSide(int storedPos, int storedSide) {
        if (storedSide == SIDE_LEFT || storedSide == SIDE_RIGHT) return storedSide;
        return SIDE_RIGHT;
    }
    static int side(int v) { return v == SIDE_LEFT ? SIDE_LEFT : SIDE_RIGHT; }

    // ================================================================== C20b pill metrics (proportional to the height)
    /** Scale of the pill content: 1 at the 45 dp default, 0.89 at 40 dp, up to 1.30 (texts) at 70 dp. */
    static float k(float pillHdp) { return clampF(pillHdp / 45f, 0.85f, 1.56f); }
    static float textK(float pillHdp) { return clampF(pillHdp / 45f, 0.89f, 1.30f); }
    /** Orb diameter: 80 % of the height, so it sits concentric in the pill's round end (equal inset top/left/bottom). */
    static int orb(int pillH) { return Math.round(pillH * 0.80f); }
    static int orbInset(int pillH) { return (pillH - orb(pillH)) / 2; }
    /** Right padding (round end) and the waveform box. */
    static int padR(int pillH) { return Math.round(pillH * 0.30f); }
    static int waveW(int pillH) { return Math.round(pillH * 0.48f); }
    static int waveH(int pillH) { return Math.round(pillH * 0.56f); }
    static float titleSp(float pillHdp) { return 12.5f * textK(pillHdp); }
    static float remainSp(float pillHdp) { return 11f * textK(pillHdp); }
    /** Art unit for the pill: the drawing "dp" multiplied by the height scale (glow, rims, particles, strands grow with it). */
    static float artUnit(float dp, float pillHdp) { return dp * k(pillHdp); }

    // ================================================================== C19 side card geometry
    /** Side card width (dp) from "Lebar pulau": 70 % of it, 120..210 dp (225 -> 158 dp). */
    static int sideWdp(int pillWdp) { return Math.max(120, Math.min(210, Math.round(Nv148DiGeo.width(pillWdp) * 0.70f))); }
    /** Side card content scale from "Tinggi pulau" (45 dp -> 1). */
    static float sideK(int pillHdp) { return clampF(Nv148DiGeo.height(pillHdp, 0) / 45f, 0.9f, 1.3f); }
    /** Side card height (dp): pad 9 + cover 40 + 8 + progress 14 + controls 32 + pad 8 = 111 dp x sideK. */
    static float sideHdp(int pillHdp) { return 111f * sideK(pillHdp); }
    /** Corner radius of the rounded (inner) corners for "Kelengkungan sudut" pct. */
    static float sideRadius(int pct, float dp, float k) { return Nv145DiPure.radius(pct, 6f * dp, 24f * dp * k); }

    /** Window y (top) for the stored centre fraction, kept between topMin and bottomMax (screen px). */
    static int sideY(float frac, int screenH, int cardH, int topMin, int bottomMax) {
        float f = Float.isNaN(frac) ? SY_DEF : clampF(frac, 0f, 1f);
        int y = Math.round(f * screenH) - cardH / 2;
        int hi = Math.max(topMin, bottomMax - cardH);
        return Math.max(topMin, Math.min(hi, y));
    }
    /** Centre fraction stored after a drag. */
    static float fracOf(int y, int cardH, int screenH) {
        if (screenH <= 0) return SY_DEF;
        return clampF((y + cardH / 2f) / screenH, 0f, 1f);
    }

    /** A finger move starts a drag (taps / long-press keep their meaning below the slop). */
    static boolean dragStarts(float dx, float dy, float slop) { return dx * dx + dy * dy > slop * slop; }

    /** Window x while dragging: distance from the docked edge, the card follows the finger, never off screen. */
    static int dragX(int side, float dxFinger, int screenW, int cardW) {
        float x = side == SIDE_RIGHT ? -dxFinger : dxFinger;
        return Math.max(0, Math.min(Math.max(0, screenW - cardW), Math.round(x)));
    }
    /** Window y while dragging. */
    static int dragY(int startY, float dyFinger, int cardH, int topMin, int bottomMax) {
        int y = Math.round(startY + dyFinger);
        return Math.max(topMin, Math.min(Math.max(topMin, bottomMax - cardH), y));
    }
    /** Centre x of the card on screen for window x measured from the docked edge. */
    static float centreX(int side, int x, int screenW, int cardW) { return side == SIDE_RIGHT ? screenW - x - cardW / 2f : x + cardW / 2f; }
    /** Snap: the side whose half the card centre is in. */
    static int snapSide(float centreX, int screenW) { return centreX >= screenW / 2f ? SIDE_RIGHT : SIDE_LEFT; }
    /** Same on-screen position expressed from the other edge (used when the card is dropped on the other half). */
    static int flipX(int x, int screenW, int cardW) { return Math.max(0, screenW - x - cardW); }

    /** y of the full controls card opened from the side card: centred on the side card, kept on screen. */
    static int cardY(int sideY, int sideH, int cardH, int topMin, int bottomMax) {
        int y = sideY + sideH / 2 - cardH / 2;
        return Math.max(topMin, Math.min(Math.max(topMin, bottomMax - cardH), y));
    }

    /** Flat edge: {left, right} extension of the drawn rounded rect beyond the view, so the corners on the screen-edge side
     *  fall outside the view (flat edge) and only the inner corners are round. */
    static float[] flatExt(int side, float r) { return side == SIDE_RIGHT ? new float[]{0f, r} : new float[]{r, 0f}; }

    // ================================================================== battery
    /** Battery percent from level / scale (-1 = unknown). */
    static int pct(int level, int scale) {
        if (level < 0 || scale <= 0) return -1;
        return Math.max(0, Math.min(100, Math.round(level * 100f / scale)));
    }
    /** 0 normal, 1 low (<= 15 % and not charging), 2 charging. */
    static int batState(int pct, boolean charging) { return charging ? 2 : pct >= 0 && pct <= 15 ? 1 : 0; }

    static float clampF(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
}
