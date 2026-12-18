package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;
import android.widget.Toast;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.MainActivity;
import com.metrolist.music.quicksettings.MusicRecognizerTileService;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * Truth Final r7 #19 (worker qs): Quick Settings tile "Penelusuran Lagu".
 *
 * The tile service already existed (Metrolist's MusicRecognizerTileService, manifest-declared with
 * BIND_QUICK_SETTINGS_TILE + QS_TILE, @drawable/mic) but tapping it with the mic granted only started
 * the old RecognitionForegroundService (Shazam-only, notification result, app never opened, no
 * never-reject fallbacks). patch158_qs.py repoints its onClick/onStartListening here and renames the
 * label in res; no second tile is added (no duplicate) and no new permission is needed
 * (RECORD_AUDIO + FOREGROUND_SERVICE_MICROPHONE are already in the 19).
 *
 * Tap (any app, anytime) -> MainActivity with the existing RECOGNITION action + auto_start_recognition
 * (handleRecognitionIntent -> route recognition?autoStart=true) -> Nv146Rc Kenali lagu panel starts
 * "Dengar sekitar" immediately; match/fallbacks open NovarioN search results (play/save there), never
 * Google. Without the mic permission the same panel opens and its own permission flow asks.
 * Android 14+ requires startActivityAndCollapse(PendingIntent); older uses the Intent overload.
 * Locked phone: unlockAndRun first. Every path is try/catch — the tile must never crash SystemUI.
 *
 * Pengaturan row "Tampilkan Quick Settings pencarian lagu" (Perangkat, via Nv137Hub.filterPlayer):
 * Android 13+ StatusBarManager.requestAddTileService prompt; older shows manual edit-panel steps.
 */
public final class Nv158Qs {
    private Nv158Qs() {}

    static final String TAG = "Nv158Qs";
    // Renamed to the com.novarion.* form by the coordinator build, like every com.metrolist.* reference.
    static final String ACT_RECOGNITION = "com.metrolist.music.action.RECOGNITION";

    static volatile boolean listening;
    static volatile String lastResult;
    static volatile long lastResultAt;

