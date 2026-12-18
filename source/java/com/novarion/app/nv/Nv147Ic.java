package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.10 vc47 task 12 (worker ic): Pengaturan › Tampilan › "Ikon aplikasi".
 * Android does not let an app swap its real launcher icon for an arbitrary picture (only pre-bundled activity-alias icons),
 * so the honest route is a pinned home-screen shortcut "NovarioN" with the user's cropped picture:
 *   row -> themed sheet (explanation, Pilih gambar, Kembali ke ikon asli) -> system photo picker (Nv120Pick, no permission)
 *   -> crop screen (Nv147IcCrop: square, pan + pinch, round + rounded-square previews) -> adaptive 108 dp bitmap with the
 *   crop in the 72 dp viewport -> ShortcutManager.requestPinShortcut / updateShortcuts (id nv147_icon, never pinned twice).
 * Strings: ic147_* (6 languages). Hook: one line at the top of Nv137Hub.addTampilan (Nv109.filter render path).
 */
public final class Nv147Ic {
    private Nv147Ic() {}

    static final String TAG = "Nv147Ic";
    static final String SID = "nv147_icon";
    static final String MAIN_ACT = "com.metrolist.music.MainActivity";
    static final String AS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt";
    /** Rows of the Tampilan theme group that survive Nv102.BANNED / Nv109.BANNED109 (AppearanceSettingsKt 1st group). */
    static final String[] THEME_MARKS = {"lambda$-1329842309"};

