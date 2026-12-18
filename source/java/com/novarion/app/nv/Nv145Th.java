package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;


public final class Nv145Th {
    private Nv145Th() {}

    static final String K_LIVE = "th145_live", K_GVID = "th145_gvid", K_GSTAMP = "th145_gstamp";
    static final String[] LIVE_KEYS = {null, "th145_alam", "th145_space", "th145_aurora"};

    static SharedPreferences p() { return NvCtx.prefs(); }

    public static int live() {
        try { int v = p().getInt(K_LIVE, 0); return v >= 1 && v <= 3 ? v : 0; } catch (Throwable t) { return 0; }
    }

    public static boolean liveOn() {
        try { return Nv159SetPure.heavyThemeAllowed(Nv157Mode.mode()) && Nv105Theme.configured() && Nv105Theme.mode() == Nv105Theme.M_BLACK && live() > 0; } catch (Throwable t) { return false; }
    }

    static File vidFile(Context c) { return new File(c.getFilesDir(), "nv_bg_vid.mp4"); }


    private static volatile long svAt, svKey = Long.MIN_VALUE;
    private static volatile boolean svVal;


    static boolean savedVideoOn(Context c) {
        try {
            if (!Nv105Theme.configured() || Nv105Theme.mode() != Nv105Theme.M_GALLERY) return false;
            if (!p().getBoolean(K_GVID, false)) return false;
            long stamp = p().getLong(K_GSTAMP, -1L);
            long now = System.currentTimeMillis();
            if (stamp == svKey && now - svAt < 5000) return svVal;
            boolean v = false;
            if (vidFile(c).exists()) {
                File ph = NvBg.file(c);
                v = ph.exists() && ph.lastModified() == stamp && NvBg.active();
            }
            svKey = stamp; svVal = v; svAt = now;
            return v;
        } catch (Throwable t) { return false; }
    }

    static boolean videoOn(Context c) {

        return Nv159SetPure.heavyThemeAllowed(Nv157Mode.mode()) && savedVideoOn(c);
    }


    public static boolean apply(Activity a) {
        if (a == null) return false;
        try {
            if (liveOn()) {
                Nv145ThVid.remove(a);
                Nv147ThLive.cleanup146(a);
                Nv147ThLive.attach(a, live());
                return true;
            }
            Nv147ThLive.remove(a);
            Nv147ThLive.cleanup146(a);
            if (videoOn(a)) Nv145ThVid.attach(a, vidFile(a), Nv145ThLive.reducedMotion(a));
            else Nv145ThVid.remove(a);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "145 th apply", t); }
        return false;
    }


    static void pickGallery(final Activity a, final int pl) {
        final Context app = a.getApplicationContext();
        Nv145Trim.pick(a, app.getFilesDir(), "nv145_gal", Nv145Trim.MAX_MS, new Nv145Trim.Cb() {
            public void done(final File f, boolean isVideo) {
                if (!isVideo) {
                    p().edit().putBoolean(K_GVID, false).commit();
                    Activity cur = NvCtx.activity();
                    NvBg.onPicked(cur != null ? cur : a, Uri.fromFile(f));
                    return;
                }
                NvUtil.toast(Nv105T.t("tm_working"));
                NvUtil.NET.execute(new Runnable() { public void run() {
                    try {
                        File v = vidFile(app);
                        if (v.exists()) v.delete();
                        if (!f.renameTo(v)) { NvUtil.toast(Nv105T.t("th145_trim_fail")); return; }
                        File poster = new File(app.getFilesDir(), "nv145_poster.jpg");
                        boolean ok = Nv145Trim.frame(v, poster);
                        try { ok = ok && NvBg.make(app, Uri.fromFile(poster)); } catch (Throwable t) { ok = false; }
                        if (!ok) Nv105Theme.installDefaultPhoto(app);
                        poster.delete();
                        p().edit().putBoolean(K_GVID, true).putLong(K_GSTAMP, NvBg.file(app).lastModified()).commit();
                        NvUtil.MAIN.post(new Runnable() { public void run() { Nv105Theme.commit(Nv105Theme.M_GALLERY, pl, true, true); } });
                    } catch (Throwable t) {
                        Log.w(NvCtx.TAG, "145 gallery video", t);
                        NvUtil.toast(Nv105T.t("th145_trim_fail"));
                    }
                }});
            }
            public void cancel() {}
        });
    }


    static void addSection(final Context c, LinearLayout root, int fg, int ring, int m) {
        final int cur = (m == Nv105Theme.M_BLACK) ? live() : 0;
        TextView hd = Nv105Theme.head(c, Nv105T.t("th145_live_head"), fg);
        hd.setPadding(0, NvUtil.dp(c, 6), 0, NvUtil.dp(c, 2));
        root.addView(hd, Nv105Theme.lpTop(c, 18));
        TextView sub = new TextView(c);
        sub.setText(Nv105T.t("th145_live_sub"));
        sub.setTextColor((fg & 0xFFFFFF) | 0xB0000000);
        sub.setTextSize(13);
        sub.setPadding(0, 0, 0, NvUtil.dp(c, 12));
        root.addView(sub);
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int k = 1; k <= 3; k++) {
            final int kind = k;
            final boolean sel = cur == k;
            View t;
            Nv147ThLive.Tile lt = new Nv147ThLive.Tile(c, k); lt.sel = sel; lt.ring = ring; t = lt;
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.addView(t, new LinearLayout.LayoutParams(NvUtil.dp(c, 54), NvUtil.dp(c, 54)));
            TextView l = new TextView(c);
            l.setText(Nv105T.t(LIVE_KEYS[k]));
            l.setTextSize(11.5f); l.setTextColor(fg); l.setGravity(Gravity.CENTER); l.setMaxLines(2);
            l.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(NvUtil.dp(c, 80), -2);
            lp.topMargin = NvUtil.dp(c, 6);
            col.addView(l, lp);
            col.setPadding(NvUtil.dp(c, 3), 0, NvUtil.dp(c, 3), 0);
            col.setContentDescription(Nv105T.t(LIVE_KEYS[k]));
            col.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { choose(kind); } });
            row.addView(col);
        }
        hs.addView(row);
        root.addView(hs);
    }

    static void choose(int kind) {
        int pl = Nv105Theme.configured() ? Nv105Theme.pal() : Nv105Theme.P_SLATE;
        Nv105Theme.commitLive(Nv105Theme.M_BLACK, pl, false, true, kind);
    }
}