    static {
        Nv105T.p("qs158_tile", "Song Search", "Penelusuran Lagu", "Recherche de titre", "Dal keresése", "曲を検索", "搜尋歌曲");
        Nv105T.p("qs158_title", "Show song search in Quick Settings", "Tampilkan Quick Settings pencarian lagu",
                "Afficher la recherche de titre dans les réglages rapides", "Dal keresése a gyorsbeállításokban",
                "クイック設定に曲検索を表示", "在快速設定顯示歌曲搜尋");
        Nv105T.p("qs158_desc", "“Penelusuran Lagu” tile: identify a song from any app",
                "Tile “Penelusuran Lagu”: kenali lagu dari aplikasi apa pun",
                "Tuile « Recherche de titre » : identifier un titre depuis n'importe quelle app",
                "„Dal keresése” csempe: dalfelismerés bármely appból",
                "「曲を検索」タイル：どのアプリからでも曲を認識",
                "「搜尋歌曲」磚：從任何應用程式辨識歌曲");
        Nv105T.p("qs158_sub_ready", "Tap to listen", "Ketuk untuk mendengarkan", "Touchez pour écouter",
                "Koppints a hallgatáshoz", "タップして聴く", "點選開始聆聽");
        Nv105T.p("qs158_sub_listening", "Listening…", "Mendengarkan…", "Écoute…", "Hallgatás…", "聴いています…", "聆聽中…");
        Nv105T.p("qs158_sub_mic", "Tap to allow the microphone", "Ketuk untuk izinkan mikrofon",
                "Touchez pour autoriser le micro", "Koppints a mikrofon engedélyezéséhez",
                "タップしてマイクを許可", "點選允許麥克風");
        Nv105T.p("qs158_added", "Tile added to Quick Settings", "Tile ditambahkan ke Quick Settings",
                "Tuile ajoutée aux réglages rapides", "Csempe hozzáadva a gyorsbeállításokhoz",
                "クイック設定にタイルを追加しました", "已將磚加入快速設定");
        Nv105T.p("qs158_already", "The tile is already in Quick Settings", "Tile sudah ada di Quick Settings",
                "La tuile est déjà dans les réglages rapides", "A csempe már a gyorsbeállításokban van",
                "タイルはすでにクイック設定にあります", "磚已在快速設定中");
        Nv105T.p("qs158_manual_t", "Add the tile manually", "Tambahkan tile secara manual",
                "Ajouter la tuile manuellement", "Csempe kézi hozzáadása", "タイルを手動で追加", "手動加入磚");
        Nv105T.p("qs158_manual_m",
                "1. Swipe down twice to open Quick Settings.\n2. Tap the pencil / edit (⋮ › Edit buttons).\n3. Find “Song Search” and drag it into the panel.\n4. Tap Done. The tile then works from any app.",
                "1. Geser layar ke bawah dua kali untuk membuka Quick Settings.\n2. Ketuk pensil / edit (⋮ › Edit tombol).\n3. Cari “Penelusuran Lagu”, lalu seret ke panel.\n4. Ketuk Selesai. Setelah itu tile bisa dipakai dari aplikasi apa pun.",
                "1. Balayez deux fois vers le bas pour ouvrir les réglages rapides.\n2. Touchez le crayon / modifier (⋮ › Modifier les boutons).\n3. Trouvez « Recherche de titre » et glissez-la dans le panneau.\n4. Touchez Terminé. La tuile marche ensuite depuis n'importe quelle app.",
                "1. Húzd le kétszer a képernyőt a gyorsbeállításokhoz.\n2. Koppints a ceruzára / szerkesztésre (⋮ › Gombok szerkesztése).\n3. Keresd meg a „Dal keresése” csempét, és húzd a panelre.\n4. Koppints a Kész gombra. A csempe ezután bármely appból működik.",
                "1. 画面を2回下にスワイプしてクイック設定を開きます。\n2. 鉛筆／編集（⋮ › ボタンを編集）をタップします。\n3. 「曲を検索」を見つけてパネルにドラッグします。\n4. 完了をタップ。以後どのアプリからでも使えます。",
                "1. 向下滑動兩次開啟快速設定。\n2. 點選鉛筆／編輯（⋮ › 編輯按鈕）。\n3. 找到「搜尋歌曲」並拖到面板。\n4. 點選完成。之後可從任何應用程式使用。");
        Nv105T.p("qs158_ok", "Got it", "Mengerti", "Compris", "Értem", "了解", "知道了");
        // r33-D 11f: settings row carries the tile's own name (qs158_tile) + logo; this is its description
        Nv105T.p("qs189_desc", "Add the Quick Settings tile: identify a song from any app",
                "Tambahkan tile ke Quick Settings: kenali lagu dari aplikasi apa pun",
                "Ajouter la tuile aux réglages rapides : identifier un titre depuis n'importe quelle app",
                "Csempe hozzáadása a gyorsbeállításokhoz: dalfelismerés bármely appból",
                "クイック設定にタイルを追加：どのアプリからでも曲を認識",
                "將磚加入快速設定：從任何應用程式辨識歌曲");
    }

    static String t(String k) { return Nv105T.t(k); }

    static ComponentName tileComponent(Context c) {
        return new ComponentName(c, MusicRecognizerTileService.class);
    }

    static boolean micGranted(Context c) {
        try { return c.checkSelfPermission("android.permission.RECORD_AUDIO") == PackageManager.PERMISSION_GRANTED; }
        catch (Throwable e) { return false; }
    }

    static long resultAge() { return lastResultAt == 0 ? -1 : System.currentTimeMillis() - lastResultAt; }