    static {
        Nv105T.p("ic147_title", "App icon", "Ikon aplikasi", "Icône de l'app", "Alkalmazásikon", "アプリアイコン", "應用程式圖示");
        Nv105T.p("ic147_sub", "Home-screen icon with your picture", "Ikon layar utama dengan gambarmu", "Icône d'accueil avec votre image", "Kezdőképernyő-ikon a saját képeddel", "好きな画像のホーム画面アイコン", "使用你的圖片作為主畫面圖示");
        Nv105T.p("ic147_sub_on", "Your picture icon is on", "Ikon gambarmu aktif", "Votre icône personnalisée est active", "A képes ikonod be van kapcsolva", "画像アイコンを使用中", "你的圖片圖示已啟用");
        Nv105T.p("ic147_info",
                "Android doesn't let apps change their real icon to a gallery picture. So NovarioN adds a NEW NovarioN icon with your picture to the home screen — you confirm it in the prompt that appears. The icon in the app drawer stays the original.",
                "Android tidak mengizinkan aplikasi mengganti ikon aslinya dengan gambar dari galeri. Jadi NovarioN menambahkan ikon NovarioN BARU dengan gambarmu di layar utama — kamu konfirmasi di jendela yang muncul. Ikon di laci aplikasi tetap yang asli.",
                "Android ne permet pas à une app de remplacer sa vraie icône par une image de la galerie. NovarioN ajoute donc une NOUVELLE icône NovarioN avec votre image sur l'écran d'accueil — vous la confirmez dans la fenêtre qui s'affiche. L'icône du tiroir d'apps reste l'originale.",
                "Az Android nem engedi, hogy egy alkalmazás a valódi ikonját galériaképre cserélje. Ezért a NovarioN egy ÚJ NovarioN ikont tesz a kezdőképernyőre a képeddel — ezt a megjelenő ablakban hagyod jóvá. Az alkalmazásfiókban lévő ikon az eredeti marad.",
                "Android ではアプリ本来のアイコンをギャラリーの画像に変えることはできません。そのため NovarioN は、あなたの画像を使った新しい NovarioN アイコンをホーム画面に追加します（表示される確認画面で承認します）。アプリ一覧のアイコンは元のままです。",
                "Android 不允許應用程式把真正的圖示換成相簿圖片。因此 NovarioN 會在主畫面新增一個使用你圖片的「新」NovarioN 圖示——請在跳出的視窗中確認。應用程式列表中的圖示維持原樣。");
        Nv105T.p("ic147_badge", "Some phones show a small NovarioN badge on such icons.", "Beberapa ponsel menampilkan lencana kecil NovarioN di ikon seperti ini.", "Certains téléphones affichent un petit badge NovarioN sur ces icônes.", "Egyes telefonok kis NovarioN jelvényt tesznek az ilyen ikonokra.", "機種によっては、このアイコンに小さな NovarioN バッジが付きます。", "部分手機會在這類圖示上顯示小型 NovarioN 標記。");
        Nv105T.p("ic147_pick", "Choose picture", "Pilih gambar", "Choisir une image", "Kép kiválasztása", "画像を選ぶ", "選擇圖片");
        Nv105T.p("ic147_pick_d", "From your gallery, then crop", "Dari galeri, lalu pangkas", "Depuis la galerie, puis recadrer", "A galériából, majd körbevágás", "ギャラリーから選んで切り抜き", "從相簿選擇後裁切");
        Nv105T.p("ic147_reset", "Back to the original icon", "Kembali ke ikon asli", "Revenir à l'icône d'origine", "Vissza az eredeti ikonra", "元のアイコンに戻す", "恢復原始圖示");
        Nv105T.p("ic147_reset_d", "Turns off your picture icon", "Mematikan ikon gambarmu", "Désactive votre icône personnalisée", "Kikapcsolja a képes ikont", "画像アイコンをオフにします", "停用你的圖片圖示");
        Nv105T.p("ic147_crop", "Adjust icon", "Atur ikon", "Ajuster l'icône", "Ikon igazítása", "アイコンを調整", "調整圖示");
        Nv105T.p("ic147_crop_h", "Drag and pinch to fit", "Geser dan cubit untuk menyesuaikan", "Faites glisser et pincez pour ajuster", "Húzd és csippentsd az igazításhoz", "ドラッグとピンチで調整", "拖曳並雙指縮放以調整");
        Nv105T.p("ic147_round", "Round", "Bulat", "Rond", "Kerek", "円形", "圓形");
        Nv105T.p("ic147_squircle", "Rounded square", "Kotak membulat", "Carré arrondi", "Lekerekített négyzet", "角丸四角形", "圓角方形");
        Nv105T.p("ic147_use", "Use", "Pakai", "Utiliser", "Használat", "使用", "使用");
        Nv105T.p("ic147_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("ic147_ok", "OK", "Oke", "OK", "OK", "OK", "確定");
        Nv105T.p("ic147_confirm", "Tap \u201cAdd\u201d in the prompt to place the icon on your home screen.", "Ketuk \u201cTambahkan\u201d di jendela yang muncul untuk memasang ikon di layar utama.", "Touchez \u00ab Ajouter \u00bb dans la fenêtre pour placer l'icône sur l'écran d'accueil.", "Koppints a \u201eHozzáadás\u201d gombra a megjelenő ablakban, hogy az ikon a kezdőképernyőre kerüljön.", "表示された画面で「追加」をタップすると、ホーム画面にアイコンが置かれます。", "在跳出的視窗中點選「新增」，即可將圖示放到主畫面。");
        Nv105T.p("ic147_updated", "Your NovarioN icon on the home screen already exists — it now shows the new picture.", "Ikon NovarioN-mu di layar utama sudah ada — sekarang diperbarui dengan gambar baru.", "Votre icône NovarioN existe déjà sur l'écran d'accueil — elle affiche maintenant la nouvelle image.", "A NovarioN ikonod már a kezdőképernyőn van — mostantól az új képet mutatja.", "ホーム画面の NovarioN アイコンはすでにあります。新しい画像に更新しました。", "主畫面上已有你的 NovarioN 圖示——現已更新為新圖片。");
        Nv105T.p("ic147_unsup_t", "Not supported", "Tidak didukung", "Non pris en charge", "Nem támogatott", "非対応", "不支援");
        Nv105T.p("ic147_unsup", "Your home-screen app doesn't let apps add icons. Try again with another launcher.", "Aplikasi layar utamamu tidak mengizinkan aplikasi menambah ikon. Coba lagi dengan launcher lain.", "Votre écran d'accueil ne permet pas aux apps d'ajouter des icônes. Réessayez avec un autre lanceur.", "A kezdőképernyő-alkalmazásod nem engedi, hogy alkalmazások ikont adjanak hozzá. Próbáld másik indítóval.", "お使いのホームアプリは、アプリからのアイコン追加に対応していません。別のランチャーでお試しください。", "你的主畫面應用程式不允許其他應用程式新增圖示。請改用其他啟動器再試一次。");
        Nv105T.p("ic147_disabled", "This icon has been turned off", "Ikon ini sudah dinonaktifkan", "Cette icône a été désactivée", "Ez az ikon ki lett kapcsolva", "このアイコンは無効になりました", "此圖示已停用");
        Nv105T.p("ic147_reset_ok", "Picture icon turned off. Long-press it on the home screen and remove it. The original NovarioN icon keeps working.", "Ikon gambar sudah dimatikan. Tekan lama ikon itu di layar utama lalu hapus. Ikon NovarioN asli tetap berfungsi.", "Icône personnalisée désactivée. Appuyez longuement dessus sur l'écran d'accueil et supprimez-la. L'icône NovarioN d'origine fonctionne toujours.", "A képes ikon kikapcsolva. Nyomd hosszan a kezdőképernyőn, és távolítsd el. Az eredeti NovarioN ikon továbbra is működik.", "画像アイコンをオフにしました。ホーム画面で長押しして削除してください。元の NovarioN アイコンはそのまま使えます。", "圖片圖示已停用。請在主畫面長按該圖示並移除。原始 NovarioN 圖示仍可正常使用。");
        Nv105T.p("ic147_fail", "Couldn't open this picture", "Gambar ini tidak bisa dibuka", "Impossible d'ouvrir cette image", "Ezt a képet nem sikerült megnyitni", "この画像を開けませんでした", "無法開啟這張圖片");
        Nv105T.p("ic147_err", "Couldn't add the icon", "Ikon tidak bisa ditambahkan", "Impossible d'ajouter l'icône", "Az ikont nem sikerült hozzáadni", "アイコンを追加できませんでした", "無法新增圖示");
    }

    static String t(String k) { return Nv105T.t(k); }

    // =================================================================== settings row (Tampilan)
    private static Material3SettingsItem row;
    static volatile int home = Nv147IcPure.H_NONE;
    private static volatile String lastLog;
    private static volatile WeakReference<Context> ctxRef;

    /** Called (one line) at the top of Nv137Hub.addTampilan, i.e. for every normal-mode settings group via Nv109.filter. */
    static void add(List<Object> out) {
        if (out == null || out.isEmpty()) return;
        if (Nv109.mode != Nv109.MODE_NORMAL && Nv109.mode != Nv109.MODE_TAMPILAN) return;
        Set<Object> theme = marks(THEME_MARKS);
        Set<Object> player = marks(Nv137Hub.PLAYER_MARKS);
        int[] kinds = new int[out.size()];
        Painter icon = null, wavesIcon = null;
        for (int i = 0; i < kinds.length; i++) {
            Object o = out.get(i);
            if (o == row && row != null) { kinds[i] = Nv147IcPure.K_OURS; continue; }
            if (!(o instanceof Material3SettingsItem)) continue;
            Material3SettingsItem it = (Material3SettingsItem) o;
            Object ti = it.title;
            if (icon == null && it.icon != null) icon = it.icon;
            if (Nv109W.isWavesTitle(ti)) { kinds[i] = Nv147IcPure.K_ANCHOR; if (it.icon != null) wavesIcon = it.icon; }
            else if (it.onClick != null && it.onClick.getClass().getName().startsWith("com.novarion.app.nv.Nv109W")) kinds[i] = Nv147IcPure.K_FOLLOW;
            else if (theme.contains(ti) || (ti != null && ti.getClass().getName().startsWith("com.novarion.app.nv.NvVis"))) kinds[i] = Nv147IcPure.K_THEME;
            else if (player.contains(ti)) kinds[i] = Nv147IcPure.K_PLAYER;
        }
        Nv147IcPure.Place p = Nv147IcPure.place(kinds, home, anchorBanned());
        if (p.index < 0) return;
        home = p.home;
        if (row == null) row = new Material3SettingsItem(wavesIcon != null ? wavesIcon : icon, title(), desc(), (ComposableLambdaImpl) null, false, false, true, click(), 0);
        out.add(p.index, row);
        String msg = "Ikon aplikasi row: " + p.why + " @" + p.index + "/" + out.size();
        if (!msg.equals(lastLog)) { lastLog = msg; Log.i(TAG, msg); }
    }

    static Set<Object> marks(String[] names) {
        Set<Object> s = Collections.newSetFromMap(new java.util.IdentityHashMap<Object, Boolean>());
        for (String n : names) { Object v = Nv109.field(AS, n); if (v != null) s.add(v); }
        return s;
    }

    /** The anchor (NvVis waves row) is ours, never in BANNED today; checked anyway so a future ban is logged, not silent. */
    static boolean anchorBanned() {
        try {
            Set b = Nv102.banned();
            if (b == null) return false;
            for (Object o : b) if (Nv109W.isWavesTitle(o)) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    static Function2 title() {
        return new Function2() {
            public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t("ic147_title"), (Composer) c); return Unit.INSTANCE; }
        };
    }

    static Function2 desc() {
        return new Function2() {
            public Object invoke(Object c, Object i) {
                try {   // Compose LocalContext = Activity hint for the click (same trick as the Dynamic Island row)
                    Object lc = ((androidx.compose.runtime.GapComposer) c).consume(androidx.compose.ui.platform.AndroidCompositionLocals_androidKt.LocalContext);
                    if (lc instanceof Context) ctxRef = new WeakReference<Context>((Context) lc);
                } catch (Throwable ignored) {}
                boolean on = false;
                try { on = active(NvCtx.ctx()); } catch (Throwable ignored) {}
                com.novarion.app.nvc.NvC.text(t(on ? "ic147_sub_on" : "ic147_sub"), (Composer) c);
                return Unit.INSTANCE;
            }
        };
    }

    static Function0 click() {
        return new Function0() {
            public Object invoke() {
                try {
                    WeakReference<Context> w = ctxRef;
                    Activity a = act(w == null ? null : w.get());
                    if (a == null) a = NvCtx.activity();
                    if (a != null) sheet(a);
                } catch (Throwable t) { Log.w(TAG, "open", t); }
                return Unit.INSTANCE;
            }
        };
    }

    static Activity act(Context c) {
        int guard = 0;
        while (c instanceof android.content.ContextWrapper && !(c instanceof Activity) && guard++ < 10) c = ((android.content.ContextWrapper) c).getBaseContext();
        return c instanceof Activity ? (Activity) c : null;
    }

    // =================================================================== state
    static SharedPreferences sp(Context c) { return c.getApplicationContext().getSharedPreferences("nv147_ic", Context.MODE_PRIVATE); }
    static File dir(Context c) { File d = new File(c.getFilesDir(), "nv147"); d.mkdirs(); return d; }
    static File iconFile(Context c) { return new File(dir(c), "icon.png"); }
    static File cropFile(Context c) { return new File(dir(c), "crop.png"); }

    /** Custom icon exists: saved state, or our pinned shortcut is still on a home screen and enabled. */
    static boolean active(Context c) {
        if (c == null) return false;
        if (sp(c).getBoolean("on", false)) return true;
        try {
            ShortcutManager sm = c.getSystemService(ShortcutManager.class);
            if (sm != null) for (ShortcutInfo s : sm.getPinnedShortcuts()) if (SID.equals(s.getId()) && s.isEnabled()) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    // =================================================================== sheet
    static void sheet(final Activity a) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        col.setPadding(0, Nv120.dp(a, 10), 0, Nv120.dp(a, 18));
        View handle = new View(a);
        handle.setBackground(Nv120.box(Nv120.alpha(th.fg2, 0x66), Nv120.dp(a, 3), 0, 0));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(Nv120.dp(a, 36), Nv120.dp(a, 4));
        hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = Nv120.dp(a, 14);
        col.addView(handle, hl);

        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Nv120.dp(a, 20), 0, Nv120.dp(a, 20), 0);
        boolean on = active(a);
        View pv;
        Bitmap cur = null;
        if (on && cropFile(a).isFile()) { try { cur = BitmapFactory.decodeFile(cropFile(a).getAbsolutePath()); } catch (Throwable ignored) {} }
        if (cur != null) { Nv147IcCrop.Preview p = new Nv147IcCrop.Preview(a, false); p.set(cur, new Rect(0, 0, cur.getWidth(), cur.getHeight())); pv = p; }
        else { Nv120.Ico ic = new Nv120.Ico(a, "image", th.accFg); ic.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 12), Nv120.dp(a, 12), Nv120.dp(a, 12)); ic.setBackground(Nv120.box(th.card2, Nv120.dp(a, 14), 0, 0)); pv = ic; }
        head.addView(pv, new LinearLayout.LayoutParams(Nv120.dp(a, 52), Nv120.dp(a, 52)));
        LinearLayout ht = Nv120Pl.col(a);
        ht.addView(Nv120.one(a, t("ic147_title"), 20f, th.fg, true));
        ht.addView(Nv120.one(a, t(on ? "ic147_sub_on" : "ic147_sub"), 13f, th.fg2, false));
        LinearLayout.LayoutParams htl = new LinearLayout.LayoutParams(0, -2, 1f); htl.leftMargin = Nv120.dp(a, 14);
        head.addView(ht, htl);
        col.addView(head);

