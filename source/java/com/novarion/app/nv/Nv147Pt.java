package com.novarion.app.nv;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import com.metrolist.music.video.VideoMode;
import com.metrolist.music.video.VideoModeController;
import com.metrolist.music.video.VideoUiState;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.10 vc47 task 8 (worker pt): "Piringan" segment in the now-playing pill.
 * r22 task 8: Audio segment removed — pill is "Piringan | Video" (hidden without video);
 * Efisien locks to Piringan with no pill/Video (RAM: static disc + 4 fps redraw, no video
 * surface, landscape overlay still off in Efisien — see NOTES-176-player.md).
 *
 * The pill is the original Compose VideoModeUiKt.VideoPillContent (2 segments, spring puck, weight(1f) segments).
 * patch147_pt.py routes its few data points through this class (no Compose group is added/removed):
 *   VideoModePill  : ctl(controller) at the head; pillVisible -> vis(pillVisible)   (Piringan hitam: always visible)
 *   VideoPillContent: label list -> labels(list); puck target / selected test -> sel(origIdx); width 168dp -> w(168);
 *                     loading-spinner segment -> vidIdx(); segment onClick -> tap(onSelect, displayIdx)
 *   Lambda9 (puck) : segment divisor 2f -> segsF()
 * State that Compose must observe lives in one snapshot float (CODE = kind*2 + view), written only from the main thread
 * outside composition (refresh()/tap). Setting Default -> KIND_ORIG -> every function returns the original value.
 *
 * Prefs: pt147_view (0 Audio / 1 Piringan; default Piringan) — separate from the setting pl145_style, so choosing Audio in
 * the pill never turns the setting off.
 */
public final class Nv147Pt {
    private Nv147Pt() {}

