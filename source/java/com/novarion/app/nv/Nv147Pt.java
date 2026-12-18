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


public final class Nv147Pt {
    private Nv147Pt() {}

    static final String TAG = "Nv147Pt";
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    static {
        Nv105T.p("pt147_vinyl", "Vinyl", "Piringan", "Vinyle", "Lemez", "レコード", "黑膠");
        Nv105T.p("pt147_audio", "Audio", "Audio", "Audio", "Hang", "オーディオ", "音訊");
        Nv105T.p("pt147_video", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        Nv105T.p("pt147_gambar", "Clasic", "Clasic", "Clasic", "Clasic", "Clasic", "Clasic");
        Nv105T.p("pt147_kartu", "Card", "Kartu", "Carte", "Kártya", "カード", "卡片");
        Nv105T.p("pt147_from", "Playing from %s", "Diputar dari %s", "Lecture depuis %s", "Lejátszás innen: %s", "%s から再生中", "正在播放自 %s");
        Nv105T.p("pt147_phone", "This phone", "HP ini", "Ce téléphone", "Ez a telefon", "このスマホ", "此手機");
        Nv105T.p("pt147_lyrload", "Arranging the lyrics", "Menyusun liriknya", "Préparation des paroles", "Dalszöveg rendezése", "歌詞を準備中", "正在整理歌詞");
    }

    static String t(String k) { return Nv105T.t(k); }


    static String vinylLabel() { return "\u25C9 " + t("pt147_vinyl"); }


    static final ParcelableSnapshotMutableFloatState CODE = new ParcelableSnapshotMutableFloatState(0f);
    static volatile WeakReference<VideoModeController> CTL = new WeakReference<VideoModeController>(null);
    static volatile boolean lastOrigVisible;
    static volatile boolean posted;

    static int view() {


        int v = Nv176PlayerPure.effView(Nv159Set.locked(), rawView());
        try {
            if (v == Nv147PtPure.VIEW_KARTU && Nv174Ui.fx3dMode() == 2) v = Nv147PtPure.VIEW_GAMBAR;
            if (v == Nv147PtPure.VIEW_VINYL && Nv174Ui.fxVinylMode() == 2) v = Nv147PtPure.VIEW_GAMBAR;
        } catch (Throwable ignored) {}
        return v;
    }


    static int rawView() {
        try { return Nv147PtPure.view(NvCtx.prefs().getInt("pt147_view", Nv147PtPure.VIEW_VINYL)); } catch (Throwable t) { return Nv147PtPure.VIEW_VINYL; }
    }


    static boolean vinylOn() { return Nv145Pl.style() == Nv145PlPure.STYLE_VINYL; }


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


    static boolean videoOk() {
        VideoUiState u = ui();
        return u != null ? u.pillVisible : lastOrigVisible;
    }


    public static boolean videoMode() {
        return videoModeReal() || Nv149Pfx.pending();
    }

    static boolean videoModeReal() {
        VideoUiState u = ui();
        return u != null && u.pillVisible && u.mode == VideoMode.VIDEO;
    }

    static int kindNow() { return Nv147PtPure.kind(vinylOn(), videoOk()); }


    public static void refresh() {
        posted = false;
        migrateVideoToGambar();
        Nv159Set.tick();
        try {
            float want = Nv147PtPure.code(kindNow(), view());
            if (CODE.getFloatValue() != want) CODE.setFloatValue(want);
        } catch (Throwable t) { Log.w(TAG, "refresh", t); }
    }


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


    static int code() { try { return (int) CODE.getFloatValue(); } catch (Throwable t) { return 0; } }
    static int kind() { return Nv147PtPure.codeKind(code()); }


    public static void ctl(Object c) {
        try {
            if (c instanceof VideoModeController && CTL.get() != c) { CTL = new WeakReference<VideoModeController>((VideoModeController) c); postRefresh(); }
        } catch (Throwable ignored) {}
    }


    public static boolean vis(boolean orig) {
        try {
            lastOrigVisible = orig;
            boolean on = vinylOn();
            if (Nv147PtPure.code(Nv147PtPure.kind(on, orig), view()) != code()) postRefresh();


            return false;
        } catch (Throwable t) { return false; }
    }


    public static List labels(List orig) {
        try {
            int k = kind();
            if (k == Nv147PtPure.KIND_ORIG || orig == null || orig.size() != 2) return orig;
            String[] l = Nv147PtPure.labels(k, t("pt147_kartu"), t("pt147_gambar"), vinylLabel());
            ArrayList<Object> r = new ArrayList<Object>(l.length);
            for (String s : l) r.add(s);
            return r;
        } catch (Throwable t) { return orig; }
    }


    public static int sel(int origIdx) {
        try { int c = code(); return Nv147PtPure.dispSel(Nv147PtPure.codeKind(c), origIdx, view()); } catch (Throwable t) { return origIdx; }
    }


    public static int vidIdx() { try { return Nv147PtPure.videoIdx(kind()); } catch (Throwable t) { return 1; } }


    public static float w(float base) { try { return Nv147PtPure.width(kind(), base); } catch (Throwable t) { return base; } }


    public static float segsF() { try { return Nv147PtPure.segs(kind()); } catch (Throwable t) { return 2f; } }


    public static Function0 tap(final Function1 onSelect, final int idx) {
        return new Function0() {
            public Object invoke() {
                try { apply(onSelect, idx); } catch (Throwable t) { Log.w(TAG, "tap", t); }
                return Unit.INSTANCE;
            }
        };
    }

    static void apply(Function1 onSelect, int disp) {

        if (Nv159Set.locked() && disp != 2) { Nv158Set.toastLocked(); return; }

        try {
            if ((disp == 0 && Nv174Ui.fx3dMode() == 2) || (disp == 1 && Nv174Ui.fxVinylMode() == 2)) {
                NvUtil.toast(Nv174Ui.layerOffNote()); return;
            }
        } catch (Throwable ignored) {}

        int k = kind();
        int[] a = Nv147PtPure.tap(k, disp, videoMode());
        if (a[0] >= 0) setView(a[0]);
        {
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


    static void styleChosen(int style) {
        if (Nv159Set.locked()) return;
        if (style == Nv145PlPure.STYLE_VINYL) setView(Nv147PtPure.VIEW_VINYL);
        refresh();
    }


    static int nativeKind() {
        return Nv147PtPure.KIND_THREE;
    }


    static void migrateVideoToGambar() {
        try {
            android.content.SharedPreferences p = NvCtx.prefs();
            if (p == null || p.getBoolean("nv197_mig", false)) return;
            if (videoModeReal()) {
                p.edit().putBoolean("nv197_mig", true)
                        .putInt("pt147_view", Nv147PtPure.VIEW_GAMBAR).apply();
            } else if (ui() != null) {
                p.edit().putBoolean("nv197_mig", true).apply();
            }
        } catch (Throwable ignored) {}
    }


    static String[] nativeLabels(Context c, int kind) {
        return Nv147PtPure.labels(kind, t("pt147_kartu"), t("pt147_gambar"), t("pt147_vinyl"));
    }

    static String res(Context c, String name, String key) {
        String l = Nv152Tx.res(name);
        if (l != null && l.length() > 0) return l;
        try {
            int id = c.getResources().getIdentifier(name, "string", c.getPackageName());
            if (id != 0) return c.getString(id);
        } catch (Throwable ignored) {}
        return t(key);
    }


    static int nativeSel(int kind) {
        return Nv147PtPure.dispSel(kind, videoMode() ? Nv147PtPure.ORIG_VIDEO : Nv147PtPure.ORIG_AUDIO, view());
    }


    static void nativeTap(int disp) {
        int k = nativeKind();
        if (k < 0) return;
        apply(null, disp);
    }

    static Constructor<?> L6;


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
