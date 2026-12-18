package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.metrolist.music.utils.ListeningStreak;
import com.metrolist.music.utils.ListeningStreakManager;
import com.metrolist.music.utils.StreakState;
import com.metrolist.music.utils.StreakTier;
import java.lang.reflect.Method;

/**
 * NovarioN 1.02 vc39 worker "home" (Nova 2026-12-10 00:13 / 00:14 / 00:16 / 00:18).
 *  (8) Runtutan &amp; Pencapaian is reachable ONLY from the account menu: a "(¡)" button on the streak card of Akun
 *      (Nv112Akun) opens this native screen (current flame + days + status, Terpanjang / Total hari / Pemulihan,
 *      "Bagikan streak", then the Nv134 gallery: 2x3 flames + Mahkota Emas + Pencapaian Langka). The Runtutan card is
 *      gone from Perpustakaan › Statistik (smali, patch139_set.py); the Perpustakaan entry is now just "Statistik" (Recap stays).
 *  (9) Beranda header: the small flame after the greeting emoji is gone (NvHome.decorate no longer calls Nv134.decor);
 *      a big animated flame (Nova's video tiles, same packs as Runtutan) the size of the profile circle sits directly LEFT
 *      of the profile photo, with the day count beside it (Duolingo style). None for guests / 0 days. Tap = Runtutan &amp;
 *      Pencapaian. The greeting Text gets an end padding (greetMod) so a long name ellipsizes before flame + photo.
 */
public final class Nv139Home {
    private Nv139Home() {}

    static final String TAG = "Nv139Home";
    static final float AV_DP = 38f, AV_FR_W = 76f, AV_MARGIN = 4f;   // same as Nv112.homeView
    static final float FL_DP = 38f, GAP_DP = 6f, NUM_SP = 19f, TEXT_GAP_DP = 8f;