        TextView info = Nv120.tv(a, t("ic147_info"), 14f, th.fg, false);
        info.setLineSpacing(0, 1.15f);
        info.setPadding(Nv120.dp(a, 16), Nv120.dp(a, 14), Nv120.dp(a, 16), Nv120.dp(a, 14));
        info.setBackground(Nv120.box(th.card2, Nv120.dp(a, 16), 0, 0));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, -2);
        il.setMargins(Nv120.dp(a, 16), Nv120.dp(a, 16), Nv120.dp(a, 16), Nv120.dp(a, 4));
        col.addView(info, il);
        TextView badge = Nv120.tv(a, t("ic147_badge"), 12f, th.fg2, false);
        badge.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 4), Nv120.dp(a, 20), Nv120.dp(a, 8));
        col.addView(badge);

        final Dialog[] d = new Dialog[1];
        col.addView(Nv120Pl.row(a, th, "image", t("ic147_pick"), t("ic147_pick_d"), new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); pick(a); }
        }));
        if (on) col.addView(Nv120Pl.row(a, th, "refresh", t("ic147_reset"), t("ic147_reset_d"), new View.OnClickListener() {
            public void onClick(View v) { Nv120Pl.dismiss(d[0]); reset(a); }
        }));
        d[0] = Nv120Pl.sheet(a, th, col);
        d[0].show();
    }

    /** Small themed message sheet (title + text + OK). */
    static void msg(Activity a, String title, String body) {
        try {
            Nv120.Th th = Nv120.th(a);
            LinearLayout col = Nv120Pl.col(a);
            col.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 22), Nv120.dp(a, 22), Nv120.dp(a, 18));
            if (title != null) { TextView tt = Nv120.tv(a, title, 19f, th.fg, true); tt.setPadding(0, 0, 0, Nv120.dp(a, 8)); col.addView(tt); }
            TextView b = Nv120.tv(a, body, 14.5f, th.fg, false); b.setLineSpacing(0, 1.15f);
            col.addView(b);
            final Dialog[] d = new Dialog[1];
            TextView ok = button(a, th, t("ic147_ok"), true);
            ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
            LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-2, Nv120.dp(a, 44)); ol.gravity = Gravity.END; ol.topMargin = Nv120.dp(a, 18);
            col.addView(ok, ol);
            d[0] = Nv120Pl.sheet(a, th, col);
            d[0].show();
        } catch (Throwable t) { NvUtil.toast(body); }
    }

    static TextView button(Context c, Nv120.Th th, String s, boolean filled) {
        TextView b = Nv120.one(c, s, 15f, filled ? th.onAcc : th.fg, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Nv120.dp(c, 22), 0, Nv120.dp(c, 22), 0);
        b.setBackground(filled ? Nv120.box(th.acc, Nv120.dp(c, 22), 0, 0) : Nv120.box(0, Nv120.dp(c, 22), th.line | 0x40000000, Nv120.dp(c, 1)));
        b.setClickable(true);
        return b;
    }

    // =================================================================== pick + decode
    static void pick(final Activity a) {
        Nv120Pick.pick(a, new Nv120List.Cb<Uri>() { public void on(final Uri u) {
            Nv120.IO.execute(new Runnable() { public void run() {
                final Bitmap b = decode(a, u, 2048);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (b == null) { NvUtil.toast(t("ic147_fail")); return; }
                    Nv147IcCrop.show(a, b);
                }});
            }});
        }});
    }

    static Bitmap decode(Context c, Uri u, int maxSide) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = c.getContentResolver().openInputStream(u);
            try { BitmapFactory.decodeStream(in, null, o); } finally { if (in != null) in.close(); }
            if (o.outWidth <= 0 || o.outHeight <= 0) return null;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = Nv147IcPure.sample(o.outWidth, o.outHeight, maxSide);
            in = c.getContentResolver().openInputStream(u);
            Bitmap b;
            try { b = BitmapFactory.decodeStream(in, null, o2); } finally { if (in != null) in.close(); }
            if (b == null) return null;
            int deg = 0;
            try {
                InputStream e = c.getContentResolver().openInputStream(u);
                try {
                    int or = new android.media.ExifInterface(e).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1);
                    deg = or == 6 ? 90 : or == 3 ? 180 : or == 8 ? 270 : 0;
                } finally { if (e != null) e.close(); }
            } catch (Throwable ignored) {}
            if (deg != 0) {
                Matrix m = new Matrix(); m.postRotate(deg);
                Bitmap r = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
                if (r != b) b.recycle();
                b = r;
            }
            return b;
        } catch (Throwable t) { Log.w(TAG, "decode", t); return null; }
    }

    // =================================================================== build icon + shortcut
    /** Adaptive 108 dp bitmap: crop fills the centred 72 dp viewport, the bleed shows the crop's real surroundings. */
    static Bitmap adaptive(Bitmap src, int[] crop) {
        int S = Nv147IcPure.CANVAS;
        Bitmap out = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        Rect cr = new Rect(crop[0], crop[1], crop[0] + crop[2], crop[1] + crop[2]);
        try {   // background: average colour of the crop (visible only where the bleed leaves the picture)
            Bitmap one = Bitmap.createScaledBitmap(Bitmap.createBitmap(src, cr.left, cr.top, cr.width(), cr.height()), 1, 1, true);
            cv.drawColor(one.getPixel(0, 0) | 0xFF000000);
        } catch (Throwable ignored) { cv.drawColor(0xFF101018); }
        float[] bl = Nv147IcPure.bleedRect(crop);
        float k = S / (bl[2] - bl[0]);
        float l = Math.max(0, bl[0]), t = Math.max(0, bl[1]), r = Math.min(src.getWidth(), bl[2]), b = Math.min(src.getHeight(), bl[3]);
        if (r > l && b > t) {
            Rect from = new Rect((int) Math.floor(l), (int) Math.floor(t), (int) Math.ceil(r), (int) Math.ceil(b));
            RectF to = new RectF((from.left - bl[0]) * k, (from.top - bl[1]) * k, (from.right - bl[0]) * k, (from.bottom - bl[1]) * k);
            cv.drawBitmap(src, from, to, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        }
        // the crop itself again, exactly on the 72 dp viewport (no rounding drift between bleed and viewport)
        int[] z = Nv147IcPure.safeZone(S);
        cv.drawBitmap(src, cr, new Rect(z[0], z[0], z[0] + z[1], z[0] + z[1]), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        return out;
    }

    static void save(Bitmap b, File f) throws Exception {
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        FileOutputStream os = new FileOutputStream(tmp);
        try { b.compress(Bitmap.CompressFormat.PNG, 100, os); } finally { os.close(); }
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f); }
    }

    /** Called by the crop screen ("Pakai"). Heavy work off the main thread, shortcut calls on it. */
    static void apply(final Activity a, final Bitmap src, final int[] crop) {
        Nv120.IO.execute(new Runnable() { public void run() {
            Bitmap ic = null;
            try {
                ic = adaptive(src, crop);
                save(ic, iconFile(a));
                Bitmap small = Bitmap.createScaledBitmap(Bitmap.createBitmap(src, crop[0], crop[1], crop[2], crop[2]), 256, 256, true);
                save(small, cropFile(a));
            } catch (Throwable t) { Log.w(TAG, "build", t); }
            final Bitmap icon = ic;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (icon == null) { NvUtil.toast(t("ic147_err")); return; }
                pin(a, icon);
            }});
        }});
    }

    static ShortcutInfo info(Context c, Bitmap icon) {
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        i.setClassName(c.getPackageName(), MAIN_ACT);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return new ShortcutInfo.Builder(c, SID)
                .setShortLabel("NovarioN")
                .setLongLabel("NovarioN")
                .setIcon(Icon.createWithAdaptiveBitmap(icon))
                .setIntent(i)
                .build();
    }

    static String[] pinnedIds(ShortcutManager sm) {
        try {
            List<ShortcutInfo> l = sm.getPinnedShortcuts();
            String[] r = new String[l.size()];
            for (int i = 0; i < r.length; i++) r[i] = l.get(i).getId();
            return r;
        } catch (Throwable t) { return new String[0]; }
    }

    static void pin(Activity a, Bitmap icon) {
        try {
            ShortcutManager sm = a.getSystemService(ShortcutManager.class);
            boolean supported = false;
            try { supported = sm != null && sm.isRequestPinShortcutSupported(); } catch (Throwable ignored) {}
            boolean exists = sm != null && Nv147IcPure.containsId(pinnedIds(sm), SID);
            int act = Nv147IcPure.action(supported, exists);
            Log.i(TAG, "pin: supported=" + supported + " exists=" + exists + " action=" + act);
            if (act == Nv147IcPure.A_UNSUPPORTED) { msg(a, t("ic147_unsup_t"), t("ic147_unsup")); return; }
            ShortcutInfo si = info(a, icon);
            if (act == Nv147IcPure.A_UPDATE) {
                try { sm.enableShortcuts(Collections.singletonList(SID)); } catch (Throwable t) { Log.w(TAG, "enable", t); }
                boolean ok = sm.updateShortcuts(Collections.singletonList(si));
                if (ok) { sp(a).edit().putBoolean("on", true).putLong("at", System.currentTimeMillis()).apply(); msg(a, t("ic147_title"), t("ic147_updated")); return; }
                Log.w(TAG, "updateShortcuts returned false (rate limited?) -> request pin");
                if (!supported) { NvUtil.toast(t("ic147_err")); return; }
            }
            boolean ok = sm.requestPinShortcut(si, null);
            if (!ok) { msg(a, t("ic147_unsup_t"), t("ic147_unsup")); return; }
            sp(a).edit().putBoolean("on", true).putLong("at", System.currentTimeMillis()).apply();
            NvUtil.toast(t("ic147_confirm"));
        } catch (Throwable t) { Log.w(TAG, "pin", t); NvUtil.toast(t("ic147_err")); }
    }

    static void reset(Activity a) {
        try {
            ShortcutManager sm = a.getSystemService(ShortcutManager.class);
            if (sm != null) {
                List<String> ids = new ArrayList<String>(); ids.add(SID);
                try { sm.disableShortcuts(ids, t("ic147_disabled")); } catch (Throwable t) { Log.w(TAG, "disable", t); }
            }
        } catch (Throwable t) { Log.w(TAG, "reset", t); }
        sp(a).edit().clear().apply();
        try { iconFile(a).delete(); cropFile(a).delete(); } catch (Throwable ignored) {}
        msg(a, t("ic147_reset"), t("ic147_reset_ok"));
    }
}
