package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.draw.ClipKt;
import androidx.compose.ui.graphics.Shape;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.MainActivity;
import com.metrolist.music.ui.component.BottomSheetState;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;


public final class Nv145Pl {
    private Nv145Pl() {}

    static final String TAG = "Nv145Pl";

    static {
        Nv105T.p("pl145_style", "Cover style", "Tampilan sampul", "Style de pochette", "Borító stílusa", "カバーのスタイル", "封面樣式");
        Nv105T.p("pl145_default", "Default", "Default", "Par défaut", "Alapértelmezett", "デフォルト", "預設");
        Nv105T.p("pl145_vinyl", "Vinyl record", "Piringan hitam", "Disque vinyle", "Bakelitlemez", "レコード盤", "黑膠唱片");
        Nv105T.p("pl145_default_d", "Moving cover when available, otherwise a softly breathing cover",
                "Sampul bergerak bila tersedia, kalau tidak sampul bernapas lembut",
                "Pochette animée si disponible, sinon pochette qui respire doucement",
                "Mozgó borító, ha elérhető, különben lágyan lélegző borító",
                "動くカバー（ある場合）、なければゆっくり呼吸するカバー", "有動態封面時顯示，否則封面輕柔呼吸");
        Nv105T.p("pl145_vinyl_d", "Spinning record, curved progress, side controls",
                "Piringan berputar, progres melengkung, tombol samping",
                "Disque qui tourne, progression courbe, commandes latérales",
                "Forgó lemez, ívelt folyamatjelző, oldalsó gombok",
                "回転するレコード、曲線の進行バー、サイドボタン", "旋轉唱片、弧形進度、側邊按鈕");
        Nv105T.p("pl145_breath", "Breathing cover (iOS style)", "Sampul bernapas (gaya iOS)", "Pochette qui respire (style iOS)",
                "Lélegző borító (iOS-stílus)", "呼吸するカバー（iOS風）", "呼吸封面（iOS 風格）");
        Nv105T.p("pl145_breath_d", "Slow zoom & drift, smaller when paused", "Zoom & geser pelan, mengecil saat dijeda",
                "Zoom et dérive lents, plus petite en pause", "Lassú zoom és sodródás, szünetnél kisebb",
                "ゆっくりズーム＆移動、一時停止で小さく", "緩慢縮放與漂移，暫停時縮小");
        Nv105T.p("pl145_on", "On", "Aktif", "Activé", "Be", "オン", "開啟");
        Nv105T.p("pl145_off", "Off", "Mati", "Désactivé", "Ki", "オフ", "關閉");
        Nv105T.p("pl145_only_default", "Only for Default", "Hanya untuk Default", "Uniquement pour Par défaut", "Csak alapértelmezettnél", "デフォルトのみ", "僅限預設");
        Nv105T.p("pl145_center", "Record centre", "Tengah piringan", "Centre du disque", "Lemez közepe", "レコードの中心", "唱片中心");
        Nv105T.p("pl145_center_cover", "Album cover", "Sampul album", "Pochette de l’album", "Albumborító", "アルバムカバー", "專輯封面");
        Nv105T.p("pl145_center_photo", "My photo", "Foto sendiri", "Ma photo", "Saját fotó", "自分の写真", "我的相片");
        Nv105T.p("pl145_center_video", "My video", "Video sendiri", "Ma vidéo", "Saját videó", "自分の動画", "我的影片");
        Nv105T.p("pl145_center_all", "for all songs", "untuk semua lagu", "pour tous les titres", "minden dalhoz", "すべての曲", "適用所有歌曲");
        Nv105T.p("pl145_pick", "Choose photo or video from gallery", "Pilih foto atau video dari galeri", "Choisir une photo ou une vidéo",
                "Fotó vagy videó választása", "ギャラリーから写真・動画を選ぶ", "從相簿選擇相片或影片");
        Nv105T.p("pl145_pick_hint", "Video max 7.3 s — longer videos can be trimmed", "Video maks. 7,3 detik — video lebih panjang bisa dipangkas",
                "Vidéo 7,3 s max — les plus longues peuvent être coupées", "Videó max. 7,3 mp — a hosszabbat vághatod",
                "動画は最大7.3秒 — 長い動画はトリミングできます", "影片最長 7.3 秒，較長的可裁剪");
        Nv105T.p("pl145_reset", "Back to album cover", "Kembali ke sampul album", "Revenir à la pochette", "Vissza az albumborítóhoz",
                "アルバムカバーに戻す", "恢復專輯封面");
        Nv105T.p("pl145_saved", "Record centre updated", "Tengah piringan diperbarui", "Centre du disque mis à jour", "Lemez közepe frissítve",
                "レコードの中心を更新しました", "已更新唱片中心");
        Nv105T.p("pl145_land", "Landscape player", "Pemutar mendatar", "Lecteur paysage", "Fekvő lejátszó", "横向きプレーヤー", "橫向播放器");
        Nv105T.p("pl145_land_d", "Turn the phone: cover · lyrics · controls (follows auto-rotate)",
                "Putar HP: sampul · lirik · tombol (ikut putar otomatis)",
                "Tournez le téléphone : pochette · paroles · commandes (suit la rotation auto)",
                "Fordítsd el: borító · dalszöveg · gombok (automatikus forgatás szerint)",
                "横にすると：カバー・歌詞・操作（自動回転に従う）", "橫放手機：封面・歌詞・控制（依自動旋轉）");
        Nv105T.p("pl145_lyrics", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        Nv105T.p("pl145_no_lyrics", "No lyrics for this song", "Lirik tidak tersedia untuk lagu ini", "Pas de paroles pour ce titre",
                "Ehhez a dalhoz nincs dalszöveg", "この曲の歌詞はありません", "這首歌沒有歌詞");
        Nv105T.p("pl145_unsynced", "Lyrics not synced", "Lirik belum tersinkron", "Paroles non synchronisées", "Nem szinkronizált dalszöveg",
                "同期されていない歌詞", "歌詞未同步");
        Nv105T.p("pl145_queue", "Queue", "Antrean", "File d’attente", "Várólista", "キュー", "佇列");
        Nv105T.p("pl145_output", "Audio output", "Keluaran audio", "Sortie audio", "Hangkimenet", "音声出力", "音訊輸出");
        Nv105T.p("pl261_source", "Lyrics from %s", "Lirik dari %s", "Paroles de %s",
                "Dalszöveg: %s", "歌詞提供: %s", "歌詞來源: %s");
        Nv105T.p("pl261_source_label", "Lyrics source", "Sumber lirik", "Source des paroles",
                "Dalszöveg forrása", "歌詞ソース", "歌詞來源");
        Nv105T.p("pl261_sync", "Back to sync", "Kembali sinkron", "Resynchroniser",
                "Vissza a szinkronhoz", "同期に戻る", "回到同步");
        Nv105T.p("pl145_nothing", "Nothing playing", "Tidak ada yang diputar", "Rien en lecture", "Nincs lejátszás", "再生中の曲はありません", "沒有播放中的歌曲");
    }

    static String t(String k) { return Nv105T.t(k); }


    static SharedPreferences sp() { return NvCtx.prefs(); }


    static int style() { return Nv145PlPure.STYLE_VINYL; }


    static void migrate148() {
        try {
            SharedPreferences p = sp();
            if (p == null || p.getBoolean("pl148_mig", false)) return;
            int raw = p.getInt("pl145_style", Nv145PlPure.STYLE_DEFAULT);
            SharedPreferences.Editor e = p.edit().putBoolean("pl148_mig", true).putInt("pl145_style", Nv145PlPure.STYLE_VINYL);
            if (raw != Nv145PlPure.STYLE_VINYL) e.putInt("pt147_view", Nv147PtPure.VIEW_VINYL);
            e.apply();
        } catch (Throwable t) { Log.w(TAG, "migrate148", t); }
    }
    static boolean breath() { try { return sp().getBoolean("pl145_breath", true); } catch (Throwable t) { return true; } }
    static boolean landOn() { try { return sp().getBoolean("pl145_land", true); } catch (Throwable t) { return true; } }

    static File dir(Context c) { File d = new File(c.getFilesDir(), "nv145"); if (!d.exists()) d.mkdirs(); return d; }
    static File centerFile(Context c, boolean video) { return new File(dir(c), video ? "center.mp4" : "center.jpg"); }


    static int center(Context c) {
        try {
            int raw = sp().getInt("pl145_center", Nv145PlPure.CENTER_COVER);
            boolean ok = false;
            if (raw == Nv145PlPure.CENTER_PHOTO || raw == Nv145PlPure.CENTER_VIDEO) {
                File f = centerFile(c, raw == Nv145PlPure.CENTER_VIDEO);
                ok = f.exists() && f.length() > 0;
            }
            return Nv145PlPure.center(raw, ok);
        } catch (Throwable t) { return Nv145PlPure.CENTER_COVER; }
    }


    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    static void changed() {
        try { VER.setFloatValue(VER.getFloatValue() + 1f); } catch (Throwable ignored) {}
        kick();
    }


    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";
    static final String ANIM_ROW = "lambda$1536882531";
    private static List<Object> rows;
    private static int rowsMode = -1;


    public static List addSampul(List out) {
        if (out == null || out.isEmpty()) return out;
        try {

            boolean has = false;
            Painter icon = null;
            for (Object o : out) if (o instanceof Material3SettingsItem) {
                Material3SettingsItem it = (Material3SettingsItem) o;
                if (Nv152Set.isDeleted(it)) has = true;
                if (rows != null && rows.contains(o)) return out;
                if (icon == null && it.icon != null) icon = it.icon;
            }
            if (!has) return out;
            if (rows != null && rowsMode != Nv157Mode.mode()) rows = null;
            if (rows == null) { rows = buildRows(icon); rowsMode = Nv157Mode.mode(); }
            List kept = Nv152Set.dropDeleted(out);
            ArrayList<Object> r = new ArrayList<Object>(kept.size() + rows.size());
            r.addAll(rows);
            r.addAll(kept);
            return r;
        } catch (Throwable t) { Log.w(TAG, "rows", t); return out; }
    }

    static Function2 text(final String key) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(key), (Composer) c); return Unit.INSTANCE; } };
    }

    interface Desc { String get(); }

    static Function2 live(final Desc d) {
        return new Function2() {
            public Object invoke(Object c, Object i) {
                try { VER.getFloatValue(); } catch (Throwable ignored) {}
                String s;
                try { s = d.get(); } catch (Throwable t) { s = ""; }
                com.novarion.app.nvc.NvC.text(s, (Composer) c);
                return Unit.INSTANCE;
            }
        };
    }

    static Function0 click(final Runnable r) {
        return new Function0() { public Object invoke() { try { r.run(); } catch (Throwable t) { Log.w(TAG, "row click", t); } return Unit.INSTANCE; } };
    }

    static List<Object> buildRows(Painter icon) {
        List<Object> l = new ArrayList<Object>();

        final boolean lock = Nv159Set.locked();


        l.add(new Material3SettingsItem(icon, text("pl145_center"), live(new Desc() { public String get() {
            if (Nv159Set.locked()) return Nv158Set.lockedNote() + " · " + Nv159Set.audioNote();
            Context c = NvCtx.ctx();
            int cc = c == null ? 0 : center(c);
            String s = cc == Nv145PlPure.CENTER_PHOTO ? t("pl145_center_photo") : cc == Nv145PlPure.CENTER_VIDEO ? t("pl145_center_video") : t("pl145_center_cover");
            return s + " · " + t("pl145_center_all");
        } }), (ComposableLambdaImpl) null, false, false, !lock, click(new Runnable() { public void run() { if (!Nv159Set.guard()) chooseCenter(NvCtx.activity()); } }), 0));


        l.add(new Material3SettingsItem(icon, text("pl305_kartu"), live(new Desc() { public String get() {
            if (Nv159Set.locked()) return Nv158Set.lockedNote() + " · " + Nv159Set.audioNote();
            return Nv305Kartu.desc();
        } }), (ComposableLambdaImpl) null, false, false, !lock, click(new Runnable() { public void run() { if (!Nv159Set.guard()) Nv305Kartu.choose(NvCtx.activity()); } }), 0));
        l.add(new Material3SettingsItem(icon, text("pl145_land"), live(new Desc() { public String get() {
            if (Nv159Set.locked()) return t("pl145_off") + " · " + Nv158Set.lockedNote() + " · " + Nv159Set.audioNote();
            return (landOn() ? t("pl145_on") : t("pl145_off")) + " · " + t("pl145_land_d");
        } }), (ComposableLambdaImpl) null, false, false, !lock, click(new Runnable() { public void run() {
            if (Nv159Set.guard()) return;
            sp().edit().putBoolean("pl145_land", !landOn()).apply(); changed();
        } }), 0));
        return l;
    }

    static void chooseStyle() {
        if (Nv159Set.guard()) return;
        Activity a = NvCtx.activity();
        if (a == null) return;
        String[] items = {t("pl145_default"), t("pl145_vinyl")};
        Nv158Set.choice(a, t("pl145_style"), items, null, style(), new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                sp().edit().putInt("pl145_style", w == 1 ? 1 : 0).apply();
                try { Nv147Pt.styleChosen(w == 1 ? 1 : 0); } catch (Throwable t) { Log.w(TAG, "147 pt", t); }
                changed();
            }
        });
    }


    static void chooseCenter(final Activity a) {
        if (a == null || Nv159Set.guard()) return;
        final boolean custom = center(a) != Nv145PlPure.CENTER_COVER;
        String[] items = custom ? new String[]{t("pl145_pick"), t("pl145_reset")} : new String[]{t("pl145_pick")};
        Nv158Set.choice(a, t("pl145_center"), items, null, -1, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) pickCenter(a);
                else resetCenter(a);
            }
        });
    }

    static void pickCenter(final Activity a) {
        try {
            NvUtil.toast(t("pl145_pick_hint"));
            final File d = dir(a);
            Nv145Trim.pick(a, d, "pick", Nv145Trim.MAX_MS, new Nv145Trim.Cb() {
                public void done(final File f, final boolean isVideo) {
                    MAIN.post(new Runnable() { public void run() { adopt(a, f, isVideo); } });
                }
                public void cancel() {}
            });
        } catch (Throwable t) { Log.w(TAG, "pick", t); }
    }


    static void adopt(Context a, File f, boolean isVideo) {
        try {
            if (f == null || !f.exists() || f.length() == 0) return;
            File dst = centerFile(a, isVideo), other = centerFile(a, !isVideo);
            if (!f.getPath().equals(dst.getPath())) {
                if (dst.exists()) dst.delete();
                if (!f.renameTo(dst)) { copy(f, dst); f.delete(); }
            }
            if (other.exists()) other.delete();
            sp().edit().putInt("pl145_center", isVideo ? Nv145PlPure.CENTER_VIDEO : Nv145PlPure.CENTER_PHOTO).putLong("pl145_center_at", System.currentTimeMillis()).apply();
            NvUtil.toast(t("pl145_saved"));
            Nv145PlView v = view();
            if (v != null) v.centerChanged();
            changed();
        } catch (Throwable t) { Log.w(TAG, "adopt", t); }
    }

    static void resetCenter(Context a) {
        try {
            sp().edit().putInt("pl145_center", Nv145PlPure.CENTER_COVER).apply();
            centerFile(a, true).delete();
            centerFile(a, false).delete();
            Nv145PlView v = view();
            if (v != null) v.centerChanged();
            changed();
        } catch (Throwable t) { Log.w(TAG, "reset", t); }
    }

    static void copy(File s, File d) throws java.io.IOException {
        java.io.InputStream in = new java.io.FileInputStream(s);
        try {
            java.io.OutputStream out = new java.io.FileOutputStream(d);
            try { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) out.write(b, 0, n); } finally { out.close(); }
        } finally { in.close(); }
    }


    static volatile WeakReference<BottomSheetState> PLAYER = new WeakReference<BottomSheetState>(null);
    static volatile WeakReference<BottomSheetState> QUEUE = new WeakReference<BottomSheetState>(null);
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    static volatile float sheetsPr;


    public static void sheets(Object queue, Object player) {
        try {
            if (queue instanceof BottomSheetState && QUEUE.get() != queue) QUEUE = new WeakReference<BottomSheetState>((BottomSheetState) queue);
            if (player instanceof BottomSheetState && PLAYER.get() != player) PLAYER = new WeakReference<BottomSheetState>((BottomSheetState) player);


            try {
                Activity a = mainActivity();
                Nv145PlView v = VIEW.get();
                if (a != null && (v == null || v.getContext() != a || v.getParent() == null || !v.isAttachedToWindow())) attach(a);
                BottomSheetState ps = PLAYER.get();
                float pr = ps != null && Nv143LbSheets.alive(ps.coroutineScope) ? ps.getProgress() : 0f;
                boolean cross = sheetsPr <= 0.5f && pr > 0.5f;
                sheetsPr = pr;
                if (cross && !inStep) step();
            } catch (Throwable ignored) {}
            if (!looping) kick();
            once();
            migrate148();
            Nv149Pfx.tick();
        } catch (Throwable ignored) {}
    }


    static boolean onceDone;
    static void once() {
        if (onceDone) return;
        onceDone = true;
        try {
            if (sp().getBoolean("pl145_anim_once", false)) return;
            sp().edit().putBoolean("pl145_anim_once", true).apply();

            Log.i(TAG, "pl145 once (animated artwork stays off)");
        } catch (Throwable t) { Log.w(TAG, "once", t); }
    }


    static volatile boolean looping;
    static WeakReference<Nv145PlView> VIEW = new WeakReference<Nv145PlView>(null);

    static Nv145PlView view() { return VIEW.get(); }


    static boolean closeWideLyrics() {
        try {
            Nv145PlView v = VIEW.get();
            if (v == null || !v.face.lyricsOpen
                    || v.layout != Nv145PlPure.LAYOUT_GAMBAR) return false;


            if (!Nv279BackPure.wideConsumes(true, false,
                    v.getVisibility() == android.view.View.VISIBLE, v.getAlpha())) {
                v.face.lyricsOpen = false;
                v.face.wideFrac = 0f; v.face.wideTgt = 0f; v.face.manualAt = 0; v.face.wideUserDown = false;
                return false;
            }
            v.face.lyricsOpen = false;
            v.face.wideFrac = 0f; v.face.wideTgt = 0f; v.face.manualAt = 0; v.face.wideUserDown = false;
            v.face.invalidate();
            kick();
            return true;
        } catch (Throwable t) { return false; }
    }


    public static boolean clasicShown() {
        try {
            Nv145PlView v = VIEW.get();
            return v != null && (v.layout == Nv145PlPure.LAYOUT_GAMBAR
                    || v.layout == Nv145PlPure.LAYOUT_KARTU) && v.active
                    && v.getVisibility() == android.view.View.VISIBLE && v.getAlpha() > 0.5f;
        } catch (Throwable t) { return false; }
    }


    static volatile WeakReference<MainActivity> MAINACT = new WeakReference<MainActivity>(null);

    public static MainActivity mainActivity() {
        try {
            MainActivity m = MAINACT.get();
            if (m != null && !m.isFinishing() && !m.isDestroyed()) return m;
            Activity a = NvCtx.activity();
            if (a instanceof MainActivity && !a.isFinishing()) {
                MAINACT = new WeakReference<MainActivity>((MainActivity) a);
                return (MainActivity) a;
            }
        } catch (Throwable ignored) {}
        return null;
    }


    public static int orientation193() {
        try {
            Activity a = mainActivity();
            if (a == null) a = NvCtx.activity();
            Context c = a != null ? a : NvCtx.ctx();
            if (c != null) return c.getResources().getConfiguration().orientation;
        } catch (Throwable ignored) {}
        return Configuration.ORIENTATION_UNDEFINED;
    }


    public static boolean portraitOldHidden() {
        return orientation193() != Configuration.ORIENTATION_LANDSCAPE;
    }


    public static long oldBg193(long c) { return portraitOldHidden() ? 0L : c; }


    public static float oldAlpha193(float a) { return portraitOldHidden() ? 0f : a; }


    public static float picAlpha193(float a) { return a; }


    public static Modifier clip195(Modifier m) {
        return portraitOldHidden() ? m : ClipKt.clipToBounds(m);
    }


    public static Modifier clip195(Modifier m, Shape s) {
        return portraitOldHidden() ? m : ClipKt.clip(m, s);
    }


    public static void resume() {
        wasAway = false;
        returnGuardUntilMs = SystemClock.uptimeMillis() + 15000L;
        shareArmedAtMs = 0;
        try { Nv151Ly.forceHideMenu(); } catch (Throwable ignored) {}
        try { Nv149CastUi.kick(); } catch (Throwable ignored) {}
        kick();
    }


    public static void resume(Activity a) {
        try {
            if (a instanceof MainActivity) MAINACT = new WeakReference<MainActivity>((MainActivity) a);
        } catch (Throwable ignored) {}
        resume();
    }
    static void kick() {
        MAIN.removeCallbacks(LOOP);
        looping = true;
        MAIN.post(LOOP);
    }


    static void kickAfter(long ms) {
        MAIN.removeCallbacks(LOOP);
        looping = true;
        MAIN.postDelayed(LOOP, ms);
    }


    static void hideForMenu() {
        returnGuardUntilMs = 0;


        setFollowing(false);
        Nv145PlView v = VIEW.get();
        if (v != null && v.getVisibility() != View.GONE) {
            v.setActive(false);
            v.setVisibility(View.GONE);
            v.setTranslationY(0f);
            if (!following && v.getLayerType() != View.LAYER_TYPE_NONE)
                v.setLayerType(View.LAYER_TYPE_NONE, null);
        }
    }


    static volatile long shareArmedAtMs;

    public static void shareLaunched() { shareArmedAtMs = SystemClock.uptimeMillis(); }


    static volatile boolean wasAway;
    static volatile long awaySinceMs;
    static volatile long returnGuardUntilMs;

    static final Runnable LOOP = new Runnable() {
        public void run() {
            long delay;
            try { delay = step(); } catch (Throwable t) { Log.w(TAG, "loop", t); delay = 1000; }
            if (delay < 0) { looping = false; return; }
            MAIN.postDelayed(this, delay);
        }
    };

    static float lastProgress;

    static volatile boolean inStep;


    static long step() {
        if (inStep) return 60;
        inStep = true;
        try { return stepInner(); } finally { inStep = false; }
    }

    static long stepInner() {


        Activity a = mainActivity();
        BottomSheetState ps = PLAYER.get();
        if (a == null || ps == null) {


            long nowMs = SystemClock.uptimeMillis();
            if (!wasAway) { wasAway = true; awaySinceMs = nowMs; }
            Nv145PlView v0 = VIEW.get();
            float pr0 = -1f;
            try { if (ps != null && Nv143LbSheets.alive(ps.coroutineScope)) pr0 = ps.getProgress(); } catch (Throwable ignored) {}
            boolean winHidden = v0 != null && v0.isAttachedToWindow()
                    && v0.getWindowVisibility() != View.VISIBLE;
            if (winHidden || (pr0 >= 0f && pr0 <= 0.02f)) hideAll();
            else pauseView();
            boolean armed = shareArmedAtMs > 0
                    && nowMs - shareArmedAtMs < Nv189BPure.SHARE_ARM_MS;

            return ps == null && !armed && nowMs - awaySinceMs > 1800000L ? -1 : 400;
        }
        if (wasAway) {
            wasAway = false;
            returnGuardUntilMs = SystemClock.uptimeMillis() + 15000L;
            shareArmedAtMs = 0;
            try { Nv151Ly.forceHideMenu(); } catch (Throwable ignored) {}
        }
        try { Nv189BTurbo.apply(a); } catch (Throwable ignored) {}
        View decor = a.getWindow() != null ? a.getWindow().getDecorView() : null;
        boolean shown = decor != null && decor.getWindowVisibility() == View.VISIBLE;
        if (!shown) { pauseView(); return 1000; }
        boolean alive = Nv143LbSheets.alive(ps.coroutineScope);
        float pr = alive ? ps.getProgress() : 0f;
        BottomSheetState qs = QUEUE.get();
        float qp = 0f;
        try { if (qs != null && Nv143LbSheets.alive(qs.coroutineScope)) qp = qs.getProgress(); } catch (Throwable ignored) {}

        if (Nv189BPure.followStepSkip(following, dragging, pr)) return 50;
        boolean land = a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;


        boolean vm = false;
        int st;
        try { Nv147Pt.refresh(); vm = Nv147Pt.videoMode(); st = Nv147PtPure.effStyle(style(), Nv147Pt.view(), vm); }
        catch (Throwable t) { st = Nv147PtPure.effStyle(style(), Nv147PtPure.VIEW_VINYL, vm); }
        boolean lo = Nv159SetPure.landscapeOn(Nv157Mode.mode(), landOn());
        refreshPxPerDp(a);
        Nv145PlView.Now now = Nv145PlView.Now.read(a);
        int layout = Nv147PtPure.layoutView(st, land, lo, Nv147Pt.view());


        float alpha = layout == Nv145PlPure.LAYOUT_NONE ? 0f
                : Nv145PlPure.overlayAlpha(st, land, lo, alive, pr, qp, now.has);


        if (Nv168BackPure.forceOpaque(dragging, following, pr)
                && layout != Nv145PlPure.LAYOUT_NONE && alive && now.has) alpha = 1f;


        boolean menuVis = false;
        boolean shareGuard = SystemClock.uptimeMillis() < returnGuardUntilMs
                && layout != Nv145PlPure.LAYOUT_NONE;


        boolean expanding = pr > 0.5f && (pr >= lastProgress - 0.001f || dragging || following || shareGuard);
        if (layout != Nv145PlPure.LAYOUT_NONE && alive && now.has && qp <= 0.02f
                && (pr >= 0.99f || expanding)) alpha = 1f;
        try { menuVis = Nv151Ly.menuVisible() && !shareGuard; if (alpha > 0f && menuVis) alpha = 0f; } catch (Throwable ignored) {}
        Nv145PlView v = VIEW.get();
        if (alpha > 0f && layout != Nv145PlPure.LAYOUT_NONE) {


            if (v == null || v.getContext() != a || v.getParent() == null || !v.isAttachedToWindow()) v = attach(a);
            if (v != null && !dragging && !following) {


                if (pr >= 0.99f) v.setTranslationY(0f);
                else if (expanding) v.setTranslationY(sheetOffsetPx(v.getHeight()));
            }
            if (v != null) {
                v.setLayout(layout);
                v.effStyle = st;
                v.bind(now, ps, qs);
                v.setAlpha(alpha);
                if (v.getVisibility() != View.VISIBLE) { v.setVisibility(View.VISIBLE); v.shownAgain(); }
                v.setActive(true);


                boolean kartuVid305 = v.kartuMode == Nv305KartuPure.MODE_VIDEO
                        && layout == Nv145PlPure.LAYOUT_KARTU;
                if (alpha >= 1f && !dragging && !following
                        && v.centerMode != Nv145PlPure.CENTER_VIDEO
                        && !kartuVid305
                        && v.getLayerType() != View.LAYER_TYPE_HARDWARE)
                    v.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                else if (kartuVid305 && !dragging && !following
                        && v.getLayerType() == View.LAYER_TYPE_HARDWARE)
                    v.setLayerType(View.LAYER_TYPE_NONE, null);

            }
            Nv189BVid.restore();
        } else {
            Nv189BVid.restore();


            if (menuVis && layout != Nv145PlPure.LAYOUT_NONE && v != null
                    && v.getContext() == a && v.getParent() != null) {
                v.setLayout(layout);
                v.effStyle = st;
                v.bind(now, ps, qs);
            }
            if (v != null && v.getVisibility() != View.GONE) {
                v.setActive(false);
                v.setVisibility(View.GONE);
                v.setTranslationY(0f);
                if (!following && v.getLayerType() != View.LAYER_TYPE_NONE)
                    v.setLayerType(View.LAYER_TYPE_NONE, null);
            }
        }

        try { Nv158Pl.step(a, layout == Nv145PlPure.LAYOUT_NONE && alive && pr > 0.9f && qp < 0.02f && now.has && !Nv151Ly.menuVisible()); } catch (Throwable ignored) {}

        boolean coverOn = st == Nv145PlPure.STYLE_DEFAULT && alpha == 0f && pr > 0.5f && qp < 0.5f && now.has;
        boolean br = Nv159SetPure.breath(Nv157Mode.mode(), breath());
        Nv145PlCover.frame(SystemClock.uptimeMillis(), now.playing, coverOn, br);
        lastProgress = pr;
        if (coverOn && Nv145PlCover.animating(now.playing, br)) return 33;
        boolean turbo = Nv157Mode.turbo();
        if (alpha > 0f) return Nv189BPure.loopDelay(turbo, true, 120);
        if (pr > 0.05f) return Nv159SetPure.loopDelay(Nv157Mode.mode(), 60);
        return Nv189BPure.loopDelay(turbo, false, 400);
    }

    static Nv145PlView attach(Activity a) {
        try {
            Nv145PlView old = VIEW.get();
            if (old != null && old.getParent() instanceof ViewGroup) { old.setActive(false); ((ViewGroup) old.getParent()).removeView(old); }


            if (old != null) { old.followRunning = false; setFollowing(false); }
            ViewGroup content = (ViewGroup) a.findViewById(android.R.id.content);
            if (content == null) return null;
            Nv145PlView v = new Nv145PlView(a);
            v.setVisibility(View.GONE);
            content.addView(v, new FrameLayout.LayoutParams(-1, -1));
            VIEW = new WeakReference<Nv145PlView>(v);
            return v;
        } catch (Throwable t) { Log.w(TAG, "attach", t); return null; }
    }

    static void hideAll() {
        dragging = false;
        following = false;
        followingSinceMs = 0L;
        Nv189BVid.restore();
        Nv145PlView v = VIEW.get();
        if (v != null) { v.setActive(false); v.setVisibility(View.GONE); }
        try { Nv158Pl.step(null, false); } catch (Throwable ignored) {}
        Nv145PlCover.frame(0, true, false, false);
    }

    static void pauseView() {
        Nv145PlView v = VIEW.get();
        if (v != null) v.setActive(false);
    }


    public static void onSheetCollapseStarted(BottomSheetState state) {
        try {
            BottomSheetState p = PLAYER.get();
            boolean isPlayer = state != null && p != null && state.animatable != null
                    && state.animatable == p.animatable;
            float progress = isPlayer ? Nv168Back.latest(state).getProgress() : 0f;
            if (!Nv171BackPure.followOnCollapse(isPlayer, progress)) return;


            if (!Nv176PlayerPure.cacheFresh(SystemClock.uptimeMillis(), pxPerDpAtMs, pxPerDpCache)) {
                Activity a = mainActivity();
                if (a != null) refreshPxPerDp(a);
            }
            Nv145PlView v = VIEW.get();
            if (v != null && v.getVisibility() == View.VISIBLE) v.startFollow();
            kickAfter(60);
        } catch (Throwable t) { Log.w(TAG, "collapseStart", t); }
    }


    static void collapse() {


        try { BottomSheetState s = Nv168Back.latest(PLAYER.get()); if (s != null) Nv169Back.collapseVerified(s); } catch (Throwable t) { Log.w(TAG, "collapse", t); }
        kick();
    }


    static volatile boolean dragging;

    static void setDragging(boolean d) {
        if (dragging == d) return;
        dragging = d;
        if (!d) kick();
    }

    static boolean dragSheet(float deltaPx) {
        try {
            BottomSheetState s = Nv168Back.latest(PLAYER.get());
            if (s == null) return false;
            s.dispatchRawDelta(deltaPx);
            return true;
        } catch (Throwable t) { return false; }
    }


    static volatile boolean following;

    static volatile long followingSinceMs;

    static void setFollowing(boolean f) {
        if (following == f) return;
        following = f;
        followingSinceMs = f ? SystemClock.uptimeMillis() : 0L;
        if (!f) kick();
    }


    static volatile float pxPerDpCache;
    static volatile long pxPerDpAtMs;

    public static float pxPerDp() {
        long now = SystemClock.uptimeMillis();
        float v = pxPerDpCache;
        if (Nv176PlayerPure.cacheFresh(now, pxPerDpAtMs, v)) return v;
        Activity a = mainActivity();
        if (a != null) refreshPxPerDp(a);
        return pxPerDpCache;
    }

    static void refreshPxPerDp(Activity a) {
        try {

            float v = Nv176PlayerPure.pxPerDp(
                    a.getResources().getDisplayMetrics().density, Nv157Set.density());
            if (v > 0f) { pxPerDpCache = v; pxPerDpAtMs = SystemClock.uptimeMillis(); }
        } catch (Throwable ignored) {}
    }


    static float sheetOffsetPx(float heightPx) {
        try {
            BottomSheetState s = Nv168Back.latest(PLAYER.get());
            if (s == null) return 0f;
            float progress = s.getProgress();
            float travelDp = 0f;
            Object u = s.animatable != null ? s.animatable.upperBound : null;
            if (u instanceof androidx.compose.ui.unit.Dp) {
                travelDp = ((androidx.compose.ui.unit.Dp) u).value - s.collapsedBound;
            }
            return Nv168BackPure.sheetOffsetPx(progress, travelDp, pxPerDp(), heightPx);
        } catch (Throwable t) { return 0f; }
    }

    static float playerProgress() {
        try {
            BottomSheetState s = Nv168Back.latest(PLAYER.get());
            return s == null ? 0f : s.getProgress();
        } catch (Throwable t) { return 0f; }
    }


    static void expandPlayer() {
        try { BottomSheetState s = Nv168Back.latest(PLAYER.get()); if (s != null) Nv169Back.expandVerified(s); } catch (Throwable t) { Log.w(TAG, "expand", t); }
        kick();
    }


    static void openQueue() {
        try { BottomSheetState s = Nv168Back.latest(QUEUE.get()); if (s != null) s.expandSoft(); } catch (Throwable t) { Log.w(TAG, "queue", t); }
        kick();
    }
}