    static final String TAG = "Nv147Pt";
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    static {
        Nv105T.p("pt147_vinyl", "Vinyl", "Piringan", "Vinyle", "Lemez", "レコード", "黑膠");
        Nv105T.p("pt147_audio", "Audio", "Audio", "Audio", "Hang", "オーディオ", "音訊");
        Nv105T.p("pt147_video", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        Nv105T.p("pt147_gambar", "Clasic", "Clasic", "Clasic", "Clasic", "Clasic", "Clasic");   // 197, renamed Clasic (Nova 2026-12-15 13:51, exact spelling)
        Nv105T.p("pt147_kartu", "Card", "Kartu", "Carte", "Kártya", "カード", "卡片");   // 203
        Nv105T.p("pt147_from", "Playing from %s", "Diputar dari %s", "Lecture depuis %s", "Lejátszás innen: %s", "%s から再生中", "正在播放自 %s");
        Nv105T.p("pt147_phone", "This phone", "HP ini", "Ce téléphone", "Ez a telefon", "このスマホ", "此手機");
        Nv105T.p("pt147_lyrload", "Arranging the lyrics", "Menyusun liriknya", "Préparation des paroles", "Dalszöveg rendezése", "歌詞を準備中", "正在整理歌詞");
    }

    static String t(String k) { return Nv105T.t(k); }

    /** Compose label of the vinyl segment: small record glyph + word (Text-only segment, no extra Compose node). */
    static String vinylLabel() { return "\u25C9 " + t("pt147_vinyl"); }

    // ================================================================== state
    static final ParcelableSnapshotMutableFloatState CODE = new ParcelableSnapshotMutableFloatState(0f);
    static volatile WeakReference<VideoModeController> CTL = new WeakReference<VideoModeController>(null);
    static volatile boolean lastOrigVisible;
    static volatile boolean posted;

    static int view() {
        // 212 Efisien = Clasic only. 213: Efek 3D Nonaktif = no Kartu,
        // Efek piringan Nonaktif = no Piringan; Clasic always safe.
        int v = Nv176PlayerPure.effView(Nv159Set.locked(), rawView());
        try {
            if (v == Nv147PtPure.VIEW_KARTU && Nv174Ui.fx3dMode() == 2) v = Nv147PtPure.VIEW_GAMBAR;
            if (v == Nv147PtPure.VIEW_VINYL && Nv174Ui.fxVinylMode() == 2) v = Nv147PtPure.VIEW_GAMBAR;
        } catch (Throwable ignored) {}
        return v;
    }

    /** Saved pill choice, ungated (r8-set snapshot). */
    static int rawView() {
        try { return Nv147PtPure.view(NvCtx.prefs().getInt("pt147_view", Nv147PtPure.VIEW_VINYL)); } catch (Throwable t) { return Nv147PtPure.VIEW_VINYL; }
    }

    // r22: Vinyl stays on in Efisien too (locked to Piringan, lightweight redraw in the
    // overlay); only the Video segment/pill is locked out there (vis/nativeKind below).
    static boolean vinylOn() { return Nv145Pl.style() == Nv145PlPure.STYLE_VINYL; }

    /** 1.12 vc49 (pfx): the captured controller only while its composition scope is alive (the original Thumbnail is
     *  composed). A disposed controller (Thumbnail left composition, e.g. inline lyrics) must not drive pill / overlay. */
    static VideoModeController live() {
        try {
            VideoModeController c = CTL.get();
            return c != null && Nv143LbSheets.alive(c.scope) ? c : null;
        } catch (Throwable t) { return null; }
    }

    static VideoUiState ui() {
        try {
            VideoModeController c = live();
            if (c == null || c.state == null) return null;
            Object o = c.state.getValue();
            return o instanceof VideoUiState ? (VideoUiState) o : null;
        } catch (Throwable t) { return null; }
    }

    /** Original "pill visible" (video mode on + song eligible), from the live controller state when known. */
    static boolean videoOk() {
        VideoUiState u = ui();
        return u != null ? u.pillVisible : lastOrigVisible;
    }

    /** Controller is in video mode (overlay must step aside: the original player shows the video). */
    public static boolean videoMode() {
        return videoModeReal() || Nv149Pfx.pending();   // 1.12: a Video tap in progress keeps the overlay aside
    }

    static boolean videoModeReal() {
        VideoUiState u = ui();
        return u != null && u.pillVisible && u.mode == VideoMode.VIDEO;
    }

    static int kindNow() { return Nv147PtPure.kind(vinylOn(), videoOk()); }

    /** Recompute the snapshot code (main thread, never inside composition). Cheap; called by the Nv145Pl loop. */
    public static void refresh() {
        posted = false;
        migrateVideoToGambar();   // 197
        Nv159Set.tick();   // 196: any stale Video controller is switched back to Audio
        try {
            float want = Nv147PtPure.code(kindNow(), view());
            if (CODE.getFloatValue() != want) CODE.setFloatValue(want);
        } catch (Throwable t) { Log.w(TAG, "refresh", t); }
    }

    /** 195: while the song plays in Video layout, ensure the separate video
     *  ExoPlayer is playWhenReady (a paused video player over playing audio
     *  = frozen frame, Nova 12:54). Never forces play when audio is paused.
     *  ExoVideoPlayer is package-private in another package: reflection. */
    static void kickVideo() {
        try {
            VideoModeController c = live();
            if (c == null || c.player == null) return;
            VideoUiState u = ui();
            if (u == null || u.mode != VideoMode.VIDEO) return;
            Object exo = c.player.getClass().getField("exo").get(c.player);
            if (exo == null) return;
            Object pwr = exo.getClass().getMethod("getPlayWhenReady").invoke(exo);
            if (Boolean.FALSE.equals(pwr))
                c.player.getClass().getMethod("setPlayWhenReady", boolean.class)
                        .invoke(c.player, Boolean.TRUE);
        } catch (Throwable ignored) {}
    }

    static void postRefresh() {
        if (posted) return;
        posted = true;
        MAIN.post(new Runnable() { public void run() { refresh(); } });
    }

    /** Snapshot read (Compose observes it). */
    static int code() { try { return (int) CODE.getFloatValue(); } catch (Throwable t) { return 0; } }
    static int kind() { return Nv147PtPure.codeKind(code()); }

    // ================================================================== smali hooks (VideoModeUiKt)
    /** VideoModePill head: remember the controller (native pill + overlay need its state and onSelect). */
    public static void ctl(Object c) {
        try {
            if (c instanceof VideoModeController && CTL.get() != c) { CTL = new WeakReference<VideoModeController>((VideoModeController) c); postRefresh(); }
        } catch (Throwable ignored) {}
    }

    /** VideoModePill: pillVisible -> r22 Piringan | Video only with eligible video, never in Efisien. */
    public static boolean vis(boolean orig) {
        try {
            lastOrigVisible = orig;
            boolean on = vinylOn();
            if (Nv147PtPure.code(Nv147PtPure.kind(on, orig), view()) != code()) postRefresh();
            // r22: pill = Piringan | Video, shown only with an eligible video; Efisien = no
            // pill at all (locked to Piringan, Video locked out).
            // 1.15: in portrait the overlay draws its own native Piringan|Video pill,
            // so the original Compose pill is never drawn there (it showed through
            // the Video window = double pill / old player). Controller eligibility
            // (VideoUiState.pillVisible) is untouched; landscape keeps the original.
            // 193: orientation from resources (own Main ref / app ctx), never
            // NvCtx.activity() (Share overwrote it -> pill fallback showed).
            // Unknown orientation still suppresses the original pill in portrait.
            return false;   // 196: player Video deleted — Compose pill never drawn (portrait or landscape)
        } catch (Throwable t) { return false; }
    }

    /** VideoPillContent: [Audio, Video] -> display labels for the current kind. */
    public static List labels(List orig) {
        try {
            int k = kind();
            if (k == Nv147PtPure.KIND_ORIG || orig == null || orig.size() != 2) return orig;
            String[] l = Nv147PtPure.labels(k, t("pt147_kartu"), t("pt147_gambar"), vinylLabel());   // 203
            ArrayList<Object> r = new ArrayList<Object>(l.length);
            for (String s : l) r.add(s);
            return r;
        } catch (Throwable t) { return orig; }
    }

    /** VideoPillContent: original selected index (0 audio / 1 video) -> display index (puck target + selected text). */
    public static int sel(int origIdx) {
        try { int c = code(); return Nv147PtPure.dispSel(Nv147PtPure.codeKind(c), origIdx, view()); } catch (Throwable t) { return origIdx; }
    }

    /** VideoPillContent: display index of the Video segment (shows the loading spinner). */
    public static int vidIdx() { try { return Nv147PtPure.videoIdx(kind()); } catch (Throwable t) { return 1; } }

    /** VideoPillContent: pill width in dp (168 for 2 segments). */
    public static float w(float base) { try { return Nv147PtPure.width(kind(), base); } catch (Throwable t) { return base; } }

    /** Lambda9 (puck): number of segments as float (was the constant 2f). */
    public static float segsF() { try { return Nv147PtPure.segs(kind()); } catch (Throwable t) { return 2f; } }

    /** VideoPillContent: onClick of display segment idx (replaces Lambda10(onSelect, idx)); resolved at tap time. */
    public static Function0 tap(final Function1 onSelect, final int idx) {
        return new Function0() {
            public Object invoke() {
                try { apply(onSelect, idx); } catch (Throwable t) { Log.w(TAG, "tap", t); }
                return Unit.INSTANCE;
            }
        };
    }

    static void apply(Function1 onSelect, int disp) {
        // 212: Efisien = Clasic only; Kartu/Piringan taps explain the lock
        if (Nv159Set.locked() && disp != 2) { Nv158Set.toastLocked(); return; }
        // 213: layer switched off in Tampilan & antarmuka
        try {
            if ((disp == 0 && Nv174Ui.fx3dMode() == 2) || (disp == 1 && Nv174Ui.fxVinylMode() == 2)) {
                NvUtil.toast(Nv174Ui.layerOffNote()); return;
            }
        } catch (Throwable ignored) {}
        // 196: no tap path to Video in any mode; a stale Video state is forced back to Piringan
        int k = kind();
        int[] a = Nv147PtPure.tap(k, disp, videoMode());
        if (a[0] >= 0) setView(a[0]);
        {   // 196: ORIG_VIDEO is never produced by tap() any more
            Nv149Pfx.cancel();
            if (a[1] >= 0) {
                Function1 f = onSelect;
                if (f == null) { VideoModeController c = live(); f = c == null ? null : onSelectFor(c); }
                if (f != null) f.invoke(Integer.valueOf(a[1]));
            }
        }
        refresh();
        Nv145Pl.kick();
    }

    static void setView(int v) {
        try { NvCtx.prefs().edit().putInt("pt147_view", Nv147PtPure.view(v)).apply(); } catch (Throwable t) { Log.w(TAG, "view", t); }
    }

    /** Settings: picking "Piringan hitam" makes the pill start on Piringan (so the setting visibly applies). */
    static void styleChosen(int style) {
        if (Nv159Set.locked()) return;   // r8-set #14
        if (style == Nv145PlPure.STYLE_VINYL) setView(Nv147PtPure.VIEW_VINYL);
        refresh();
    }

    // ================================================================== native pill (Nv145PlView overlay)
    /** Kind for the native pill; -1 = no pill (setting Default and no video for this song). */
    static int nativeKind() {
        return Nv147PtPure.KIND_THREE;   // 202: pill Piringan|Clasic also in Efisien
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
    }

    /** Display labels of the native pill (Audio / Video from the app's own string resources like the Compose pill). */
    static String[] nativeLabels(Context c, int kind) {
        return Nv147PtPure.labels(kind, t("pt147_kartu"), t("pt147_gambar"), t("pt147_vinyl"));   // 203: Kartu | Piringan | Clasic
    }

    static String res(Context c, String name, String key) {
        String l = Nv152Tx.res(name);   // 1.23 C8: app language (c may be the Application context = phone language)
        if (l != null && l.length() > 0) return l;
        try {
            int id = c.getResources().getIdentifier(name, "string", c.getPackageName());
            if (id != 0) return c.getString(id);
        } catch (Throwable ignored) {}
        return t(key);
    }

    /** Selected display index of the native pill. */
    static int nativeSel(int kind) {
        return Nv147PtPure.dispSel(kind, videoMode() ? Nv147PtPure.ORIG_VIDEO : Nv147PtPure.ORIG_AUDIO, view());
    }

    /** Native pill tap: same mapping; the controller is switched through its own onSelect lambda (Lambda6 classId 0). */
    static void nativeTap(int disp) {
        int k = nativeKind();
        if (k < 0) return;
        apply(null, disp);   // 1.12: resolved against the live controller only
    }

    static Constructor<?> L6;

    /** The original pill's onSelect: VideoModeUiKt$$ExternalSyntheticLambda6(controller, (byte) 0) -> rememberPick + persist + reconcile. */
    static Function1 onSelect() { return onSelectFor(live()); }

    static Function1 onSelectFor(VideoModeController c) {
        try {
            if (c == null) return null;
            if (L6 == null) {
                Class<?> k = Class.forName("com.metrolist.music.video.VideoModeUiKt$$ExternalSyntheticLambda6");
                L6 = k.getDeclaredConstructor(VideoModeController.class, byte.class);
                L6.setAccessible(true);
            }
            Object o = L6.newInstance(c, (byte) 0);
            return o instanceof Function1 ? (Function1) o : null;
        } catch (Throwable t) { Log.w(TAG, "onSelect", t); return null; }
    }
}