    /**
     * r17-qs visual only: tile logo is now the letter N wearing a headset
     * (@drawable/nv168_qs_n, written by patch168_qs.py; white vector so SystemUI tinting keeps
     * it readable in active and inactive states). Falls back to the old mic drawable if the
     * resource is somehow absent, so the tile never loses its icon.
     */
    static int tileIconId(Context c) {
        try {
            int id = c.getResources().getIdentifier("nv168_qs_n", "drawable", c.getPackageName());
            if (id != 0) return id;
            return c.getResources().getIdentifier("mic", "drawable", c.getPackageName());
        } catch (Throwable e) { return 0; }
    }

    // ------------------------------------------------------------------ tile callbacks (patch158_qs.py)
    /** MusicRecognizerTileService.onStartListening body. Label/subtitle/state in the app language. */
    public static void onStartListening(TileService svc) {
        try {
            Tile tile = svc.getQsTile();
            if (tile == null) return;
            tile.setLabel(t("qs158_tile"));
            tile.setContentDescription(t("qs158_tile"));
            int kind = Nv158QsPure.subtitleKind(listening, resultAge(), micGranted(svc));
            String sub = kind == Nv158QsPure.SUB_LISTENING ? t("qs158_sub_listening")
                    : kind == Nv158QsPure.SUB_RESULT ? Nv158QsPure.clampLabel(lastResult, 40)
                    : kind == Nv158QsPure.SUB_MIC ? t("qs158_sub_mic") : t("qs158_sub_ready");
            if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle(sub);
            tile.setState(Nv158QsPure.tileState(listening, resultAge()));
            try {
                int id = tileIconId(svc); // r17-qs: N + headset logo
                if (id != 0) tile.setIcon(Icon.createWithResource(svc, id));
            } catch (Throwable ignored) {}
            tile.updateTile();
        } catch (Throwable e) { Log.w(TAG, "onStartListening", e); }
    }

    /** MusicRecognizerTileService.onClick body. r8-qs: listen in the background (Nv159Qs), app stays closed. */
    public static void onClick(final TileService svc) {
        try { Nv159Qs.tileClick(svc); } // r8-qs
        catch (Throwable e) { listening = false; Log.w(TAG, "onClick", e); }
    }

