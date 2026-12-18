package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.ui.text.TextLayoutResult;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.ui.component.Material3SettingsGroupKt;
import com.metrolist.music.ui.component.Material3SettingsItem;
import com.metrolist.music.ui.screens.settings.SettingsSearchEntry;
import com.metrolist.music.utils.StreakRecoveries;
import com.metrolist.music.utils.StreakTier;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.22 vc33 (go-signal 2026-12-09 14:52, + task 10 at 15:18).
 *  (4) Runtutan: 7 flames (1/3/7/28/50/100/300 days) + hidden "no flame" tier 0; recoveries per flame session.
 *  (5) flame animations cut from Nova's video (assets nv134/flame_N.nvf, approved key), locked = greyscale.
 *  (6) White Holes (137 consecutive days, day 137·k, 08:08–18:08 in the locked timezone, trusted time),
 *      greeting card, award profile photo; Border Avatar renamed "Ultimate Supporter" (never translated).
 *      1.10 vc47 st: never auto-granted any more — "Klaim" button on the White Holes tile (claimHint/claim/grantWH);
 *      locked symbols swapped (Ultimate Supporter {!}/{!}/{∞}, White Holes [?]/[?]/[∞]); ∞-only "Atur runtutan (uji)".
 *  (7) Beranda: flame card gone, current flame drawn right after the greeting emoji.
 *  (8)(10) settings removed + locked, Pemutar dan audio regrouped, Tampilan Pemutar rows ordered.
 */
public final class Nv134 {
    private Nv134() {}

    static final String TAG = NvCtx.TAG;
    static final String WH = "White Holes", US = "Ultimate Supporter";   // never translated (Nova 14:13)

