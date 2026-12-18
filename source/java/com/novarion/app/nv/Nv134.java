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


public final class Nv134 {
    private Nv134() {}

    static final String TAG = NvCtx.TAG;
    static final String WH = "White Holes", US = "Ultimate Supporter";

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


    static final int[] DAYS = {0, 1, 3, 7, 28, 50, 100, 300};
    static final int[] REC = {0, 0, 1, 2, 3, 4, 5, 8};

    static final int[] OLD = {0, 0, 1, 2, 3, 5, 6, 8};
    static final int WH_DAYS = 137;
    static final int INF = 999;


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


    static volatile long[] DAYSET = new long[0];
    static volatile int lastQuota = 0, lastLeft = 0;

    static volatile int RUN_TODAY = 0;
    static volatile long RUN_DAY = Long.MIN_VALUE;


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


    static int runLen(long[] s, Set<Long> extra, long e) {
        int L = 0;
        while (has(s, extra, e - L) && L < 100000) L++;
        return L;
    }


    public static int left(ArrayList entries, long today) {
        try {
            long[] s = DAYSET;
            Set<Long> rec = new HashSet<Long>();
            if (entries != null) for (Object o : entries) if (o instanceof StreakRecoveries.Entry) rec.add(((StreakRecoveries.Entry) o).missedDay);
            long e;
            if (has(s, rec, today)) e = today;
            else if (has(s, rec, today - 1)) e = today - 1;
            else if (has(s, rec, today - 2)) e = today - 2;
            else { lastQuota = 0; lastLeft = 0; RUN_TODAY = 0; RUN_DAY = today; try { lockedTz(); } catch (Throwable ignored) {} return 0; }
            int L = runLen(s, rec, e);
            long runStart = e - L + 1;
            int tier = tierOf(L);
            int quota = whOwned() ? INF : REC[tier];
            long reach = runStart + DAYS[tier] - 1;
            int used = 0;
            if (entries != null) for (Object o : entries) {
                if (!(o instanceof StreakRecoveries.Entry)) continue;
                StreakRecoveries.Entry en = (StreakRecoveries.Entry) o;
                if (en.usedOnDay >= reach && en.missedDay >= runStart) used++;
            }
            int left = Math.max(0, quota - used);
            lastQuota = quota; lastLeft = left;

            RUN_TODAY = e == today ? L : 0; RUN_DAY = today;
            try { lockedTz(); } catch (Throwable ignored) {}
            return left;
        } catch (Throwable t) { Log.w(TAG, "134 left", t); return 0; }
    }


    public static String recText(int left) {
        if (whOwned()) return "\u221E";
        return left + "/" + lastQuota;
    }


    static final class Pack {
        int n, fps, w, h; int[] off; byte[] data; int base;
    }

    static final Map<String, Pack> PACKS = new HashMap<String, Pack>();
    static final LruCache<String, Bitmap> FR = new LruCache<String, Bitmap>(16 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };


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
        int slot = Nv170PerfPure.frameSlot(name, i, FR_SLOTS);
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


    public static boolean draw(Canvas c, float w, float h, StreakTier t, boolean lit, float ph) {
        try {
            if (c == null || t == null || w <= 0 || h <= 0) return false;
            int i = t.index;
            if (i < 0 || i > 7) return false;
            if (i == 0) return true;
            return drawPack(c, "flame_" + i + ".nvf", fit(w, h, 144f / 142f, 1.08f), !lit, lit ? 255 : 170);
        } catch (Throwable e) { Log.w(TAG, "134 draw", e); return false; }
    }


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


    static boolean whOwned() { try { if (Nv137Guest.isGuest()) return false;  return prefs().getBoolean("nv134_wh", false); } catch (Throwable t) { return false; } }


    static String lockedTz() {
        SharedPreferences p = prefs();
        String z = p.getString("nv134_tz", null);
        if (z == null || z.isEmpty()) { z = TimeZone.getDefault().getID(); p.edit().putString("nv134_tz", z).apply(); }
        return z;
    }


    static int photoMode() { return prefs().getInt("nv134_pm", 0); }
    static void setPhotoMode(int m) { prefs().edit().putInt("nv134_pm", m).apply(); syncLater(); }
    public static boolean awardOn() { return whOwned() && photoMode() == 1; }
    public static boolean letterOnly() { return photoMode() == 2; }


    static volatile boolean claiming;


    static int claimHint() {
        try {
            boolean g = Nv137Guest.isGuest();
            return Nv147StPure.hint(g, whOwned(), RUN_TODAY, RUN_DAY, lockedTz(), System.currentTimeMillis(), TimeZone.getDefault());
        } catch (Throwable t) { return -1; }
    }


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