    static void launch(TileService svc) {
        Intent i = new Intent(svc, MainActivity.class);
        i.setAction(ACT_RECOGNITION);
        i.putExtra("auto_start_recognition", true);
        i.setFlags(Nv158QsPure.LAUNCH_FLAGS);
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                PendingIntent pi = PendingIntent.getActivity(svc, 15819, i, Nv158QsPure.PI_FLAGS);
                svc.startActivityAndCollapse(pi);
            } else {
                svc.startActivityAndCollapse(i);
            }
        } catch (Throwable e) {
            Log.w(TAG, "collapse launch", e);
            try { svc.startActivity(i); } catch (Throwable e2) { listening = false; Log.w(TAG, "launch", e2); }
        }
    }

    // ------------------------------------------------------------------ state feed from the Kenali lagu panel
    /** Called by Nv146Rc.Panel when ambient listening really starts/stops. */
    public static void notifyListening(Context c, boolean on) {
        listening = on;
        requestRefresh(c);
    }

    /** Called by Nv146Rc.Panel on a match: tile subtitle shows the found song for 90 s. */
    public static void notifyResult(Context c, String label) {
        listening = false;
        lastResult = label;
        lastResultAt = System.currentTimeMillis();
        requestRefresh(c);
    }

    static void requestRefresh(Context c) {
        if (c == null || Build.VERSION.SDK_INT < 24) return;
        try { TileService.requestListeningState(c, tileComponent(c)); } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ Pengaturan row (Perangkat)
    private static List<Object> rows;
    private static Painter rowIcon;

    /** r33-D 11f: the tile's own N + headset logo (@drawable/nv168_qs_n) as a row Painter. */
    static Painter rowIcon(Painter fallback) {
        if (rowIcon != null) return rowIcon;
        try {
            Context c = NvCtx.ctx();
            int id = c == null ? 0 : tileIconId(c);
            if (id == 0) return fallback;
            android.graphics.drawable.Drawable d = c.getDrawable(id);
            if (d == null) return fallback;
            int s = 96;
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, s, s);
            d.draw(new android.graphics.Canvas(b));
            rowIcon = new androidx.compose.ui.graphics.painter.BitmapPainter(
                    new androidx.compose.ui.graphics.AndroidImageBitmap(b), ((long) s << 32) | s);
            return rowIcon;
        } catch (Throwable e) { Log.w(TAG, "row icon", e); return fallback; }
    }

    static Function2 text(final String key) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(key), (Composer) c); return Unit.INSTANCE; } };
    }

    /** Hook in Nv137Hub.filterPlayer (Perangkat only): one row, never twice, empty list untouched. */
    public static List addRow(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            Painter icon = null;
            for (Object o : out) {
                if (rows != null && rows.contains(o)) return out;
                if (icon == null && o instanceof Material3SettingsItem) icon = ((Material3SettingsItem) o).icon;
            }
            if (rows == null) {
                rows = new ArrayList<Object>();
                // r33-D 11f: name + logo exactly like the actual QS tile (Penelusuran Lagu, N headset)
                rows.add(new Material3SettingsItem(rowIcon(icon), text("qs158_tile"), text("qs189_desc"),
                        (ComposableLambdaImpl) null, false, false, true,
                        new Function0() { public Object invoke() {
                            try { requestAdd(NvCtx.activity()); } catch (Throwable e) { Log.w(TAG, "row click", e); }
                            return Unit.INSTANCE;
                        } }, 0));
            }
            ArrayList<Object> r = new ArrayList<Object>(out.size() + 1);
            r.addAll(out);
            r.addAll(rows);
            return r;
        } catch (Throwable e) { Log.w(TAG, "row", e); return out; }
    }

    /** Android 13+: system add-tile prompt. Older / any failure: manual edit-panel instructions. */
    static void requestAdd(final Activity a) {
        if (a == null) return;
        if (Nv158QsPure.addMode(Build.VERSION.SDK_INT) == Nv158QsPure.ADD_MANUAL) { manual(a); return; }
        try {
            StatusBarManager sbm = (StatusBarManager) a.getSystemService(Context.STATUS_BAR_SERVICE);
            int id = tileIconId(a); // r17-qs: N + headset logo in the add-tile prompt too
            Icon icon = id != 0 ? Icon.createWithResource(a, id) : Icon.createWithResource(a, android.R.drawable.ic_btn_speak_now);
            sbm.requestAddTileService(tileComponent(a), t("qs158_tile"), icon, a.getMainExecutor(),
                    new Consumer<Integer>() {
                        public void accept(Integer code) {
                            try {
                                int act = Nv158QsPure.resultAction(code == null ? -1 : code.intValue());
                                if (act == Nv158QsPure.RES_ADDED) toast(a, t("qs158_added"));
                                else if (act == Nv158QsPure.RES_ALREADY) toast(a, t("qs158_already"));
                                else manual(a);
                            } catch (Throwable e) { Log.w(TAG, "add result", e); }
                        }
                    });
        } catch (Throwable e) {
            Log.w(TAG, "requestAddTileService", e);
            manual(a);
        }
    }

    static void manual(Activity a) {
        try {
            AlertDialog.Builder b;
            try { b = Nv158Set.builder(a); } catch (Throwable e) { b = new AlertDialog.Builder(a); }
            b.setTitle(t("qs158_manual_t")).setMessage(t("qs158_manual_m"))
                    .setPositiveButton(t("qs158_ok"), null).show();
        } catch (Throwable e) {
            Log.w(TAG, "manual dialog", e);
            toast(a, t("qs158_manual_m"));
        }
    }

    static void toast(Context c, String s) {
        try { Toast.makeText(c, s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
    }
}
