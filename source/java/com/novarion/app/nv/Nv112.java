package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.ui.component.BottomSheetState;
import com.metrolist.music.utils.ListeningStreak;
import com.metrolist.music.utils.ListeningStreakManager;
import com.metrolist.music.utils.StreakTier;
import com.metrolist.music.utils.StreakTiers;
import java.io.File;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.12 (vc15) hooks.
 *  (1) Perpustakaan clock -> Riwayat: the (alpha-hidden) Compose top bar sits over the dashboard header and swallows taps,
 *      so the clock (and the Home avatar) get a transparent "hotspot" in the window decor that follows the icon.
 *  (2) default content country = US on fresh install and after login (existing users keep their choice).
 *  (3) lyrics translation: zh-HK target -> Google zh-TW.
 *  (6) Akses cepat (+): open online search with a preset filter (songs / albums / artists).
 *  (12) Home avatar (top right of the greeting header) -> Akun screen; local profile photo / banner store; streak.
 */
public final class Nv112 {
    private Nv112() {}

    static final String TAG = NvCtx.TAG;

    static {
        Nv105T.p("ak112_title", "Account", "Akun", "Compte", "Fiók", "アカウント", "帳戶");
    }

    // ================================================================== (2) default content country US
    static final String US_FLAG = "nv112_us_done";

    /** Called from Nv105.init (fresh install only) and Nv105.checkLogin (after login). */
    static void countryUS(final Context ctx, final boolean force) {
        try {
            final SharedPreferences p = NvCtx.prefs();
            if (!force) {
                if (p.getBoolean(US_FLAG, false)) return;
                p.edit().putBoolean(US_FLAG, true).apply();
                if (!freshInstall(ctx)) return;           // updating users keep their country
            }
            NvUtil.NET.execute(new Runnable() { public void run() {
                try {
                    Map<String, Object> m = new HashMap<String, Object>();
                    m.put("contentCountry", "US");
                    NvDs.put(ctx, m);
                    try { NvCtx.setGl("US"); } catch (Throwable ignored) {}
                    Log.i(TAG, "112 content country -> US" + (force ? " (login)" : " (fresh install)"));
                } catch (Throwable t) { Log.w(TAG, "112 country", t); }
            }});
        } catch (Throwable t) { Log.w(TAG, "112 country", t); }
    }

