package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.InputStream;


public final class Nv156Acc {
    private Nv156Acc() {}

    static final String TAG = "Nv156Acc";


    static int mode() {

        try { int m = Nv160Set.effMode(); return m < 0 ? Nv156AccPure.M_BLACK : m; }
        catch (Throwable t) { return Nv156AccPure.M_BLACK; }
    }


    static int[] palette() {
        int hex = 0; boolean hd = false;
        try { hex = Nv105Theme.hex(); hd = Nv105Theme.isDarkMode(Nv105Theme.M_HEX); } catch (Throwable ignored) {}
        return Nv156AccPure.palette(mode(), hex, hd);
    }

    static int artMode() {
        boolean hd = false;
        try { hd = Nv105Theme.isDarkMode(Nv105Theme.M_HEX); } catch (Throwable ignored) {}
        return Nv156AccPure.artMode(mode(), hd);
    }

    static boolean legacy() { return Nv156AccPure.legacy(mode()); }

    static Bitmap logo;
    static Bitmap top;
    static String topKey;

    static Bitmap asset(Context c, String n) {
        InputStream in = null;
        try {
            in = c.getAssets().open("nv105/" + n);
            return BitmapFactory.decodeStream(in);
        } catch (Throwable t) { Log.w(TAG, "asset " + n + " " + t); return null; }
        finally { try { if (in != null) in.close(); } catch (Throwable ignored) {} }
    }


