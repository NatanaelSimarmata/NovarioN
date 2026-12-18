#!/usr/bin/env python3
"""196 (Nova 2026-12-15 13:21): delete player Video mode + its settings entries.
Player = Piringan only. YouTube mode / Buat Proyek Video / Pengunduh Video /
chat video / Musik lokal Video / Live Photo untouched. Cast kept in Piringan.
Run once on the build-1.15d tree (java sources); asserts every replacement."""
import os, re
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')

def edit(name, pairs):
    p = os.path.join(NV, name)
    s = open(p).read()
    for old, new in pairs:
        assert old in s, f'{name}: NOT FOUND: {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s)
    print('OK196', name)

# ---- pure logic: no Video kind/layout/tap ever again
edit('Nv147PtPure.java', [
    ("""    public static int kind(boolean vinylOn, boolean videoOk) {
        if (!vinylOn) return KIND_ORIG;
        return videoOk ? KIND_THREE : KIND_TWO;
    }""",
     """    /** 196: player Video mode deleted (Nova) — Piringan only, always KIND_TWO. */
    public static int kind(boolean vinylOn, boolean videoOk) { return KIND_TWO; }"""),
    ("public static boolean pillVisible(boolean origVisible, boolean vinylOn) { return origVisible; }",
     "public static boolean pillVisible(boolean origVisible, boolean vinylOn) { return false; }   // 196: no pill"),
    ("public static int segs(int kind) { return kind == KIND_TWO ? 1 : 2; }",
     "public static int segs(int kind) { return 1; }   // 196"),
    ("""    public static int dispSel(int kind, int origIdx, int view) {
        return origIdx == ORIG_VIDEO && kind != KIND_TWO ? 1 : 0;
    }""",
     "    public static int dispSel(int kind, int origIdx, int view) { return 0; }   // 196: Piringan"),
    ("public static int videoIdx(int kind) { return kind == KIND_TWO ? -1 : 1; }",
     "public static int videoIdx(int kind) { return -1; }   // 196: no Video segment"),
    ("""    public static int[] tap(int kind, int disp, boolean videoMode) {
        if (kind != KIND_TWO && disp == 1) return new int[]{-1, ORIG_VIDEO};
        return new int[]{VIEW_VINYL, videoMode ? ORIG_AUDIO : -1};
    }""",
     """    public static int[] tap(int kind, int disp, boolean videoMode) {
        return new int[]{VIEW_VINYL, videoMode ? ORIG_AUDIO : -1};   // 196: any tap lands on Piringan
    }"""),
    ("""        if (settingStyle != Nv145PlPure.STYLE_VINYL) return Nv145PlPure.STYLE_DEFAULT;
        if (videoMode) return Nv145PlPure.STYLE_DEFAULT;""",
     """        if (settingStyle != Nv145PlPure.STYLE_VINYL) return Nv145PlPure.STYLE_DEFAULT;
        // 196: a stale Video controller no longer changes the style (forced to Audio)"""),
    ("""    public static int layout(int effStyle, boolean landscape, boolean landscapeOn, boolean videoMode) {
        if (videoMode) return landscape ? Nv145PlPure.LAYOUT_NONE : Nv145PlPure.LAYOUT_VIDEO;
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);
    }""",
     """    public static int layout(int effStyle, boolean landscape, boolean landscapeOn, boolean videoMode) {
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);   // 196: never LAYOUT_VIDEO
    }"""),
    ("""    public static String[] labels(int kind, String audio, String video, String vinyl) {
        if (kind == KIND_TWO) return new String[]{vinyl};
        return new String[]{vinyl, video};
    }""",
     """    public static String[] labels(int kind, String audio, String video, String vinyl) {
        return new String[]{vinyl};   // 196
    }"""),
])

# ---- controller hooks: pill never visible, native pill gone, no askVideo path
edit('Nv147Pt.java', [
    ("""            if (on && Nv145Pl.portraitOldHidden()) return false;
            return !Nv159Set.locked() && Nv147PtPure.pillVisible(orig, on);
        } catch (Throwable t) { return !Nv159Set.locked() && orig; }""",
     """            return false;   // 196: player Video deleted — Compose pill never drawn (portrait or landscape)
        } catch (Throwable t) { return false; }"""),
    ("""    static void apply(Function1 onSelect, int disp) {
        if (Nv159Set.locked()) { Nv159Set.tick(); refresh(); return; }   // r22: Efisien locked to Piringan, no tap path to Video""",
     """    static void apply(Function1 onSelect, int disp) {
        // 196: no tap path to Video in any mode; a stale Video state is forced back to Piringan"""),
    ("""        // 1.12 vc49 (pfx): Video goes through Nv149Pfx (live controller, inline lyrics off, retry, watchdog)
        if (a[1] == Nv147PtPure.ORIG_VIDEO) Nv149Pfx.askVideo(onSelect);
        else {""",
     """        {   // 196: ORIG_VIDEO is never produced by tap() any more"""),
    ("""    static int nativeKind() {
        boolean on = vinylOn(), ok = videoOk();
        // r22: native pill only as Piringan | Video; no video (or Efisien) = no pill.
        if (Nv159Set.locked() || !Nv147PtPure.pillVisible(ok, on)) return -1;
        return Nv147PtPure.kind(on, ok);
    }""",
     """    static int nativeKind() { return -1; }   // 196: one mode (Piringan) = no native pill"""),
])