    static boolean freshInstall(Context c) {
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.firstInstallTime == pi.lastUpdateTime;
        } catch (Throwable t) { return false; }
    }

    static long joined(Context c) {
        // 1.16 (5): the server join date (locked, admin can change it) wins once known
        try { long j = NvCtx.prefs().getLong("nv116_joined", 0); if (j > 0) return j; } catch (Throwable ignored) {}
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).firstInstallTime; }
        catch (Throwable t) { return System.currentTimeMillis(); }
    }

    // ================================================================== (3) translation target
    /** First instruction of GoogleTranslateService.fetchLine: p2 = target language. */
    public static String gtl(String l) {
        if (l == null) return null;
        String s = l.toLowerCase(java.util.Locale.ROOT);
        if (s.equals("zh-hk") || s.equals("zh_hk") || s.equals("zh-rhk")) return "zh-TW";
        if (s.startsWith("en-")) return "en";
        return l;
    }

    // ================================================================== (6) search with a preset filter
    static final String F_SONGS = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D";
    static final String F_ALBUMS = "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D";
    static final String F_ARTISTS = "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D";
    static volatile String pendingFilter;
    static volatile long pendingAt;

    static void searchWith(String filter) {
        pendingFilter = filter;
        pendingAt = System.currentTimeMillis();
        try { Nv106Sp.libPendingAt = 0; } catch (Throwable ignored) {}
        // r12: Akses cepat opens the separate Search menu (pushed entry, black), not the Jelajahi tab
        Nv163Search.arm(Nv163SearchPure.SRC_YOUTUBE, false);
        androidx.navigation.NavHostController n163 = Nv146Rc.nav();
        if (n163 != null) androidx.navigation.NavHostController.navigate$default(n163, "search_input", null, 6);
        else if (!Nv113.goTab("search_input")) Nv110Lib.go("search_input");
    }

    /** OnlineSearchViewModel constructor: initial value of the filter StateFlow (null = all). */
    public static Object searchFilter() {
        try {
            String f = pendingFilter;
            if (f == null) return null;
            if (System.currentTimeMillis() - pendingAt > 180000L) { pendingFilter = null; return null; }
            pendingFilter = null;
            java.lang.reflect.Constructor<?> k = Class.forName("com.metrolist.innertube.YouTube$SearchFilter").getDeclaredConstructor(String.class);
            k.setAccessible(true);
            return k.newInstance(f);
        } catch (Throwable t) { Log.w(TAG, "112 filter", t); return null; }
    }

    // ================================================================== bottom sheets (player etc.) -> hotspot blocking
    static final CopyOnWriteArrayList<WeakReference<Object>> SHEETS = new CopyOnWriteArrayList<WeakReference<Object>>();

    /** End of BottomSheetState constructor. */
    public static void sheet(Object s) {
        try {
            for (WeakReference<Object> w : SHEETS) if (w.get() == null) SHEETS.remove(w);
            SHEETS.add(new WeakReference<Object>(s));
            // 1.06 vc43 lib: remember sheets created inside the player (Antrean / queue sheet in ui.player.*). They can
            // only be on screen while the player sheet itself is expanded, so they never block hotspots on their own.
            if (Nv143LbSheets.nestedCaller(new Throwable().getStackTrace())) NESTED.put(s, Boolean.TRUE);
        } catch (Throwable ignored) {}
    }

    static boolean sheetOpen() {
        try {
            java.util.ArrayList<BottomSheetState> l = new java.util.ArrayList<BottomSheetState>();
            for (WeakReference<Object> w : SHEETS) {
                Object o = w.get();
                if (o == null) { SHEETS.remove(w); continue; }
                if (o instanceof BottomSheetState) l.add((BottomSheetState) o);
            }
            int n = l.size();
            boolean[] alive = new boolean[n], nested = new boolean[n], seen = new boolean[n];
            float[] pr = new float[n];
            for (int i = 0; i < n; i++) {
                BottomSheetState b = l.get(i);
                // 1.06 vc43 lib: a sheet whose composition is gone (rememberCoroutineScope cancelled) is dead state
                alive[i] = Nv143LbSheets.alive(b.coroutineScope);
                pr[i] = alive[i] ? b.getProgress() : 0f;
                nested[i] = NESTED.containsKey(b);
                seen[i] = SEEN_CLOSED.containsKey(b);
            }
            boolean r = Nv143LbSheets.blocked(alive, pr, nested, seen);
            for (int i = 0; i < n; i++) if (seen[i]) SEEN_CLOSED.put(l.get(i), Boolean.TRUE);
            return r;
        } catch (Throwable ignored) {}
        return false;
    }
    static final java.util.Map<Object, Boolean> NESTED = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<Object, Boolean>());
    static final java.util.Map<Object, Boolean> SEEN_CLOSED = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<Object, Boolean>());

    // ================================================================== streak (for the Akun card)
    static volatile WeakReference<ListeningStreakManager> STREAK = new WeakReference<ListeningStreakManager>(null);

    /** End of ListeningStreakManager constructor. */
    public static void streakMgr(Object m) {
        try { if (m instanceof ListeningStreakManager) STREAK = new WeakReference<ListeningStreakManager>((ListeningStreakManager) m); } catch (Throwable ignored) {}
    }

    static volatile int streakWritten = Nv170PerfPure.STREAK_UNWRITTEN;   // r19-perf

    static int streakDays() {
        try {
            ListeningStreakManager m = STREAK.get();
            if (m == null) return NvCtx.prefs().getInt("nv112_streak", 0);
            Object v = m._streak.getValue();
            int d = v instanceof ListeningStreak ? ((ListeningStreak) v).current : 0;
            // r19-perf: was edit().putInt().apply() on EVERY call; the Beranda
            // greeting flame calls this per draw (15/s) and the chip per poll.
            // The count changes once a day — persist only on change.
            if (Nv170PerfPure.streakWriteDue(streakWritten, d)) {
                streakWritten = d;
                NvCtx.prefs().edit().putInt("nv112_streak", d).apply();
            }
            return d;
        } catch (Throwable t) { return 0; }
    }

    // 269 (Nova 2026-12-16 22:55): jumlah runtutan Nova (akun \u221E/NovarioN)
    // jadi \u221E permanen di tampilan, tidak turun/reset; pengguna lain normal.
    // Hitungan asli di bawah TIDAK diubah (klaim White Holes, Atur runtutan
    // uji, sync server tetap memakai angka sebenarnya) \u2014 hanya lapisan
    // tampilan yang menunjukkan \u221E untuk akun \u221E (Nv122Id.isAdmin:
    // token kreator terverifikasi / uid admin, bukan pref cache).
    static volatile long infAt;
    static volatile boolean infVal;
    static boolean streakInf() {
        long now = android.os.SystemClock.uptimeMillis();
        if (infAt != 0 && now - infAt < 5000) return infVal;
        boolean v = false;
        try { v = Nv122Id.isAdmin(); } catch (Throwable ignored) {}
        infVal = v; infAt = now;
        return v;
    }
    /** Angka runtutan sendiri untuk tampilan: "\u221E" untuk Nova, angka biasa untuk lain. */
    static String streakText(int days) { return streakInf() ? "\u221E" : String.valueOf(days); }
    /** "\u221E hari" / "%d hari" mengikuti bahasa UI (format ak112_days/hm139_days_n). */
    static String streakDaysText(String fmtKey, int days) {
        if (!streakInf()) return Nv105T.f(fmtKey, days);
        String f = Nv105T.t(fmtKey);
        return f.replaceAll("%(1\\$)?d", "\u221E");
    }
    /** Profil orang lain adalah Nova? (id \u221E, uid Nova/admin) \u2014 tampil \u221E di perangkat siapa pun. */
    static boolean streakInfProfile(String id, String nid) {
        if (nid != null && "\u221E".equals(nid)) return true;
        return id != null && (id.equals(Nv143AcPure.REC_UID) || id.equals(Nv143AcPure.ADMIN));
    }
    /** Tier api untuk tampilan: Nova tidak pernah kehilangan api karena reset. */
    static int streakTierDays(int days) { return streakInf() ? Math.max(days, 300) : days; }

    static StreakTier tier(int days) {
        try { return StreakTiers.forDays(days); } catch (Throwable t) { return null; }
    }

    // ================================================================== local profile store
    static File dir(Context c) { File d = new File(c.getFilesDir(), "nv112"); if (!d.exists()) d.mkdirs(); return d; }
    static File avatarFile(Context c) { return new File(dir(c), "avatar.jpg"); }
    static File bannerImg(Context c) { return new File(dir(c), "banner.jpg"); }
    static File bannerVid(Context c) { return new File(dir(c), "banner.mp4"); }

    static volatile Bitmap AVATAR;
    static volatile long avatarStamp = -1;
    static volatile long avatarCheckedAt;   // r19-perf: stat throttle (see Nv170PerfPure)
    static final CopyOnWriteArrayList<WeakReference<View>> AVATAR_VIEWS = new CopyOnWriteArrayList<WeakReference<View>>();

    static Bitmap avatar(Context c) {
        try {
            // r19-perf: exists()+lastModified() ran on every Round.onDraw
            // (20/s while the White Holes award animates). avatarChanged()
            // forces stamp -1 = recheck now; external changes land <=1 s.
            long now = android.os.SystemClock.uptimeMillis();
            if (!Nv170PerfPure.avatarStatDue(avatarCheckedAt, now, avatarStamp == -1)) return AVATAR;
            avatarCheckedAt = now;
            File f = avatarFile(c);
            long st = f.exists() ? f.lastModified() : 0;
            if (st != avatarStamp) {
                avatarStamp = st;
                AVATAR = st == 0 ? null : BitmapFactory.decodeFile(f.getPath());
            }
        } catch (Throwable t) { AVATAR = null; }
        return AVATAR;
    }

    static void avatarChanged() {
        avatarStamp = -1;
        for (WeakReference<View> w : AVATAR_VIEWS) { View v = w.get(); if (v == null) AVATAR_VIEWS.remove(w); else v.postInvalidate(); }
    }

    static String name() {
        try { String n = NvName.get(); if (n != null && n.trim().length() > 0) return n.trim(); } catch (Throwable ignored) {}
        return "NovarioN";
    }

    static String initial(String n) {
        if (n == null || n.length() == 0) return "N";
        int cp = n.codePointAt(0);
        return new String(Character.toChars(cp)).toUpperCase(java.util.Locale.ROOT);
    }

    /** Round profile picture: photo or first letter of the username. */
    static final class Round extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final boolean square;
        String forName;      // non-null: other user (friend list), letter only unless bmp set
        Bitmap bmp;
        boolean gold;        // 1.13: other user wears the supporter frame
        boolean online;      // 1.13: status dot (other users)
        final android.graphics.RectF fr = new android.graphics.RectF(), ho = new android.graphics.RectF();
        Bitmap shBmp; BitmapShader shCache; float shCx, shCy, shR = -1f;   // r19-perf
        Round(Context c, boolean square) {
            super(c);
            this.square = square;
            AVATAR_VIEWS.add(new WeakReference<View>(this));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTypeface(Typeface.DEFAULT_BOLD);
        }
        boolean framed() { try { return forName != null ? gold : Nv113.frameOn(); } catch (Throwable t) { return false; } }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            boolean f = framed() && Nv113.layout(getContext(), square, w, h, fr, ho);
            float cx, cy, r;
            if (f) { cx = ho.centerX(); cy = ho.centerY(); r = Math.min(ho.width(), ho.height()) / 2f; }
            else { cx = w / 2f; cy = h / 2f; r = Math.min(w, h) / 2f; }
            float rad = square ? r * 0.28f : r;
            boolean award = false;
            try { award = forName == null && Nv134.awardOn(); } catch (Throwable ignored) {}   // 1.22 vc33: White Holes award photo
            Bitmap b = forName != null ? bmp : (award || Nv134.letterOnly() ? null : avatar(getContext()));
            if (award) {
                int sv = cv.save();
                if (square) { android.graphics.Path cl = new android.graphics.Path(); cl.addRoundRect(cx - r, cy - r, cx + r, cy + r, rad, rad, android.graphics.Path.Direction.CW); cv.clipPath(cl); Nv134.drawPack(cv, "whitehole.nvf", new android.graphics.RectF(cx - r, cy - r, cx + r, cy + r), false, 255); }
                else Nv134.drawWhCircle(cv, cx, cy, r);
                cv.restoreToCount(sv);
                if (isShown()) postInvalidateDelayed(Nv157Mode.frameDelay(50));   // r14-perf: Efisien half rate
            } else if (b != null) {
                // r19-perf: BitmapShader+Matrix were allocated per draw; cache
                // keyed by bitmap identity + geometry (exact same transform).
                if (shBmp != b || shCx != cx || shCy != cy || shR != r) {
                    shBmp = b; shCx = cx; shCy = cy; shR = r;
                    BitmapShader sh = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                    float sc = Math.max(2 * r / b.getWidth(), 2 * r / b.getHeight());
                    Matrix m = new Matrix();
                    m.setScale(sc, sc);
                    m.postTranslate(cx - b.getWidth() * sc / 2f, cy - b.getHeight() * sc / 2f);
                    sh.setLocalMatrix(m);
                    shCache = sh;
                }
                p.setShader(shCache);
                cv.drawRoundRect(cx - r, cy - r, cx + r, cy + r, rad, rad, p);
                p.setShader(null);
            } else {
                int acc = 0xFF5B6CFF;
                try { acc = Nv110W.accent() | 0xFF000000; } catch (Throwable ignored) {}
                p.setShader(null);
                p.setColor(acc);
                cv.drawRoundRect(cx - r, cy - r, cx + r, cy + r, rad, rad, p);
                tp.setColor(Nv111.on(acc));
                tp.setTextSize(r * 1.0f);
                String s = initial(forName != null ? forName : name());
                Rect bb = new Rect();
                tp.getTextBounds(s, 0, s.length(), bb);
                cv.drawText(s, cx, cy - bb.exactCenterY(), tp);
            }
            if (f) Nv113.drawFrame(cv, getContext(), square, fr);
            if (forName != null && online) {
                float dr = r * 0.22f;
                float dx = cx + r * 0.72f, dy = cy + r * 0.72f;
                p.setShader(null); p.setColor(0xFFFFFFFF); cv.drawCircle(dx, dy, dr * 1.35f, p);
                p.setColor(0xFF3BD16F); cv.drawCircle(dx, dy, dr, p);
            }
        }
    }

    // ================================================================== hotspot in the window decor
    /** Makes src tappable even when an invisible Compose layer covers it. */
    static void hot(final View src, final Runnable onTap) { hot(src, onTap, null); }

    /** Screen gate for a hotspot: true = the hotspot's own screen is the current one (1.06 vc43). */
    public interface Gate { boolean ok(); }

    /**
     * 1.06 vc43 lib: every hotspot acts only while its own screen is the current NavHost back-stack entry. Without an
     * explicit gate the entry that is on top when src attaches is remembered (same pattern as Nv140UiTile.onBeranda),
     * so Beranda hotspots (foto, api, ✦) can never take taps meant for Perpustakaan (jam) or any other screen.
     */
    static void hot(final View src, final Runnable onTap, final Gate gate) {
        src.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            Hot h;
            final ViewTreeObserver.OnPreDrawListener pd = new ViewTreeObserver.OnPreDrawListener() {
                public boolean onPreDraw() { if (h != null) h.follow(); return true; }
            };
            public void onViewAttachedToWindow(View v) {
                try {
                    Activity a = act(v.getContext());
                    if (a == null) return;
                    ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
                    h = new Hot(a, src, onTap);
                    h.gate = gate;
                    h.entry = Nv143LbSheets.topId();
                    decor.addView(h, new FrameLayout.LayoutParams(1, 1, Gravity.TOP | Gravity.START));
                    v.getViewTreeObserver().addOnPreDrawListener(pd);
                    h.follow();
                } catch (Throwable t) { Log.w(TAG, "112 hot attach", t); }
            }
            public void onViewDetachedFromWindow(View v) {
                try {
                    v.getViewTreeObserver().removeOnPreDrawListener(pd);
                    if (h != null) { ViewGroup pa = (ViewGroup) h.getParent(); if (pa != null) pa.removeView(h); }
                } catch (Throwable t) { Log.w(TAG, "112 hot detach", t); }
                h = null;
            }
        });
    }

    static Activity act(Context c) {
        while (c instanceof android.content.ContextWrapper) {
            if (c instanceof Activity) return (Activity) c;
            c = ((android.content.ContextWrapper) c).getBaseContext();
        }
        return null;
    }

    static final class Hot extends View {
        final View src; final Runnable tap;
        final int[] xy = new int[2];
        final Rect vis = new Rect();
        boolean down;
        Gate gate;            // 1.06 vc43: explicit screen check (optional)
        String entry;         // 1.06 vc43: back-stack entry id of src's screen (learned at attach)
        Hot(Context c, View src, Runnable tap) { super(c); this.src = src; this.tap = tap; }

        void follow() {
            if (!src.isAttachedToWindow()) return;
            src.getLocationInWindow(xy);
            int w = src.getWidth(), hh = src.getHeight();
            ViewGroup.LayoutParams lp = getLayoutParams();
            if (lp != null && (lp.width != w || lp.height != hh) && w > 0 && hh > 0) { lp.width = w; lp.height = hh; setLayoutParams(lp); }
            setTranslationX(xy[0]);
            setTranslationY(xy[1]);
            if (entry == null && gate == null && src.isShown()) { try { entry = Nv143LbSheets.topId(); } catch (Throwable ignored) {} }
        }

        boolean usable() {
            if (!(src.isAttachedToWindow() && src.isShown() && src.getGlobalVisibleRect(vis) && vis.height() > src.getHeight() / 2)) return false;
            if (!ownScreen()) return false;
            if (sheetOpen()) { Nv143LbSheets.logBlocked(); return false; }
            return true;
        }

        boolean ownScreen() {
            try {
                if (gate != null) return gate.ok();
                String cur = Nv143LbSheets.topId();
                if (entry == null) return true;   // nav controller not known yet (learned in follow() while src draws)
                return cur == null || cur.equals(entry);
            } catch (Throwable t) { return true; }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (!usable()) return false;
                    down = true; src.setPressed(true); return true;
                case MotionEvent.ACTION_UP:
                    boolean in = e.getX() >= 0 && e.getY() >= 0 && e.getX() <= getWidth() && e.getY() <= getHeight();
                    src.setPressed(false);
                    if (down && in) { try { tap.run(); } catch (Throwable t) { Log.w(TAG, "112 hot tap", t); } }
                    down = false; return true;
                case MotionEvent.ACTION_CANCEL:
                    src.setPressed(false); down = false; return true;
                default: return down;
            }
        }
    }

    // ================================================================== (12) Home avatar inside LargeTitleHeaderGreeting (Box)
    static final Function1 HA_FACTORY = new Function1() { public Object invoke(Object o) { return homeView((Context) o); } };
    static final Function1 HA_UPDATE = new Function1() { public Object invoke(Object o) { try { ((View) o).invalidate(); } catch (Throwable ignored) {} try { Nv134.maybeCard(); } catch (Throwable ignored) {} return Unit.INSTANCE; } };

    /** Inserted after the greeting Text, inside the header Box. */
    public static void homeAvatar(Composer composer) {
        GapComposer g = (GapComposer) composer;
        g.startReplaceGroup(0x4e563135);
        try {
            AndroidView_androidKt.AndroidView(HA_FACTORY, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), HA_UPDATE, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "112 home avatar", t); }
        g.end(false);
    }

    static View homeView(final Context c) {
        FrameLayout f = new FrameLayout(c);
        try { f.addView(Nv134.greetView(c), new FrameLayout.LayoutParams(-1, -1)); } catch (Throwable t134) { Log.w(TAG, "134 greet", t134); }   // 1.22 vc33 task 7
        final Round r = new Round(c, false);
        float dn = c.getResources().getDisplayMetrics().density;
        int s = Math.round(38 * dn);
        boolean fr = false;
        try { fr = Nv113.frameOn(); Nv113.start(c); } catch (Throwable ignored) {}
        FrameLayout.LayoutParams lp = fr ? new FrameLayout.LayoutParams(Math.round(76 * dn), Math.round(56 * dn), Gravity.END | Gravity.CENTER_VERTICAL)
                : new FrameLayout.LayoutParams(s, s, Gravity.END | Gravity.CENTER_VERTICAL);
        lp.rightMargin = Math.round(4 * c.getResources().getDisplayMetrics().density);
        f.addView(r, lp);
        try { Nv142AiUi.attachHome(c, f, lp.width, lp.rightMargin); } catch (Throwable t142) { Log.w(TAG, "142 ai star", t142); }   // 1.05 vc42 AI: ✦ left of the photo (api · ✦ · foto)
        try { Nv139Home.attach(c, f, lp.width, lp.rightMargin); } catch (Throwable t139) { Log.w(TAG, "139 home flame", t139); }   // 1.02 vc39 home: big flame + days left of the photo
        try { Nv140UiTile.attach(c, f); } catch (Throwable t140) { Log.w(TAG, "140 yt tile", t140); }   // 1.03 vc40 ui: floating YouTube tile on Beranda (left)
        r.setContentDescription(Nv105T.t("ak112_title"));
        final Runnable open = new Runnable() { public void run() { Nv122Id.tapAvatar(c, new Runnable() { public void run() { openAkun(c); } }); } };   // 1.22 vc30: no name yet -> "Ketik namamu"
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open.run(); } });
        hot(r, open);
        return f;
    }

    static void openAkun(Context c) {
        try {
            Intent i = new Intent(c, Nv112Akun.class);
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable t) { Log.w(TAG, "112 open akun", t); }
    }
}