    static {
        try {
            Nv105T.p("hm139_title", "Runtutan & Pencapaian", "Runtutan & Pencapaian", "Runtutan & Pencapaian", "Runtutan & Pencapaian", "Runtutan & Pencapaian", "Runtutan & Pencapaian");
            Nv105T.p("hm139_days_n", "%1$d days", "%1$d hari", "%1$d jours", "%1$d nap", "%1$d 日", "%1$d 天");
            Nv105T.p("hm139_flame_cd", "Streak %1$d days", "Runtutan %1$d hari", "Série de %1$d jours", "%1$d napos sorozat", "%1$d 日連続", "連續 %1$d 天");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== state
    /** Google account (guest = no flame, no Runtutan). */
    static boolean allowed() {
        try { return Nv139Guest.streakAllowed(); } catch (Throwable t) {
            try { return !Nv137Guest.isGuest(); } catch (Throwable t2) { return true; }
        }
    }

    static ListeningStreak streak() {
        try {
            ListeningStreakManager m = Nv112.STREAK.get();
            if (m == null) return null;
            Object v = m._streak.getValue();
            return v instanceof ListeningStreak ? (ListeningStreak) v : null;
        } catch (Throwable t) { return null; }
    }

    /** Current flame tier for the Beranda chip (0 = no flame). */
    static int homeTier() {
        if (!allowed()) return 0;
        int d = Nv112.streakTierDays(Nv112.streakDays());   // 269 Nova \u221E: api tidak hilang karena reset
        return d > 0 ? Nv134.tierOf(d) : 0;
    }

    // ================================================================== (8) open Runtutan & Pencapaian
    /** "(¡)" on the Akun streak card + tap on the Beranda flame. Guests get the "Tautkan dengan Google" dialog. */
    public static void open(Context c) {
        try {
            try { if (Nv139Guest.blockRuntutan(c)) return; } catch (Throwable t) { if (!allowed()) return; }
            Activity a = c == null ? null : Nv112.act(c);
            if (a == null) a = NvCtx.activity();
            if (a == null || a.isFinishing()) return;
            show(a);
        } catch (Throwable t) { Log.w(TAG, "open", t); }
    }

    /** The "(¡)" round button (added to the right end of the Akun streak card). */
    public static View infoButton(final Activity a, int fg, int line) {
        TextView b = new TextView(a);
        b.setText("\u00A1");
        b.setTextSize(18f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(fg);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        GradientDrawable g = new Nv225Gd();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0x00000000);
        g.setStroke(Math.max(2, dp(a, 1.6f)), fg);
        b.setBackground(g);
        b.setContentDescription(t("hm139_title"));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(a); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(a, 34), dp(a, 34));
        lp.leftMargin = dp(a, 10);
        b.setLayoutParams(lp);
        return b;
    }

    static volatile boolean showing;

    static void show(final Activity a) {
        if (showing) return;
        showing = true;
        final Dialog d = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
        try { d.requestWindowFeature(Window.FEATURE_NO_TITLE); } catch (Throwable ignored) {}
        int page = Nv110Lib.pageC(a), card = Nv110Lib.cardC(a);
        int fg = Nv111.on(page), fg2 = Nv111.onV(page), cfg = Nv111.on(card), cfg2 = Nv111.onV(card);
        int acc = Nv110Lib.acc() | 0xFF000000;

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(page);
        root.setFitsSystemWindows(true);
        // top bar
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv(a, "\u2039", 34f, fg, false);
        back.setPadding(dp(a, 14), 0, dp(a, 14), dp(a, 4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
        bar.addView(back);
        String title = Nv152Tx.res("novarion_streak_gallery_title");
        bar.addView(tv(a, title != null ? title : t("hm139_title"), 20f, fg, true), new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(bar, new LinearLayout.LayoutParams(-1, dp(a, 56)));

        ScrollView sv = new ScrollView(a);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        int s = dp(a, 18);
        col.setPadding(s, dp(a, 4), s, dp(a, 32));
        sv.addView(col);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        ListeningStreak st = streak();
        int days = Nv112.streakDays();
        int tier = Nv134.tierOf(Nv112.streakTierDays(days));   // 269

        // current flame card (was the Runtutan card of Perpustakaan › Statistik)
        LinearLayout hc = new LinearLayout(a);
        hc.setOrientation(LinearLayout.VERTICAL);
        hc.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 16));
        hc.setBackground(box(a, card, 22));
        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        Nv134.Anim fl = new Nv134.Anim(a, Nv134.Anim.FLAME, tier);
        top.addView(fl, new LinearLayout.LayoutParams(dp(a, 92), dp(a, 92)));
        LinearLayout tc = new LinearLayout(a);
        tc.setOrientation(LinearLayout.VERTICAL);
        tc.addView(tv(a, Nv112.streakDaysText("hm139_days_n", days), 26f, cfg, true));   // 269 Nova \u221E
        String fname = null;
        try {
            StreakTier tr = Nv112.tier(Nv112.streakTierDays(days));
            if (tr != null && (days > 0 || Nv112.streakInf())) { fname = Nv152Tx.str(tr.nameRes); if (fname == null) fname = a.getString(tr.nameRes); }   // 1.23 C8: app language
        } catch (Throwable ignored) {}
        if (fname != null) tc.addView(tv(a, fname, 15f, acc, true));
        LinearLayout.LayoutParams tcl = new LinearLayout.LayoutParams(0, -2, 1f);
        tcl.leftMargin = dp(a, 14);
        top.addView(tc, tcl);
        hc.addView(top);
        String status = status(st);
        if (status != null) {
            TextView stv = tv(a, status, 14f, cfg2, false);
            stv.setPadding(0, dp(a, 10), 0, 0);
            hc.addView(stv);
        }
        if (st != null && st.state == StreakState.RECOVERABLE && !st.recoveredToday) {
            String pr = Nv152Tx.res("novarion_streak_recovery_progress");
            if (pr != null) {
                try {
                    TextView ptv = tv(a, String.format(pr, Math.min(st.todayMinutes, 10), 10), 13f, acc, true);
                    ptv.setPadding(0, dp(a, 4), 0, 0);
                    hc.addView(ptv);
                } catch (Throwable ignored) {}
            }
        }
        // stats
        LinearLayout sr = new LinearLayout(a);
        sr.setPadding(0, dp(a, 14), 0, 0);
        int longest = st != null ? st.longest : days, total = st != null ? st.totalDays : days;
        String rec;
        try { rec = Nv134.recText(st != null ? st.recoveriesLeft : Nv134.lastLeft); } catch (Throwable e) { rec = "–"; }
        sr.addView(stat(a, Nv152Tx.res("novarion_streak_stat_longest", "tx152_longest"), Nv112.streakText(longest), cfg, cfg2), new LinearLayout.LayoutParams(0, -2, 1f));   // 269 terpanjang Nova \u221E
        sr.addView(stat(a, Nv152Tx.res("novarion_streak_stat_total", "tx152_total"), String.valueOf(total), cfg, cfg2), new LinearLayout.LayoutParams(0, -2, 1f));
        sr.addView(stat(a, Nv152Tx.res("novarion_streak_stat_recoveries", "tx152_recov"), rec, cfg, cfg2), new LinearLayout.LayoutParams(0, -2, 1f));
        hc.addView(sr);
        // share (same poster as the old card: StreakPosterRenderer)
        if (st != null && days > 0) {
            final ListeningStreak fst = st;
            TextView sh = tv(a, Nv152Tx.res("novarion_streak_share", "tx152_share"), 15f, Nv111.on(acc), true);
            sh.setGravity(Gravity.CENTER);
            sh.setPadding(dp(a, 16), dp(a, 11), dp(a, 16), dp(a, 11));
            sh.setBackground(box(a, acc, 22));
            sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { share(a, fst); } });
            LinearLayout.LayoutParams shl = new LinearLayout.LayoutParams(-1, -2);
            shl.topMargin = dp(a, 14);
            hc.addView(sh, shl);
        }
        col.addView(hc, new LinearLayout.LayoutParams(-1, -2));

        String sub = Nv152Tx.res("novarion_streak_gallery_subtitle");
        if (sub != null) {
            TextView su = tv(a, sub, 14f, fg2, false);
            su.setPadding(dp(a, 2), dp(a, 18), dp(a, 2), dp(a, 4));
            col.addView(su);
        }
        try {
            Nv134.Gallery g = new Nv134.Gallery(a);
            g.bind();
            col.addView(g, new LinearLayout.LayoutParams(-1, -2));
        } catch (Throwable t) { Log.w(TAG, "gallery", t); }

        d.setContentView(root);
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface x) { showing = false; }
        });
        try {
            Window w = d.getWindow();
            if (w != null) { w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT); w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(page)); }
        } catch (Throwable ignored) {}
        try { d.show(); } catch (Throwable t) { showing = false; Log.w(TAG, "show", t); }
    }

    static String nz(String s, String def) { return s == null || s.length() == 0 ? def : s; }

    static String status(ListeningStreak st) {
        try {
            if (st == null) return null;
            if (st.recoveredToday) return Nv152Tx.res("novarion_streak_recovered_today");
            if (st.recoveryBlocked) return Nv152Tx.res("novarion_streak_recovery_blocked");
            StreakState s = st.state;
            if (s == StreakState.ACTIVE) return Nv152Tx.res("novarion_streak_status_active");
            if (s == StreakState.WAITING) return Nv152Tx.res("novarion_streak_status_waiting");
            if (s == StreakState.RECOVERABLE) {
                String f = Nv152Tx.res("novarion_streak_status_recoverable");
                return f == null ? null : String.format(f, 10);
            }
            return Nv152Tx.res("novarion_streak_status_none");
        } catch (Throwable t) { return null; }
    }

    static View stat(Context c, String label, String value, int fg, int fg2) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView v = tv(c, value, 19f, fg, true); v.setGravity(Gravity.CENTER);
        TextView k = tv(c, label, 12.5f, fg2, false); k.setGravity(Gravity.CENTER);
        l.addView(v); l.addView(k);
        return l;
    }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(col);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static GradientDrawable box(Context c, int color, float r) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(color); g.setCornerRadius(dp(c, r));
        return g;
    }

    /** StreakPosterRenderer.share is a suspend fun: own continuation chain (completion = no-op sink). */
    static void share(final Context c, final ListeningStreak st) {
        try {
            final kotlin.coroutines.Continuation sink = new kotlin.coroutines.Continuation() {
                public kotlin.coroutines.CoroutineContext getContext() { return kotlin.coroutines.EmptyCoroutineContext.INSTANCE; }
                public void resumeWith(Object r) { if (r != null && r != kotlin.Unit.INSTANCE) Log.w(TAG, "share result " + r); }
            };
            kotlin.coroutines.jvm.internal.ContinuationImpl cont = new kotlin.coroutines.jvm.internal.ContinuationImpl(sink, kotlin.coroutines.EmptyCoroutineContext.INSTANCE) {
                @Override public Object invokeSuspend(Object o) { return o; }
            };
            com.metrolist.music.utils.StreakPosterRenderer.INSTANCE.share(c, st, cont);
        } catch (Throwable t) {
            Log.w(TAG, "share", t);
            try { android.widget.Toast.makeText(c, Nv152Tx.res("novarion_streak_share_failed", "tx152_failed"), android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
        }
    }

    // ================================================================== (9) Beranda: big flame + day count left of the photo
    static final Paint NP = new Paint(Paint.ANTI_ALIAS_FLAG);
    static { NP.setTypeface(Typeface.DEFAULT_BOLD); }

    /** Width of the chip for d days in px (0 = nothing shown). */
    static int chipW(Context c, int d) {
        if (d <= 0 && !Nv112.streakInf()) return 0;   // 269 chip Nova tetap tampil
        synchronized (NP) {
            NP.setTextSize(NUM_SP * c.getResources().getDisplayMetrics().scaledDensity);
            return dp(c, FL_DP) + dp(c, 2) + Math.round(NP.measureText(Nv112.streakText(d))) + dp(c, 2);
        }
    }

    static int numColor(int tier) {
        try {
            java.util.List all = com.metrolist.music.utils.StreakTiers.all;
            StreakTier t = (StreakTier) all.get(tier);
            int[] m = t.mid;
            if (m != null && m.length > 0) return m[m.length / 2] | 0xFF000000;
        } catch (Throwable ignored) {}
        return 0xFFFF9600;
    }

    /** From Nv112.homeView, after the avatar was added (avatarW / margin = the avatar's layout params). */
    public static void attach(Context c, FrameLayout f, int avatarW, int avatarMargin) {
        final Chip ch = new Chip(c);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, dp(c, FL_DP + 4), Gravity.END | Gravity.CENTER_VERTICAL);
        lp.rightMargin = avatarMargin + avatarW + dp(c, GAP_DP);
        try { lp.rightMargin += Nv142AiUi.homeW(c); } catch (Throwable ignored) {}   // 1.05 vc42: api · ✦ · foto
        f.addView(ch, lp);
        final Runnable open = new Runnable() { public void run() { if (ch.tier > 0) open(ch.getContext()); } };
        ch.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open.run(); } });
        Nv112.hot(ch, open);
    }

    static final class Chip extends View {
        int days = -1, tier = 0;
        final Rect vis = new Rect();
        final RectF fr = new RectF();          // r14-perf: reused, was Nv134.fit() alloc per draw
        String flameName; int flameTier = -1, numCol;
        // r14-perf: skip the refresh work while the window is hidden (app in background); the poll
        // itself stays so the chip is fresh within 1.5 s of returning.
        // r19-perf: 1.5 s visible (unchanged); hidden heartbeat 5 s
        final Runnable poll = new Runnable() { public void run() {
            boolean vis = getWindowVisibility() == View.VISIBLE;
            if (vis) refresh();
            if (isAttachedToWindow()) postDelayed(this, vis ? 1500 : 5000);
        } };
        Chip(Context c) {
            super(c);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }

        void refresh() {
            int t = homeTier();
            int d = t > 0 ? Nv112.streakDays() : 0;
            if (d != days || t != tier) {
                boolean size = chipW(getContext(), d) != chipW(getContext(), days);
                days = d; tier = t;
                setContentDescription(t > 0 ? Nv112.streakDaysText("hm139_flame_cd", d) : null);   // 269
                setClickable(t > 0);
                if (size) requestLayout();
            }
            if (tier > 0 && onScreen()) invalidate();
        }

        boolean onScreen() {
            return isShown() && getWindowVisibility() == View.VISIBLE && getGlobalVisibleRect(vis);
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); removeCallbacks(poll); refresh(); postDelayed(poll, 1500); }
        @Override protected void onWindowVisibilityChanged(int v) {
            super.onWindowVisibilityChanged(v);
            if (v == View.VISIBLE && isAttachedToWindow()) { removeCallbacks(poll); refresh(); postDelayed(poll, 1500); }   // r19-perf
        }
        @Override protected void onDetachedFromWindow() { removeCallbacks(poll); super.onDetachedFromWindow(); }

        @Override protected void onMeasure(int wm, int hm) {
            if (days < 0) { int t = homeTier(); days = t > 0 ? Nv112.streakDays() : 0; tier = t; }
            int w = tier > 0 ? chipW(getContext(), days) : 0;
            setMeasuredDimension(w, View.getDefaultSize(getSuggestedMinimumHeight(), hm));
        }

        @Override protected void onDraw(Canvas cv) {
            if (tier <= 0 || getWidth() <= 0) return;
            Context c = getContext();
            float h = getHeight(), fs = dp(c, FL_DP);
            float top = (h - fs) / 2f;
            if (tier != flameTier) { flameTier = tier; flameName = "flame_" + tier + ".nvf"; numCol = numColor(tier); }
            try {
                // same pack + fit as the Runtutan tiles; glow kept (pack already has the glow, no card background)
                float fh = fs * 142f / 144f;   // = Nv134.fit(fs, fs, 144/142, 1) + offset(0, top), into the reused RectF
                fr.set(0, top + (fs - fh) / 2f, fs, top + (fs + fh) / 2f);
                Nv134.drawPack(cv, flameName, fr, false, 255);
            } catch (Throwable ignored) {}
            String s = Nv112.streakText(days);   // 269 Nova \u221E
            synchronized (NP) {
                NP.setTextSize(NUM_SP * c.getResources().getDisplayMetrics().scaledDensity);
                NP.setColor(numCol);
                NP.setShadowLayer(dp(c, 2), 0, dp(c, 0.5f), 0x66000000);
                Paint.FontMetrics fm = NP.getFontMetrics();
                float y = h / 2f - (fm.ascent + fm.descent) / 2f;
                cv.drawText(s, fs + dp(c, 2), y, NP);
                NP.clearShadowLayer();
            }
            if (onScreen()) postInvalidateDelayed(Nv157Mode.frameDelay(66));   // stops off-screen / paused; poll restarts it (r14-perf: Efisien half rate)
        }
    }

    // ================================================================== (9) greeting Text: end padding (long names ellipsize)
    static Method PAD;
    static volatile float lastEnd = -1;
    static volatile Object lastMod;

    /** Modifier for the greeting Text of LargeTitleHeaderGreeting (smali): padding(end = photo + flame + gaps). */
    public static androidx.compose.ui.Modifier greetMod() {
        androidx.compose.ui.Modifier base = androidx.compose.ui.Modifier$Companion.$$INSTANCE;
        try {
            Context c = NvCtx.ctx();
            float dn = c.getResources().getDisplayMetrics().density;
            boolean fr = false;
            try { fr = Nv113.frameOn(); } catch (Throwable ignored) {}
            float endPx = dp(c, fr ? AV_FR_W : AV_DP) + dp(c, AV_MARGIN) + dp(c, TEXT_GAP_DP);
            try { endPx += Nv142AiUi.homeW(c); } catch (Throwable ignored) {}   // 1.05 vc42: ✦ before the photo
            int t = homeTier();
            if (t > 0) endPx += dp(c, GAP_DP) + chipW(c, Nv112.streakDays());
            float end = endPx / dn;
            if (end == lastEnd && lastMod != null) return (androidx.compose.ui.Modifier) lastMod;
            if (PAD == null) {
                for (Method m : androidx.compose.foundation.layout.OffsetKt.class.getMethods()) {
                    if ((m.getName().equals("padding-qDBjuR0") || m.getName().equals("padding_qDBjuR0")) && m.getParameterTypes().length == 5) { PAD = m; break; }
                }
            }
            if (PAD == null) return base;
            Object mod = PAD.invoke(null, base, 0f, 0f, end, 0f);
            lastMod = mod; lastEnd = end;
            return (androidx.compose.ui.Modifier) mod;
        } catch (Throwable t) { Log.w(TAG, "greetMod", t); return base; }
    }
}
