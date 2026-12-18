package com.novarion.app.nv;


public final class Nv170PerfPure {
    private Nv170PerfPure() {}


    public static long pipSyncDelayMs(boolean hasVideoPage, boolean screenOn) {
        return hasVideoPage && screenOn ? 900L : 4500L;
    }


    public static long roomTickMs(boolean screenOn) {
        return screenOn ? 5000L : 30000L;
    }


    public static long tileTickMs(boolean windowVisible) {
        return windowVisible ? 250L : 1000L;
    }


    public static long miniPollMs(boolean windowVisible) {
        return windowVisible ? 400L : 1500L;
    }


    public static long lrcTickMs(boolean songPending) {
        return songPending ? 4000L : 10000L;
    }


    public static long greetFrameMs(boolean flameDrawn) {
        return flameDrawn ? 66L : 1000L;
    }


    public static final int STREAK_UNWRITTEN = Integer.MIN_VALUE;
    public static boolean streakWriteDue(int lastWritten, int days) {
        return lastWritten != days;
    }


    public static boolean avatarStatDue(long lastCheckMs, long nowMs, boolean forced) {
        if (forced) return true;
        return lastCheckMs == 0L || nowMs < lastCheckMs || nowMs - lastCheckMs >= 1000L;
    }


    public static int wrapNext(int p, int len) {
        int n = p + 1;
        return n >= len ? 0 : n;
    }


    public static int xorshift32(int state) {
        int x = state == 0 ? 0x2545F491 : state;
        x ^= x << 13;
        x ^= x >>> 17;
        x ^= x << 5;
        return x == 0 ? 0x2545F491 : x;
    }


    public static int rngBelow(int state, int bound) {
        if (bound <= 0) return 0;
        return (state >>> 1) % bound;
    }


    public static float rngFloat(int state) {
        return (state >>> 8) * (1.0f / 16777216.0f);
    }


    public static final int D3_TRIG_STEP = 16;


    public static int shaderHash(int type, float a, float b, float c, float d,
                                 int[] colours, float[] pos) {
        int h = type * 31 + 17;
        h = h * 31 + Float.floatToIntBits(a);
        h = h * 31 + Float.floatToIntBits(b);
        h = h * 31 + Float.floatToIntBits(c);
        h = h * 31 + Float.floatToIntBits(d);
        if (colours != null) for (int i = 0; i < colours.length; i++) h = h * 31 + colours[i];
        h = h * 31 + (pos == null ? -1 : pos.length);
        if (pos != null) for (int i = 0; i < pos.length; i++) h = h * 31 + Float.floatToIntBits(pos[i]);
        return h;
    }

    public static boolean shaderKeyEq(int typeA, float aA, float bA, float cA, float dA,
                                      int[] colA, float[] posA,
                                      int typeB, float aB, float bB, float cB, float dB,
                                      int[] colB, float[] posB) {
        if (typeA != typeB) return false;
        if (Float.floatToIntBits(aA) != Float.floatToIntBits(aB)
                || Float.floatToIntBits(bA) != Float.floatToIntBits(bB)
                || Float.floatToIntBits(cA) != Float.floatToIntBits(cB)
                || Float.floatToIntBits(dA) != Float.floatToIntBits(dB)) return false;
        if (colA == null || colB == null) return colA == colB;
        if (colA.length != colB.length) return false;
        for (int i = 0; i < colA.length; i++) if (colA[i] != colB[i]) return false;
        if (posA == null || posB == null) return posA == posB;
        if (posA.length != posB.length) return false;
        for (int i = 0; i < posA.length; i++)
            if (Float.floatToIntBits(posA[i]) != Float.floatToIntBits(posB[i])) return false;
        return true;
    }


    public static int frameSlot(String name, int index, int slots) {
        int h = (name == null ? 0 : name.hashCode()) * 31 + index;
        return (h & 0x7fffffff) % slots;
    }
}