    static Paint maskPaint(int channel, int col) {
        float[] a = new float[20];
        a[4] = (col >> 16) & 255; a[9] = (col >> 8) & 255; a[14] = col & 255;
        a[15 + channel] = 1f;
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        p.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(a)));
        return p;
    }


    static synchronized Bitmap top(Context c, int[] p) {
        int am = artMode();
        if (am == Nv156AccPure.M_CREAM) { Nv105Welcome.load(c); return Nv105Welcome.top; }
        String key = am + "/" + p[Nv156AccPure.BG] + "/" + p[Nv156AccPure.LOGO_INK] + "/" + p[Nv156AccPure.LOGO_ACC];
        if (key.equals(topKey) && top != null && !top.isRecycled()) return top;
        try {
            Bitmap[] art = Nv110Bg.art(c, am);
            int w = art[0] != null ? art[0].getWidth() : 1200, h = art[0] != null ? art[0].getHeight() : 966;
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            cv.drawColor(p[Nv156AccPure.BG]);
            RectF r = new RectF(0, 0, w, h);
            Paint dp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG); dp.setAlpha(235);
            Paint pp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG); pp.setAlpha(240);
            if (art[1] != null) cv.drawBitmap(art[1], null, r, dp);
            if (art[0] != null) cv.drawBitmap(art[0], null, r, pp);
            if (logo == null) logo = asset(c, "wl156_logo.png");
            if (logo != null) {
                float k = w / 835f;
                RectF lr = new RectF(288 * k, 484 * k, (288 + logo.getWidth()) * k, (484 + logo.getHeight()) * k);
                cv.drawBitmap(logo, null, lr, maskPaint(0, p[Nv156AccPure.LOGO_INK]));
                cv.drawBitmap(logo, null, lr, maskPaint(1, p[Nv156AccPure.LOGO_ACC]));
            }
            top = out; topKey = key;
            return out;
        } catch (Throwable t) {
            Log.w(TAG, "top art " + t);
            Nv105Welcome.load(c);
            return am == Nv156AccPure.M_CREAM ? Nv105Welcome.top : null;
        }
    }


    static Bitmap wave(Context c) {
        int am = artMode();
        if (am == Nv156AccPure.M_CREAM) { Nv105Welcome.load(c); return Nv105Welcome.wave; }
        try { return Nv110Bg.art(c, am)[2]; } catch (Throwable t) { return null; }
    }

    static int waveAlpha() { return legacy() ? 255 : 235; }


    static int navColor(Bitmap wave, int[] p) {
        if (legacy()) return 0xFF3A0610;
        try {
            if (wave != null) return Nv156AccPure.over(wave.getPixel(wave.getWidth() / 2, wave.getHeight() - 1), p[Nv156AccPure.BG], waveAlpha());
        } catch (Throwable ignored) {}
        return p[Nv156AccPure.BG];
    }

    static boolean dark(int[] p) { return p[Nv156AccPure.DARK] != 0; }


    static final class GateBg extends Drawable {
        final int bg;
        final Bitmap deco, photos, wave;
        final Paint dp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG), pp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        GateBg(int bg, Bitmap[] art) {
            this.bg = bg;
            deco = art == null ? null : art[1]; photos = art == null ? null : art[0]; wave = art == null ? null : art[2];
            dp.setAlpha(235); pp.setAlpha(240);
        }
        static float artH(float w, float h) { return Math.min(w * 672f / 835f, h * 0.40f); }
        static float waveH(float w) { return w * 144f / 835f; }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            c.drawColor(bg);
            float w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            float ah = artH(w, h), aw = ah * 835f / 672f;
            r.set(b.left + (w - aw) / 2f, b.top, b.left + (w + aw) / 2f, b.top + ah);
            if (deco != null) c.drawBitmap(deco, null, r, dp);
            if (photos != null) c.drawBitmap(photos, null, r, pp);
            if (wave != null) { r.set(b.left, b.bottom - waveH(w), b.right, b.bottom); c.drawBitmap(wave, null, r, dp); }
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }


    public static Drawable gateBg(Context c) {
        if (legacy()) return null;
        try {
            int[] p = palette();
            return new GateBg(p[Nv156AccPure.BG], Nv110Bg.art(c, artMode()));
        } catch (Throwable t) { Log.w(TAG, "gate bg " + t); return null; }
    }


    public static View gate(final Activity a) {
        if (legacy()) return null;
        try {
            int[] p = palette();
            float dn = a.getResources().getDisplayMetrics().density;
            int W = a.getResources().getDisplayMetrics().widthPixels;
            final LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            int pad = Math.round(28 * dn);
            col.setPadding(pad, pad, pad, Math.round(GateBg.waveH(W) + 20 * dn));
            TextView brand = new TextView(a); brand.setText("NovarioN"); brand.setTextSize(34f); brand.setTextColor(p[Nv156AccPure.HL]);
            brand.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD)); brand.setGravity(Gravity.CENTER);
            col.addView(brand);
            TextView ti = new TextView(a); ti.setText(Nv105T.t("lg116_title")); ti.setTextSize(22f); ti.setTextColor(p[Nv156AccPure.INK]);
            ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setGravity(Gravity.CENTER); ti.setPadding(0, Math.round(24 * dn), 0, 0);
            col.addView(ti);
            TextView de = new TextView(a); de.setText(Nv105T.t("lg116_d")); de.setTextSize(15f); de.setTextColor(p[Nv156AccPure.SUB]);
            de.setGravity(Gravity.CENTER); de.setPadding(0, Math.round(10 * dn), 0, Math.round(28 * dn));
            col.addView(de);
            View b = Nv137Guest.googleButton(a, dark(p), Math.round(48 * dn), new View.OnClickListener() { public void onClick(View v) { Nv113Glink.begin(a, "login"); } });
            col.addView(b, new LinearLayout.LayoutParams(-1, Math.round(48 * dn)));
            View gb = Nv137Guest.guestButton(a, Math.round(44 * dn), p[Nv156AccPure.GUEST], new View.OnClickListener() { public void onClick(View v) { Nv137Guest.start(v); } });
            LinearLayout.LayoutParams gbl = new LinearLayout.LayoutParams(-1, Math.round(44 * dn)); gbl.topMargin = Math.round(12 * dn);
            col.addView(gb, gbl);
            TextView m = new TextView(a); m.setText(Nv105T.t("gs137_note")); m.setTextSize(13f); m.setTextColor(p[Nv156AccPure.NOTE]);
            m.setGravity(Gravity.CENTER); m.setPadding(0, Math.round(16 * dn), 0, 0);
            col.addView(m);
            ScrollView sv = new ScrollView(a);
            sv.setFillViewport(true);
            sv.setVerticalScrollBarEnabled(false);
            sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
            sv.addView(col, new ScrollView.LayoutParams(-1, -1));
            return sv;
        } catch (Throwable t) { Log.w(TAG, "gate view " + t); return null; }
    }


    static volatile boolean watching;
    static volatile long lastHeal;


    public static void watch(Context c) {
        if (watching || c == null) return;
        watching = true;
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            ConnectivityManager.NetworkCallback cb = new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network n) { resetBackoff("net"); }
            };
            if (Build.VERSION.SDK_INT >= 24) cm.registerDefaultNetworkCallback(cb);
            else cm.registerNetworkCallback(new android.net.NetworkRequest.Builder().build(), cb);
        } catch (Throwable t) { Log.w(TAG, "watch " + t); }
    }

    static void resetBackoff(String why) {
        try {
            if (Nv156AccPure.resetBackoff(Nv154Acct.fails, Nv154Acct.needReauth())) {
                Nv154Acct.fails = 0; Nv154Acct.nextTry = 0;
                Log.i(TAG, "refresh backoff cleared (" + why + ")");
            }
        } catch (Throwable ignored) {}
    }


    public static void userLogin() { resetBackoff("login"); }


    public static boolean heal() {
        long now = System.currentTimeMillis();
        if (now - lastHeal < 5000L) return false;
        lastHeal = now;
        try {
            String gmail = NvCtx.prefs().getString("nv113_gmail", null);
            boolean guest = Nv137Guest.chosen();
            String uid = Nv143Ac.curUid();
            Nv143AcPure.Claims c = Nv143Ac.current();
            String guid = NvCtx.prefs().getString(Nv143Ac.K_GUID, null);
            String bu = Nv154Acct.backupUid();
            if (!Nv156AccPure.heal(gmail, guest, uid, c == null ? null : c.sub, c != null && c.google, c == null ? null : c.email, guid, bu)) return false;
            NvCtx.prefs().edit().putString("nv113_gmail", Nv156AccPure.healMail(c != null && Nv156AccPure.eq(c.sub, uid) ? c.email : null))
                    .putString(Nv143Ac.K_GUID, uid).commit();
            Nv154Acct.backupCurrent();
            Nv154Acct.record(Nv154AcctPure.W_RESTORED, "");
            Log.w(TAG, "gate: Google session present but nv113_gmail missing -> restored, no gate");
            return true;
        } catch (Throwable t) { Log.w(TAG, "heal " + t); return false; }
    }
}
