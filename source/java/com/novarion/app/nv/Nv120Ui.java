package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * NovarioN 1.20 task 3: the plain-white screens follow the 7 app themes.
 *  - NvUtil.dark() follows the NovarioN theme mode (it read Metrolist's own dark-mode setting, so light Krem / Blue Frost
 *    themes got plain white boxes and dark themes could still get white ones).
 *  - the fixed dialog boxes (#F7F7FA / #1E1E22) in "Sambungkan perangkat / Connect a device", name step, gate and Discover
 *    now use the theme's card colour (only when the dialog's text keeps >= 4.5:1 on it).
 *  - Tentang › Traktir Kopi: QR stays dark on a white tile (scannable); frame, card and page follow the theme.
 */
public final class Nv120Ui {
    private Nv120Ui() {}

    static {
        Nv105T.p("qr120_save", "Save QR to gallery", "Simpan QR ke galeri", "Enregistrer le QR dans la galerie", "QR mentése a galériába", "QR をギャラリーに保存", "將 QR 儲存到相簿");
        Nv105T.p("qr120_saved", "QR saved to Pictures/NovarioN", "QR disimpan di Pictures/NovarioN", "QR enregistré dans Pictures/NovarioN", "QR mentve: Pictures/NovarioN", "QR を Pictures/NovarioN に保存しました", "QR 已儲存到 Pictures/NovarioN");
        Nv105T.p("qr120_sub", "Scan with any e-wallet or banking app (QRIS)", "Pindai dengan e-wallet atau m-banking apa pun (QRIS)", "Scannez avec une appli de paiement (QRIS)",
                "Olvasd be bármely pénztárca- vagy banki appal (QRIS)", "電子マネー・銀行アプリで読み取り（QRIS）", "用任何電子錢包或銀行 App 掃描（QRIS）");
    }

    /** true when the NovarioN theme is set (then NvUtil.dark follows it). */
    public static boolean known() {
        try { return Nv105Theme.configured(); } catch (Throwable t) { return false; }
    }

    public static boolean dark(Context c) {
        try { return Nv160Set.effDark(false); } catch (Throwable t) { return false; }   // r9-set
    }

    /** Replaces the fixed light dialog box colour #F7F7FA. Text there is #1B1B1F (NvUtil.fg light). */
    public static int bgLight() { return themed(0xFFF7F7FA, 0xFF1B1B1F); }

    /** Replaces the fixed dark dialog box colour #1E1E22. Text there is white. */
    public static int bgDark() { return themed(0xFF1E1E22, 0xFFFFFFFF); }

    static int themed(int orig, int fg) {
        try {
            Context c = Nv120.ctx();
            if (c == null || !known()) return orig;
            int card = Nv120.th(c).card;
            return Nv120.contrast(fg, card) >= 4.5 && Nv120.contrast(0xB3000000 & fg | (fg & 0xFFFFFF), card) >= 3 ? card : orig;
        } catch (Throwable t) { return orig; }
    }

    // =================================================================== Tentang › Traktir Kopi (QRIS)
    static volatile Dialog qrDlg;

    /** Shown instead of Metrolist's white SupportDialog. */
    public static void supportQr(final Activity a) {
        if (a == null) return;
        try { if (qrDlg != null && qrDlg.isShowing()) return; } catch (Throwable ignored) {}
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 22), Nv120.dp(a, 22), Nv120.dp(a, 20));
        c.addView(Nv120.tv(a, Nv105T.t("ab110_coffee"), 20f, th.fg, true));
        TextView sub = Nv120.tv(a, Nv105T.t("qr120_sub"), 14f, th.fg2, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Nv120.dp(a, 6), 0, Nv120.dp(a, 14));
        c.addView(sub);
        final Bitmap qr = qris(a);
        FrameLayout frame = new FrameLayout(a);
        frame.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 12), Nv120.dp(a, 12), Nv120.dp(a, 12));
        frame.setBackground(Nv120.box(th.card2, Nv120.dp(a, 24), Nv120.alpha(th.accFg, 0x99), Nv120.dp(a, 2)));
        ImageView iv = new ImageView(a);
        iv.setBackground(Nv120.box(0xFFFFFFFF, Nv120.dp(a, 14), 0, 0));
        int pd = Nv120.dp(a, 10);
        iv.setPadding(pd, pd, pd, pd);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (qr != null) iv.setImageBitmap(qr);
        int side = Math.min(Nv120.dp(a, 280), a.getResources().getDisplayMetrics().widthPixels - Nv120.dp(a, 100));
        // 1.20 vc24 fix 4: QR tile centred, frame wraps it evenly on every side
        frame.addView(iv, new FrameLayout.LayoutParams(side, side, Gravity.CENTER));
        LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-2, -2);
        fl.gravity = Gravity.CENTER_HORIZONTAL;
        c.addView(frame, fl);
        LinearLayout b = new LinearLayout(a);
        b.setGravity(Gravity.CENTER);
        final Dialog[] d = new Dialog[1];
        TextView close = Nv120Pl.pill(a, th, Nv105T.t("pm119_cancel"), false);
        TextView save = Nv120Pl.pill(a, th, Nv105T.t("qr120_save"), true);
        b.addView(close);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2); sl.leftMargin = Nv120.dp(a, 10);
        b.addView(save, sl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2); bl.topMargin = Nv120.dp(a, 18);
        c.addView(b, bl);
        d[0] = Nv120Pl.sheet(a, th, c);
        qrDlg = d[0];
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
        save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (qr == null) return;
            final Context app = a.getApplicationContext();
            Nv120.IO.execute(new Runnable() { public void run() { NvUtil.toast(saveQr(app, qr) ? Nv105T.t("qr120_saved") : NvText.t("imp_fail")); } });
        }});
        d[0].show();
    }

    static Bitmap qris(Context c) {
        try {
            int id = c.getResources().getIdentifier("qris", "drawable", c.getPackageName());
            if (id == 0) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            Bitmap src = BitmapFactory.decodeResource(c.getResources(), id, o);
            if (src == null) return null;
            Bitmap out = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            cv.drawColor(0xFFFFFFFF);
            Paint p = new Paint();
            p.setFilterBitmap(false);
            cv.drawBitmap(src, null, new Rect(0, 0, 1200, 1200), p);
            return out;
        } catch (Throwable t) { Log.w(Nv120.TAG, "qris", t); return null; }
    }

    static boolean saveQr(Context c, Bitmap b) {
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, "NovarioN-QRIS.png");
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (android.os.Build.VERSION.SDK_INT >= 29) v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NovarioN");
            Uri u = c.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (u == null) return false;
            java.io.OutputStream o = c.getContentResolver().openOutputStream(u);
            try { b.compress(Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); }
            return true;
        } catch (Throwable t) { Log.w(Nv120.TAG, "save qr", t); return false; }
    }
}