    static void grantWH(long srv, int L) {
        prefs().edit().putBoolean("nv134_wh", true).putBoolean("nv134_card", true).putInt("nv134_pm", 1)
                .putLong("nv134_wh_at", srv).apply();
        Log.i(TAG, "134 White Holes claimed on day " + L);
        syncLater();
        try { Nv147St.kick(); } catch (Throwable ignored) {}
        NvUtil.MAIN.post(new Runnable() { public void run() { maybeCard(); invalidateAvatars(); } });
    }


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


    static final class Anim extends View {
        static final int FLAME = 0, WHITE_HOLE = 1, BORDER = 2;
        final int kind; int tier; boolean grey;
        String flameName; int flameTier = -1;
        final RectF dst = new RectF();
        Anim(Context c, int kind, int tier) { super(c); this.kind = kind; this.tier = tier; }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            try {
                if (kind == WHITE_HOLE) drawWhCircle(c, w / 2f, h / 2f, Math.min(w, h) * 0.46f);
                else if (kind == BORDER) Nv113.drawSecret(c, w, h, true, (android.os.SystemClock.uptimeMillis() % 4000) / 4000f);
                else if (tier > 0) { if (tier != flameTier) { flameTier = tier; flameName = "flame_" + tier + ".nvf"; } float fw = w, fh = w / (144f / 142f); if (fh > h) { fh = h; fw = h * (144f / 142f); }
                    dst.set((w - fw) / 2f, (h - fh) / 2f, (w + fw) / 2f, (h + fh) / 2f);
                    drawPack(c, flameName, dst, grey, grey ? 170 : 255); }
            } catch (Throwable ignored) {}
            if (isShown()) postInvalidateDelayed(Nv157Mode.frameDelay(50));
        }
    }


    static final Function1 G_FACTORY = new Function1() { public Object invoke(Object o) { return new Gallery((Context) o); } };
    static final Function1 G_UPDATE = new Function1() { public Object invoke(Object o) { try { ((Gallery) o).bind(); } catch (Throwable ignored) {} return Unit.INSTANCE; } };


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
            int cur = tierOf(Nv112.streakTierDays(days));
            int gap = dp(c, 10);
            List all = null;
            try { all = com.metrolist.music.utils.StreakTiers.all; } catch (Throwable ignored) {}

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

            LinearLayout r4 = new LinearLayout(c);
            r4.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 0.5f));
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(0, -2, 1f); ml.leftMargin = gap / 2; ml.rightMargin = gap / 2;
            r4.addView(flameTile(c, 7, cur, all, wh), ml);
            r4.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 0.5f));
            LinearLayout.LayoutParams r4l = new LinearLayout.LayoutParams(-1, -2); r4l.topMargin = gap;
            addView(r4, r4l);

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
            if (wh) whTile.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try { Activity a = NvCtx.activity(); if (a != null && !a.isFinishing() && !cardShowing) showCard(a); } catch (Throwable t) { Log.w(TAG, "145 reopen", t); }
            }});
            if (!wh && cl >= 0 && whTile instanceof LinearLayout) {
                try { ((LinearLayout) whTile).addView(Nv147St.claimButton(c, cl, this)); } catch (Throwable t) { Log.w(TAG, "147 klaim", t); }
            }
            r5.addView(whTile, wl);
            LinearLayout.LayoutParams r5l = new LinearLayout.LayoutParams(-1, -2); r5l.topMargin = dp(c, 6); r5l.bottomMargin = dp(c, 8);
            addView(r5, r5l);
            if (adm) {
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


    static final String SUF = "\u2002\u2003\u2002";
    static volatile boolean greetOn;
    static volatile float gx = -1, gTop, gBot, gTextH;
    static volatile WeakReference<View> GREET = new WeakReference<View>(null);


    public static String decor(String s) {
        if (s == null) return null;
        try {
            int d = Nv112.streakTierDays(Nv112.streakDays());
            greetOn = tierOf(d) > 0;
            return greetOn ? s + SUF : s;
        } catch (Throwable t) { return s; }
    }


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


    static View greetView(Context c) {
        View v = new View(c) {
            final RectF dst = new RectF();
            String flameName; int flameTier = -1;
            @Override protected void onDraw(Canvas cv) {
                boolean drawn = false;
                try {
                    if (greetOn && gx >= 0) {
                        int d = Nv112.streakDays();
                        int tr = tierOf(Nv112.streakTierDays(d));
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


    static final String AS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt";
    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";
    static final String[][] BANNED = {
            {AS, "lambda$1327984601"},
            {AS, "lambda$326928730"},
            {AS, "lambda$-674127141"},
            {AS, "lambda$36184918"},
            {AS, "lambda$-964870953"},
            {AS, "lambda$676184949"},
            {PS, "lambda$931302178"},
            {PS, "lambda$478659339"},
            {AS, "lambda$-366266780"},
            {AS, "lambda$-1268330971"},
    };
    static final Set<String> HIDDEN = new HashSet<String>(Arrays.asList(
            "slim_navbar", "grid_cell_size", "display_density", "swipe_song_to_add", "swipe_song_to_remove",
            "varispeed", "varispeed_description", "seek_seconds_addup", "seek_seconds_addup_description",
            "novarion_streak_home_setting", "novarion_streak_home_setting_desc",

            "animated_artwork", "animated_artwork_desc", "spotify_canvas_title", "spotify_canvas_connect_hint",
            "video3_mode", "video3_auto_from_search"));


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


    static void lock(Context ctx, Map<String, Object> m) {
        off(ctx, m, "slimNavBar");
        str(ctx, m, "gridItemSize", "SMALL");
        off(ctx, m, "SwipeToSong");
        off(ctx, m, "SwipeToRemoveSong");
        off(ctx, m, "varispeed");
        off(ctx, m, "seekExtraSeconds");
        off(ctx, m, "showStreakOnHome");
        Float d = readFloat(ctx, "density_scale_factor");
        float dw = 1.0625f; try { dw = Nv157Set.density(); } catch (Throwable ignored) {}
        if (d == null || Math.abs(d.floatValue() - dw) > 0.001f) m.put("density_scale_factor", Float.valueOf(dw));
        try { Nv152Set.lock(ctx, m); } catch (Throwable t) { Log.w(TAG, "152 lock", t); }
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
                if (best[p] != 0x12) continue;
                int vl = best[p + 1] & 0xFF;
                if (vl < 5 || best[p + 2] != 0x15) continue;
                int bits = u32(best, p + 3);
                return Float.valueOf(Float.intBitsToFloat(bits));
            }
        } catch (Throwable t) { Log.w(TAG, "134 float", t); }
        return null;
    }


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


    static final String[] PS_KEYS = {"ps134_play", "ps134_queue", "ps134_look", "ps134_ctrl"};
    static final String[][] PS_ROWS = {
            {"lambda$525426267", "lambda$732003455", "lambda$583408540", "lambda$833684342", "lambda$992295597",
                    "lambda$989284451", "lambda$1259327761"},
            {"lambda$1767270206", "lambda$-1949545918", "lambda$-731266301", "lambda$-1177231473", "lambda$41048144"},
            {"lambda$1536882531", "lambda$-1539805148", "lambda$206874825", "lambda$-321525531", "lambda$896754086", "lambda$318602914"},
            {"lambda$958731359", "lambda$-259548258", "lambda$-899676703", "lambda$-1477827875"},
    };

    static final String[] PS_GROUPS = {"player", "sleep_timer", "queue", "misc"};
    static final int[] PS_FALLBACK = {0, -1, 1, 3};
    static final String[] AS_PLAYER = {"lambda$-1916479928", "lambda$-1431843097", "lambda$1893850537", "lambda$22067396"};
    static final String[] CS_UMUM = {"lambda$1488644893", "lambda$-1588042786", "lambda$-369763169", "lambda$848516448", "lambda$2066796065"};

    static volatile boolean psActive;
    static final Map<String, List> PS_BUF = new HashMap<String, List>();
    static volatile boolean alarmPending;

    static String res(String name) {
        try { String s152 = Nv152Tx.res(name); if (s152 != null) return s152; } catch (Throwable ignored) {}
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
        return containsAny(l, PS, new String[]{"lambda$1769201549"});
    }


    public static boolean group(String title, List out, androidx.compose.ui.Modifier m, Composer c, int a, int b) {
        try {
            if (out == null || out.isEmpty()) return false;

            List rows = Nv152Set.dropDeleted(out);
            if (rows == null || rows.isEmpty()) return true;
            String ti = title;

            if (Nv109.mode == Nv109.MODE_NORMAL && Nv133.emb()
                    && containsAny(rows, "com.metrolist.music.ui.screens.settings.ComposableSingletons$ContentSettingsKt", CS_UMUM)) ti = t("ap134_lang");

            boolean pad = Nv152Set.pad(ti, rows);
            androidx.compose.ui.Modifier mm = m;
            int aa = a, bb = b;
            if (pad) {
                androidx.compose.ui.Modifier base = ((b & 4) != 0 || m == null) ? androidx.compose.ui.Modifier$Companion.$$INSTANCE : m;
                androidx.compose.ui.Modifier p = Nv152Set.padTop(base);
                if (p != null) { mm = p; bb = b & ~4; aa = a & ~0x380; }
            }
            if (mm == m && ti == title && rows == out) return false;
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


    public static void psSpacer(Composer c, androidx.compose.ui.Modifier m) {

        try { androidx.compose.foundation.layout.OffsetKt.Spacer(c, androidx.compose.ui.Modifier$Companion.$$INSTANCE); } catch (Throwable t) { Log.w(TAG, "134 spacer", t); }
    }


    public static void psAlarm(boolean z, Composer c, int ch) {
        int md = Nv109.mode;
        boolean vis = md == Nv109.MODE_NORMAL || md == Nv109.MODE_TIMER;
        Nv152Set.alarmGap(c, vis);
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
