package com.novarion.app.nv;


public final class Nv158SetPure {
    private Nv158SetPure() {}


    public static final int EFISIEN_SIZE = 100;


    public static final int ACT_NONE = 0, ACT_SAVE_AND_FORCE = 1, ACT_RESTORE = 2, ACT_FORCE_ONLY = 3;


    public static int transition(int oldMode, int newMode, boolean hasSnapshot) {
        int o = Nv157SetPure.modeOrDefault(oldMode), n = Nv157SetPure.modeOrDefault(newMode);
        if (o == n) return ACT_NONE;
        if (n == Nv157SetPure.EFISIEN) return ACT_SAVE_AND_FORCE;
        if (o == Nv157SetPure.EFISIEN) return hasSnapshot ? ACT_RESTORE : ACT_NONE;
        return ACT_NONE;
    }


    public static int startAction(int mode, boolean hasSnapshot) {
        if (Nv157SetPure.modeOrDefault(mode) != Nv157SetPure.EFISIEN) return ACT_NONE;
        return hasSnapshot ? ACT_FORCE_ONLY : ACT_SAVE_AND_FORCE;
    }


    public static int effectiveSize(int mode, int savedPct) {
        if (Nv157SetPure.modeOrDefault(mode) == Nv157SetPure.EFISIEN) return EFISIEN_SIZE;
        return Nv157SetPure.sizeOrDefault(savedPct);
    }

    public static boolean locked(int mode) { return Nv157SetPure.modeOrDefault(mode) == Nv157SetPure.EFISIEN; }


    public static boolean backEnabled(float progress) {


        return progress > 0.02f;
    }


    public static boolean backEnabled(float progress, float valueDp, float collapsedDp, float upperDp) {
        if (backEnabled(progress)) return true;
        if (progress > 0.001f) return false;


        return upperDp > collapsedDp
                && valueDp > collapsedDp + 0.10f * (upperDp - collapsedDp);
    }


    public static boolean expandedNear(float valueDp, float upperDp) {
        return upperDp > 0f && valueDp >= upperDp - 2f;
    }


    public static String reportSubject(String template, String version) {
        return fill(template, version, null, null);
    }

    public static String reportBody(String template, String version, String model, String android) {
        return fill(template, version, model, android);
    }

    static String fill(String template, String a, String b, String c) {
        if (template == null) return "";
        String s = template;
        s = s.replace("%1$s", a == null ? "-" : a);
        s = s.replace("%2$s", b == null ? "-" : b);
        s = s.replace("%3$s", c == null ? "-" : c);
        return s;
    }
}
