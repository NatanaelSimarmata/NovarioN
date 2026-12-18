package com.novarion.app.nv;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.foundation.lazy.LazyListIntervalContent;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.media3.exoplayer.offline.Download;
import androidx.navigation.NavBackStackEntry;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.DownloadUtil;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function3;

/**
 * NovarioN 1.07 vc44 worker "off" — offline mode (Nova: "Gw juga mau offline").
 * A. themed "Offline" pill (window decor of MainActivity), "Kembali online" flash, ConnectivityManager default-network callback.
 * B. Beranda "Tersedia offline" shelf (LazyList item, only visible while offline) + Perpustakaan Unduhan tile ring.
 * C. friendly "Kamu sedang offline" card on online-only pages (route from NavDestination.toString()).
 * Nothing is removed: every view is extra and invisible while online.
 */
public final class Nv144Of {
    private Nv144Of() {}

    static final String TAG = "Nv144Of";

    static {
        Nv105T.p("of144_offline", "Offline", "Offline", "Hors ligne", "Offline", "オフライン", "離線");
        Nv105T.p("of144_back", "Back online", "Kembali online", "De nouveau en ligne", "Újra online", "オンラインに戻りました", "已恢復連線");
        Nv105T.p("of144_title", "You're offline", "Kamu sedang offline", "Tu es hors ligne", "Offline vagy", "オフラインです", "你目前離線");
        Nv105T.p("of144_sub", "This page needs the internet. Songs you downloaded still play.", "Halaman ini butuh internet. Lagu yang sudah diunduh tetap bisa kamu putar.",
                "Cette page a besoin d'internet. Les titres téléchargés restent lisibles.", "Ehhez az oldalhoz internet kell. A letöltött dalok továbbra is szólnak.",
                "このページにはインターネットが必要です。ダウンロードした曲は再生できます。", "此頁面需要網路。已下載的歌曲仍可播放。");
        Nv105T.p("of144_open", "Open Downloads", "Buka Unduhan", "Ouvrir les téléchargements", "Letöltések megnyitása", "ダウンロードを開く", "開啟下載");
        Nv105T.p("of144_shuffle", "Shuffle", "Putar acak", "Aléatoire", "Keverés", "シャッフル", "隨機播放");
        Nv105T.p("of144_none", "No downloaded songs yet. Download songs while online to play them without internet.",
                "Belum ada lagu yang diunduh. Unduh lagu saat online supaya bisa diputar tanpa internet.",
                "Aucun titre téléchargé. Télécharge des titres en ligne pour les écouter sans internet.",
                "Még nincs letöltött dal. Tölts le dalokat online, hogy internet nélkül is szóljanak.",
                "ダウンロードした曲はまだありません。オンライン中にダウンロードすると、ネットなしで再生できます。",
                "尚無已下載的歌曲。連線時下載歌曲，即可離線播放。");
        Nv105T.p("of144_shelf", "Available offline", "Tersedia offline", "Disponible hors ligne", "Offline elérhető", "オフラインで利用可能", "可離線播放");
        Nv105T.p("of144_n", "%d songs", "%d lagu", "%d titres", "%d dal", "%d 曲", "%d 首歌曲");
        Nv105T.p("of144_all", "Play all (shuffle)", "Putar semua (acak)", "Tout lire (aléatoire)", "Összes lejátszása (keverve)", "すべて再生（シャッフル）", "全部播放（隨機）");
        Nv105T.p("of144_see", "See all", "Lihat semua", "Tout voir", "Összes", "すべて表示", "查看全部");
        Nv105T.p("of144_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("of144_pill_cd", "Offline. Open Downloads", "Offline. Buka Unduhan", "Hors ligne. Ouvrir les téléchargements", "Offline. Letöltések megnyitása", "オフライン。ダウンロードを開く", "離線。開啟下載");
        Nv105T.p("of144_q", "Offline songs", "Lagu offline", "Titres hors ligne", "Offline dalok", "オフラインの曲", "離線歌曲");
        Nv105T.p("of144_noplayer", "Player not ready yet, try again", "Pemutar belum siap, coba lagi", "Le lecteur n'est pas prêt, réessaie", "A lejátszó még nem kész, próbáld újra", "プレーヤーの準備ができていません。もう一度お試しください", "播放器尚未就緒，請再試一次");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== state
    static final Nv144OfPure.Ind IND = new Nv144OfPure.Ind();
    static volatile boolean inited;
    static volatile boolean lastOff;          // confirmed offline (after debounce)
    static ConnectivityManager CM;
    static final CopyOnWriteArrayList<Runnable> LISTENERS = new CopyOnWriteArrayList<Runnable>();
    static WeakReference<Overlay> OVER = new WeakReference<Overlay>(null);
    static boolean ticking;
    static int resumed;   // main thread
    static String dismissedEntry;

    /** true while the phone has been without internet for at least 1.5 s. Main thread or any thread (read only). */
    public static boolean isOffline() { return lastOff; }

    /** Called from NvHooks.onInit (patch144_off.py), right after Nv105.init. Never throws. */
    public static void init(Context c) {
        if (inited || c == null) return;
        inited = true;
        try {
            final Context app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
            CM = (ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE);
            boolean on = nowOnline();
            IND.net(true, 0);      // start "online"; a real offline start is reported below with the debounce
            if (!on) onNet(false);
            if (CM != null) CM.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network n) { post(); }
                @Override public void onLost(Network n) { post(); }
                @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities nc) { post(); }
                @Override public void onUnavailable() { post(); }
            });
            Application ap = app instanceof Application ? (Application) app : (c instanceof Activity ? ((Activity) c).getApplication() : null);
            if (c instanceof Activity) attach((Activity) c);   // its onResume follows and starts the ticks
            try { Nv146FxSr.init(c); } catch (Throwable t) { Log.w(TAG, "146 sr", t); }   // 1.09 vc46 fx: offline search results card
            try { Nv153FixDl.kick(); } catch (Throwable t) { Log.w(TAG, "153 dl", t); }   // 1.23 r2 task 17: heal real downloads once
            try { Nv153FixArt.kick(15000); } catch (Throwable t) { Log.w(TAG, "153 art", t); }   // 1.23 r2 task 23: artist id/photo repair
            if (ap != null) ap.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity a, Bundle b) {}
                public void onActivityStarted(Activity a) {}
                public void onActivityResumed(Activity a) { resumed++; attach(a); post(); }
                public void onActivityPaused(Activity a) { if (resumed > 0) resumed--; }
                public void onActivityStopped(Activity a) {}
                public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                public void onActivityDestroyed(Activity a) { Overlay o = OVER.get(); if (o != null && o.act.get() == a) OVER = new WeakReference<Overlay>(null); }
            });
        } catch (Throwable t) { Log.w(TAG, "init", t); }
    }

    static boolean nowOnline() {
        try {
            ConnectivityManager cm = CM;
            if (cm == null) return true;
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities nc = cm.getNetworkCapabilities(n);
            return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Throwable t) { return true; }   // unknown -> never claim offline
    }

    static void post() {
        NvUtil.MAIN.post(new Runnable() { public void run() { onNet(nowOnline()); } });
    }

    /** Main thread. */
    static void onNet(boolean on) {
        IND.net(on, SystemClock.elapsedRealtime());
        kick();
    }

    static void kick() {
        if (ticking) return;
        ticking = true;
        NvUtil.MAIN.post(TICK);
    }

    static final Runnable TICK = new Runnable() { public void run() {
        ticking = false;
        long now = SystemClock.elapsedRealtime();
        int mode = IND.mode(now);
        boolean off = mode == Nv144OfPure.OFFLINE;
        if (off != lastOff) {
            lastOff = off;
            for (Runnable r : LISTENERS) { try { r.run(); } catch (Throwable t) { Log.w(TAG, "listener", t); } }
        }
        try { Overlay o = OVER.get(); if (o != null) o.update(mode); } catch (Throwable t) { Log.w(TAG, "overlay", t); }
        // keep ticking while offline / flashing, but only while a screen of the app is in front (no work in background)
        if ((!IND.online || mode != Nv144OfPure.HIDDEN) && resumed > 0) {
            ticking = true;
            NvUtil.MAIN.postDelayed(this, 500);
        }
    }};

    static void listen(final View v, final Runnable r) {
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View x) { if (!LISTENERS.contains(r)) LISTENERS.add(r); r.run(); }
            public void onViewDetachedFromWindow(View x) { LISTENERS.remove(r); }
        });
    }

    // ================================================================== theme
    static int card(Context c) { return Nv111.cardArgb(dark(c) ? 0xFF24282E : 0xFFE6E8EC); }
    static int page(Context c) { return Nv111.pageArgb(dark(c) ? 0xFF101018 : 0xFFF4F4F4); }
    static boolean dark(Context c) { try { return NvUtil.dark(c); } catch (Throwable t) { return true; } }
    static int acc() { try { return Nv110W.accent() | 0xFF000000; } catch (Throwable t) { return 0xFF8A5CFF; } }
    static int line(int card) { return Nv111.lum(card) < 0.5f ? 0x26FFFFFF : 0x1A000000; }

    static GradientDrawable box(Context c, int fill, float r, int stroke, float sw) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(fill);
        g.setCornerRadius(dp(c, r));
        if (stroke != 0) g.setStroke(Math.max(1, dp(c, sw)), stroke);
        return g;
    }

    static TextView tv(Context c, String s, float sp, int col, boolean bold, boolean one) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(col);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        if (one) { t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END); }
        return t;
    }

    static TextView button(Context c, String s, boolean filled) {
        int a = acc(), cd = card(c);
        TextView b = tv(c, s, 14f, filled ? Nv111.on(a) : Nv111.on(cd), true, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 16), dp(c, 9), dp(c, 16), dp(c, 9));
        b.setBackground(filled ? box(c, a, 20, 0, 0) : box(c, cd, 20, a, 1.2f));
        b.setClickable(true);
        return b;
    }

    /** Small "no signal" glyph: cloud-ish circle with a slash, in the given colour. */
    static final class Glyph extends View {
        final int col; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(Context c, int col) { super(c); this.col = col; }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h), cx = w / 2f, cy = h / 2f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(col);
            p.setStrokeWidth(s * 0.09f);
            for (int i = 1; i <= 3; i++) {     // wifi arcs
                float r = s * 0.13f * i;
                cv.drawArc(cx - r, cy + s * 0.18f - r, cx + r, cy + s * 0.18f + r, 225, 90, false, p);
            }
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(cx, cy + s * 0.2f, s * 0.06f, p);
            p.setStyle(Paint.Style.STROKE);
            cv.drawLine(cx - s * 0.36f, cy - s * 0.3f, cx + s * 0.36f, cy + s * 0.34f, p);
        }
    }

    // ================================================================== actions
    static Activity act(Context c) {
        Context x = c;
        for (int i = 0; i < 8 && x instanceof android.content.ContextWrapper; i++) {
            if (x instanceof Activity) return (Activity) x;
            x = ((android.content.ContextWrapper) x).getBaseContext();
        }
        try { return NvCtx.activity(); } catch (Throwable t) { return null; }
    }

    static void openDownloads(Context c) {
        try { Nv120Pl.openDownloaded(act(c)); } catch (Throwable t) { Log.w(TAG, "open downloads", t); }
    }

    public interface Rows { void got(List<Nv120.Row> rows); }

    /** Downloaded songs (same source as the Unduhan page), only complete Media3 downloads when the index is known. Callback on main. */
    static void loadDownloaded(final Rows cb) {
        Nv120.IO.execute(new Runnable() { public void run() {
            List<Nv120.Row> out = new ArrayList<Nv120.Row>();
            try {
                List<Nv120.Row> rows = Nv120.downloadedRows();
                Set<String> done = completed();
                List<String> ids = new ArrayList<String>();
                for (Nv120.Row r : rows) ids.add(r.id);
                Set<String> keep = new HashSet<String>(Nv144OfPure.completeOnly(ids, done));
                for (Nv120.Row r : rows) if (r.id != null && keep.contains(r.id)) out.add(r);
                // 1.23 r2 task 17: songs fully cached by playback (not downloads) are offline-playable too -> listed here only
                try {
                    Set<String> have = new HashSet<String>();
                    for (Nv120.Row r : out) have.add(r.id);
                    for (Nv120.Row r : Nv153FixDl.cachedRows(100)) if (r.id != null && have.add(r.id)) out.add(r);
                } catch (Throwable t) { Log.w(TAG, "153 cached rows", t); }
            } catch (Throwable t) { Log.w(TAG, "load downloaded", t); }
            final List<Nv120.Row> res = out;
            NvUtil.MAIN.post(new Runnable() { public void run() { try { cb.got(res); } catch (Throwable t) { Log.w(TAG, "rows cb", t); } } });
        }});
    }

    /** Ids of COMPLETED (state 3) Media3 downloads; null = index not available (keep every row). */
    static Set<String> completed() {
        try {
            DownloadUtil u = Nv105Dl.util();
            if (u == null || u.downloadManager == null) return null;
            Set<String> s = new HashSet<String>();
            for (Object o : Nv119.all(u)) {
                Download d = (Download) o;
                if (d != null && d.request != null && d.state == 3 /* STATE_COMPLETED (constant stripped by R8) */) s.add(d.request.id);
            }
            return s;
        } catch (Throwable t) { return null; }
    }

    /** Plays the rows as a plain list queue (no network continuation). */
    static void play(final List<Nv120.Row> rows, final int start, final boolean shuffle) {
        if (rows == null || rows.isEmpty()) return;
        Nv120.IO.execute(new Runnable() { public void run() {
            final List<MediaMetadata> mds = Nv120.mds(rows);
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (Nv120.pc() == null) { NvUtil.toast(t("of144_noplayer")); return; }
                Nv120.playAll(t("of144_q"), mds, start, shuffle);
            }});
        }});
    }

    static void shuffleAll() {
        loadDownloaded(new Rows() { public void got(List<Nv120.Row> rows) {
            if (rows.isEmpty()) { NvUtil.toast(t("of144_none")); return; }
            play(rows, 0, true);
        }});
    }

    // ================================================================== A + C: decor overlay (pill + page card)
    static void attach(Activity a) {
        try {
            if (a == null || !"com.metrolist.music.MainActivity".equals(a.getClass().getName())) return;
            Overlay o = OVER.get();
            if (o != null && o.act.get() == a && o.pill.getParent() != null) return;
            ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
            o = new Overlay(a);
            FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            pl.topMargin = statusBar(a) + dp(a, 4);
            decor.addView(o.pill, pl);
            FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            cl.leftMargin = dp(a, 14); cl.rightMargin = dp(a, 14);
            cl.bottomMargin = navBar(a) + dp(a, 152);   // above bottom navigation + mini player
            decor.addView(o.card, cl);
            o.baseBottom = cl.bottomMargin;
            // 1.08 vc45 fx: re-place the card as soon as the keyboard opens/closes (search typing hid it before)
            final Overlay fo = o;
            decor.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                public void onGlobalLayout() { try { if (OVER.get() == fo && fo.imeChanged()) fo.update(IND.mode(SystemClock.elapsedRealtime())); } catch (Throwable ignored) {} }
            });
            OVER = new WeakReference<Overlay>(o);
            o.update(IND.mode(SystemClock.elapsedRealtime()));
        } catch (Throwable t) { Log.w(TAG, "attach", t); }
    }

    static int statusBar(Context c) {
        try { int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android"); return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 24); }
        catch (Throwable t) { return dp(c, 24); }
    }

    static int navBar(Context c) {
        try { int id = c.getResources().getIdentifier("navigation_bar_height", "dimen", "android"); return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 48); }
        catch (Throwable t) { return dp(c, 48); }
    }

    /** Current NavHost entry: {route, id}. */
    static String[] current() {
        try {
            NavBackStackEntry e = Nv143LbSheets.top();
            if (e == null) return new String[]{null, null};
            return new String[]{Nv144OfPure.routeOf(String.valueOf(e.destination)), e.id};
        } catch (Throwable t) { return new String[]{null, null}; }
    }

    static final class Overlay {
        final WeakReference<Activity> act;
        final LinearLayout pill; final TextView pillT; final View dot;
        final LinearLayout card; final TextView cardSub; final TextView cardShuffle;
        int lastMode = -1; String cardEntry; int themeKey;
        int baseBottom, lastIme = -1;   // 1.08 vc45 fx: card bottom margin without keyboard / last keyboard height seen

        /** Keyboard height (px) over the window; 0 = hidden. Edge-to-edge window: the IME covers the bottom of the decor. */
        int ime() {
            try {
                Activity a = act.get();
                if (a == null) return 0;
                View d = a.getWindow().getDecorView();
                android.view.WindowInsets wi = d.getRootWindowInsets();
                if (wi == null) return 0;
                if (android.os.Build.VERSION.SDK_INT >= 30) return wi.getInsets(android.view.WindowInsets.Type.ime()).bottom;
                int b = wi.getSystemWindowInsetBottom();
                return b > navBar(a) * 2 ? b : 0;   // pre-R: only a big bottom inset is a keyboard
            } catch (Throwable t) { return 0; }
        }

        boolean imeChanged() { return ime() != lastIme; }

        /** Card above the keyboard while it is open (Cari: typing), else above bottom nav + mini player. */
        void place() {
            int ime = ime();
            Activity a = act.get();
            if (a == null) return;
            if (lastIme == 0 && ime > 0 && card.getVisibility() != View.VISIBLE) dismissedEntry = null;   // new search: show again after ✕
            lastIme = ime;
            int want = Nv145FxPure.cardBottom(ime, baseBottom, dp(a, 10));
            ViewGroup.LayoutParams lp = card.getLayoutParams();
            if (lp instanceof FrameLayout.LayoutParams && ((FrameLayout.LayoutParams) lp).bottomMargin != want) {
                ((FrameLayout.LayoutParams) lp).bottomMargin = want;
                card.setLayoutParams(lp);
            }
        }

        Overlay(final Activity a) {
            act = new WeakReference<Activity>(a);
            pill = new LinearLayout(a);
            pill.setGravity(Gravity.CENTER_VERTICAL);
            pill.setPadding(dp(a, 10), dp(a, 4), dp(a, 12), dp(a, 4));
            dot = new View(a);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(a, 8), dp(a, 8));
            dl.rightMargin = dp(a, 6);
            pill.addView(dot, dl);
            pillT = tv(a, t("of144_offline"), 12.5f, 0xFFFFFFFF, true, true);
            pill.addView(pillT);
            pill.setVisibility(View.GONE);
            pill.setElevation(dp(a, 6));
            pill.setContentDescription(t("of144_pill_cd"));
            pill.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (lastOff) openDownloads(v.getContext()); } });

            card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(a, 16), dp(a, 14), dp(a, 12), dp(a, 14));
            card.setElevation(dp(a, 8));
            card.setClickable(true);   // taps on the card never fall through to the page below
            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(new Glyph(a, acc()), new LinearLayout.LayoutParams(dp(a, 30), dp(a, 30)));
            TextView title = tv(a, t("of144_title"), 16f, 0xFFFFFFFF, true, true);
            title.setTag("fg");
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 10);
            top.addView(title, tl);
            TextView x = tv(a, "\u2715", 15f, 0xB3FFFFFF, false, true);
            x.setTag("fg2");
            x.setGravity(Gravity.CENTER);
            x.setContentDescription(t("of144_close"));
            x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dismissedEntry = cardEntry; card.setVisibility(View.GONE); kick(); } });
            top.addView(x, new LinearLayout.LayoutParams(dp(a, 36), dp(a, 36)));
            card.addView(top);
            cardSub = tv(a, t("of144_sub"), 13f, 0xCCFFFFFF, false, false);
            cardSub.setTag("fg2");
            cardSub.setPadding(dp(a, 2), dp(a, 6), dp(a, 8), dp(a, 10));
            card.addView(cardSub);
            LinearLayout btns = new LinearLayout(a);
            TextView open = button(a, t("of144_open"), true);
            open.setTag("btn1");
            open.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openDownloads(v.getContext()); } });
            btns.addView(open, new LinearLayout.LayoutParams(-2, -2));
            cardShuffle = button(a, "\u21C4  " + t("of144_shuffle"), false);
            cardShuffle.setTag("btn2");
            cardShuffle.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { shuffleAll(); } });
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2); sl.leftMargin = dp(a, 10);
            btns.addView(cardShuffle, sl);
            card.addView(btns);
            card.setVisibility(View.GONE);
        }

        void theme() {
            Context c = pill.getContext();
            int cd = card(c), a = acc();
            int key = cd * 31 + a;
            if (key == themeKey) return;
            themeKey = key;
            int fg = Nv111.on(cd), fg2 = Nv111.onV(cd);
            pill.setBackground(box(c, cd, 14, Nv111.mix(cd, a, 0.6f), 1.2f));
            pillT.setTextColor(fg);
            card.setBackground(box(c, cd, 20, Nv111.mix(cd, a, 0.45f), 1.2f));
            recolor(card, fg, fg2, a, cd);
        }

        void recolor(ViewGroup g, int fg, int fg2, int a, int cd) {
            for (int i = 0; i < g.getChildCount(); i++) {
                View v = g.getChildAt(i);
                Object tag = v.getTag();
                if (v instanceof TextView) {
                    TextView t = (TextView) v;
                    if ("fg".equals(tag)) t.setTextColor(fg);
                    else if ("fg2".equals(tag)) t.setTextColor(fg2);
                    else if ("btn1".equals(tag)) { t.setTextColor(Nv111.on(a)); t.setBackground(box(t.getContext(), a, 20, 0, 0)); }
                    else if ("btn2".equals(tag)) { t.setTextColor(fg); t.setBackground(box(t.getContext(), cd, 20, a, 1.2f)); }
                } else if (v instanceof ViewGroup) recolor((ViewGroup) v, fg, fg2, a, cd);
            }
        }

        void update(int mode) {
            Activity a = act.get();
            if (a == null) return;
            theme();
            try { place(); } catch (Throwable ignored) {}   // 1.08 vc45 fx
            boolean sheet = false;
            try { sheet = Nv112.sheetOpen(); } catch (Throwable ignored) {}
            String[] cur = mode == Nv144OfPure.OFFLINE ? current() : new String[]{null, null};
            boolean wantCard = Nv144OfPure.cardWanted(mode == Nv144OfPure.OFFLINE, cur[0], cur[1], dismissedEntry, sheet);
            // 1.09 vc46 fx: a results page whose search did not load belongs to the centred card (Nv146FxSr) -> one card only
            boolean centre = false;
            try { centre = Nv146FxSr.centerShown(); if (wantCard && Nv146FxPure.isResults(cur[0]) && Nv146FxSr.ownsPage()) wantCard = false; } catch (Throwable ignored) {}
            if (wantCard && (card.getVisibility() != View.VISIBLE || !eq(cardEntry, cur[1]))) {
                cardEntry = cur[1];
                refreshCount();
            }
            boolean cardWas = card.getVisibility() == View.VISIBLE;
            card.setVisibility(wantCard ? View.VISIBLE : View.GONE);
            boolean wantPill = Nv144OfPure.pillWanted(mode, sheet, wantCard || centre);
            if (mode != lastMode) {
                lastMode = mode;
                boolean back = mode == Nv144OfPure.BACK;
                pillT.setText(t(back ? "of144_back" : "of144_offline"));
                GradientDrawable d = new Nv225Gd();
                d.setShape(GradientDrawable.OVAL);
                d.setColor(back ? 0xFF2ECC71 : 0xFFFF9F1C);
                dot.setBackground(d);
                pill.setClickable(!back);
            }
            boolean was = pill.getVisibility() == View.VISIBLE || cardWas;
            pill.setVisibility(wantPill ? View.VISIBLE : View.GONE);
            if ((wantPill || wantCard) && !was) { pill.bringToFront(); card.bringToFront(); }   // stay above views added later
        }

        void refreshCount() {
            loadDownloaded(new Rows() { public void got(List<Nv120.Row> rows) {
                boolean none = rows.isEmpty();
                cardSub.setText(none ? t("of144_sub") + "\n" + t("of144_none") : t("of144_sub"));
                cardShuffle.setVisibility(none ? View.GONE : View.VISIBLE);
            }});
        }
    }

    static boolean eq(String a, String b) { return a == null ? b == null : a.equals(b); }

    /** For other owners (YouTube mode / AI dialogs): the same themed "Kamu sedang offline" card as a plain View. */
    public static View offlineCard(final Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        int cd = card(c), a = acc();
        card.setBackground(box(c, cd, 20, line(cd), 1f));
        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(new Glyph(c, a), new LinearLayout.LayoutParams(dp(c, 30), dp(c, 30)));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(c, 10);
        top.addView(tv(c, t("of144_title"), 16f, Nv111.on(cd), true, true), tl);
        card.addView(top);
        TextView s = tv(c, t("of144_sub"), 13f, Nv111.onV(cd), false, false);
        s.setPadding(dp(c, 2), dp(c, 6), 0, dp(c, 10));
        card.addView(s);
        TextView open = button(c, t("of144_open"), true);
        open.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openDownloads(v.getContext()); } });
        card.addView(open, new LinearLayout.LayoutParams(-2, -2));
        return card;
    }

    // ================================================================== B: Beranda shelf (LazyList item)
    static final Function1 SHELF_FACTORY = new Function1() { public Object invoke(Object o) { return shelf((Context) o); } };
    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };
    static final ComposableLambdaImpl SHELF_ITEM = new ComposableLambdaImpl(true, 0x4e564401, new Function3() {
        public Object invoke(Object scope, Object composer, Object flags) {
            androidx.compose.ui.viewinterop.AndroidView_androidKt.AndroidView(SHELF_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    });

    /** HomeScreen LazyColumn content, right after the "novarion_streak" item (patch144_off.py). Always added; 0 height while online. */
    public static void homeItem(LazyListIntervalContent content) {
        try {
            if (content == null) return;
            content.item("nv144_offline_home", null, (Function3) (Object) SHELF_ITEM);
        } catch (Throwable t) { Log.w(TAG, "home item", t); }
    }

    static View shelf(final Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        final FrameLayout wrap = new FrameLayout(c);   // empty = 0 height
        final Runnable r = new Runnable() {
            boolean shown;
            public void run() {
                boolean off = lastOff;
                if (off == shown && (off ? wrap.getChildCount() > 0 : wrap.getChildCount() == 0)) return;
                shown = off;
                if (!off) { wrap.removeAllViews(); wrap.setPadding(0, 0, 0, 0); wrap.requestLayout(); return; }
                loadDownloaded(new Rows() { public void got(List<Nv120.Row> rows) {
                    if (!lastOff) return;
                    wrap.removeAllViews();
                    wrap.setPadding(dp(c, 16), dp(c, 6), dp(c, 16), dp(c, 10));
                    try { wrap.addView(shelfCard(c, rows), new FrameLayout.LayoutParams(-1, -2)); } catch (Throwable t) { Log.w(TAG, "shelf", t); }
                    wrap.requestLayout();
                }});
            }
        };
        listen(wrap, r);
        return wrap;
    }

    static View shelfCard(final Context c, final List<Nv120.Row> rows) {
        int cd = card(c), a = acc(), fg = Nv111.on(cd), fg2 = Nv111.onV(cd);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 14));
        col.setBackground(box(c, cd, 22, Nv111.mix(cd, a, 0.45f), 1.2f));
        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(new Glyph(c, a), new LinearLayout.LayoutParams(dp(c, 26), dp(c, 26)));
        LinearLayout ht = new LinearLayout(c);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.addView(tv(c, t("of144_shelf"), 17f, fg, true, true));
        ht.addView(tv(c, Nv105T.f("of144_n", rows.size()) + "  \u00B7  " + t("of144_offline"), 12.5f, fg2, false, true));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1f); hl.leftMargin = dp(c, 10);
        head.addView(ht, hl);
        if (!rows.isEmpty()) {
            TextView see = tv(c, t("of144_see") + "  \u203A", 13.5f, a, true, true);
            see.setPadding(dp(c, 8), dp(c, 6), 0, dp(c, 6));
            see.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openDownloads(v.getContext()); } });
            head.addView(see);
        }
        col.addView(head);
        if (rows.isEmpty()) {
            TextView none = tv(c, t("of144_none"), 13.5f, fg2, false, false);
            none.setPadding(0, dp(c, 10), 0, 0);
            col.addView(none);
            return col;
        }
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(c);
        final List<Nv120.Row> show = Nv144OfPure.head(rows, 20);
        for (int i = 0; i < show.size(); i++) {
            final int idx = i;
            Nv120.Row s = show.get(i);
            LinearLayout tile = new LinearLayout(c);
            tile.setOrientation(LinearLayout.VERTICAL);
            FrameLayout cov = new FrameLayout(c);
            cov.setBackground(box(c, Nv111.mix(cd, a, 0.25f), 14, 0, 0));
            cov.setClipToOutline(true);
            TextView note = tv(c, "\u266A", 30f, a, false, true);
            note.setGravity(Gravity.CENTER);
            cov.addView(note, new FrameLayout.LayoutParams(-1, -1));
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (s.thumb != null) try { NvUtil.image(iv, s.thumb, dp(c, 112)); } catch (Throwable ignored) {}
            cov.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            tile.addView(cov, new LinearLayout.LayoutParams(dp(c, 112), dp(c, 112)));
            TextView tt = tv(c, s.title, 13f, fg, true, true);
            tt.setPadding(0, dp(c, 6), 0, 0);
            tile.addView(tt, new LinearLayout.LayoutParams(dp(c, 112), -2));
            tile.addView(tv(c, s.artist == null ? "" : s.artist, 11.5f, fg2, false, true), new LinearLayout.LayoutParams(dp(c, 112), -2));
            tile.setClickable(true);
            tile.setContentDescription(s.title);
            tile.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { play(rows, idx, false); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(c, 10);
            row.addView(tile, lp);
        }
        hs.addView(row);
        LinearLayout.LayoutParams hsl = new LinearLayout.LayoutParams(-1, -2); hsl.topMargin = dp(c, 12);
        col.addView(hs, hsl);
        TextView all = button(c, "\u21C4  " + t("of144_all"), true);
        all.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { play(rows, 0, true); } });
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.topMargin = dp(c, 12);
        col.addView(all, al);
        return col;
    }

    // ================================================================== B: Perpustakaan Unduhan tile (prominent while offline)
    /** Called by Nv110Lib for the existing Unduhan tile (no second entry is added). */
    static void markLib(final View tile) {
        if (!(tile instanceof FrameLayout)) return;
        final FrameLayout w = (FrameLayout) tile;
        final Context c = w.getContext();
        listen(w, new Runnable() {
            TextView chip;
            public void run() {
                boolean off = lastOff;
                try {
                    if (off) {
                        GradientDrawable ring = new Nv225Gd();
                        ring.setCornerRadius(dp(c, 18));
                        ring.setStroke(dp(c, 2), acc());
                        ring.setColor(0x00000000);
                        w.setForeground(new InsetDrawable(ring, dp(c, 3), 0, dp(c, 3), 0));
                        if (chip == null) {
                            chip = tv(c, t("of144_offline"), 9.5f, Nv111.on(acc()), true, true);
                            chip.setPadding(dp(c, 5), dp(c, 1), dp(c, 5), dp(c, 1));
                            chip.setBackground(box(c, acc(), 8, 0, 0));
                            FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
                            cl.topMargin = dp(c, 5); cl.leftMargin = dp(c, 8);
                            w.addView(chip, cl);
                        }
                    } else {
                        w.setForeground(null);
                        if (chip != null) { w.removeView(chip); chip = null; }
                    }
                } catch (Throwable t) { Log.w(TAG, "lib tile", t); }
            }
        });
    }
}