    static {
        Nv105T.p("g134_rare", "Rare achievements", "Pencapaian Langka", "Succès rares", "Ritka eredmények", "レアな実績", "稀有成就");
        Nv105T.p("g134_level", "Level %1$d · %2$d days", "Tingkat %1$d · %2$d hari", "Niveau %1$d · %2$d jours", "%1$d. szint · %2$d nap", "レベル %1$d · %2$d 日", "第 %1$d 級 · %2$d 天");
        Nv105T.p("g134_rec", "Recoveries: %1$d", "Pemulihan: %1$d", "Récupérations : %1$d", "Helyreállítás: %1$d", "回復: %1$d", "恢復：%1$d");
        Nv105T.p("g134_here", "You are here", "Kamu di sini", "Vous êtes ici", "Itt tartasz", "現在地", "你在這裡");
        Nv105T.p("g134_open", "Unlocked", "Terbuka", "Débloqué", "Feloldva", "解放済み", "已解鎖");
        Nv105T.p("g134_togo", "%1$d more days", "Tinggal %1$d hari lagi", "Encore %1$d jours", "Még %1$d nap", "あと %1$d 日", "還差 %1$d 天");
        Nv105T.p("g134_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("pf134_gallery", "Photo from gallery", "Foto dari galeri", "Photo de la galerie", "Fotó a galériából", "ギャラリーの写真", "相簿照片");
        Nv105T.p("pf134_award", "Pasang Penghargaan (White Holes)", "Pasang Penghargaan (White Holes)", "Pasang Penghargaan (White Holes)", "Pasang Penghargaan (White Holes)", "Pasang Penghargaan (White Holes)", "Pasang Penghargaan (White Holes)");
        Nv105T.p("pf134_award_off", "Turn off award photo", "Matikan foto penghargaan", "Désactiver la photo de récompense", "Díjfotó kikapcsolása", "受賞写真をオフ", "關閉獎勵頭像");
        Nv105T.p("pf134_initial", "First letter of name", "Huruf pertama nama", "Première lettre du nom", "A név első betűje", "名前の頭文字", "名字首字母");
        Nv105T.p("ps134_play", "Playback & sound", "Pemutaran & suara", "Lecture et son", "Lejátszás és hang", "再生とサウンド", "播放與聲音");
        Nv105T.p("ps134_queue", "Queue & autoplay", "Antrean & putar otomatis", "File d’attente et lecture auto", "Várólista és automatikus lejátszás", "キューと自動再生", "佇列與自動播放");
        Nv105T.p("ps134_look", "Player look", "Tampilan pemutar", "Aspect du lecteur", "Lejátszó megjelenése", "プレーヤーの見た目", "播放器外觀");
        Nv105T.p("ps134_ctrl", "Controls & devices", "Kontrol & perangkat", "Commandes et appareils", "Vezérlés és eszközök", "操作とデバイス", "控制與裝置");
        Nv105T.p("ap134_lang", "Language & content", "Bahasa & konten", "Langue et contenu", "Nyelv és tartalom", "言語とコンテンツ", "語言與內容");
    }

    static SharedPreferences prefs() { return NvCtx.prefs(); }
    static String t(String k) { return Nv105T.t(k); }

    // =================================================================== (4) tiers
    /** index 0 = no flame (0 days), 1..7 = the seven flames. */
    static final int[] DAYS = {0, 1, 3, 7, 28, 50, 100, 300};
    static final int[] REC = {0, 0, 1, 2, 3, 4, 5, 8};
    /** Old tier used for name resource + colours (old: 0 Sumbu 1 Kilau 2 Lilin 3 Gelombang 4 Cincin 5 Petir 6 Kristal 7 Badai 8 Mahkota 9 Phoenix). */
    static final int[] OLD = {0, 0, 1, 2, 3, 5, 6, 8};
    static final int WH_DAYS = 137;
    static final int INF = 999;

    /** End of StreakTiers.<clinit>: the 10 old tiers -> 8 entries (0 = none, 1..7 flames). */
    public static List tiers(List old) {
        try {
            if (old == null || old.size() < 9) return old;
            ArrayList<StreakTier> out = new ArrayList<StreakTier>(8);
            for (int i = 0; i < 8; i++) {
                StreakTier o = (StreakTier) old.get(OLD[i]);
                out.add(new StreakTier(i, DAYS[i], o.nameRes, o.outer, o.mid, o.core, o.glow, o.tongues, o.embers, o.halo));
            }
            return Collections.unmodifiableList(out);
        } catch (Throwable t) { Log.w(TAG, "134 tiers", t); return old; }
    }

    static int tierOf(int days) {
        int k = 0;
        for (int i = 0; i < DAYS.length; i++) if (days >= DAYS[i]) k = i;
        return k;
    }

    // =================================================================== (4) recoveries per flame session
    static volatile long[] DAYSET = new long[0];
    static volatile int lastQuota = 0, lastLeft = 0;
    /** 1.10 vc47 st: run length ending on RUN_DAY (0 = RUN_DAY not counted yet), RUN_DAY = the streak manager's today. */
    static volatile int RUN_TODAY = 0;
    static volatile long RUN_DAY = Long.MIN_VALUE;

    /** Before StreakRecoveries.left in the streak computation: listening days (epoch days). */
    public static void days(List l) {
        try {
            if (l == null) return;
            long[] a = new long[l.size()];
            int n = 0;
            for (Object o : l) if (o instanceof Number) a[n++] = ((Number) o).longValue();
            a = Arrays.copyOf(a, n);
            Arrays.sort(a);
            DAYSET = a;
        } catch (Throwable t) { Log.w(TAG, "134 days", t); }
    }

    static boolean has(long[] s, Set<Long> extra, long d) { return Arrays.binarySearch(s, d) >= 0 || extra.contains(d); }

    /** Run length ending at day e (listening days + recovered missed days). */
    static int runLen(long[] s, Set<Long> extra, long e) {
        int L = 0;
        while (has(s, extra, e - L) && L < 100000) L++;
        return L;
    }

    /** Replaces StreakRecoveries.left(entries, today). */
    public static int left(ArrayList entries, long today) {
        try {
            long[] s = DAYSET;
            Set<Long> rec = new HashSet<Long>();
            if (entries != null) for (Object o : entries) if (o instanceof StreakRecoveries.Entry) rec.add(((StreakRecoveries.Entry) o).missedDay);
            long e;
            if (has(s, rec, today)) e = today;
            else if (has(s, rec, today - 1)) e = today - 1;
            else if (has(s, rec, today - 2)) e = today - 2;   // yesterday missed: the run before it decides the quota
            else { lastQuota = 0; lastLeft = 0; RUN_TODAY = 0; RUN_DAY = today; try { lockedTz(); } catch (Throwable ignored) {} return 0; }
            int L = runLen(s, rec, e);
            long runStart = e - L + 1;
            int tier = tierOf(L);
            int quota = whOwned() ? INF : REC[tier];
            long reach = runStart + DAYS[tier] - 1;   // the day this flame was reached
            int used = 0;
            if (entries != null) for (Object o : entries) {
                if (!(o instanceof StreakRecoveries.Entry)) continue;
                StreakRecoveries.Entry en = (StreakRecoveries.Entry) o;
                if (en.usedOnDay >= reach && en.missedDay >= runStart) used++;
            }
            int left = Math.max(0, quota - used);
            lastQuota = quota; lastLeft = left;
            // 1.10 vc47 st (Nova 07:38): White Holes is never auto-granted; only remember the run ending today for "Klaim"
            RUN_TODAY = e == today ? L : 0; RUN_DAY = today;
            try { lockedTz(); } catch (Throwable ignored) {}
            return left;
        } catch (Throwable t) { Log.w(TAG, "134 left", t); return 0; }
    }

    /** Value of the "Pemulihan" stat (was "N/5"). */
    public static String recText(int left) {
        if (whOwned()) return "\u221E";
        return left + "/" + lastQuota;
    }

    // =================================================================== (5)(6) frame packs
    static final class Pack {
        int n, fps, w, h; int[] off; byte[] data; int base;
    }

    static final Map<String, Pack> PACKS = new HashMap<String, Pack>();
    static final LruCache<String, Bitmap> FR = new LruCache<String, Bitmap>(16 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };
    // r19-perf: drawPack runs per flame draw (Beranda chip+greet 15/s, gallery
    // 9 tiles 20/s, award avatar 20/s). pack() was a synchronized HashMap
    // contains+get and frame() built a "name#i" string + LruCache lookup,
    // twice per draw. Single-entry pack cache + direct-mapped frame cache
    // (validated by name+index+not-recycled) make the hot path lock-free;
    // misses fall through to the exact old code.
    static volatile String lastPackName;
    static volatile Pack lastPack;
    static final int FR_SLOTS = 32;
    static final String[] frName = new String[FR_SLOTS];
    static final int[] frIdx = new int[FR_SLOTS];
    static final Bitmap[] frBmp = new Bitmap[FR_SLOTS];

    static Pack pack(String name) {
        if (name != null && name.equals(lastPackName)) return lastPack;
        synchronized (Nv134.class) {
            Pack hit = packLocked(name);
            lastPackName = name; lastPack = hit;
            return hit;
        }
    }

    static Pack packLocked(String name) {
        if (PACKS.containsKey(name)) return PACKS.get(name);
        Pack p = null;
        try {
            Context c = NvCtx.ctx();
            InputStream in = c.getAssets().open("nv134/" + name);
            byte[] d;
            try { d = NvUtil.readAll(in); } finally { in.close(); }
            if (d.length > 12 && d[0] == 'N' && d[1] == 'V' && d[2] == 'F' && d[3] == '1') {
                p = new Pack();
                p.n = u16(d, 4); p.fps = u16(d, 6); p.w = u16(d, 8); p.h = u16(d, 10);
                p.off = new int[p.n + 1];
                for (int i = 0; i <= p.n; i++) p.off[i] = u32(d, 12 + 4 * i);
                p.base = 12 + 4 * (p.n + 1);
                p.data = d;
            }
        } catch (Throwable t) { Log.w(TAG, "134 pack " + name, t); }
        PACKS.put(name, p);
        return p;
    }

    static int u16(byte[] d, int i) { return (d[i] & 0xFF) | ((d[i + 1] & 0xFF) << 8); }
    static int u32(byte[] d, int i) { return (d[i] & 0xFF) | ((d[i + 1] & 0xFF) << 8) | ((d[i + 2] & 0xFF) << 16) | ((d[i + 3] & 0xFF) << 24); }

    static Bitmap frame(String name, Pack p, int i) {
        int slot = Nv170PerfPure.frameSlot(name, i, FR_SLOTS);   // r19-perf
        Bitmap cb = frBmp[slot];
        if (cb != null && frIdx[slot] == i && name.equals(frName[slot]) && !cb.isRecycled()) return cb;
        String k = name + "#" + i;
        Bitmap b = FR.get(k);
        if (b == null || b.isRecycled()) {
            try {
                b = BitmapFactory.decodeByteArray(p.data, p.base + p.off[i], p.off[i + 1] - p.off[i]);
                if (b != null) FR.put(k, b);
            } catch (Throwable t) { Log.w(TAG, "134 frame", t); }
        }
        if (b != null) { frName[slot] = name; frIdx[slot] = i; frBmp[slot] = b; }
        return b;
    }

    static final Paint FP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    static final ColorMatrixColorFilter GREY;
    static {
        ColorMatrix m = new ColorMatrix();
        m.setSaturation(0f);
        GREY = new ColorMatrixColorFilter(m);
    }

    /** Draws the looping pack into dst (crossfade between frames so 5 fps still moves smoothly). */
    static boolean drawPack(Canvas c, String name, RectF dst, boolean grey, int alpha) {
        Pack p = pack(name);
        if (p == null || p.n <= 0) return false;
        double t = (android.os.SystemClock.uptimeMillis() / 1000.0) * p.fps;
        int i = (int) (Math.floor(t) % p.n);
        float f = (float) (t - Math.floor(t));
        Bitmap a = frame(name, p, i), b = frame(name, p, (i + 1) % p.n);
        if (a == null) return false;
        synchronized (FP) {
            FP.setColorFilter(grey ? GREY : null);
            FP.setAlpha(Math.round(alpha * (b == null ? 1f : 1f - f)));
            c.drawBitmap(a, null, dst, FP);
            if (b != null) { FP.setAlpha(Math.round(alpha * f)); c.drawBitmap(b, null, dst, FP); }
            FP.setAlpha(255); FP.setColorFilter(null);
        }
        return true;
    }

    static RectF fit(float w, float h, float aspect, float scale) {
        float fw = w, fh = w / aspect;
        if (fh > h) { fh = h; fw = h * aspect; }
        fw *= scale; fh *= scale;
        return new RectF((w - fw) / 2f, (h - fh) / 2f, (w + fw) / 2f, (h + fh) / 2f);
    }

    /** From Nv110Flame.draw (FlameArt.draw everywhere: gallery, cards, share poster, widget). true = drawn. */
    public static boolean draw(Canvas c, float w, float h, StreakTier t, boolean lit, float ph) {
        try {
            if (c == null || t == null || w <= 0 || h <= 0) return false;
            int i = t.index;
            if (i < 0 || i > 7) return false;
            if (i == 0) return true;   // 0 days: no flame
            return drawPack(c, "flame_" + i + ".nvf", fit(w, h, 144f / 142f, 1.08f), !lit, lit ? 255 : 170);
        } catch (Throwable e) { Log.w(TAG, "134 draw", e); return false; }
    }

    /** White Hole animation in a circle (tile, profile photo, card). */
    // r19-perf: reused clip path + dst (award avatar redraws at 20/s);
    // main-thread draw only in practice, and FP-synchronised drawPack below
    // does not touch these. Poster/widget draws use drawPack directly.
    static final Path whClip = new Path();
    static final RectF whDst = new RectF();
    static void drawWhCircle(Canvas c, float cx, float cy, float r) {
        Pack p = pack("whitehole.nvf");
        if (p == null) return;
        int sv = c.save();
        whClip.rewind();
        whClip.addCircle(cx, cy, r, Path.Direction.CW);
        c.clipPath(whClip);
        whDst.set(cx - r, cy - r, cx + r, cy + r);
        drawPack(c, "whitehole.nvf", whDst, false, 255);
        c.restoreToCount(sv);
    }

    // =================================================================== (6) White Holes
    static boolean whOwned() { try { if (Nv137Guest.isGuest()) return false; /* 1.00 vc37 guest */ return prefs().getBoolean("nv134_wh", false); } catch (Throwable t) { return false; } }

    /** Timezone locked at the first start of this version (kept forever, restored from the account backup). */
    static String lockedTz() {
        SharedPreferences p = prefs();
        String z = p.getString("nv134_tz", null);
        if (z == null || z.isEmpty()) { z = TimeZone.getDefault().getID(); p.edit().putString("nv134_tz", z).apply(); }
        return z;
    }

    /** 0 = gallery photo / letter, 1 = White Holes award (owners only), 2 = first letter. */
    static int photoMode() { return prefs().getInt("nv134_pm", 0); }
    static void setPhotoMode(int m) { prefs().edit().putInt("nv134_pm", m).apply(); syncLater(); }
    public static boolean awardOn() { return whOwned() && photoMode() == 1; }
    public static boolean letterOnly() { return photoMode() == 2; }

    // 1.10 vc47 st (Nova 2026-12-11 07:38, all users): NO auto-grant. On an eligible day (unbroken run ending today = 137·k)
    // the White Holes tile shows "Klaim", active 08:08–18:08 in the locked timezone; the tap checks trusted time and grants.
    static volatile boolean claiming;

    /** Tile state: -1 = no Klaim, Nv147StPure.OK = active, BEFORE/AFTER/WRONG_DAY = disabled with the window text. */
    static int claimHint() {
        try {
            boolean g = Nv137Guest.isGuest();
            return Nv147StPure.hint(g, whOwned(), RUN_TODAY, RUN_DAY, lockedTz(), System.currentTimeMillis(), TimeZone.getDefault());
        } catch (Throwable t) { return -1; }
    }

    /** "Klaim" tapped: trusted time -> decision -> grant (same grant as before) + greeting card. done runs on MAIN. */
    static void claim(final Runnable done) {
        if (claiming) return;
        claiming = true;
        final int L = RUN_TODAY;
        NvUtil.NET.execute(new Runnable() { public void run() {
            int code;
            long srv = 0;
            try {
                srv = serverTime();
                code = Nv147StPure.claim(Nv137Guest.isGuest(), whOwned(), RUN_TODAY, RUN_DAY, srv, lockedTz(),
                        System.currentTimeMillis(), TimeZone.getDefault());
                if (code == Nv147StPure.OK) grantWH(srv, L);
            } catch (Throwable t) { Log.w(TAG, "147 claim", t); code = Nv147StPure.NO_TIME; }
            final int fc = code;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                claiming = false;
                try { if (fc != Nv147StPure.OK) Nv147St.claimToast(fc); } catch (Throwable ignored) {}
                try { if (done != null) done.run(); } catch (Throwable ignored) {}
            } });
        } });
    }

    /** The only White Holes grant (was the old automatic check on day 137): ∞ recoveries, award photo, greeting card. */
    static void grantWH(long srv, int L) {
        prefs().edit().putBoolean("nv134_wh", true).putBoolean("nv134_card", true).putInt("nv134_pm", 1)
                .putLong("nv134_wh_at", srv).apply();
        Log.i(TAG, "134 White Holes claimed on day " + L);
        syncLater();
        try { Nv147St.kick(); } catch (Throwable ignored) {}   // streak recompute -> recoveries quota ∞
        NvUtil.MAIN.post(new Runnable() { public void run() { maybeCard(); invalidateAvatars(); } });
    }

    /** Trusted time: HTTP Date header of Google (the app already talks to Google), never the device clock. */
    static long serverTime() {
        String[] urls = {"https://www.google.com/generate_204", "https://www.gstatic.com/generate_204"};
        for (String u : urls) {
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL(u).openConnection();
                h.setConnectTimeout(8000); h.setReadTimeout(8000); h.setUseCaches(false);
                h.setRequestMethod("GET");
                h.getResponseCode();
                long d = h.getDate();
                if (d > 0) return d;
            } catch (Throwable ignored) {
            } finally { try { if (h != null) h.disconnect(); } catch (Throwable ignored) {} }
        }
        return 0;
    }

    static void syncLater() {
        try {
            Nv114.SOC.execute(new Runnable() { public void run() { try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {} } });
        } catch (Throwable ignored) {}
    }

    static void invalidateAvatars() { try { Nv112.avatarChanged(); } catch (Throwable ignored) {} }

    /** Account backup (Nv116 private/{me}.set): owned flag, locked timezone, photo mode. */
    static void putSettings(org.json.JSONObject o) {
        try {
            if (whOwned()) o.put("wh", true);
            o.put("tz", lockedTz());
            o.put("pm", photoMode());
        } catch (Throwable ignored) {}
    }

    static void restoreSettings(org.json.JSONObject s, SharedPreferences.Editor e) {
        try {
            if (s.optBoolean("wh", false)) e.putBoolean("nv134_wh", true);
            String z = s.optString("tz", "");
            if (z.length() > 0) e.putString("nv134_tz", z);
            if (s.has("pm")) e.putInt("nv134_pm", s.optInt("pm", 0));
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ greeting card (once)
    static String cardText() {
        try {
            InputStream in = NvCtx.ctx().getAssets().open("nv134/wh_card.txt");
            try { return new String(NvUtil.readAll(in), "UTF-8"); } finally { in.close(); }
        } catch (Throwable t) { return ""; }
    }

    static volatile boolean cardShowing;

    static void maybeCard() {
        try {
            if (!whOwned() || !prefs().getBoolean("nv134_card", false) || cardShowing) return;
            Activity a = NvCtx.activity();
            if (a == null || a.isFinishing()) return;
            showCard(a);
        } catch (Throwable t) { Log.w(TAG, "134 card", t); }
    }

    static void showCard(final Activity a) {
        cardShowing = true;
        // 1.08 vc45 fx: card drawn like Nova's mockup (Nv145FxCard) + Bagikan for owners; old simple card = fallback
        try {
            if (Nv145FxCard.show(a, new Runnable() { public void run() { cardShowing = false; prefs().edit().putBoolean("nv134_card", false).apply(); } })) return;
        } catch (Throwable t) { Log.w(TAG, "145 card", t); }
        final Dialog d = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(a);
        sv.setBackgroundColor(0xFF05060C);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = dp(a, 24);
        col.setPadding(p, dp(a, 36), p, dp(a, 28));
        sv.addView(col);
        Anim wh = new Anim(a, Anim.WHITE_HOLE, 0);
        col.addView(wh, new LinearLayout.LayoutParams(dp(a, 200), dp(a, 200)));
        String txt = cardText();
        String title = txt, body = "";
        int nl = txt.indexOf('\n');
        if (nl > 0) { title = txt.substring(0, nl); body = txt.substring(nl + 1); }
        TextView tt = new TextView(a);
        tt.setText(title);
        tt.setTextColor(0xFFFFFFFF); tt.setTextSize(21f); tt.setTypeface(Typeface.DEFAULT_BOLD); tt.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2); tl.topMargin = dp(a, 18);
        col.addView(tt, tl);
        TextView bt = new TextView(a);
        bt.setText(body);
        bt.setTextColor(0xE6E9ECFF); bt.setTextSize(15f); bt.setLineSpacing(0, 1.25f);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 14);
        col.addView(bt, bl);
        TextView ok = new TextView(a);
        ok.setText(t("g134_close"));
        ok.setTextColor(0xFF05060C); ok.setTextSize(16f); ok.setTypeface(Typeface.DEFAULT_BOLD); ok.setGravity(Gravity.CENTER);
        ok.setPadding(dp(a, 28), dp(a, 12), dp(a, 28), dp(a, 12));
        GradientDrawable g = new Nv225Gd(); g.setColor(0xFFFFFFFF); g.setCornerRadius(dp(a, 24));
        ok.setBackground(g);
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-2, -2); ol.topMargin = dp(a, 26);
        col.addView(ok, ol);
        ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface x) { cardShowing = false; prefs().edit().putBoolean("nv134_card", false).apply(); }
        });
        d.setContentView(sv);
        try { d.show(); } catch (Throwable t) { cardShowing = false; }
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // =================================================================== animated view (tile / card / greeting)
    static final class Anim extends View {
        static final int FLAME = 0, WHITE_HOLE = 1, BORDER = 2;
        final int kind; int tier; boolean grey;
        String flameName; int flameTier = -1;   // r14-perf: cached pack name
        final RectF dst = new RectF();   // r19-perf: was fit() alloc per draw (9 tiles x 20/s)
        Anim(Context c, int kind, int tier) { super(c); this.kind = kind; this.tier = tier; }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            try {
                if (kind == WHITE_HOLE) drawWhCircle(c, w / 2f, h / 2f, Math.min(w, h) * 0.46f);
                else if (kind == BORDER) Nv113.drawSecret(c, w, h, true, (android.os.SystemClock.uptimeMillis() % 4000) / 4000f);
                else if (tier > 0) { if (tier != flameTier) { flameTier = tier; flameName = "flame_" + tier + ".nvf"; } float fw = w, fh = w / (144f / 142f); if (fh > h) { fh = h; fw = h * (144f / 142f); }   // fit(w,h,144/142,1) inline
                    dst.set((w - fw) / 2f, (h - fh) / 2f, (w + fw) / 2f, (h + fh) / 2f);
                    drawPack(c, flameName, dst, grey, grey ? 170 : 255); }
            } catch (Throwable ignored) {}
            if (isShown()) postInvalidateDelayed(Nv157Mode.frameDelay(50));   // r14-perf: Efisien half rate
        }
    }

    // =================================================================== (4)(6) gallery "Runtutan & Pencapaian"
    static final Function1 G_FACTORY = new Function1() { public Object invoke(Object o) { return new Gallery((Context) o); } };
    static final Function1 G_UPDATE = new Function1() { public Object invoke(Object o) { try { ((Gallery) o).bind(); } catch (Throwable ignored) {} return Unit.INSTANCE; } };

    /** Replaces the chunked FlameTile rows of FlameGallerySheet (title + subtitle above stay). */
    public static void gallery(Composer composer) {
        GapComposer g = (GapComposer) composer;
        g.startReplaceGroup(0x4e563134);
        try {
            AndroidView_androidKt.AndroidView(G_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), G_UPDATE, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "134 gallery", t); }
        g.end(false);
    }

    static final class Gallery extends LinearLayout {
        int boundDays = -1; boolean boundWh, boundSup, boundAdm; int boundClaim = -2;
        Gallery(Context c) { super(c); setOrientation(VERTICAL); }

        // 1.10 vc47 st: re-check every 15 s while shown (Klaim window opens/closes, streak changes after "Atur runtutan")
        final Runnable tick = new Runnable() { public void run() {
            if (!isAttachedToWindow()) return;
            try { bind(); } catch (Throwable ignored) {}
            NvUtil.MAIN.postDelayed(this, 15000);
        } };
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); NvUtil.MAIN.removeCallbacks(tick); NvUtil.MAIN.postDelayed(tick, 15000); }
        @Override protected void onDetachedFromWindow() { NvUtil.MAIN.removeCallbacks(tick); super.onDetachedFromWindow(); }
        void rebind() { boundDays = -1; bind(); }

        void bind() {
            int days = Nv112.streakDays();
            boolean wh = whOwned(), sup = Nv113.supporter();
            boolean adm = Nv147St.visible();
            int cl = claimHint();
            if (days == boundDays && wh == boundWh && sup == boundSup && adm == boundAdm && cl == boundClaim && getChildCount() > 0) return;
            boundDays = days; boundWh = wh; boundSup = sup; boundAdm = adm; boundClaim = cl;
            removeAllViews();
            Context c = getContext();
            int cur = tierOf(Nv112.streakTierDays(days));   // 269 Nova \u221E
            int gap = dp(c, 10);
            List all = null;
            try { all = com.metrolist.music.utils.StreakTiers.all; } catch (Throwable ignored) {}
            // flames 1..6: 2 columns x 3 rows
            for (int r = 0; r < 3; r++) {
                LinearLayout row = new LinearLayout(c);
                for (int k = 0; k < 2; k++) {
                    int i = 1 + r * 2 + k;
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                    if (k == 1) lp.leftMargin = gap;
                    row.addView(flameTile(c, i, cur, all, wh), lp);
                }
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = r == 0 ? dp(c, 6) : gap;
                addView(row, rl);
            }
            // Mahkota Emas alone, centred
            LinearLayout r4 = new LinearLayout(c);
            r4.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 0.5f));
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(0, -2, 1f); ml.leftMargin = gap / 2; ml.rightMargin = gap / 2;
            r4.addView(flameTile(c, 7, cur, all, wh), ml);
            r4.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 0.5f));
            LinearLayout.LayoutParams r4l = new LinearLayout.LayoutParams(-1, -2); r4l.topMargin = gap;
            addView(r4, r4l);
            // Pencapaian Langka
            TextView h = new TextView(c);
            h.setText(t("g134_rare"));
            h.setTextSize(18f); h.setTypeface(Typeface.DEFAULT_BOLD);
            h.setTextColor(Nv111.on(bg(c)));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2); hl.topMargin = dp(c, 22); hl.bottomMargin = dp(c, 4);
            addView(h, hl);
            LinearLayout r5 = new LinearLayout(c);
            r5.addView(tile(c, Anim.BORDER, 0, false, sup ? US : "{!}", "{!}", "{\u221E}", null, sup), new LinearLayout.LayoutParams(0, -2, 1f));
            LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(0, -2, 1f); wl.leftMargin = gap;
            View whTile = tile(c, Anim.WHITE_HOLE, 0, false, wh ? WH : "[?]", "[?]", "[\u221E]", null, wh);
            if (wh) whTile.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {   // 1.08 vc45 fx: reopen the greeting card (owners)
                try { Activity a = NvCtx.activity(); if (a != null && !a.isFinishing() && !cardShowing) showCard(a); } catch (Throwable t) { Log.w(TAG, "145 reopen", t); }
            }});
            if (!wh && cl >= 0 && whTile instanceof LinearLayout) {   // 1.10 vc47 st: Klaim (eligible day only)
                try { ((LinearLayout) whTile).addView(Nv147St.claimButton(c, cl, this)); } catch (Throwable t) { Log.w(TAG, "147 klaim", t); }
            }
            r5.addView(whTile, wl);
            LinearLayout.LayoutParams r5l = new LinearLayout.LayoutParams(-1, -2); r5l.topMargin = dp(c, 6); r5l.bottomMargin = dp(c, 8);
            addView(r5, r5l);
            if (adm) {   // 1.10 vc47 st: ∞ account only, small test panel at the very bottom
                try {
                    LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2); tl.topMargin = dp(c, 18); tl.bottomMargin = dp(c, 8);
                    addView(Nv147St.panel(c, this), tl);
                } catch (Throwable t) { Log.w(TAG, "147 panel", t); }
            }
            if (wh) NvUtil.MAIN.post(new Runnable() { public void run() { maybeCard(); } });
        }

        static int bg(Context c) { try { return NvUtil.card(c); } catch (Throwable t) { return Nv110Lib.cardC(c); } }

        View flameTile(Context c, int i, int cur, List all, boolean wh) {
            String name = "";
            try { name = c.getString(((StreakTier) all.get(i)).nameRes); } catch (Throwable ignored) {}
            String lv = Nv105T.f("g134_level", i, DAYS[i]);
            String rc = wh ? t("g134_rec").replace("%1$d", "\u221E") : Nv105T.f("g134_rec", REC[i]);
            String st;
            if (i == cur) st = t("g134_here");
            else if (i < cur) st = "\u2713 " + t("g134_open");
            else st = Nv105T.f("g134_togo", DAYS[i] - boundDays);
            return tile(c, Anim.FLAME, i, i > cur, name, lv, rc, st, i == cur);
        }

        View tile(Context c, int kind, int tier, boolean grey, String l1, String l2, String l3, String l4, boolean mark) {
            int card = Nv110Lib.cardC(c), fg = Nv111.on(card), fg2 = Nv111.onV(card);
            int acc = Nv110Lib.acc() | 0xFF000000;
            LinearLayout v = new LinearLayout(c);
            v.setOrientation(VERTICAL);
            v.setGravity(Gravity.CENTER_HORIZONTAL);
            v.setPadding(dp(c, 8), dp(c, 12), dp(c, 8), dp(c, 12));
            GradientDrawable g = new Nv225Gd();
            g.setColor(card); g.setCornerRadius(dp(c, 24));
            if (mark && kind == Anim.FLAME) g.setStroke(dp(c, 2), acc);
            v.setBackground(g);
            Anim a = new Anim(c, kind, tier);
            a.grey = grey;
            v.addView(a, new LinearLayout.LayoutParams(dp(c, 104), dp(c, kind == Anim.FLAME ? 104 : 96)));
            v.addView(line(c, l1, 15f, fg, true));
            v.addView(line(c, l2, 12.5f, fg2, false));
            v.addView(line(c, l3, 12.5f, fg2, false));
            if (l4 != null) v.addView(line(c, l4, 12.5f, mark ? acc : fg2, mark));
            return v;
        }

        static TextView line(Context c, String s, float sp, int col, boolean bold) {
            TextView tv = new TextView(c);
            tv.setText(s); tv.setTextSize(sp); tv.setTextColor(col); tv.setGravity(Gravity.CENTER);
            if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setSingleLine(false); tv.setMaxLines(2);
            tv.setPadding(0, dp(c, 2), 0, 0);
            return tv;
        }
    }

    // =================================================================== (7) greeting: flame right after the emoji
    static final String SUF = "\u2002\u2003\u2002";
    static volatile boolean greetOn;
    static volatile float gx = -1, gTop, gBot, gTextH;
    static volatile WeakReference<View> GREET = new WeakReference<View>(null);

    /** End of NvHome.decorate: room for the flame (only when there is a flame). */
    public static String decor(String s) {
        if (s == null) return null;
        try {
            int d = Nv112.streakTierDays(Nv112.streakDays());   // 269
            greetOn = tierOf(d) > 0;
            return greetOn ? s + SUF : s;
        } catch (Throwable t) { return s; }
    }

    /** onTextLayout of the greeting Text (LargeTitleHeaderGreeting). */
    public static final Function1 TEXT_LAYOUT = new Function1() {
        public Object invoke(Object o) {
            try {
                TextLayoutResult r = (TextLayoutResult) o;
                String tx = r.layoutInput.text.text;
                if (greetOn && tx != null && tx.endsWith(SUF)) {
                    int off = tx.length() - SUF.length();
                    androidx.compose.ui.geometry.Rect cr = r.getCursorRect(off);
                    gx = cr.left; gTop = cr.top; gBot = cr.bottom;
                    gTextH = (float) (r.size & 0xFFFFFFFFL);
                } else gx = -1;
                View v = GREET.get();
                if (v != null) v.postInvalidate();
            } catch (Throwable t) { gx = -1; }
            return Unit.INSTANCE;
        }
    };

    /** Added (under the avatar) to the greeting header overlay of Nv112.homeView; draws, never takes touches. */
    static View greetView(Context c) {
        View v = new View(c) {
            final RectF dst = new RectF();   // r19-perf: was a new RectF + name concat per draw
            String flameName; int flameTier = -1;
            @Override protected void onDraw(Canvas cv) {
                boolean drawn = false;
                try {
                    if (greetOn && gx >= 0) {
                        int d = Nv112.streakDays();
                        int tr = tierOf(Nv112.streakTierDays(d));   // 269
                        if (tr > 0) {
                            float lh = gBot - gTop;
                            float top0 = (getHeight() - gTextH) / 2f;
                            float fh = lh * 1.18f, fw = fh * 144f / 142f;
                            float x = gx + lh * 0.10f;
                            float y = top0 + gTop + (lh - fh) / 2f - lh * 0.04f;
                            if (tr != flameTier) { flameTier = tr; flameName = "flame_" + tr + ".nvf"; }
                            dst.set(x, y, x + fw, y + fh);
                            drawn = drawPack(cv, flameName, dst, false, 255);
                        }
                    }
                } catch (Throwable ignored) {}
                // r19-perf: was a flat 66 ms loop forever on Beranda, even with
                // no flame to draw, and ignored Efisien. Flame: same 66 ms
                // (Efisien half); nothing drawn: 1 s heartbeat (the greeting
                // text-layout hook invalidates us when a flame appears).
                if (isShown()) postInvalidateDelayed(drawn
                        ? Nv157Mode.frameDelay(Nv170PerfPure.greetFrameMs(true))
                        : Nv170PerfPure.greetFrameMs(false));
            }
        };
        v.setClickable(false); v.setFocusable(false);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        GREET = new WeakReference<View>(v);
        return v;
    }

    // =================================================================== (8) removed settings
    static final String AS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt";
    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";
    static final String[][] BANNED = {
            {AS, "lambda$1327984601"},   // Sembunyikan label bilah navigasi bawah -> OFF terkunci (269: label 5 tab tampil)
            {AS, "lambda$326928730"},    // Ukuran sel grid -> Kecil
            {AS, "lambda$-674127141"},   // Skala tampilan -> 85 %
            {AS, "lambda$36184918"},     // Geser ke kiri/kanan (antrean / putar berikutnya) -> OFF
            {AS, "lambda$-964870953"},   // Geser untuk menghapus lagu dari playlist -> OFF
            {AS, "lambda$676184949"},    // Streak di Beranda (already hidden since 1.07)
            {PS, "lambda$931302178"},    // Aktifkan varispeed -> OFF
            {PS, "lambda$478659339"},    // Lompatan progresif -> OFF
            {AS, "lambda$-366266780"},  // 323 Gaya ikon aplikasi: pilihan diabaikan applyIcon
            {AS, "lambda$-1268330971"}, // 323 Desain mini-player baru: dipaksa ON forceStyles
    };
    static final Set<String> HIDDEN = new HashSet<String>(Arrays.asList(
            "slim_navbar", "grid_cell_size", "display_density", "swipe_song_to_add", "swipe_song_to_remove",
            "varispeed", "varispeed_description", "seek_seconds_addup", "seek_seconds_addup_description",
            "novarion_streak_home_setting", "novarion_streak_home_setting_desc",
            // 1.23 vc23 (set, C21): deleted Sampul & video rows
            "animated_artwork", "animated_artwork_desc", "spotify_canvas_title", "spotify_canvas_connect_hint",
            "video3_mode", "video3_auto_from_search"));

    /** From Nv109.moreBanned. */
    public static void moreBanned(Set set) {
        if (set == null) return;
        for (String[] b : BANNED) { Object v = field(b[0], b[1]); if (v != null) set.add(v); }
    }

    static final Map<String, Object> FIELDS = new HashMap<String, Object>();
    static Object field(String cls, String name) {
        String k = cls + "#" + name;
        synchronized (FIELDS) {
            if (FIELDS.containsKey(k)) return FIELDS.get(k);
            Object v = null;
            try { v = Class.forName(cls).getField(name).get(null); } catch (Throwable t) { Log.w(TAG, "134 field " + name, t); }
            FIELDS.put(k, v);
            return v;
        }
    }

    /** From Nv107Lock.lockNow (every start; writes only when different). */
    static void lock(Context ctx, Map<String, Object> m) {
        off(ctx, m, "slimNavBar");   // 269 Nova 22:52: label Beranda/Obrolan/Jelajah/Perpustakaan/Pengaturan tampil, tidak disembunyikan
        str(ctx, m, "gridItemSize", "SMALL");
        off(ctx, m, "SwipeToSong");
        off(ctx, m, "SwipeToRemoveSong");
        off(ctx, m, "varispeed");
        off(ctx, m, "seekExtraSeconds");
        off(ctx, m, "showStreakOnHome");
        Float d = readFloat(ctx, "density_scale_factor");
        float dw = 1.0625f; try { dw = Nv157Set.density(); } catch (Throwable ignored) {}   // r6-set/r13: Ukuran tampilan (new 100 % = 1.0625 = old 125 % look; 85 % = 0.85)
        if (d == null || Math.abs(d.floatValue() - dw) > 0.001f) m.put("density_scale_factor", Float.valueOf(dw));
        try { Nv152Set.lock(ctx, m); } catch (Throwable t) { Log.w(TAG, "152 lock", t); }   // 1.23 vc23 (set): C21 locks + C17/C18 once
    }

    private static void str(Context ctx, Map<String, Object> m, String key, String val) {
        String cur = null;
        try { cur = NvPrefs.string(ctx, key); } catch (Throwable ignored) {}
        if (!val.equals(cur)) m.put(key, val);
    }
    private static void off(Context ctx, Map<String, Object> m, String key) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || cur.booleanValue()) m.put(key, Boolean.FALSE);
    }
    private static void on(Context ctx, Map<String, Object> m, String key) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || !cur.booleanValue()) m.put(key, Boolean.TRUE);
    }

    /** Float value from the DataStore preferences file (protobuf: map<string, Value>, Value.float = field 2). */
    static Float readFloat(Context ctx, String key) {
        try {
            File dir = new File(ctx.getFilesDir(), "datastore");
            File[] fs = dir.listFiles();
            byte[] best = null;
            if (fs != null) for (File f : fs) {
                if (!f.getName().endsWith(".preferences_pb")) continue;
                FileInputStream in = new FileInputStream(f);
                byte[] d;
                try { d = NvUtil.readAll(in); } finally { in.close(); }
                if (best == null || d.length > best.length) best = d;
            }
            if (best == null) return null;
            byte[] kb = key.getBytes("UTF-8");
            for (int i = 0; i + kb.length + 8 < best.length; i++) {
                if (best[i] != 0x0A || (best[i + 1] & 0xFF) != kb.length) continue;
                boolean eq = true;
                for (int j = 0; j < kb.length; j++) if (best[i + 2 + j] != kb[j]) { eq = false; break; }
                if (!eq) continue;
                int p = i + 2 + kb.length;
                if (best[p] != 0x12) continue;          // value
                int vl = best[p + 1] & 0xFF;
                if (vl < 5 || best[p + 2] != 0x15) continue;   // float (field 2, fixed32)
                int bits = u32(best, p + 3);
                return Float.valueOf(Float.intBitsToFloat(bits));
            }
        } catch (Throwable t) { Log.w(TAG, "134 float", t); }
        return null;
    }

    /** After Nv133.search: entries of the removed rows dropped. */
    public static List search(List list) {
        if (list == null) return null;
        try {
            Context c = NvCtx.ctx();
            ArrayList<Object> out = new ArrayList<Object>(list.size());
            for (Object o : list) {
                if (o instanceof SettingsSearchEntry) {
                    String n = Nv105.name(c, ((SettingsSearchEntry) o).title);
                    if (n != null && HIDDEN.contains(n)) continue;
                }
                out.add(o);
            }
            return Collections.unmodifiableList(out);
        } catch (Throwable t) { Log.w(TAG, "134 search", t); return list; }
    }

    // =================================================================== (10) regroup "Pemutar dan audio" + order Tampilan > Pemutar
    /** Sections of Pemutar dan audio (title lambdas of ComposableSingletons$PlayerSettingsKt), most used first. */
    static final String[] PS_KEYS = {"ps134_play", "ps134_queue", "ps134_look", "ps134_ctrl"};
    static final String[][] PS_ROWS = {
            {"lambda$525426267", "lambda$732003455", "lambda$583408540", "lambda$833684342", "lambda$992295597",
                    "lambda$989284451", "lambda$1259327761"},   // Mode hemat data (+ seluler), Crossfade (+ durasi, tanpa jeda), Pemrosesan audio perangkat keras, Lewati otomatis jika error
            {"lambda$1767270206", "lambda$-1949545918", "lambda$-731266301", "lambda$-1177231473", "lambda$41048144"},   // Antrean persisten, Putar otomatis tanpa berulang, Nonaktifkan muat otomatis saat ulangi semua, Acak playlist dulu, Cegah lagu sama
            {"lambda$1536882531", "lambda$-1539805148", "lambda$206874825", "lambda$-321525531", "lambda$896754086", "lambda$318602914"},   // Sampul animasi, Spotify canvas (+ hint), Mode video, Video otomatis dari hasil Video, Layar tetap menyala
            {"lambda$958731359", "lambda$-259548258", "lambda$-899676703", "lambda$-1477827875"},   // Bluetooth, dibisukan, game, aplikasi ditutup
    };
    /** Original group -> section that takes its rows not listed above. */
    static final String[] PS_GROUPS = {"player", "sleep_timer", "queue", "misc"};
    static final int[] PS_FALLBACK = {0, -1, 1, 3};   // -1 = stays in Timer tidur
    static final String[] AS_PLAYER = {"lambda$-1916479928", "lambda$-1431843097", "lambda$1893850537", "lambda$22067396"};   // Sampul layar penuh, Pangkas sampul, Sembunyikan thumbnail, Geser untuk ganti lagu
    static final String[] CS_UMUM = {"lambda$1488644893", "lambda$-1588042786", "lambda$-369763169", "lambda$848516448", "lambda$2066796065"};

    static volatile boolean psActive;
    static final Map<String, List> PS_BUF = new HashMap<String, List>();
    static volatile boolean alarmPending;

    static String res(String name) {
        try { String s152 = Nv152Tx.res(name); if (s152 != null) return s152; } catch (Throwable ignored) {}   // 1.23 C8: app language
        try {
            Context c = NvCtx.ctx();
            int id = c.getResources().getIdentifier(name, "string", c.getPackageName());
            return id == 0 ? null : c.getString(id);
        } catch (Throwable t) { return null; }
    }

    static boolean containsAny(List l, String cls, String[] names) {
        if (l == null) return false;
        Set<Object> f = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (String n : names) { Object v = field(cls, n); if (v != null) f.add(v); }
        for (Object o : l) if (o instanceof Material3SettingsItem && f.contains(((Material3SettingsItem) o).title)) return true;
        return false;
    }

    static String[] psFlat() {
        ArrayList<String> r = new ArrayList<String>();
        for (String[] x : PS_ROWS) for (String n : x) r.add(n);
        return r.toArray(new String[0]);
    }

    static boolean isPsAny(List l) { return containsAny(l, PS, psFlat()); }

    static boolean isPs(List l) {
        for (String[] r : PS_ROWS) if (containsAny(l, PS, r)) return true;
        return containsAny(l, PS, new String[]{"lambda$1769201549"});   // auto sleep timer
    }

    /**
     * From Nv109.group (normal mode only), list already filtered. true = handled here.
     * Pemutar dan audio: its four groups are collected; at the last one ("Lainnya") all sections are drawn in the new order,
     * then Timer tidur and the Alarm section. Any row not in the plan keeps its place in the matching section (nothing lost).
     */
    public static boolean group(String title, List out, androidx.compose.ui.Modifier m, Composer c, int a, int b) {
        try {
            if (out == null || out.isEmpty()) return false;
            // 1.23 vc23 (set, C21): rows Sampul animasi / Spotify / Mode video / Putar video otomatis deleted everywhere
            List rows = Nv152Set.dropDeleted(out);
            if (rows == null || rows.isEmpty()) return true;   // nothing left -> nothing drawn
            String ti = title;
            // Tampilan > Umum (embedded from the old Konten screen): clearer header
            if (Nv109.mode == Nv109.MODE_NORMAL && Nv133.emb()
                    && containsAny(rows, "com.metrolist.music.ui.screens.settings.ComposableSingletons$ContentSettingsKt", CS_UMUM)) ti = t("ap134_lang");
            // 1.23 vc23 (set, C2): uniform spacing — every drawn group except the first of the screen gets the gap on top
            boolean pad = Nv152Set.pad(ti, rows);
            androidx.compose.ui.Modifier mm = m;
            int aa = a, bb = b;
            if (pad) {
                androidx.compose.ui.Modifier base = ((b & 4) != 0 || m == null) ? androidx.compose.ui.Modifier$Companion.$$INSTANCE : m;
                androidx.compose.ui.Modifier p = Nv152Set.padTop(base);
                if (p != null) { mm = p; bb = b & ~4; aa = a & ~0x380; }
            }
            if (mm == m && ti == title && rows == out) return false;   // unchanged -> original path in Nv109.group
            Material3SettingsGroupKt.Material3SettingsGroup(ti, rows, mm, c, aa, bb);
            return true;
        } catch (Throwable t) { Log.w(TAG, "134 group", t); psActive = false; }
        return false;
    }

    static List order(List l, String cls, String[] names) {
        ArrayList<Object> out = new ArrayList<Object>(l.size());
        Set<Object> used = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (String n : names) {
            Object f = field(cls, n);
            if (f == null) continue;
            for (Object o : l) if (!used.contains(o) && o instanceof Material3SettingsItem && ((Material3SettingsItem) o).title == f) { out.add(o); used.add(o); }
        }
        for (Object o : l) if (!used.contains(o)) out.add(o);
        return out;
    }

    static void renderPs(androidx.compose.ui.Modifier m, Composer c) {
        Map<String, List> buf;
        synchronized (PS_BUF) { buf = new HashMap<String, List>(PS_BUF); PS_BUF.clear(); }
        GapComposer g = (GapComposer) c;
        @SuppressWarnings("unchecked") ArrayList<Object>[] sec = new ArrayList[PS_ROWS.length];
        for (int i = 0; i < sec.length; i++) sec[i] = new ArrayList<Object>();
        Set<Object> used = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        ArrayList<Object> all = new ArrayList<Object>();
        for (String gname : PS_GROUPS) { List l = buf.get(gname); if (l != null && !"sleep_timer".equals(gname)) all.addAll(l); }
        for (int s = 0; s < PS_ROWS.length; s++) for (String n : PS_ROWS[s]) {
            Object f = field(PS, n);
            if (f == null) continue;
            for (Object o : all) if (!used.contains(o) && o instanceof Material3SettingsItem && ((Material3SettingsItem) o).title == f) { sec[s].add(o); used.add(o); }
        }
        for (int gi = 0; gi < PS_GROUPS.length; gi++) {
            if (PS_FALLBACK[gi] < 0) continue;
            List l = buf.get(PS_GROUPS[gi]);
            if (l != null) for (Object o : l) if (!used.contains(o)) { sec[PS_FALLBACK[gi]].add(o); used.add(o); }
        }
        boolean first = true;
        for (int s = 0; s < sec.length; s++) {
            if (sec[s].isEmpty()) continue;
            g.startReplaceGroup(0x4e560000 + s);
            if (!first) spacer(c, 16f);
            Material3SettingsGroupKt.Material3SettingsGroup(t(PS_KEYS[s]), sec[s], m, c, 0, 0);
            g.end(false);
            first = false;
        }
        List st = buf.get("sleep_timer");
        g.startReplaceGroup(0x4e560010);
        if (st != null && !st.isEmpty()) {
            if (!first) spacer(c, 16f);
            Material3SettingsGroupKt.Material3SettingsGroup(res("sleep_timer"), st, m, c, 0, 0);
            first = false;
        }
        g.end(false);
        g.startReplaceGroup(0x4e560011);
        if (alarmPending) {
            spacer(c, 16f);
            try { com.metrolist.music.ui.screens.settings.AlarmSettingsKt.AlarmSettingsSection(false, c, 0); } catch (Throwable t) { Log.w(TAG, "134 alarm", t); }
        }
        g.end(false);
        alarmPending = false;
    }

    /** Replaces the two Spacers between the first groups of PlayerSettings (spacing is drawn by renderPs). */
    public static void psSpacer(Composer c, androidx.compose.ui.Modifier m) {
        // 1.23 vc23 (set, C2): 0 dp — the gap comes from the next drawn group (Nv152Set); one Spacer always (stable)
        try { androidx.compose.foundation.layout.OffsetKt.Spacer(c, androidx.compose.ui.Modifier$Companion.$$INSTANCE); } catch (Throwable t) { Log.w(TAG, "134 spacer", t); }
    }

    /** Replaces AlarmSettingsSection(Z,Composer,I) in PlayerSettings: moved to the end while regrouping. */
    public static void psAlarm(boolean z, Composer c, int ch) {
        int md = Nv109.mode;   // 1.00 vc37: Alarm lives in Timer & Alarm only (full screen keeps it too)
        boolean vis = md == Nv109.MODE_NORMAL || md == Nv109.MODE_TIMER;
        Nv152Set.alarmGap(c, vis);   // 1.23 vc23 (set, C2): uniform gap above the Alarm card
        if (!vis) return;
        com.metrolist.music.ui.screens.settings.AlarmSettingsKt.AlarmSettingsSection(z, c, ch);
    }

    static Method HEIGHT;
    static void spacer(Composer c, float dpv) {
        try {
            if (HEIGHT == null) {
                for (Method mm : SizeKt.class.getMethods()) {
                    if ((mm.getName().equals("height-3ABfNKs") || mm.getName().equals("height_3ABfNKs")) && mm.getParameterTypes().length == 2) { HEIGHT = mm; break; }
                }
            }
            androidx.compose.ui.Modifier mod = (androidx.compose.ui.Modifier) HEIGHT.invoke(null, androidx.compose.ui.Modifier$Companion.$$INSTANCE, dpv);
            androidx.compose.foundation.layout.OffsetKt.Spacer(c, mod);
        } catch (Throwable t) { Log.w(TAG, "134 spacer", t); }
    }
}
