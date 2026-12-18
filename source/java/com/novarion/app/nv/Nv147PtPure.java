package com.novarion.app.nv;


public final class Nv147PtPure {
    private Nv147PtPure() {}

    public static final int KIND_ORIG = 0, KIND_THREE = 1, KIND_TWO = 2;
    public static final int VIEW_AUDIO = 0, VIEW_VINYL = 1, VIEW_GAMBAR = 2, VIEW_KARTU = 3;
    public static final int ORIG_AUDIO = 0, ORIG_VIDEO = 1;


    public static int view(int raw) { return raw == VIEW_GAMBAR || raw == VIEW_KARTU ? raw : VIEW_VINYL; }


    public static int kind(boolean vinylOn, boolean videoOk) { return KIND_THREE; }


    public static boolean pillVisible(boolean origVisible, boolean vinylOn) { return true; }

    public static int segs(int kind) { return 3; }


    public static int dispSel(int kind, int origIdx, int view) {
        int v = view(view);
        return v == VIEW_KARTU ? 0 : v == VIEW_GAMBAR ? 2 : 1;
    }


    public static int videoIdx(int kind) { return -1; }


    public static int vinylIdx(int kind) { return 1; }


    public static float width(int kind, float base) { return 252f; }


    public static int[] tap(int kind, int disp, boolean videoMode) {

        return new int[]{disp == 0 ? VIEW_KARTU : disp == 2 ? VIEW_GAMBAR : VIEW_VINYL,
                videoMode ? ORIG_AUDIO : -1};
    }


    public static int effStyle(int settingStyle, int view, boolean videoMode) {
        if (settingStyle != Nv145PlPure.STYLE_VINYL) return Nv145PlPure.STYLE_DEFAULT;

        return view(view) == VIEW_VINYL ? Nv145PlPure.STYLE_VINYL : Nv145PlPure.STYLE_DEFAULT;
    }


    public static int layout(int effStyle, boolean landscape, boolean landscapeOn, boolean videoMode) {
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);
    }


    public static int layoutView(int effStyle, boolean landscape, boolean landscapeOn, int view) {
        if (!landscape && view(view) == VIEW_KARTU) return Nv145PlPure.LAYOUT_KARTU;
        if (!landscape && view(view) == VIEW_GAMBAR) return Nv145PlPure.LAYOUT_GAMBAR;
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);
    }


    public static String[] labels(int kind, String kartu, String gambar, String vinyl) {
        return new String[]{kartu, vinyl, gambar};
    }


    public static int code(int kind, int view) { return kind * 4 + view(view); }
    public static int codeKind(int code) { int k = code / 4; return k < 0 || k > 2 ? KIND_ORIG : k; }
    public static int codeView(int code) { int v = code % 4; return v == 2 ? VIEW_GAMBAR : v == 3 ? VIEW_KARTU : VIEW_VINYL; }


    public static float ease(float cur, float target, long dtMs) {
        if (dtMs <= 0) return cur;
        if (dtMs > 200) dtMs = 200;
        float k = (float) (1 - Math.exp(-dtMs / 90.0));
        float n = cur + (target - cur) * k;
        if (Math.abs(n - target) < 0.004f) n = target;
        return n;
    }


    public static int segAt(float x, float left, float right, int n) {
        if (n <= 0 || right <= left || x < left || x > right) return -1;
        int i = (int) ((x - left) / ((right - left) / n));
        return i >= n ? n - 1 : i;
    }
}
