package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;


public final class Nv147Di {
    private Nv147Di() {}

    static final String TAG = "Nv147Di";
    static final String K_MICBAD = "di147_micbad";

    static volatile Nv142AiUi.Sheet sheet;
    static volatile Dialog guest;
    static BroadcastReceiver rx;
    static Context rxCtx;
    static volatile long linkAt;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static Context app(Context c) {
        if (c == null) return null;
        Context a = c.getApplicationContext();
        return a != null ? a : c;
    }


    static boolean showing() {
        try {
            Nv142AiUi.Sheet s = sheet;
            if (s != null && s.d.isShowing()) return true;
            Dialog g = guest;
            return g != null && g.isShowing();
        } catch (Throwable t) { return false; }
    }

    static boolean micBlocked() { try { return NvCtx.prefs().getBoolean(K_MICBAD, false); } catch (Throwable t) { return false; } }

    static void setMicBlocked(boolean b) {
        try { if (micBlocked() != b) NvCtx.prefs().edit().putBoolean(K_MICBAD, b).apply(); } catch (Throwable ignored) {}
    }


    static int themeRes(boolean dark) {
        return dark ? android.R.style.Theme_Material_Dialog_NoActionBar : android.R.style.Theme_Material_Light_Dialog_NoActionBar;
    }

    static Context themed(Context app, boolean dark) { return new android.view.ContextThemeWrapper(app, themeRes(dark)); }

    static int overlayType() {
        return Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
    }


    static Dialog dialog(Context themedCtx, boolean dark) {
        Dialog d = new Dialog(themedCtx, themeRes(dark));
        Window w = d.getWindow();
        if (w != null) w.setType(overlayType());
        d.setCancelable(true);
        d.setCanceledOnTouchOutside(true);
        return d;
    }


