package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * NovarioN 1.06 vc43 worker "acct" — new "Dua akun" dialog (Nova 15:31 WIB, replaces Pakai/Tetap):
 * themed card (same style as the vc41 guest-lock card), the Google account's photo, name, ID, join date, streak,
 * the Cadangkan reminder and ONLY two buttons: "Batal" and "Hapus akun tamu".
 */
final class Nv143AcDlg {
    private Nv143AcDlg() {}

    interface Cb { void go(); void cancel(); }

    static String t(String k) { return Nv105T.t(k); }

    static Bitmap circle(Bitmap src, int px) {
        try {
            int s = Math.min(src.getWidth(), src.getHeight());
            Bitmap sq = Bitmap.createBitmap(src, (src.getWidth() - s) / 2, (src.getHeight() - s) / 2, s, s);
            Bitmap sc = Bitmap.createScaledBitmap(sq, px, px, true);
            Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new BitmapShader(sc, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            new Canvas(out).drawCircle(px / 2f, px / 2f, px / 2f, p);
            return out;
        } catch (Throwable t) { return null; }
    }

    static String date(long ms) {
        try {
            String l = "id"; try { l = NvCtx.lang(); } catch (Throwable ignored) {}
            return new SimpleDateFormat("d MMM yyyy", new Locale(l == null || l.length() == 0 ? "id" : l)).format(new Date(ms));
        } catch (Throwable t) { return ""; }
    }

    /** Main thread. curGoogle = the phone's current account is Google-linked (not deleted, other text). */
    static void show(final Activity a, Nv143Ac.Info g, boolean curGoogle, final Cb cb) {
        try {
            Nv120.Th th = Nv120.th(a);
            float dn = a.getResources().getDisplayMetrics().density;
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout l = new LinearLayout(a);
            l.setOrientation(LinearLayout.VERTICAL);
            l.setGravity(Gravity.CENTER_HORIZONTAL);
            int pd = Math.round(22 * dn);
            l.setPadding(pd, pd, pd, Math.round(18 * dn));
            GradientDrawable bg = new Nv225Gd();
            bg.setColor(th.card); bg.setCornerRadius(26 * dn);
            bg.setStroke(Math.max(1, Math.round(dn)), (th.acc & 0x00FFFFFF) | 0x66000000);
            l.setBackground(bg);

            TextView ti = new TextView(a);
            ti.setText(t("ac143_title")); ti.setTextSize(20f); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setTextColor(th.fg); ti.setGravity(Gravity.CENTER);
            l.addView(ti);
            TextView hd = new TextView(a);
            hd.setText(t("ac143_head")); hd.setTextSize(14f); hd.setTextColor(th.fg2); hd.setGravity(Gravity.CENTER);
            hd.setPadding(0, Math.round(6 * dn), 0, Math.round(12 * dn));
            l.addView(hd);

            // account card: photo + name / ID / joined / streak
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            int cp = Math.round(12 * dn);
            card.setPadding(cp, cp, cp, cp);
            GradientDrawable cbg = new Nv225Gd(); cbg.setColor(th.card2); cbg.setCornerRadius(18 * dn);
            card.setBackground(cbg);
            int ph = Math.round(56 * dn);
            View photo;
            Bitmap bm = null;
            try {
                if (g.avatar != null && g.avatar.length() > 0) {
                    byte[] b = Base64.decode(g.avatar, Base64.DEFAULT);
                    Bitmap raw = BitmapFactory.decodeByteArray(b, 0, b.length);
                    if (raw != null) bm = circle(raw, ph);
                }
            } catch (Throwable ignored) {}
            String nm = g.name == null ? "" : g.name.trim();
            if (bm != null) { ImageView iv = new ImageView(a); iv.setImageBitmap(bm); photo = iv; }
            else {
                TextView lt = new TextView(a);
                lt.setText(nm.length() > 0 ? nm.substring(0, nm.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT) : "?");
                lt.setTextSize(24f); lt.setTypeface(Typeface.DEFAULT_BOLD); lt.setTextColor(th.onAcc); lt.setGravity(Gravity.CENTER);
                GradientDrawable o = new Nv225Gd(); o.setShape(GradientDrawable.OVAL); o.setColor(th.acc); lt.setBackground(o);
                photo = lt;
            }
            card.addView(photo, new LinearLayout.LayoutParams(ph, ph));
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(Math.round(12 * dn), 0, 0, 0);
            TextView n = new TextView(a); n.setText(nm); n.setTextSize(17f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(th.fg);
            col.addView(n);
            String id = g.nid != null && (g.nid.matches("[0-9]{9}") || Nv122Id.INF.equals(g.nid)) ? g.nid : null;
            StringBuilder sb = new StringBuilder();
            if (id != null) sb.append(Nv105T.f("ac143_id", id));
            if (g.joined > 0) { if (sb.length() > 0) sb.append('\n'); sb.append(Nv105T.f("ac143_joined", date(g.joined))); }
            if (sb.length() > 0) sb.append('\n');
            sb.append(Nv105T.f("ac143_streak", Integer.valueOf((int) Math.max(0, g.streak))));
            TextView inf = new TextView(a); inf.setText(sb.toString()); inf.setTextSize(13.5f); inf.setTextColor(th.fg2); inf.setLineSpacing(0, 1.1f);
            col.addView(inf);
            card.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            l.addView(card, new LinearLayout.LayoutParams(-1, -2));

            TextView w = new TextView(a);
            w.setText(t(curGoogle ? "ac143_warn_g" : "ac143_warn")); w.setTextSize(14f); w.setTextColor(th.fg2); w.setGravity(Gravity.CENTER);
            w.setLineSpacing(0, 1.15f);
            w.setPadding(0, Math.round(14 * dn), 0, Math.round(18 * dn));
            l.addView(w);

            final boolean[] once = {false};
            TextView go = new TextView(a);
            go.setText(t("ac143_del")); go.setTextSize(16f); go.setTypeface(Typeface.DEFAULT_BOLD); go.setTextColor(th.onAcc); go.setGravity(Gravity.CENTER);
            go.setPadding(Math.round(20 * dn), Math.round(13 * dn), Math.round(20 * dn), Math.round(13 * dn));
            GradientDrawable gb = new Nv225Gd(); gb.setColor(th.acc); gb.setCornerRadius(26 * dn); go.setBackground(gb);
            go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (once[0]) return; once[0] = true;
                try { d.dismiss(); } catch (Throwable ignored) {}
                cb.go();
            }});
            l.addView(go, new LinearLayout.LayoutParams(-1, -2));
            TextView no = new TextView(a);
            no.setText(t("ac143_cancel")); no.setTextSize(15f); no.setTextColor(th.fg2); no.setGravity(Gravity.CENTER);
            no.setPadding(0, Math.round(12 * dn), 0, Math.round(4 * dn));
            no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
            l.addView(no, new LinearLayout.LayoutParams(-1, -2));
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface di) {
                if (!once[0]) { once[0] = true; cb.cancel(); }
            }});

            FrameLayout wrap = new FrameLayout(a);
            int m = Math.round(24 * dn);
            wrap.setPadding(m, 0, m, 0);
            wrap.addView(l, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
            d.setContentView(wrap);
            Window win = d.getWindow();
            if (win != null) { win.setBackgroundDrawable(new ColorDrawable(0)); win.setLayout(-1, -2); win.setDimAmount(0.6f); }
            d.setCanceledOnTouchOutside(false);
            d.show();
        } catch (Throwable t) { Log.w("Nv143AcDlg", "show", t); cb.cancel(); }
    }
}
