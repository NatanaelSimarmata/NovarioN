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

/**
 * NovarioN 1.08 vc45 tasks 7 / 8 / 10 (worker pl) — now-playing redesign controller.
 *
 * Settings (Pengaturan › Pemutar › Sampul & video, rows added on top of the original rows by addSampul):
 *   Tampilan sampul: Default / Piringan hitam          (pl145_style, SharedPreferences)
 *   Sampul bernapas (gaya iOS) on/off                  (pl145_breath, default on; Default style only)
 *   Tengah piringan: Sampul album / Foto / Video        (pl145_center + files/nv145/center.jpg|mp4; all songs)
 *   Pemutar mendatar (landscape layout) on/off         (pl145_land, default on)
 * 1.23 vc23 (set, C21): the original rows Sampul animasi / Sampul animasi dari Spotify (locked OFF) and Mode video /
 * Putar video otomatis dari hasil Video (locked ON) are deleted (Nv152Set) -> no moving cover anywhere. No row is duplicated.
 *
 * Overlay: one FrameLayout (Nv145PlView) inside the Activity content, above the Compose player. It is visible only while the
 * player sheet is fully expanded and (Piringan hitam or landscape); the original player stays underneath, untouched.
 * Sheets come from the hook at the start of QueueKt.Queue-TBEEUPw(queueSheet, playerSheet, ...) -> sheets().
 */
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

    // ================================================================== prefs
    static SharedPreferences sp() { return NvCtx.prefs(); }
    /** 1.11 vc48 (Nova 2026-12-11 12:12): Piringan hitam is always on for everyone; the "Tampilan sampul" row is removed.
     *  The pill (Audio | Piringan | Video, Nv147Pt) is the only switch. pl145_style is no longer read. */
    static int style() { return Nv145PlPure.STYLE_VINYL; }

    /** 1.11: one-time migration — users who were on "Default" (or never chose) start on the Piringan view. */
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

    /** Effective vinyl-centre choice (missing file -> album cover). */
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

    /** Settings rows re-read this (snapshot read -> the rows recompose after a change). */
    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    static void changed() {
        try { VER.setFloatValue(VER.getFloatValue() + 1f); } catch (Throwable ignored) {}
        kick();
    }

    // ================================================================== settings rows (Sampul & video)
    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";
    static final String ANIM_ROW = "lambda$1536882531";   // "Sampul animasi" title lambda (Nv137Hub.SAMPUL[0], Nv134 comment)
    private static List<Object> rows;
    private static int rowsMode = -1;   // r8-set #4: locked state follows Mode

    /**
     * Hook in Nv137Hub.filterPlayer (coordinator, Sampul & video mode only): our rows on top of the group that holds the
     * original "Sampul animasi" row. Any other group / repeated call -> list unchanged (never twice).
     */
    public static List addSampul(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            // 1.23 vc23 (set, C21): the anchor is any of the original Sampul rows (all 4 are deleted now, see Nv152Set)
            boolean has = false;
            Painter icon = null;
            for (Object o : out) if (o instanceof Material3SettingsItem) {
                Material3SettingsItem it = (Material3SettingsItem) o;
                if (Nv152Set.isDeleted(it)) has = true;
                if (rows != null && rows.contains(o)) return out;
                if (icon == null && it.icon != null) icon = it.icon;
            }
            if (!has) return out;   // anchor row not found -> no rows at all (never risk duplicates)
            if (rows != null && rowsMode != Nv157Mode.mode()) rows = null;   // r8-set #4
            if (rows == null) { rows = buildRows(icon); rowsMode = Nv157Mode.mode(); }
            List kept = Nv152Set.dropDeleted(out);   // Sampul animasi, Spotify, Mode video, Putar video otomatis: gone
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
        // r8-set #4/#14: Efisien = Audio only, so breath/centre/landscape are dimmed + locked note
        final boolean lock = Nv159Set.locked();
        // 1.11: "Tampilan sampul" (Default / Piringan hitam) row removed — Piringan hitam is always on.
        // 323: baris Sampul bernapas dihapus (jalur tampilnya sudah tertutup Kartu/Piringan/Clasic)
        l.add(new Material3SettingsItem(icon, text("pl145_center"), live(new Desc() { public String get() {
            if (Nv159Set.locked()) return Nv158Set.lockedNote() + " · " + Nv159Set.audioNote();   // r8-set
            Context c = NvCtx.ctx();
            int cc = c == null ? 0 : center(c);
            String s = cc == Nv145PlPure.CENTER_PHOTO ? t("pl145_center_photo") : cc == Nv145PlPure.CENTER_VIDEO ? t("pl145_center_video") : t("pl145_center_cover");
            return s + " · " + t("pl145_center_all");
        } }), (ComposableLambdaImpl) null, false, false, !lock, click(new Runnable() { public void run() { if (!Nv159Set.guard()) chooseCenter(NvCtx.activity()); } }), 0));   // r8-set
        // 305 (Nova 13:02): Sampul Kartu foto/video maks 7,3 dtk + crop,
        // semua lagu; beda dari Record centre (tengah Piringan) dan
        // tema galeri (latar) — picker/trim Nv145Trim dipakai ulang.
        l.add(new Material3SettingsItem(icon, text("pl305_kartu"), live(new Desc() { public String get() {
            if (Nv159Set.locked()) return Nv158Set.lockedNote() + " · " + Nv159Set.audioNote();   // r8-set, Kartu terkunci di Efisien
            return Nv305Kartu.desc();
        } }), (ComposableLambdaImpl) null, false, false, !lock, click(new Runnable() { public void run() { if (!Nv159Set.guard()) Nv305Kartu.choose(NvCtx.activity()); } }), 0));
        l.add(new Material3SettingsItem(icon, text("pl145_land"), live(new Desc() { public String get() {
            if (Nv159Set.locked()) return t("pl145_off") + " · " + Nv158Set.lockedNote() + " · " + Nv159Set.audioNote();   // r8-set
            return (landOn() ? t("pl145_on") : t("pl145_off")) + " · " + t("pl145_land_d");
        } }), (ComposableLambdaImpl) null, false, false, !lock, click(new Runnable() { public void run() {
            if (Nv159Set.guard()) return;   // r8-set
            sp().edit().putBoolean("pl145_land", !landOn()).apply(); changed();
        } }), 0));
        return l;
    }

    static void chooseStyle() {
        if (Nv159Set.guard()) return;   // r8-set #14
        Activity a = NvCtx.activity();
        if (a == null) return;
        String[] items = {t("pl145_default"), t("pl145_vinyl")};
        Nv158Set.choice(a, t("pl145_style"), items, null, style(), new DialogInterface.OnClickListener() {   // r7-set #10: themed
            public void onClick(DialogInterface d, int w) {
                sp().edit().putInt("pl145_style", w == 1 ? 1 : 0).apply();
                try { Nv147Pt.styleChosen(w == 1 ? 1 : 0); } catch (Throwable t) { Log.w(TAG, "147 pt", t); }   // 1.10: pill starts on Piringan
                changed();
            }
        });
    }

    /** Vinyl centre: pick (photo/video, trimmed to 7.3 s by Nv145Trim) or back to the album cover. Applies to all songs. */
    static void chooseCenter(final Activity a) {
        if (a == null || Nv159Set.guard()) return;   // r8-set #14
        final boolean custom = center(a) != Nv145PlPure.CENTER_COVER;
        String[] items = custom ? new String[]{t("pl145_pick"), t("pl145_reset")} : new String[]{t("pl145_pick")};
        Nv158Set.choice(a, t("pl145_center"), items, null, -1, new DialogInterface.OnClickListener() {   // r7-set #10: themed (was plain white)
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

    /** Move the picked file to center.jpg / center.mp4 (the other one is deleted) and switch the choice. */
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

    // ================================================================== hook: Queue-TBEEUPw(queueSheet, playerSheet, ...)
    static volatile WeakReference<BottomSheetState> PLAYER = new WeakReference<BottomSheetState>(null);
    static volatile WeakReference<BottomSheetState> QUEUE = new WeakReference<BottomSheetState>(null);
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    static volatile float sheetsPr;

    /** smali hook, first line of QueueKt.Queue-TBEEUPw. Cheap, never throws. */
    public static void sheets(Object queue, Object player) {
        try {
            if (queue instanceof BottomSheetState && QUEUE.get() != queue) QUEUE = new WeakReference<BottomSheetState>((BottomSheetState) queue);
            if (player instanceof BottomSheetState && PLAYER.get() != player) PLAYER = new WeakReference<BottomSheetState>((BottomSheetState) player);
            // 193: pre-attach the overlay GONE on the first sheets() so opening
            // the player never waits for attach+first draw (flash of old player),
            // and step synchronously when progress crosses 0.5 while expanding.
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
            Nv149Pfx.tick();   // 1.12 vc49 (pfx): covers for imported songs without thumbnail (max every 90 s)
        } catch (Throwable ignored) {}
    }

    /** 1.08: "Default" = moving cover -> the original "Sampul animasi" switch is turned on once (user may turn it off later). */
    static boolean onceDone;
    static void once() {
        if (onceDone) return;
        onceDone = true;
        try {
            if (sp().getBoolean("pl145_anim_once", false)) return;
            sp().edit().putBoolean("pl145_anim_once", true).apply();
            // 1.23 vc23 (set, C21): no moving covers any more — "animatedArtwork" is locked OFF (Nv152Set.lock), never turned on here
            Log.i(TAG, "pl145 once (animated artwork stays off)");
        } catch (Throwable t) { Log.w(TAG, "once", t); }
    }

    // ================================================================== controller loop
    static volatile boolean looping;
    static WeakReference<Nv145PlView> VIEW = new WeakReference<Nv145PlView>(null);

    static Nv145PlView view() { return VIEW.get(); }

    /** 261/282: Back closes the wide-lyrics mode first — wide exists
     *  only in Clasic now (Kartu/Piringan restored to the pre-261
     *  in-layer panel, where Back collapses as before and the panel
     *  state is left alone). Called from Nv201Back (button) and
     *  Nv168Back (predictive gesture); collapse itself untouched.
     *  True = consumed here. */
    static boolean closeWideLyrics() {
        try {
            Nv145PlView v = VIEW.get();
            if (v == null || !v.face.lyricsOpen
                    || v.layout != Nv145PlPure.LAYOUT_GAMBAR) return false;   // 282 lebar hanya Clasic
            // 279: lirik lebar terbuka tapi overlay tidak terlihat (menu/
            // antrean menutupi, alpha 0) tidak boleh menelan Back secara
            // tak terlihat — bersihkan flag, Back lanjut ke collapse.
            if (!Nv279BackPure.wideConsumes(true, false,
                    v.getVisibility() == android.view.View.VISIBLE, v.getAlpha())) {
                v.face.lyricsOpen = false;
                v.face.wideFrac = 0f; v.face.wideTgt = 0f; v.face.manualAt = 0; v.face.wideUserDown = false;   // 294
                return false;
            }
            v.face.lyricsOpen = false;
            v.face.wideFrac = 0f; v.face.wideTgt = 0f; v.face.manualAt = 0; v.face.wideUserDown = false;   // 294
            v.face.invalidate();
            kick();
            return true;
        } catch (Throwable t) { return false; }
    }

    /** 202: Clasic overlay is the visible player (edge waves stay off there). */
    public static boolean clasicShown() {
        try {
            Nv145PlView v = VIEW.get();
            return v != null && (v.layout == Nv145PlPure.LAYOUT_GAMBAR
                    || v.layout == Nv145PlPure.LAYOUT_KARTU) && v.active   // 203
                    && v.getVisibility() == android.view.View.VISIBLE && v.getAlpha() > 0.5f;
        } catch (Throwable t) { return false; }
    }

    // 193: own MainActivity ref. NvCtx.act is overwritten by translucent
    // sub-activities (Nv113Share init(this) bug) and only restored on
    // MainActivity onCreate/onStart, so activity() stayed null after Share
    // (return is onResume only) and the overlay/Cast loops died. The overlay
    // must not depend on activity() alone.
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

    /** Orientation from resources (Main ref, else any activity, else app ctx); UNDEFINED if unknown. */
    public static int orientation193() {
        try {
            Activity a = mainActivity();
            if (a == null) a = NvCtx.activity();
            Context c = a != null ? a : NvCtx.ctx();
            if (c != null) return c.getResources().getConfiguration().orientation;
        } catch (Throwable ignored) {}
        return Configuration.ORIENTATION_UNDEFINED;
    }

    /**
     * 193 structural gate (PUBLIC, smali-called): pure orientation, no prefs /
     * no other state per frame. True in portrait (and when orientation is
     * unknown, so the old player/pill stays suppressed); false in landscape,
     * where the original player is untouched.
     */
    public static boolean portraitOldHidden() {
        return orientation193() != Configuration.ORIENTATION_LANDSCAPE;
    }

    /** Value hook: old-player background/header colour -> transparent in portrait. */
    public static long oldBg193(long c) { return portraitOldHidden() ? 0L : c; }

    /** Value hook: VideoModeBackdrop alpha target -> 0 in portrait (blur never shows through). */
    public static float oldAlpha193(float a) { return portraitOldHidden() ? 0f : a; }

    /** 195: original showing-based fade (forcing 1 showed a frozen last
     *  frame before the video was actually showing). Backdrop stays 0. */
    public static float picAlpha193(float a) { return a; }

    /** 195 value hook: Compose clipToBounds on the video surface box ->
     *  no clip in portrait (it sliced the scaled video at ~38% of the
     *  screen, Nova foto 12:56). Landscape keeps the original clip. */
    public static Modifier clip195(Modifier m) {
        return portraitOldHidden() ? m : ClipKt.clipToBounds(m);
    }

    /** 195 value hook: rounded clip on the thumbnail box -> no clip in portrait. */
    public static Modifier clip195(Modifier m, Shape s) {
        return portraitOldHidden() ? m : ClipKt.clip(m, s);
    }

    /**
     * 193 explicit return arm: 15 s guard from the RETURN (not launch), stuck
     * menu cleared, overlay + Cast loops kicked. Called from
     * MainActivity.onResume (patch193) and Nv113Share.onDestroy.
     */
    public static void resume() {
        wasAway = false;
        returnGuardUntilMs = SystemClock.uptimeMillis() + 15000L;
        shareArmedAtMs = 0;
        try { Nv151Ly.forceHideMenu(); } catch (Throwable ignored) {}
        try { Nv149CastUi.kick(); } catch (Throwable ignored) {}
        kick();
    }

    /** MainActivity.onResume entry: capture the own ref, then arm. */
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

    /** r33 task 12: delayed kick — a Back collapse must not pay a full controller
     *  step (Now.read/bind/pollFx) on the same frame the spring starts. */
    static void kickAfter(long ms) {
        MAIN.removeCallbacks(LOOP);
        looping = true;
        MAIN.postDelayed(LOOP, ms);
    }

    /**
     * 259 (Nova tes 1.35: ⋮ panel lirik ditekan berulang tidak reaksi,
     * setelah Back baru respon): the lyrics sheet renders UNDER this
     * overlay, and hiding the overlay was left to the next controller
     * step — which the 15 s return guard (shareGuard in stepInner)
     * vetoes outright, so the sheet sat invisible under the overlay
     * while isVisible stayed true and every repeat ⋮ tap hit the 258
     * guard. An explicit ⋮ tap proves the overlay is up and the user
     * wants the sheet, so drop the overlay synchronously (same state
     * stepInner's menu branch sets) and clear the return guard so the
     * next step cannot re-cover the sheet. The step loop still owns
     * bringing the overlay back when the menu closes.
     */
    static void hideForMenu() {
        returnGuardUntilMs = 0;
        // 279: overlay turun untuk menu — follow loop tidak lagi pemilik
        // Back; following yang tertinggal menelan Back menu/collapse.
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

    // r33 task 13: Bagi ke teman return guard. Armed when the share activity is
    // launched from the player; while armed (Nv189BPure.shareGuard) a stuck
    // menuVisible gate cannot keep the Vinyl overlay hidden on return (the
    // Piringan tab showed the full original cover), and the loop never dies.
    static volatile long shareArmedAtMs;

    public static void shareLaunched() { shareArmedAtMs = SystemClock.uptimeMillis(); }

    // 1.15: return guard. The old r33 guard expired 30 s after LAUNCH (picker +
    // send can take far longer, WhatsApp/AI paths much longer), was one-shot,
    // and bypassed only the menu gate — so on return one stuck gate kept the
    // overlay hidden and the original Audio player showed in full (F13).
    // Now: any time another activity was in front (share, chat, react, ...),
    // the first step back in MainActivity arms a 15 s window counted from the
    // RETURN; inside it a stuck menu flag is cleared, the menu gate is
    // bypassed, and the overlay is forced opaque while the sheet is expanded.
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

    /** One controller step; returns the delay to the next step (-1 = stop until the next hook call). */
    static long step() {
        if (inStep) return 60;
        inStep = true;
        try { return stepInner(); } finally { inStep = false; }
    }

    static long stepInner() {
        // 193: own Main ref first; NvCtx.activity() may be null / a translucent
        // sub-activity after Share and must not hide the overlay by itself.
        Activity a = mainActivity();
        BottomSheetState ps = PLAYER.get();
        if (a == null || ps == null) {
            // Away/unknown: hide only on real evidence (window not visible or
            // sheet collapsed), never merely because activity() is null.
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
            // keep the loop alive while away (max 30 min) so the return is seen
            return ps == null && !armed && nowMs - awaySinceMs > 1800000L ? -1 : 400;
        }
        if (wasAway) {
            wasAway = false;
            returnGuardUntilMs = SystemClock.uptimeMillis() + 15000L;
            shareArmedAtMs = 0;
            try { Nv151Ly.forceHideMenu(); } catch (Throwable ignored) {}
        }
        try { Nv189BTurbo.apply(a); } catch (Throwable ignored) {}   // r33 task 14
        View decor = a.getWindow() != null ? a.getWindow().getDecorView() : null;
        boolean shown = decor != null && decor.getWindowVisibility() == View.VISIBLE;
        if (!shown) { pauseView(); return 1000; }
        boolean alive = Nv143LbSheets.alive(ps.coroutineScope);
        float pr = alive ? ps.getProgress() : 0f;
        BottomSheetState qs = QUEUE.get();
        float qp = 0f;
        try { if (qs != null && Nv143LbSheets.alive(qs.coroutineScope)) qp = qs.getProgress(); } catch (Throwable ignored) {}
        // 199 (port 192): no bind/invalidate while riding the Back spring.
        if (Nv189BPure.followStepSkip(following, dragging, pr)) return 50;
        boolean land = a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        // r22 task 8: pill is Piringan | Video (Audio tab removed); Efisien locks to Piringan
        // (lightweight overlay redraw), Video surface forced off by Nv159Set.tick in refresh.
        boolean vm = false;
        int st;
        try { Nv147Pt.refresh(); vm = Nv147Pt.videoMode(); st = Nv147PtPure.effStyle(style(), Nv147Pt.view(), vm); }
        catch (Throwable t) { st = Nv147PtPure.effStyle(style(), Nv147PtPure.VIEW_VINYL, vm); }
        boolean lo = Nv159SetPure.landscapeOn(Nv157Mode.mode(), landOn());   // no landscape overlay in Efisien (RAM)
        refreshPxPerDp(a);   // r22 task 6: cache the collapse factor here, not per follow frame
        Nv145PlView.Now now = Nv145PlView.Now.read(a);
        int layout = Nv147PtPure.layoutView(st, land, lo, Nv147Pt.view());   // 197: Gambar portrait
        // r33 task 4: Video layout alpha from the sheet band directly (effStyle is
        // DEFAULT in video mode, so overlayAlpha would always return 0).
        float alpha = layout == Nv145PlPure.LAYOUT_NONE ? 0f
                : Nv145PlPure.overlayAlpha(st, land, lo, alive, pr, qp, now.has);   // 196
        // r16-167: while the finger drags the Vinyl overlay down, the sheet is driven with it
        // (progress drops below 0.9) — keep the overlay opaque or it vanishes mid-swipe.
        // r17-168: same while the overlay follows the sheet spring after release.
        if (Nv168BackPure.forceOpaque(dragging, following, pr)
                && layout != Nv145PlPure.LAYOUT_NONE && alive && now.has) alpha = 1f;
        // 1.22 task 5: the app's Compose menu sheet (lyrics ⋮ / any menu) renders UNDER this overlay -> hide while it is shown
        // r33 task 13: except right after Bagi ke teman — that menu was dismissed to
        // launch the share activity, so a stuck isVisible must not hide Vinyl on return.
        boolean menuVis = false;   // r10-lyr
        boolean shareGuard = SystemClock.uptimeMillis() < returnGuardUntilMs
                && layout != Nv145PlPure.LAYOUT_NONE;
        // 1.15: expanded sheet = overlay fully opaque (a progress stuck in the
        // 0.90..1.00 band must not leave the old player showing through), and
        // inside the return window force opaque from pr>0.5 while it springs back.
        // 193: opaque from pr>0.5 on EVERY expand (not only return guard), with
        // follow-offset below, so the sheet never expands over the old player
        // before the overlay attaches/fades in (flash on open).
        boolean expanding = pr > 0.5f && (pr >= lastProgress - 0.001f || dragging || following || shareGuard);
        if (layout != Nv145PlPure.LAYOUT_NONE && alive && now.has && qp <= 0.02f
                && (pr >= 0.99f || expanding)) alpha = 1f;
        try { menuVis = Nv151Ly.menuVisible() && !shareGuard; if (alpha > 0f && menuVis) alpha = 0f; } catch (Throwable ignored) {}
        Nv145PlView v = VIEW.get();
        if (alpha > 0f && layout != Nv145PlPure.LAYOUT_NONE) {
            // r33 task 13: also re-attach when the view lost its window (activity
            // recreate behind the share activity left it VISIBLE but detached).
            if (v == null || v.getContext() != a || v.getParent() == null || !v.isAttachedToWindow()) v = attach(a);
            if (v != null && !dragging && !following) {
                // 193: while expanding (0.5<pr<0.99) the opaque overlay rides
                // the sheet offset; at full expansion it sits at 0. Collapse
                // drag/spring keeps its own follow loop (dragging/following).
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
                // 199 (port 192): pre-warm hardware layer while settled-expanded
                // so Back collapse only translates it (first layer render used
                // to happen on the collapse frame = perceived delay).
                // 305: video Kartu juga TextureView — sama seperti video
                // tengah, jangan dibekukan hardware layer saat menetap.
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
                // 1.15: guard runs its full window from return, not one-shot
            }
            Nv189BVid.restore();   // 196: no Video surface scaling; undo any stale transform
        } else {
            Nv189BVid.restore();   // r33 task 4: never leave the surface scaled
            // r10-lyr: while the lyrics sheet is open over Vinyl the overlay stays hidden, but
            // keep binding so pollFx runs: the translation tap latched in the sheet starts its
            // request (and loading episode) on the tap, not only after the sheet closes (r9 Nt).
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
                    v.setLayerType(View.LAYER_TYPE_NONE, null);   // 199: free layer at mini
            }
        }
        // r7-pl #11: quality+network badge on the Audio/Video views (vinyl/landscape draw it inside the overlay)
        try { Nv158Pl.step(a, layout == Nv145PlPure.LAYOUT_NONE && alive && pr > 0.9f && qp < 0.02f && now.has && !Nv151Ly.menuVisible()); } catch (Throwable ignored) {}
        // Default style: the original cover breathes (only while the expanded original player is visible)
        boolean coverOn = st == Nv145PlPure.STYLE_DEFAULT && alpha == 0f && pr > 0.5f && qp < 0.5f && now.has;
        boolean br = Nv159SetPure.breath(Nv157Mode.mode(), breath());   // r8-set #4: no breathing animation in Efisien
        Nv145PlCover.frame(SystemClock.uptimeMillis(), now.playing, coverOn, br);
        lastProgress = pr;
        if (coverOn && Nv145PlCover.animating(now.playing, br)) return 33;
        boolean turbo = Nv157Mode.turbo();   // r33 task 14
        if (alpha > 0f) return Nv189BPure.loopDelay(turbo, true, 120);
        if (pr > 0.05f) return Nv159SetPure.loopDelay(Nv157Mode.mode(), 60);     // sheet moving / open: react quickly (r8-set: 250 in Efisien)
        return Nv189BPure.loopDelay(turbo, false, 400);   // collapsed (mini player): idle polling
    }

    static Nv145PlView attach(Activity a) {
        try {
            Nv145PlView old = VIEW.get();
            if (old != null && old.getParent() instanceof ViewGroup) { old.setActive(false); ((ViewGroup) old.getParent()).removeView(old); }
            // 279: view lama dibuang — followFrame-nya (postOnAnimation)
            // tidak akan pernah jalan lagi, jadi following wajib mati di
            // sini atau Back tertelan selamanya (ours() tanpa kedaluwarsa).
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
        followingSinceMs = 0L;   // 279
        Nv189BVid.restore();   // r33 task 4
        Nv145PlView v = VIEW.get();
        if (v != null) { v.setActive(false); v.setVisibility(View.GONE); }
        try { Nv158Pl.step(null, false); } catch (Throwable ignored) {}   // r7-pl #11
        Nv145PlCover.frame(0, true, false, false);
    }

    static void pauseView() {
        Nv145PlView v = VIEW.get();
        if (v != null) v.setActive(false);
    }

    /**
     * r20-171: a collapse of the PLAYER sheet is starting (Back, ⌄, drag
     * release — all funnel through Nv169Back.collapseVerified). Start the
     * per-frame overlay follow loop and kick the controller NOW, so the
     * Vinyl overlay moves down with the sheet from the next vsync instead
     * of sitting static/opaque until the next 120 ms controller step and
     * then vanishing over a sheet already most of the way to mini (the
     * r19 "Back works but with delay" report; NOTES-171-back.md). Queue
     * collapses and collapses issued at mini are ignored. PUBLIC: called
     * from Nv169Back (same package; public keeps it cross-package safe).
     */
    public static void onSheetCollapseStarted(BottomSheetState state) {
        try {
            BottomSheetState p = PLAYER.get();
            boolean isPlayer = state != null && p != null && state.animatable != null
                    && state.animatable == p.animatable;
            float progress = isPlayer ? Nv168Back.latest(state).getProgress() : 0f;
            if (!Nv171BackPure.followOnCollapse(isPlayer, progress)) return;
            // r33 task 12: no prefs/density read and no full controller step on the
            // frame the Back spring starts — both delayed the first collapse frame.
            // The px-per-dp cache (refreshed by the 120 ms step) is fresh enough;
            // following=true (startFollow) is what the next step needs to see.
            if (!Nv176PlayerPure.cacheFresh(SystemClock.uptimeMillis(), pxPerDpAtMs, pxPerDpCache)) {
                Activity a = mainActivity();
                if (a != null) refreshPxPerDp(a);
            }
            Nv145PlView v = VIEW.get();
            if (v != null && v.getVisibility() == View.VISIBLE) v.startFollow();
            kickAfter(60);   // controller step after the spring is moving, not on its first frame
        } catch (Throwable t) { Log.w(TAG, "collapseStart", t); }
    }

    /** From the overlay: collapse the player sheet (drag down / ⌄). */
    static void collapse() {
        // r18-169: verified collapse — a bounds-recreate animateTo can cancel the first
        // collapseSoft before the sheet moves (Vinyl swipe broken at 100%+; NOTES-169).
        // r19-170: resolve the LATEST state instance first (bounds recreate swaps it;
        // a stale instance carries stale collapsedBound/onDelta density).
        try { BottomSheetState s = Nv168Back.latest(PLAYER.get()); if (s != null) Nv169Back.collapseVerified(s); } catch (Throwable t) { Log.w(TAG, "collapse", t); }
        kick();
    }

    // r16-167 Vinyl swipe-down: the overlay used to translate alone over the still-expanded
    // original player (seam/tearing, two players visible). Now the sheet itself is driven
    // with the finger via dispatchRawDelta (px; value -= delta.toDp in the sheet onDelta),
    // so what is revealed above is the home screen, like a normal sheet drag.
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

    // r17-168 Vinyl swipe-down: the overlay must never lead the sheet. dispatchRawDelta is
    // async (launch { snapTo(value - delta.toDp) }), so translating the overlay by finger dy
    // synchronously revealed a strip of the still-expanded original player (seam, r16 F).
    // Instead the overlay follows the sheet's actual offset each frame (Nv145PlView follow
    // loop): overlay top == sheet top by construction, what is revealed above is Home.
    static volatile boolean following;
    /** 279: kapan following mulai; Back hanya menelan selama segar. */
    static volatile long followingSinceMs;

    static void setFollowing(boolean f) {
        if (following == f) return;
        following = f;
        followingSinceMs = f ? SystemClock.uptimeMillis() : 0L;
        if (!f) kick();
    }

    // r22 task 6 (Back delay regressed in r21): Nv157Set.density() now also reads the r21
    // Kepadatan preference, and sheetOffsetPx runs EVERY follow frame during a collapse —
    // sizePct/migrate164/legacy85/densityMode were 4-5 synchronized SharedPreferences reads
    // per frame on the main thread, on top of Nv120.dp/box/th doing the same in every
    // own-code surface recomposing under the sheet. The factor only changes in Settings,
    // so it is cached (refreshed by the 120 ms controller step / collapse start, TTL 1 s)
    // and the follow loop reads no preferences at all. PUBLIC for Nv169Back.snapDown.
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
            // compose density = system density x display-size/density factor (Nv157Set.density)
            float v = Nv176PlayerPure.pxPerDp(
                    a.getResources().getDisplayMetrics().density, Nv157Set.density());
            if (v > 0f) { pxPerDpCache = v; pxPerDpAtMs = SystemClock.uptimeMillis(); }
        } catch (Throwable ignored) {}
    }

    /** Sheet top offset in px from fully expanded, for the overlay follow loop. */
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

    /** From the overlay: drag released below the collapse threshold — sheet springs back. */
    static void expandPlayer() {
        try { BottomSheetState s = Nv168Back.latest(PLAYER.get()); if (s != null) Nv169Back.expandVerified(s); } catch (Throwable t) { Log.w(TAG, "expand", t); }
        kick();
    }

    /** From the overlay: open the original Antrean sheet. */
    static void openQueue() {
        try { BottomSheetState s = Nv168Back.latest(QUEUE.get()); if (s != null) s.expandSoft(); } catch (Throwable t) { Log.w(TAG, "queue", t); }
        kick();
    }
}
