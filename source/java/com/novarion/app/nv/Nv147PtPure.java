package com.novarion.app.nv;

/**
 * NovarioN 1.10 vc47 task 8 (worker pt): pure, Android-free logic of the now-playing view pill
 * (offline-tested in qa147/pt; r22 qa176 supersedes the Audio-tab cases).
 * r22 task 8 (Nova): the Audio tab is REMOVED — the pill is "Piringan | Video" only, and with
 * no eligible video there is no pill at all (Piringan is the view). A legacy saved Audio
 * choice maps to Piringan; Efisien locks to Piringan (see Nv176PlayerPure.effView).
 *
 * Inputs:
 *  - vinylOn  : Pengaturan › Sampul & video › Tampilan sampul = Piringan hitam (pl145_style)
 *  - videoOk  : the original pill would be visible (VideoUiState.pillVisible: video mode on + song eligible)
 *  - view     : the user's pill choice when not in video (pt147_view: VIEW_AUDIO / VIEW_VINYL), separate from the setting
 *  - videoMode: the original controller is in VideoMode.VIDEO
 * Kinds of pill (r22):
 *  - KIND_ORIG  (vinyl setting off; unreachable, style is always Piringan) : Piringan | Video
 *  - KIND_THREE (Piringan hitam + video)  : Piringan | Video
 *  - KIND_TWO   (Piringan hitam, no video): Piringan only -> pill hidden by the callers
 * Original indices (Compose pill / controller): 0 = AUDIO (internal, leaves video), 1 = VIDEO.
 */
public final class Nv147PtPure {
    private Nv147PtPure() {}

    public static final int KIND_ORIG = 0, KIND_THREE = 1, KIND_TWO = 2;
    public static final int VIEW_AUDIO = 0, VIEW_VINYL = 1, VIEW_GAMBAR = 2, VIEW_KARTU = 3;   // 197, 203 Kartu
    public static final int ORIG_AUDIO = 0, ORIG_VIDEO = 1;

    /** 197: stored choice is Piringan or Gambar; legacy Audio/other -> Piringan. */
    public static int view(int raw) { return raw == VIEW_GAMBAR || raw == VIEW_KARTU ? raw : VIEW_VINYL; }   // 203

    /** 197: pill is always Piringan | Gambar (2 segments). */
    public static int kind(boolean vinylOn, boolean videoOk) { return KIND_THREE; }

    /** r22: pill shown only when a Video segment exists (Piringan | Video); Piringan-only = no pill. */
    public static boolean pillVisible(boolean origVisible, boolean vinylOn) { return true; }   // 197: native pill

    public static int segs(int kind) { return 3; }   // 203 Kartu|Piringan|Clasic

    /** Display index of the selected segment: 0 Piringan, 1 Video. */
    public static int dispSel(int kind, int origIdx, int view) {   // 203: 0 Kartu, 1 Piringan, 2 Clasic
        int v = view(view);
        return v == VIEW_KARTU ? 0 : v == VIEW_GAMBAR ? 2 : 1;
    }

    /** Display index of the "Video" segment (loading spinner); -1 = no video segment. */
    public static int videoIdx(int kind) { return -1; }   // 196: no Video segment

    /** Display index of the "Piringan" segment (always first since r22). */
    public static int vinylIdx(int kind) { return 1; }   // 203: Piringan is the middle segment

    /** Pill width (dp): Piringan | Video keeps the original 2-segment width. */
    public static float width(int kind, float base) { return 252f; }   // 203: three segments

    /**
     * Tap on display segment disp -> {viewToStore (-1 = keep), origIndexForController (-1 = don't call)}.
     * r22: disp 0 = Piringan (leaves video via the controller's internal AUDIO index when in
     * video, no needless controller work otherwise), disp 1 = Video.
     */
    public static int[] tap(int kind, int disp, boolean videoMode) {
        // 197: segment 1 = Gambar (never enters the old Video controller)
        return new int[]{disp == 0 ? VIEW_KARTU : disp == 2 ? VIEW_GAMBAR : VIEW_VINYL,   // 203
                videoMode ? ORIG_AUDIO : -1};
    }

    /** Cover style the player actually shows (Nv145PlPure.STYLE_*): vinyl only for setting + view Piringan + not in video. */
    public static int effStyle(int settingStyle, int view, boolean videoMode) {
        if (settingStyle != Nv145PlPure.STYLE_VINYL) return Nv145PlPure.STYLE_DEFAULT;
        // 196: a stale Video controller no longer changes the style (forced to Audio)
        return view(view) == VIEW_VINYL ? Nv145PlPure.STYLE_VINYL : Nv145PlPure.STYLE_DEFAULT;
    }

    /**
     * Overlay layout with the pill choice. r33 task 4 (Video 4C mockup): portrait
     * video mode gets the NovarioN Video layout OVER the original video surface
     * (fullscreen TextureView + glass card; Nv189BVid/Nv145PlView.drawVideo).
     * Landscape video still steps aside (original player shows the video there,
     * unchanged) so the landscape layout is never broken by the redesign.
     */
    public static int layout(int effStyle, boolean landscape, boolean landscapeOn, boolean videoMode) {
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);
    }

    /** 197: portrait Gambar view -> LAYOUT_GAMBAR; landscape keeps the landscape layout. */
    public static int layoutView(int effStyle, boolean landscape, boolean landscapeOn, int view) {
        if (!landscape && view(view) == VIEW_KARTU) return Nv145PlPure.LAYOUT_KARTU;   // 203
        if (!landscape && view(view) == VIEW_GAMBAR) return Nv145PlPure.LAYOUT_GAMBAR;
        return Nv145PlPure.layout(effStyle, landscape, landscapeOn);
    }

    /** Labels in display order (r22: Piringan | Video; the audio string is no longer shown). */
    public static String[] labels(int kind, String kartu, String gambar, String vinyl) {
        return new String[]{kartu, vinyl, gambar};   // 203: Kartu | Piringan | Clasic
    }

    /** Snapshot code shared with Compose (one float state): kind * 2 + view. */
    public static int code(int kind, int view) { return kind * 4 + view(view); }   // 203
    public static int codeKind(int code) { int k = code / 4; return k < 0 || k > 2 ? KIND_ORIG : k; }   // 203
    public static int codeView(int code) { int v = code % 4; return v == 2 ? VIEW_GAMBAR : v == 3 ? VIEW_KARTU : VIEW_VINYL; }   // 203

    /** Puck position easing for the native pill (exponential, tau 90 ms; snaps when close). */
    public static float ease(float cur, float target, long dtMs) {
        if (dtMs <= 0) return cur;
        if (dtMs > 200) dtMs = 200;
        float k = (float) (1 - Math.exp(-dtMs / 90.0));
        float n = cur + (target - cur) * k;
        if (Math.abs(n - target) < 0.004f) n = target;
        return n;
    }

    /** Segment index for a touch x inside a pill [left, right] with n segments (-1 outside). */
    public static int segAt(float x, float left, float right, int n) {
        if (n <= 0 || right <= left || x < left || x > right) return -1;
        int i = (int) ((x - left) / ((right - left) / n));
        return i >= n ? n - 1 : i;
    }
}