    static void styleWindow(final Nv142AiUi.Sheet s, final View root, final Window w) {
        try {
            s.d.setCanceledOnTouchOutside(true);
            if (Build.VERSION.SDK_INT < 30) return;
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
            w.setDecorFitsSystemWindows(false);
            final int base = Math.round(root.getContext().getResources().getDisplayMetrics().heightPixels * 0.66f);
            final int max = Math.round(root.getContext().getResources().getDisplayMetrics().heightPixels * 0.92f);
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                    try {
                        int ime = in.getInsets(WindowInsets.Type.ime()).bottom;
                        int nav = in.getInsets(WindowInsets.Type.navigationBars()).bottom;
                        int pad = Nv147DiPure.bottomPad(ime, nav);
                        if (v.getPaddingBottom() != pad) v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), pad);
                        int want = Math.min(max, base + Math.max(0, pad - nav));
                        WindowManager.LayoutParams lp = w.getAttributes();
                        if (lp.height != want) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, want);
                    } catch (Throwable ignored) {}
                    return in;
                }
            });
        } catch (Throwable t) { Log.w(TAG, "style", t); }
    }


    static boolean openAi(Context c) {
        Context ap = app(c);
        if (ap == null || !Nv137Di.canDraw()) return false;
        close();
        Nv142AiUi.Sheet s = Nv142AiUi.openOverlay(ap);
        if (s == null) return false;
        sheet = s;
        watch(ap);
        return true;
    }


    static boolean openGuest(Context c) {
        final Context ap = app(c);
        if (ap == null || !Nv137Di.canDraw()) return false;
        close();
        try {
            Nv120.Th th = Nv120.th(ap);
            final Context tc = themed(ap, th.dark);
            float dn = tc.getResources().getDisplayMetrics().density;
            final Dialog d = dialog(tc, th.dark);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout l = new LinearLayout(tc);
            l.setOrientation(LinearLayout.VERTICAL);
            l.setGravity(Gravity.CENTER_HORIZONTAL);
            int pd = Math.round(22 * dn);
            l.setPadding(pd, pd, pd, Math.round(18 * dn));
            GradientDrawable bg = new Nv225Gd();
            bg.setColor(th.card);
            bg.setCornerRadius(26 * dn);
            bg.setStroke(Math.max(1, Math.round(dn)), (th.acc & 0x00FFFFFF) | 0x66000000);
            l.setBackground(bg);
            FrameLayout ring = new FrameLayout(tc);
            GradientDrawable rg = new Nv225Gd(); rg.setShape(GradientDrawable.OVAL); rg.setColor((th.acc & 0x00FFFFFF) | 0x2E000000);
            ring.setBackground(rg);
            ring.addView(new Nv137Guest.LockIcon(tc, th.acc), new FrameLayout.LayoutParams(Math.round(34 * dn), Math.round(34 * dn), Gravity.CENTER));
            l.addView(ring, new LinearLayout.LayoutParams(Math.round(64 * dn), Math.round(64 * dn)));
            TextView ti = new TextView(tc);
            ti.setText(Nv105T.t("gs137_block_t")); ti.setTextSize(20f); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setTextColor(th.fg); ti.setGravity(Gravity.CENTER);
            ti.setPadding(0, Math.round(14 * dn), 0, 0);
            l.addView(ti);
            TextView de = new TextView(tc);
            de.setText(Nv105T.f("gs137_block", Nv105T.t("ai142_name"))); de.setTextSize(15f); de.setTextColor(th.fg2); de.setGravity(Gravity.CENTER);
            de.setLineSpacing(0, 1.15f);
            de.setPadding(0, Math.round(8 * dn), 0, Math.round(20 * dn));
            l.addView(de);
            TextView b = new TextView(tc);
            b.setText(Nv105T.t("gs137_link")); b.setTextSize(16f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(th.onAcc); b.setGravity(Gravity.CENTER);
            b.setPadding(Math.round(20 * dn), Math.round(13 * dn), Math.round(20 * dn), Math.round(13 * dn));
            GradientDrawable g = new Nv225Gd(); g.setColor(th.acc); g.setCornerRadius(26 * dn); b.setBackground(g);
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try { d.dismiss(); } catch (Throwable ignored) {}
                linkInApp(ap);
            } });
            l.addView(b, new LinearLayout.LayoutParams(-1, -2));
            TextView later = new TextView(tc);
            later.setText(Nv105T.t("gs137_later")); later.setTextSize(15f); later.setTextColor(th.fg2); later.setGravity(Gravity.CENTER);
            later.setPadding(0, Math.round(12 * dn), 0, Math.round(4 * dn));
            later.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
            l.addView(later, new LinearLayout.LayoutParams(-1, -2));
            FrameLayout wrap = new FrameLayout(tc);
            int m = Math.round(28 * dn);
            wrap.setPadding(m, 0, m, 0);
            wrap.addView(l, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
            d.setContentView(wrap);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                w.setLayout(-1, -2);
                w.setDimAmount(0.6f);
            }
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface di) { if (guest == d) guest = null; afterClose(); }
            });
            d.show();
            if (!d.isShowing()) return false;
            guest = d;
            watch(ap);
            return true;
        } catch (Throwable t) { Log.w(TAG, "guest", t); guest = null; return false; }
    }

    static void linkInApp(Context ap) {
        try {
            Intent i = ap.getPackageManager().getLaunchIntentForPackage(ap.getPackageName());
            if (i == null) return;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            linkAt = SystemClock.uptimeMillis();
            ap.startActivity(i);
        } catch (Throwable t) { linkAt = 0; Log.w(TAG, "link", t); }
    }


    static boolean lyrics(Context c) {
        try {
            Class<?> k = Class.forName("com.novarion.app.nv.Nv147Ly");
            java.lang.reflect.Method m = k.getDeclaredMethod("open", Context.class);
            m.setAccessible(true);
            Object r = m.invoke(null, c);
            return !(r instanceof Boolean) || (Boolean) r;
        } catch (Throwable t) { Log.w(TAG, "147 lyrics", t); return false; }
    }


    static void close() {
        try { Nv142AiUi.Sheet s = sheet; if (s != null && s.d.isShowing()) s.d.dismiss(); } catch (Throwable ignored) {}
        try { Dialog g = guest; if (g != null && g.isShowing()) g.dismiss(); } catch (Throwable ignored) {}
        sheet = null; guest = null;
        unwatch();
    }


    static void onClosed(Nv142AiUi.Sheet s) {
        if (sheet == s) sheet = null;
        afterClose();
    }

    static void afterClose() {
        if (!showing()) unwatch();
        try { Nv137Di.kick(400); } catch (Throwable ignored) {}
    }


    static void onStarted(Activity a) {
        if (a instanceof Nv146DiAct) return;
        if (showing()) close();
    }


    static void onResumed(final Activity a) {
        if (!(a instanceof com.metrolist.music.MainActivity)) return;
        if (!Nv147DiPure.linkPending(linkAt, SystemClock.uptimeMillis())) return;
        linkAt = 0;
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            try { if (!a.isFinishing()) Nv137Guest.link(a); } catch (Throwable t) { Log.w(TAG, "link resume", t); }
        }}, 450);
    }


    static void watch(Context ap) {
        if (rx != null) return;
        try {
            BroadcastReceiver r = new BroadcastReceiver() {
                public void onReceive(Context c, Intent i) {
                    String act = i == null ? null : i.getAction();
                    if (Intent.ACTION_SCREEN_OFF.equals(act)) { close(); return; }
                    String why = i.getStringExtra("reason");
                    if ("homekey".equals(why) || "recentapps".equals(why) || "lock".equals(why) || "dream".equals(why)) close();
                }
            };
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
            f.addAction(Intent.ACTION_SCREEN_OFF);
            if (Build.VERSION.SDK_INT >= 33) ap.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED);
            else ap.registerReceiver(r, f);
            rx = r; rxCtx = ap;
        } catch (Throwable t) { Log.w(TAG, "watch", t); }
    }

    static void unwatch() {
        BroadcastReceiver r = rx; Context c = rxCtx;
        rx = null; rxCtx = null;
        if (r != null && c != null) { try { c.unregisterReceiver(r); } catch (Throwable ignored) {} }
    }
}
