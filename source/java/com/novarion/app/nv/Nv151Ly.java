package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.State;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.MainActivity;
import com.metrolist.music.db.entities.LyricsEntity;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.MusicService;
import com.metrolist.music.ui.component.BottomSheetPageState;
import com.metrolist.music.ui.component.Material3MenuItemData;
import com.metrolist.music.ui.component.MenuKt;
import com.metrolist.music.ui.component.MenuState;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.22 (vc22) tasks 5 / 6 / 7 (Nova 2026-12-11 19:52–19:59).
 *
 * Task 5: the vinyl lyrics panel gets a ⋮ that opens the app's ORIGINAL lyrics sheet (LyricsMenu: Ubah, Muat ulang, Cari,
 *   Salin; Terjemahan lirik AI, Ikuti posisi agen, Tampilkan indikator interval, Sumber lirik, Waktu lirik, Romanisasi).
 *   It is not re-implemented: openSheet() builds the same composable the normal lyrics screen's ⋮ builds
 *   (PlayerKt lambda 84 inside a ComposableLambdaImpl with the same key) and hands it to the app's MenuState.show(), so
 *   every row, dialog and setting is the original one. MenuState / BottomSheetPageState are captured from
 *   PlayerKt.BottomSheetPlayer (patch151_ly hooks menuState()/pageState()).
 * Task 6/7: one shared setting "Animasi lirik cepat" (pref ly151_qanim, default Pudar; separate from ly147_anim of the
 *   DI card / floating panel) — a row appended to the settings group of that same sheet (group(), replaces the
 *   Material3MenuGroup call of LyricsMenu's settings group), so it exists exactly once and is reachable from both the
 *   normal lyrics screen and the vinyl panel. 7 choices: Pudar, Pop, Geser, Karaoke, Ketik, Besar, Kotak.
 */
public final class Nv151Ly {
    static final String TAG = "Nv151Ly";
    private Nv151Ly() {}

    static {
        p("ly151_qanim", "Quick lyrics animation", "Animasi lirik cepat", "Animation des paroles rapides", "Gyors dalszöveg animációja", "クイック歌詞のアニメーション", "快速歌詞動畫");
        p("ly151_more", "Lyrics options", "Opsi lirik", "Options des paroles", "Dalszöveg beállításai", "歌詞のオプション", "歌詞選項");
        p("ly151_noopen", "Lyrics menu is not available right now", "Menu lirik belum tersedia saat ini", "Le menu des paroles n'est pas disponible", "A dalszöveg menü most nem érhető el", "歌詞メニューは現在利用できません", "歌詞選單目前無法使用");
    }

    static void p(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }
    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== captures (patch151_ly, PlayerKt.BottomSheetPlayer)
    static WeakReference<MenuState> MS = new WeakReference<MenuState>(null);
    static WeakReference<BottomSheetPageState> PG = new WeakReference<BottomSheetPageState>(null);

    /** Hook: right after `check-cast v36, MenuState` (LocalMenuState) in PlayerKt.BottomSheetPlayer. */
    public static void menuState(Object o) {
        try { if (o instanceof MenuState && MS.get() != o) MS = new WeakReference<MenuState>((MenuState) o); } catch (Throwable ignored) {}
    }

    /** Hook: right after `check-cast v39, BottomSheetPageState` (LocalBottomSheetPageState) in PlayerKt.BottomSheetPlayer. */
    public static void pageState(Object o) {
        try { if (o instanceof BottomSheetPageState && PG.get() != o) PG = new WeakReference<BottomSheetPageState>((BottomSheetPageState) o); } catch (Throwable ignored) {}
    }

    /** True while the app's Compose menu sheet is shown (the vinyl overlay hides meanwhile; the sheet is under it). */
    static boolean menuVisible() {
        try {
            MenuState ms = MS.get();
            if (ms == null) return false;
            Object v = ms.isVisible$delegate.getValue();
            return v instanceof Boolean && (Boolean) v;
        } catch (Throwable t) { return false; }
    }

    /** 1.15: clear a stuck menu-visible flag on return from another activity
     *  (share/chat); the menu was dismissed to launch it, so a stuck true must
     *  not keep the Piringan/Video overlay hidden and expose the old player. */
    static void forceHideMenu() {
        try {
            MenuState ms = MS.get();
            if (ms != null) ms.isVisible$delegate.setValue(Boolean.FALSE);
        } catch (Throwable ignored) {}
    }

    static Object lyricsEntity() {
        try {
            Activity a = NvCtx.activity();
            if (a instanceof MainActivity && ((MainActivity) a).playerConnection != null)
                return ((MainActivity) a).playerConnection.currentLyrics.getValue();
        } catch (Throwable ignored) {}
        return null;
    }

    static Song song() {
        try {
            MusicService s = Nv119Menu.service();
            Object o = s == null ? null : s.currentSong.getValue();
            return o instanceof Song ? (Song) o : null;
        } catch (Throwable t) { return null; }
    }

    /** 250-F: per-song "Romanisasi lirik lagu saat ini" toggle of the playing song. */
    static boolean romanizeOn() {
        try { Song s = song(); return s != null && s.song != null && s.song.romanizeLyrics; }
        catch (Throwable t) { return false; }
    }

    /** Lyrics offset (ms) of the playing song ("Waktu lirik"); lyrics are shown at position + offset like the app does. */
    static int offsetMs() {
        try { Song s = song(); return s != null && s.song != null ? s.song.lyricsOffset : 0; } catch (Throwable t) { return 0; }
    }

    // 258 (Nova 1.34 video: ⋮ lirik macet, menu terbuka lambat/berulang):
    // a laggy frame queue delivers every repeat tap back-to-back, and each
    // one used to call ms.show() again — rebuilding the whole LyricsMenu
    // composition and restarting its sheet animation per queued tap, which
    // kept the main thread saturated and starved Back behind it. The
    // reflective constructor is cached too (Class.forName + constructor
    // scan per tap was pure main-thread cost on the tap path).
    // 259 (Nova tes 1.35: ⋮ ditekan berulang tidak reaksi, setelah Back
    // lalu tekan lagi baru respon): the 258 guard `if (menuVisible())
    // return` was a dead end. The sheet renders UNDER the Kartu/Piringan
    // overlay; hiding that overlay was left to the controller step,
    // which the 15 s return guard vetoes (Nv145Pl.stepInner shareGuard),
    // so isVisible stayed true with the sheet invisible underneath and
    // every repeat tap was swallowed — only Back (forceHideMenu) reset
    // it. Proof a repeat tap means "stuck", not "already open": if the
    // sheet were really showing, the overlay would be GONE and the tap
    // could not reach the panel ⋮ at all. So: every ⋮ tap reveals the
    // sheet synchronously (Nv145Pl.hideForMenu); a tap queued within
    // 500 ms of the show only re-reveals (no rebuild, 258 kept); a later
    // tap while still flagged visible re-shows fresh instead of dying.
    static long lastOpenMs;
    static java.lang.reflect.Constructor<?> sheetCtor;

    /** 259: drop the overlay over the sheet now, then let the step loop own its return. */
    static void revealSheet() {
        try { Nv145Pl.hideForMenu(); } catch (Throwable ignored) {}
        try { Nv145Pl.kick(); } catch (Throwable ignored) {}
    }

    /** Task 5: opens the original lyrics sheet (the same one as the normal lyrics screen's ⋮). */
    static boolean openSheet() {
        try {
            long nowMs = android.os.SystemClock.uptimeMillis();
            if (menuVisible() && nowMs - lastOpenMs < 500L) {
                revealSheet();   // 259: queued tap — no rebuild, but never a dead ⋮
                return true;
            }
            final MenuState ms = MS.get();
            MusicService s = Nv119Menu.service();
            MediaMetadata md = s == null ? null : (MediaMetadata) s.currentMediaMetadata.getValue();
            if (ms == null || md == null) { forceHideMenu(); fallbackMenu(); return true; }
            State lyr = new State() { public Object getValue() { Object o = lyricsEntity(); return o instanceof LyricsEntity ? o : null; } };
            State sng = new State() { public Object getValue() { return song(); } };
            // 234 Nova 19:44: nama kelas bisa terrebrand; coba kedua nama,
            // konstruktor dicari longgar. Gagal -> menu lirik cadangan,
            // tidak pernah pesan "belum tersedia".
            // 258: resolved once, then cached (see lastOpenMs note above).
            Object body = null;
            if (sheetCtor != null) {
                try { body = sheetCtor.newInstance(lyr, sng, md, ms, PG.get()); }
                catch (Throwable ignored) { sheetCtor = null; }
            }
            if (body == null) {
                Class<?> k = null;
                for (String cn : new String[]{
                        "com.metrolist.music.ui.player.PlayerKt$$ExternalSyntheticLambda84",
                        "com.novarion.music.ui.player.PlayerKt$$ExternalSyntheticLambda84"}) {
                    try { k = Class.forName(cn); break; } catch (Throwable ignored) {}
                }
                if (k == null) { forceHideMenu(); fallbackMenu(); return true; }
                try {
                    java.lang.reflect.Constructor<?> ct = k.getDeclaredConstructor(State.class, State.class, MediaMetadata.class, MenuState.class, BottomSheetPageState.class);
                    body = ct.newInstance(lyr, sng, md, ms, PG.get());
                    sheetCtor = ct;
                } catch (Throwable ignored) {
                    for (java.lang.reflect.Constructor<?> ct : k.getDeclaredConstructors()) {
                        if (ct.getParameterTypes().length != 5) continue;
                        try { ct.setAccessible(true); body = ct.newInstance(lyr, sng, md, ms, PG.get()); sheetCtor = ct; break; }
                        catch (Throwable ignored2) {}
                    }
                }
            }
            if (body == null) { forceHideMenu(); fallbackMenu(); return true; }
            ms.show(new ComposableLambdaImpl(true, -0x485ddf65, body));
            lastOpenMs = nowMs;   // 259: debounce window starts at the real show
            revealSheet();   // 259: sheet is under the overlay — uncover it now
            return true;
        } catch (Throwable t) { Log.w(TAG, "openSheet", t); forceHideMenu(); fallbackMenu(); return true; }
    }

    /** 234: menu lirik cadangan yang berfungsi bila sheet asli gagal. */
    static void fallbackMenu() {
        try {
            final Activity a = NvCtx.activity();
            if (a == null) return;
            final String[] items = new String[]{
                    t("ly151_qanim"), "Chord \uD83C\uDFB9\uD83C\uDFB8"};
            new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(t("ly151_more"))
                    .setItems(items, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            if (which == 0) picker();
                            else Nv160Chord.open(a);
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        } catch (Throwable t) { Log.w(TAG, "fallbackMenu", t); }
    }

    static void toast(String s) {
        try { Context c = NvCtx.ctx(); if (c != null) android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
    }

    // ================================================================== "Animasi lirik cepat" (shared by tasks 6 + 7)
    static final String K_QANIM = "ly151_qanim";
    /** Order per Nova: Pudar, Pop, Geser, Karaoke, Ketik, Besar, Kotak (= the DI animations minus "3 baris"). */
    static final int[] QANIMS = Nv151LyPure.QANIMS;
    static final String[] QANIM_KEYS = {"lv121_a_fade", "lv121_a_pop", "lv121_a_slide", "lv121_a_karaoke", "lv121_a_type", "an122_big", "an122_box"};

    static volatile int quickAnimCache = -1;   // r19-perf: read per Vinyl frame
    static int quickAnim() {
        int v = quickAnimCache;
        if (v >= 0) return v;
        try { SharedPreferences sp = NvCtx.prefs(); v = Nv151LyPure.normQuick(sp.getInt(K_QANIM, Nv149DiPure.A_FADE)); }
        catch (Throwable t) { return Nv149DiPure.A_FADE; }
        quickAnimCache = v;
        return v;
    }

    static void saveQuickAnim(int a) {
        quickAnimCache = Nv151LyPure.normQuick(a);   // r19-perf: keep cache exact
        try { NvCtx.prefs().edit().putInt(K_QANIM, Nv151LyPure.normQuick(a)).apply(); } catch (Throwable ignored) {}
    }

    static String quickName(int a) {
        int i = Nv151LyPure.indexOf(a);
        return t(QANIM_KEYS[i < 0 ? 0 : i]);
    }

    static WeakReference<TextView> VAL = new WeakReference<TextView>(null);

    static void picker() {
        try {
            Activity a = NvCtx.activity();
            if (a == null) return;
            final String[] names = new String[QANIMS.length];
            for (int i = 0; i < names.length; i++) names[i] = t(QANIM_KEYS[i]);
            int sel = Math.max(0, Nv151LyPure.indexOf(quickAnim()));
            new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(t("ly151_qanim"))
                    .setSingleChoiceItems(names, sel, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            saveQuickAnim(QANIMS[which]);
                            TextView v = VAL.get();
                            if (v != null) v.setText(names[which]);
                            try { d.dismiss(); } catch (Throwable ignored) {}
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        } catch (Throwable t) { Log.w(TAG, "picker", t); }
    }

    /** Current choice shown at the right of the row (same place as "Sumber lirik" / "Waktu lirik" show their value). */
    static final class Val implements Function2 {
        final Function1 factory = new Function1() { public Object invoke(Object c) {
            TextView v = new TextView((Context) c);
            v.setText(quickName(quickAnim())); v.setTextSize(14f); v.setTextColor(Nv120List.menuFg(true));
            v.setSingleLine(true);
            VAL = new WeakReference<TextView>(v);
            return v;
        }};
        final Function1 update = new Function1() { public Object invoke(Object v) {
            try { ((TextView) v).setText(quickName(quickAnim())); ((TextView) v).setTextColor(Nv120List.menuFg(true)); VAL = new WeakReference<TextView>((TextView) v); } catch (Throwable ignored) {}
            return Unit.INSTANCE;
        }};
        public Object invoke(Object composer, Object changed) {
            AndroidView_androidKt.AndroidView(factory, androidx.compose.ui.Modifier$Companion.$$INSTANCE, update, (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    }

    static Material3MenuItemData ROW;

    static Material3MenuItemData row() {
        if (ROW == null) {
            Function0 click = new Function0() { public Object invoke() { picker(); return Unit.INSTANCE; } };
            ROW = new Material3MenuItemData(new Nv120List.IcoLbl("note"), new Nv120List.Lbl(t("ly151_qanim"), 16f, false), null, click, null,
                    new ComposableLambdaImpl(true, 0x151a0001, new Val()), 0x14);
        }
        return ROW;
    }

    /**
     * Replaces `MenuKt.Material3MenuGroup(list, I, Composer, I, I)` of LyricsMenu's settings group (LyricsMenuKt lambda 25):
     * the same group + the "Animasi lirik cepat" row at the end. Any failure -> the original group unchanged.
     */
    public static void group(List in, int a, Composer c, int b, int d) {
        List out = in;
        try {
            if (in != null) {
                boolean has = false;
                for (Object o : in) if (o == ROW && ROW != null) has = true;
                if (!has) { ArrayList l = new ArrayList(in); l.add(row()); out = l; }
            }
        } catch (Throwable t) { Log.w(TAG, "group", t); out = in; }
        MenuKt.Material3MenuGroup(out, a, c, b, d);
    }
}
