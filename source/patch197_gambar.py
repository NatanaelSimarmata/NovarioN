#!/usr/bin/env python3
"""197 (Nova 2026-12-15 13:24): player Video replaced by Gambar mode (BitChord-like
layout, own implementation). Pill Piringan | Gambar. Stale Video -> Gambar.
Settings Video entries stay deleted (196). Run once after patch196."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK197', name)

edit('Nv145PlPure.java', [
    ("    /** Which layout the overlay uses. r33 task 4: LAYOUT_VIDEO = Video 4C (portrait, over the original video surface). */\n    public static final int LAYOUT_NONE = 0, LAYOUT_VINYL = 1, LAYOUT_LAND = 2, LAYOUT_VIDEO = 3;",
     "    /** Which layout the overlay uses. 197: LAYOUT_GAMBAR = Gambar mode (fullscreen cover, portrait). */\n    public static final int LAYOUT_NONE = 0, LAYOUT_VINYL = 1, LAYOUT_LAND = 2, LAYOUT_GAMBAR = 3;"),
])

edit('Nv147PtPure.java', [
    ("    public static final int VIEW_AUDIO = 0, VIEW_VINYL = 1;",
     "    public static final int VIEW_AUDIO = 0, VIEW_VINYL = 1, VIEW_GAMBAR = 2;   // 197"),
    ("""    /** r22: no Audio view — every stored choice (incl. legacy Audio) is Piringan. */
    public static int view(int raw) { return VIEW_VINYL; }""",
     """    /** 197: stored choice is Piringan or Gambar; legacy Audio/other -> Piringan. */
    public static int view(int raw) { return raw == VIEW_GAMBAR ? VIEW_GAMBAR : VIEW_VINYL; }"""),
    ("    /** 196: player Video mode deleted (Nova) — Piringan only, always KIND_TWO. */\n    public static int kind(boolean vinylOn, boolean videoOk) { return KIND_TWO; }",
     "    /** 197: pill is always Piringan | Gambar (2 segments). */\n    public static int kind(boolean vinylOn, boolean videoOk) { return KIND_THREE; }"),
    ("public static boolean pillVisible(boolean origVisible, boolean vinylOn) { return false; }   // 196: no pill",
     "public static boolean pillVisible(boolean origVisible, boolean vinylOn) { return true; }   // 197: native pill"),
    ("public static int segs(int kind) { return 1; }   // 196",
     "public static int segs(int kind) { return 2; }   // 197"),
    ("    public static int dispSel(int kind, int origIdx, int view) { return 0; }   // 196: Piringan",
     "    public static int dispSel(int kind, int origIdx, int view) { return view(view) == VIEW_GAMBAR ? 1 : 0; }   // 197"),
    ("""    public static int[] tap(int kind, int disp, boolean videoMode) {
        return new int[]{VIEW_VINYL, videoMode ? ORIG_AUDIO : -1};   // 196: any tap lands on Piringan
    }""",
     """    public static int[] tap(int kind, int disp, boolean videoMode) {
        // 197: segment 1 = Gambar (never enters the old Video controller)
        return new int[]{disp == 1 ? VIEW_GAMBAR : VIEW_VINYL, videoMode ? ORIG_AUDIO : -1};
    }"""),
    ("""    public static int layout(int effStyle, boolean landscape, boolean landscapeOn, boolean videoMode) {
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);   // 196: never LAYOUT_VIDEO
    }""",
     """    public static int layout(int effStyle, boolean landscape, boolean landscapeOn, boolean videoMode) {
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);
    }

    /** 197: portrait Gambar view -> LAYOUT_GAMBAR; landscape keeps the landscape layout. */
    public static int layoutView(int effStyle, boolean landscape, boolean landscapeOn, int view) {
        if (!landscape && view(view) == VIEW_GAMBAR) return Nv145PlPure.LAYOUT_GAMBAR;
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);
    }"""),
    ("""    public static String[] labels(int kind, String audio, String video, String vinyl) {
        return new String[]{vinyl};   // 196
    }""",
     """    public static String[] labels(int kind, String audio, String gambar, String vinyl) {
        return new String[]{vinyl, gambar};   // 197: Piringan | Gambar
    }"""),
    ("    public static int codeView(int code) { return VIEW_VINYL; }   // r22: no Audio view",
     "    public static int codeView(int code) { int v = code % 2; return v == 0 ? VIEW_VINYL : VIEW_GAMBAR; }   // 197"),
])

edit('Nv176PlayerPure.java', [
    ("""    public static int effView(boolean efisienLocked, int rawView) {
        return Nv147PtPure.VIEW_VINYL;
    }""",
     """    public static int effView(boolean efisienLocked, int rawView) {
        return efisienLocked ? Nv147PtPure.VIEW_VINYL : Nv147PtPure.view(rawView);   // 197: Efisien locks Piringan
    }"""),
])

edit('Nv147Pt.java', [
    ("""        Nv105T.p("pt147_video", "Video", "Video", "Vidéo", "Videó", "動画", "影片");""",
     """        Nv105T.p("pt147_video", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        Nv105T.p("pt147_gambar", "Picture", "Gambar", "Image", "Kép", "画像", "圖片");   // 197
        Nv105T.p("pt147_from", "Playing from %s", "Diputar dari %s", "Lecture depuis %s", "Lejátszás innen: %s", "%s から再生中", "正在播放自 %s");
        Nv105T.p("pt147_phone", "This phone", "HP ini", "Ce téléphone", "Ez a telefon", "このスマホ", "此手機");
        Nv105T.p("pt147_lyrload", "Arranging the lyrics", "Menyusun liriknya", "Préparation des paroles", "Dalszöveg rendezése", "歌詞を準備中", "正在整理歌詞");"""),
    ("""    static int nativeKind() { return -1; }   // 196: one mode (Piringan) = no native pill""",
     """    static int nativeKind() {
        if (Nv159Set.locked()) return -1;   // 197: Efisien locks to Piringan, no pill
        return Nv147PtPure.KIND_THREE;
    }

    /** 197: stale Video state migrates to Gambar once, then the controller is forced to Audio. */
    static void migrateVideoToGambar() {
        try {
            android.content.SharedPreferences p = NvCtx.prefs();
            if (p == null || p.getBoolean("nv197_mig", false)) return;
            if (videoModeReal()) {
                p.edit().putBoolean("nv197_mig", true)
                        .putInt("pt147_view", Nv147PtPure.VIEW_GAMBAR).apply();
            } else if (ui() != null) {
                p.edit().putBoolean("nv197_mig", true).apply();   // controller seen, was not in Video
            }
        } catch (Throwable ignored) {}
    }"""),
    ("        Nv159Set.tick();   // r8-set #14: Efisien switches a Video controller back to Audio",
     "        migrateVideoToGambar();   // 197\n        Nv159Set.tick();   // 196: any stale Video controller is switched back to Audio"),
    ('return Nv147PtPure.labels(kind, "", res(c, "video3_video", "pt147_video"), t("pt147_vinyl"));   // r22: no Audio label',
     'return Nv147PtPure.labels(kind, "", t("pt147_gambar"), t("pt147_vinyl"));   // 197: Piringan | Gambar'),
    ("return Nv147PtPure.dispSel(Nv147PtPure.codeKind(c), origIdx, Nv147PtPure.codeView(c));",
     "return Nv147PtPure.dispSel(Nv147PtPure.codeKind(c), origIdx, view());   // 197"),
])