# ---- enforcement: any stale/auto Video controller -> Audio in every mode; no restore-to-Video
edit('Nv159Set.java', [
    ("""                if (Nv159SetPure.restoreVideo(had, wasVideo, safeVideoReal())) {
                    // back to Video like before Efisien; delayed so a theme restart can recreate first""",
     """                if (false) {   // 196: player Video deleted — never restore into Video"""),
    ("if (!Nv159SetPure.forceAudio(Nv157Mode.mode(), safeVideoReal())) return;",
     "if (!safeVideoReal()) return;   // 196: force out of Video in every mode (migration + auto-video)"),
    ('Log.i(TAG, "Efisien: Video -> Audio");', 'Log.i(TAG, "196: Video -> Piringan (Audio)");'),
])

# ---- overlay step: no Video layout branch / surface scaling
edit('Nv145Pl.java', [
    ("""        float alpha = layout == Nv145PlPure.LAYOUT_NONE ? 0f
                : layout == Nv145PlPure.LAYOUT_VIDEO
                        ? Nv189BPure.videoAlpha(alive, pr, qp, now.has)
                        : Nv145PlPure.overlayAlpha(st, land, lo, alive, pr, qp, now.has);""",
     """        float alpha = layout == Nv145PlPure.LAYOUT_NONE ? 0f
                : Nv145PlPure.overlayAlpha(st, land, lo, alive, pr, qp, now.has);   // 196"""),
    ("""            // 195: contain-fit the original video surface in the Video window
            // (below the top pills, above the lyric line) under the overlay;
            // whole frame, correct aspect, no half crop. While the song
            // plays, also make sure the video player itself is playing.
            if (layout == Nv145PlPure.LAYOUT_VIDEO && v != null) {
                float[] g195 = Nv189BPure.videoGeom(decor.getWidth(), decor.getHeight(), v.insetT, v.insetB, v.d);
                Nv189BVid.apply(a, v, v.insetT + 76f * v.d, g195[3] - 24f * v.d);
                if (now.playing) Nv147Pt.kickVideo();
            } else if (layout == Nv145PlPure.LAYOUT_VIDEO) Nv189BVid.restore();
            else Nv189BVid.restore();""",
     """            Nv189BVid.restore();   // 196: no Video surface scaling; undo any stale transform"""),
])

# ---- Cast: keep the Piringan door (left of ⋮), drop the Video position
edit('Nv149CastUi.java', [
    ("        boolean video = overlay && v.layout == Nv145PlPure.LAYOUT_VIDEO;   // 4C: left of the LIVE VIDEO pill",
     "        boolean video = false;   // 196: player Video deleted; Cast stays in Piringan (left of ⋮)"),
])

# ---- settings labels: group is cover/record now; cache is song cache (shared, kept)
edit('Nv137Hub.java', [
    ('Nv105T.p("s137_sampul", "Cover & video", "Sampul & video", "Pochette et vidéo", "Borító és videó", "カバーと動画", "封面與影片");',
     'Nv105T.p("s137_sampul", "Cover & record", "Sampul & piringan", "Pochette et vinyle", "Borító és lemez", "カバーとレコード", "封面與黑膠");   // 196'),
])
edit('Nv189Set.java', [
    ('Nv105T.p("st189_song", "Song & video cache limit", "Batas cache lagu & video", "Limite du cache titres et vidéos", "Dal- és videó-gyorsítótár korlát", "曲・動画キャッシュ上限", "歌曲與影片快取上限");',
     'Nv105T.p("st189_song", "Song cache limit", "Batas cache lagu", "Limite du cache titres", "Dal-gyorsítótár korlát", "曲キャッシュ上限", "歌曲快取上限");   // 196: shared song cache, kept'),
])

# ---- overlay view: delete drawVideo (LIVE VIDEO badge + Video surface UI) entirely
p = os.path.join(NV, 'Nv145PlView.java')
s = open(p).read()
start = s.index('        // -------------------------------------------------------------- r33 task 4: Video 4C')
end = s.index('        // -------------------------------------------------------------- landscape')
s = s[:start] + s[end:]
for old, new in [
    ("            else if (layout == Nv145PlPure.LAYOUT_VIDEO) drawVideo(c, dt);   // r33 task 4\n", ""),
    ("                    || (layout == Nv145PlPure.LAYOUT_VIDEO && now.playing));", "                    );"),
    ("                    else if ((layout == Nv145PlPure.LAYOUT_LAND || layout == Nv145PlPure.LAYOUT_VIDEO)",
     "                    else if (layout == Nv145PlPure.LAYOUT_LAND"),
    ("""                        } else if (up && horiz && (layout == Nv145PlPure.LAYOUT_VINYL
                                || layout == Nv145PlPure.LAYOUT_VIDEO)) {""",
     """                        } else if (up && horiz && layout == Nv145PlPure.LAYOUT_VINYL) {"""),
]:
    assert old in s, f'Nv145PlView: NOT FOUND {old[:80]!r}'
    s = s.replace(old, new, 1)
# onDraw Video background branch (ends in return) -> plain vinyl background path stays
m = re.search(r'        if \(layout == Nv145PlPure\.LAYOUT_VIDEO\) \{.*?            return;\n        \}\n', s, re.S)
assert m, 'onDraw video branch not found'
s = s[:m.start()] + s[m.end():]
open(p, 'w').write(s)
print('OK196 Nv145PlView (drawVideo deleted)')
print('done')