# nativeTap / dispSel callers: check the native pill selected index source
s = open(os.path.join(NV, 'Nv147Pt.java')).read()
print('nativeSel present:', 'nativeSel' in s)

edit('Nv145Pl.java', [
    ("        int layout = Nv147PtPure.layout(st, land, lo, vm);",
     "        int layout = Nv147PtPure.layoutView(st, land, lo, Nv147Pt.view());   // 197: Gambar portrait"),
])

# Cast: bottom-centre in Gambar, beside ⋮ in Piringan
edit('Nv149CastUi.java', [
    ("        boolean video = false;   // 196: player Video deleted; Cast stays in Piringan (left of ⋮)",
     "        boolean gambar = overlay && v.layout == Nv145PlPure.LAYOUT_GAMBAR;   // 197: bottom-centre door"),
    ("        int right = Math.round((video ? 16 : vinyl ? 58 : 16) * dd);",
     "        int right = gambar ? Math.max(0, decor.getWidth() / 2 - Math.round(18 * dd))\n                : Math.round((vinyl ? 58 : 16) * dd);"),
    ("        int top = insetT + Math.round((video ? 60 : vinyl ? 10 : 8) * dd);",
     "        int top = gambar ? decor.getHeight() - Math.round(118 * dd)\n                : insetT + Math.round((vinyl ? 10 : 8) * dd);"),
    ("        b.vinyl = vinyl || video;", "        b.vinyl = vinyl || gambar;"),
    ("        b.setAlpha(Math.min(1f, (pr - 0.92f) / 0.06f) * ((vinyl || video) ? Math.min(1f, v.getAlpha()) : 1f));",
     "        b.setAlpha(Math.min(1f, (pr - 0.92f) / 0.06f) * ((vinyl || gambar) ? Math.min(1f, v.getAlpha()) : 1f));"),
])
print('done')
