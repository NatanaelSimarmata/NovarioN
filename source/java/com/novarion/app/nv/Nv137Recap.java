package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.foundation.lazy.LazyListIntervalContent;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function3;


public final class Nv137Recap {
    private Nv137Recap() {}

    static final String TAG = NvCtx.TAG;

    static {
        Nv105T.p("rc137_title", "NovarioN Recap %1$d", "Recap NovarioN %1$d", "Récap NovarioN %1$d", "NovarioN összegzés %1$d", "NovarioN Recap %1$d", "NovarioN 回顧 %1$d");
        Nv105T.p("rc137_preview", "Recap preview %1$d", "Pratinjau Recap %1$d", "Aperçu du récap %1$d", "Összegzés előnézet %1$d", "Recap プレビュー %1$d", "回顧預覽 %1$d");
        Nv105T.p("rc137_home_sub", "Your music journey this year is ready", "Perjalanan musikmu tahun ini sudah siap", "Votre voyage musical de l’année est prêt", "Az idei zenei utazásod elkészült", "今年の音楽の旅ができあがりました", "你今年的音樂旅程已準備好");
        Nv105T.p("rc137_stats_t", "Yearly Recap %1$d", "Recap Tahunan %1$d", "Récap annuel %1$d", "Éves összegzés %1$d", "年間 Recap %1$d", "年度回顧 %1$d");
        Nv105T.p("rc137_stats_sub", "Your cosmic story, 1 Jan – today", "Kisah kosmosmu, 1 Jan – hari ini", "Votre histoire cosmique, 1er janv. – aujourd’hui", "Kozmikus történeted, jan. 1. – ma", "あなたの宇宙の物語（1月1日〜今日）", "你的宇宙故事，1 月 1 日至今");
        Nv105T.p("rc137_owner_sub", "Owner only · normally visible 1 Nov – 31 Dec", "Khusus pemilik · biasanya tampil 1 Nov – 31 Des", "Propriétaire uniquement · visible normalement du 1er nov. au 31 déc.", "Csak tulajdonos · általában nov. 1. – dec. 31.", "オーナー専用・通常は11月1日〜12月31日に表示", "僅限擁有者 · 通常於 11/1 – 12/31 顯示");
        Nv105T.p("rc137_hide", "Hide", "Sembunyikan", "Masquer", "Elrejtés", "非表示", "隱藏");

        Nv105T.p("rc149_locked_sub", "Unlocks at the %1$s flame (%2$d days) · your streak: %3$d days", "Terbuka di api %1$s (%2$d hari) · runtutanmu: %3$d hari", "Se débloque à la flamme %1$s (%2$d jours) · votre série : %3$d jours", "Feloldás a(z) %1$s lángnál (%2$d nap) · sorozatod: %3$d nap", "%1$s の炎（%2$d 日）で解放 · 現在 %3$d 日", "達到「%1$s」火焰（%2$d 天）解鎖 · 目前 %3$d 天");
        Nv105T.p("rc149_locked_toast", "Keep your streak burning: your Recap opens at %1$s (%2$d days in a row).", "Jaga runtutanmu: Recap terbuka saat api %1$s (%2$d hari berturut-turut).", "Entretenez votre série : votre récap s’ouvre à %1$s (%2$d jours d’affilée).", "Tartsd életben a sorozatot: az összegzés a(z) %1$s lángnál nyílik meg (%2$d nap egymás után).", "連続記録を続けよう: %1$s（%2$d 日連続）で Recap が開きます。", "保持連續紀錄：達到「%1$s」（連續 %2$d 天）即可開啟回顧。");
    }

    static SharedPreferences prefs() { return NvCtx.prefs(); }


    static int year() { return Calendar.getInstance().get(Calendar.YEAR); }


    static boolean inSeason() {
        try { return Calendar.getInstance().get(Calendar.MONTH) >= Calendar.NOVEMBER; } catch (Throwable t) { return false; }
    }

    static volatile long ownerAt; static volatile boolean ownerV;
    static boolean owner() {
        long now = System.currentTimeMillis();
        if (now - ownerAt < 30000) return ownerV;
        boolean v = false;
        try { v = Nv122Id.isAdmin(); } catch (Throwable ignored) {}
        ownerV = v; ownerAt = now;
        return v;
    }


    static String mode() {
        if (inSeason()) return "season";
        if (owner()) return "preview";
        return null;
    }


    static int streak() { try { return Math.max(0, Nv112.streakDays()); } catch (Throwable t) { return 0; } }


    static boolean unlocked(String mode) { return Nv149RcPure.unlocked(mode, streak()); }


    static String gateFlame(Context c) {
        try {
            int r = ((com.metrolist.music.utils.StreakTier) com.metrolist.music.utils.StreakTiers.all.get(Nv149RcPure.GATE_TIER)).nameRes;
            String s = Nv152Tx.str(r);
            return s != null ? s : c.getString(r);
        } catch (Throwable t) { String s = Nv152Tx.res("novarion_flame_2"); return s != null ? s : "Nyala Lilin"; }
    }

    static String hideKey(String mode) { return "preview".equals(mode) ? "nv137_hide_pv" : "nv137_hide_" + year(); }


    static long yearStartMs() {
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.clear();
        u.set(year(), Calendar.JANUARY, 1, 0, 0, 0);
        return u.getTimeInMillis();
    }


    static final Function1 HOME_FACTORY = new Function1() { public Object invoke(Object o) { return entry((Context) o, true); } };
    static final Function1 STATS_FACTORY = new Function1() { public Object invoke(Object o) { return entry((Context) o, false); } };
    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };

    static final ComposableLambdaImpl HOME_ITEM = new ComposableLambdaImpl(true, 0x4e563701, new Function3() {
        public Object invoke(Object scope, Object composer, Object flags) {
            AndroidView_androidKt.AndroidView(HOME_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    });
    static final ComposableLambdaImpl STATS_ITEM = new ComposableLambdaImpl(true, 0x4e563702, new Function3() {
        public Object invoke(Object scope, Object composer, Object flags) {
            AndroidView_androidKt.AndroidView(STATS_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    });


    public static void homeItem(LazyListIntervalContent content) {
        try {
            String m = mode();
            if (m == null || content == null) return;
            if (!unlocked(m)) return;
            if (prefs().getBoolean(hideKey(m), false)) return;
            content.item("nv137_recap_home", null, (Function3) (Object) HOME_ITEM);
        } catch (Throwable t) { Log.w(TAG, "137 home item", t); }
    }


    public static void statsItem(LazyListIntervalContent content) {
        try {
            if (mode() == null || content == null) return;
            content.item("nv137_recap_stats", null, (Function3) (Object) STATS_ITEM);
        } catch (Throwable t) { Log.w(TAG, "137 stats item", t); }
    }


    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static View entry(final Context c, final boolean home) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        final FrameLayout wrap = new FrameLayout(c);
        final String m = mode();
        if (m == null) return wrap;
        final boolean locked = !unlocked(m);
        if (home && locked) return wrap;
        boolean pv = "preview".equals(m);
        int Y = year();
        wrap.setPadding(dp(c, 16), dp(c, home ? 6 : 8), dp(c, 16), dp(c, home ? 10 : 8));
        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(c, 14), dp(c, 14), dp(c, 10), dp(c, 14));
        GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TL_BR, new int[]{0xFF050B18, 0xFF0A1F33, 0xFF06302B});
        g.setCornerRadius(dp(c, 22));
        g.setStroke(Math.max(1, dp(c, 1)), 0x553DFFC8);
        row.setBackground(g);
        Glyph gl = new Glyph(c);
        gl.locked = locked;
        row.addView(gl, new LinearLayout.LayoutParams(dp(c, 46), dp(c, 46)));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(c);
        t.setText(pv ? Nv105T.f("rc137_preview", Y) : home ? Nv105T.f("rc137_title", Y) : Nv105T.f("rc137_stats_t", Y));
        t.setTextColor(0xFFFFFFFF); t.setTextSize(16.5f); t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView s = new TextView(c);
        s.setText(locked ? Nv105T.f("rc149_locked_sub", gateFlame(c), Nv149RcPure.GATE_DAYS, streak())
                : pv ? Nv105T.t("rc137_owner_sub") : home ? Nv105T.t("rc137_home_sub") : Nv105T.t("rc137_stats_sub"));
        s.setTextColor(0xCCCFE8FF); s.setTextSize(12.5f); s.setMaxLines(2);
        col.addView(t); col.addView(s);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f); cl.leftMargin = dp(c, 12); cl.rightMargin = dp(c, 6);
        row.addView(col, cl);
        if (home) {
            TextView x = new TextView(c);
            x.setText("\u2715");
            x.setTextColor(0xB3FFFFFF); x.setTextSize(15f); x.setGravity(Gravity.CENTER);
            x.setContentDescription(Nv105T.t("rc137_hide"));
            x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try { prefs().edit().putBoolean(hideKey(m), true).apply(); } catch (Throwable ignored) {}
                row.setVisibility(View.GONE);
                wrap.setPadding(0, 0, 0, 0);
            }});
            row.addView(x, new LinearLayout.LayoutParams(dp(c, 36), dp(c, 36)));
        } else {
            TextView ch = new TextView(c);
            ch.setText("\u203A"); ch.setTextColor(0xE6FFFFFF); ch.setTextSize(24f); ch.setGravity(Gravity.CENTER);
            if (locked) ch.setAlpha(0.35f);
            row.addView(ch, new LinearLayout.LayoutParams(dp(c, 28), -2));
        }
        if (locked) t.setTextColor(0xB3FFFFFF);
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(v.getContext()); } });

        wrap.addView(row, new FrameLayout.LayoutParams(-1, -2));
        return wrap;
    }

    static Activity act(Context c) {
        Context x = c;
        for (int i = 0; i < 6 && x instanceof android.content.ContextWrapper; i++) {
            if (x instanceof Activity) return (Activity) x;
            x = ((android.content.ContextWrapper) x).getBaseContext();
        }
        try { return NvCtx.activity(); } catch (Throwable t) { return null; }
    }

    public static void open(Context c) {
        try {
            Activity a = act(c);
            if (a == null) return;
            if (Nv139Guest.blockRecap(a)) return;
            String m = mode();
            if (m == null) return;
            if (!unlocked(m)) {
                Nv137RecapStory.toast(a, Nv105T.f("rc149_locked_toast", gateFlame(a), Nv149RcPure.GATE_DAYS));
                return;
            }
            Nv137RecapStory.show(a, !inSeason());
        } catch (Throwable t) { Log.w(TAG, "137 open", t); }
    }


    static final class Glyph extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean locked;
        Glyph(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f;
            long T = android.os.SystemClock.uptimeMillis();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new android.graphics.RadialGradient(cx, cy, r * 0.55f, new int[]{0xFFFFF4C2, 0xFFFFB65C, 0x00FF7A3C}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, r * 0.55f, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * 0.06f)); p.setColor(0x993DFFC8);
            cv.save(); cv.rotate(-22f, cx, cy);
            cv.drawOval(new RectF(cx - r * 0.95f, cy - r * 0.38f, cx + r * 0.95f, cy + r * 0.38f), p);
            double a = (T % 5000) / 5000.0 * Math.PI * 2;
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF8FE3FF);
            cv.drawCircle(cx + (float) Math.cos(a) * r * 0.95f, cy + (float) Math.sin(a) * r * 0.38f, r * 0.12f, p);
            cv.restore();
            if (locked) {
                p.setShader(null);
                float lw = r * 0.62f, lh = r * 0.5f, lx = w - lw - r * 0.02f, ly = h - lh - r * 0.02f;
                p.setStyle(Paint.Style.FILL); p.setColor(0xE6050B18);
                cv.drawCircle(lx + lw / 2f, ly + lh * 0.45f, r * 0.48f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.5f, r * 0.08f)); p.setColor(0xFFCFE8FF);
                cv.drawArc(new RectF(lx + lw * 0.22f, ly - lh * 0.42f, lx + lw * 0.78f, ly + lh * 0.3f), 180f, 180f, false, p);
                p.setStyle(Paint.Style.FILL);
                cv.drawRoundRect(new RectF(lx + lw * 0.1f, ly, lx + lw * 0.9f, ly + lh * 0.75f), r * 0.08f, r * 0.08f, p);
                return;
            }
            if (isShown()) postInvalidateDelayed(Nv157Mode.frameDelay(50));
        }
    }


    static final class Item {
        String id, title, sub, thumb; long ms; int plays; android.graphics.Bitmap img;


        long firstAt; int topMonth = -1; int songsN, daysN; String topSongId, topSongTitle, genre; int year;
    }


    static final class YearStat { int year; long ms; int plays; Item song, artist; }

    static final class Data {
        int year; long fromMs;
        long totalMs; int plays, songs, artists, activeDays;
        List<Item> topSongs = new ArrayList<Item>(), topArtists = new ArrayList<Item>();
        long[] monthMs = new long[12]; int topMonth = -1;
        long[] hourMs = new long[24];
        int longestRun, longestEndDay; int curDays, curTier;
        String genre;

        Item firstSong; long firstAt;
        Item replaySong; int replayCount; long replayDay;
        List<String> musicIds = new ArrayList<String>();
        int karakter;

        String name;
        List<Item> fav = new ArrayList<Item>();
        int tasteAge = -1, era = -1;
        List<Nv302RcPure.GenreRank> genres = new ArrayList<Nv302RcPure.GenreRank>();
        List<Item> genreSongs = new ArrayList<Item>();
        int genreTotal;
        long[] moodMs = new long[6];
        boolean moodReal;
        int status = 6, location = 5;
        List<YearStat> years = new ArrayList<YearStat>();
        boolean enriched;
        int friends = -1;
        boolean empty() { return plays == 0 || totalMs < 60000; }
    }

    static long num(String s) { try { return s == null ? 0 : Long.parseLong(s.trim()); } catch (Throwable t) { try { return Math.round(Double.parseDouble(s)); } catch (Throwable e) { return 0; } } }


    static List<Item> sortTop158(List<Item> in) {
        java.util.Map<String, Item> byId = new java.util.HashMap<String, Item>();
        List<Nv158DlPure.SongStat> stats = new ArrayList<Nv158DlPure.SongStat>();
        for (Item it : in) { byId.put(it.id, it); stats.add(new Nv158DlPure.SongStat(it.id, it.title, it.plays, it.ms)); }
        List<Item> out = new ArrayList<Item>();
        for (Nv158DlPure.SongStat s : Nv158DlPure.topSongs(stats, 0)) out.add(byId.get(s.id));
        return out;
    }

    static Data load() {
        Data d = new Data();
        d.year = year();
        long from = yearStartMs();
        d.fromMs = from;
        String W = " WHERE e.timestamp >= " + from + " ";
        List<String[]> r = Nv120.q("SELECT IFNULL(SUM(e.playTime),0), COUNT(*), COUNT(DISTINCT e.songId), COUNT(DISTINCT e.timestamp / 86400000) FROM event e" + W);
        if (!r.isEmpty()) { String[] x = r.get(0); d.totalMs = num(x[0]); d.plays = (int) num(x[1]); d.songs = (int) num(x[2]); d.activeDays = (int) num(x[3]); }
        r = Nv120.q("SELECT COUNT(DISTINCT m.artistId) FROM event e JOIN song_artist_map m ON m.songId = e.songId" + W);
        if (!r.isEmpty()) d.artists = (int) num(r.get(0)[0]);


        r = Nv120.q("SELECT s.id, s.title, s.thumbnailUrl, SUM(e.playTime) AS pt, COUNT(*) AS n, "
                + "(SELECT GROUP_CONCAT(a.name, ', ') FROM song_artist_map m JOIN artist a ON a.id = m.artistId WHERE m.songId = s.id) "
                + "FROM event e JOIN song s ON s.id = e.songId" + W + "GROUP BY e.songId ORDER BY n DESC, pt DESC LIMIT 5");
        for (String[] x : r) { Item it = new Item(); it.id = x[0]; it.title = x[1]; it.thumb = x[2]; it.ms = num(x[3]); it.plays = (int) num(x[4]); it.sub = x[5]; d.topSongs.add(it); }
        d.topSongs = sortTop158(d.topSongs);
        String AR = "(SELECT GROUP_CONCAT(a.name, ', ') FROM song_artist_map m JOIN artist a ON a.id = m.artistId WHERE m.songId = s.id)";
        try {
            r = Nv120.q("SELECT e.songId, SUM(e.playTime) AS pt FROM event e" + W + "GROUP BY e.songId ORDER BY COUNT(*) DESC, pt DESC LIMIT 20");
            for (String[] x : r) if (x[0] != null) d.musicIds.add(x[0]);
            r = Nv120.q("SELECT s.id, s.title, s.thumbnailUrl, e.timestamp, " + AR + " FROM event e JOIN song s ON s.id = e.songId" + W + "ORDER BY e.timestamp ASC LIMIT 1");
            if (!r.isEmpty()) { String[] x = r.get(0); Item it = new Item(); it.id = x[0]; it.title = x[1]; it.thumb = x[2]; it.sub = x[4]; d.firstSong = it; d.firstAt = num(x[3]); }
            r = Nv120.q("SELECT s.id, s.title, s.thumbnailUrl, e.timestamp / 86400000 AS dy, COUNT(*) AS n, " + AR
                    + " FROM event e JOIN song s ON s.id = e.songId" + W + "GROUP BY e.songId, dy ORDER BY n DESC, SUM(e.playTime) DESC LIMIT 1");
            if (!r.isEmpty()) { String[] x = r.get(0); Item it = new Item(); it.id = x[0]; it.title = x[1]; it.thumb = x[2]; it.sub = x[5]; it.plays = (int) num(x[4]);
                d.replayCount = it.plays; d.replayDay = num(x[3]); if (d.replayCount >= 2) d.replaySong = it; }
        } catch (Throwable t149) { Log.w(TAG, "149 rc load", t149); }
        r = Nv120.q("SELECT a.id, a.name, a.thumbnailUrl, SUM(e.playTime) AS pt, COUNT(*) FROM event e JOIN song_artist_map m ON m.songId = e.songId "
                + "JOIN artist a ON a.id = m.artistId" + W + "GROUP BY a.id ORDER BY pt DESC LIMIT 5");
        for (String[] x : r) { Item it = new Item(); it.id = x[0]; it.title = x[1]; it.thumb = x[2]; it.ms = num(x[3]); it.plays = (int) num(x[4]); d.topArtists.add(it); }
        r = Nv120.q("SELECT CAST(strftime('%m', e.timestamp / 1000, 'unixepoch') AS INTEGER), SUM(e.playTime) FROM event e" + W + "GROUP BY 1");
        long best = 0;
        for (String[] x : r) { int mo = (int) num(x[0]) - 1; if (mo >= 0 && mo < 12) { d.monthMs[mo] = num(x[1]); if (d.monthMs[mo] > best) { best = d.monthMs[mo]; d.topMonth = mo; } } }
        r = Nv120.q("SELECT CAST(strftime('%H', e.timestamp / 1000, 'unixepoch') AS INTEGER), SUM(e.playTime) FROM event e" + W + "GROUP BY 1");
        for (String[] x : r) { int h = (int) num(x[0]); if (h >= 0 && h < 24) d.hourMs[h] = num(x[1]); }

        r = Nv120.q("SELECT DISTINCT e.timestamp / 86400000 FROM event e" + W + "ORDER BY 1");
        long prev = Long.MIN_VALUE; int run = 0;
        for (String[] x : r) {
            long day = num(x[0]);
            run = day == prev + 1 ? run + 1 : 1;
            if (run > d.longestRun) { d.longestRun = run; d.longestEndDay = (int) day; }
            prev = day;
        }
        try { d.curDays = Nv112.streakDays(); } catch (Throwable ignored) {}
        try { d.curTier = Nv134.tierOf(d.curDays); } catch (Throwable ignored) {}
        d.karakter = Nv137RecapStory.pickKarakter(d);


        try {
            Nv113Social.Graph g = Nv113Social.LAST;
            if (g != null) d.friends = g.mutual().size();
        } catch (Throwable ignored) {}
        try { load302(d, W); } catch (Throwable t) { Log.w(TAG, "302 load", t); }
        finish302(d);
        return d;
    }


    static void load302(Data d, String W) {
        try { d.name = Nv112.name(); } catch (Throwable ignored) {}
        String AR = "(SELECT GROUP_CONCAT(a.name, ', ') FROM song_artist_map m JOIN artist a ON a.id = m.artistId WHERE m.songId = s.id)";
        List<String[]> r = Nv120.q("SELECT s.id, s.title, s.thumbnailUrl, SUM(e.playTime) AS pt, COUNT(*) AS n, " + AR + ", s.year "
                + "FROM event e JOIN song s ON s.id = e.songId" + W + "GROUP BY e.songId ORDER BY n DESC, pt DESC LIMIT 20");
        for (String[] x : r) {
            Item it = new Item(); it.id = x[0]; it.title = x[1]; it.thumb = x[2]; it.ms = num(x[3]);
            it.plays = (int) num(x[4]); it.sub = x[5]; it.year = (int) num(x[6]); d.fav.add(it);
        }

        for (int i = 0; i < Math.min(3, d.topSongs.size()); i++) {
            Item it = d.topSongs.get(i);
            r = Nv120.q("SELECT MIN(e.timestamp) FROM event e WHERE e.songId = ? AND e.timestamp >= " + d.fromMs, it.id);
            if (!r.isEmpty()) it.firstAt = num(r.get(0)[0]);
            r = Nv120.q("SELECT CAST(strftime('%m', e.timestamp / 1000, 'unixepoch') AS INTEGER), SUM(e.playTime) AS pt "
                    + "FROM event e WHERE e.songId = ? AND e.timestamp >= " + d.fromMs + " GROUP BY 1 ORDER BY pt DESC LIMIT 1", it.id);
            if (!r.isEmpty()) it.topMonth = (int) num(r.get(0)[0]) - 1;
        }

        for (Item it : d.topArtists) {
            r = Nv120.q("SELECT MIN(e.timestamp), COUNT(DISTINCT e.songId), COUNT(DISTINCT e.timestamp / 86400000) "
                    + "FROM event e JOIN song_artist_map m ON m.songId = e.songId WHERE m.artistId = ? AND e.timestamp >= " + d.fromMs, it.id);
            if (!r.isEmpty()) { it.firstAt = num(r.get(0)[0]); it.songsN = (int) num(r.get(0)[1]); it.daysN = (int) num(r.get(0)[2]); }
            r = Nv120.q("SELECT s.id, s.title FROM event e JOIN song_artist_map m ON m.songId = e.songId JOIN song s ON s.id = e.songId "
                    + "WHERE m.artistId = ? AND e.timestamp >= " + d.fromMs + " GROUP BY e.songId ORDER BY COUNT(*) DESC, SUM(e.playTime) DESC LIMIT 1", it.id);
            if (!r.isEmpty()) { it.topSongId = r.get(0)[0]; it.topSongTitle = r.get(0)[1]; }
        }

        r = Nv120.q("SELECT CAST(strftime('%Y', e.timestamp / 1000, 'unixepoch') AS INTEGER) AS y, SUM(e.playTime), COUNT(*) "
                + "FROM event e GROUP BY y ORDER BY y");
        List<YearStat> all = new ArrayList<YearStat>();
        for (String[] x : r) {
            YearStat ys = new YearStat(); ys.year = (int) num(x[0]); ys.ms = num(x[1]); ys.plays = (int) num(x[2]);
            if (ys.year >= 1900 && ys.plays > 0) all.add(ys);
        }
        if (all.size() > 8) all = new ArrayList<YearStat>(all.subList(all.size() - 8, all.size()));
        for (YearStat ys : all) {
            long y0 = yearStartMs(ys.year), y1 = yearStartMs(ys.year + 1);
            String yw = " WHERE e.timestamp >= " + y0 + " AND e.timestamp < " + y1 + " ";
            List<String[]> s = Nv120.q("SELECT s.id, s.title, s.thumbnailUrl, SUM(e.playTime) AS pt, COUNT(*) AS n, " + AR
                    + " FROM event e JOIN song s ON s.id = e.songId" + yw + "GROUP BY e.songId ORDER BY n DESC, pt DESC LIMIT 1");
            if (!s.isEmpty()) { Item it = new Item(); it.id = s.get(0)[0]; it.title = s.get(0)[1]; it.thumb = s.get(0)[2];
                it.ms = num(s.get(0)[3]); it.plays = (int) num(s.get(0)[4]); it.sub = s.get(0)[5]; ys.song = it; }
            s = Nv120.q("SELECT a.id, a.name, a.thumbnailUrl, SUM(e.playTime) AS pt, COUNT(*) FROM event e "
                    + "JOIN song_artist_map m ON m.songId = e.songId JOIN artist a ON a.id = m.artistId" + yw
                    + "GROUP BY a.id ORDER BY pt DESC LIMIT 1");
            if (!s.isEmpty()) { Item it = new Item(); it.id = s.get(0)[0]; it.title = s.get(0)[1]; it.thumb = s.get(0)[2];
                it.ms = num(s.get(0)[3]); it.plays = (int) num(s.get(0)[4]); ys.artist = it; }
            d.years.add(ys);
        }
    }

    static long yearStartMs(int y) {
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.clear(); u.set(y, Calendar.JANUARY, 1, 0, 0, 0);
        return u.getTimeInMillis();
    }


    static void enrich302(Data d) {
        if (d == null || d.empty()) return;


        try { d.friends = Nv113Social.graph().mutual().size(); }
        catch (Throwable t) { Log.w(TAG, "311 friends", t); }
        String AR = "(SELECT GROUP_CONCAT(a.name, ', ') FROM song_artist_map m JOIN artist a ON a.id = m.artistId WHERE m.songId = s.id)";
        List<String[]> r = Nv120.q("SELECT s.id, s.title, s.thumbnailUrl, SUM(e.playTime) AS pt, COUNT(*) AS n, " + AR + ", s.year "
                + "FROM event e JOIN song s ON s.id = e.songId WHERE e.timestamp >= " + d.fromMs
                + " GROUP BY e.songId ORDER BY pt DESC LIMIT 30");
        List<Item> top = new ArrayList<Item>();
        for (String[] x : r) {
            Item it = new Item(); it.id = x[0]; it.title = x[1]; it.thumb = x[2]; it.ms = num(x[3]);
            it.plays = (int) num(x[4]); it.sub = x[5]; it.year = (int) num(x[6]); top.add(it);
        }
        try { Nv120List.loadInfoCache(); } catch (Throwable ignored) {}
        for (Item it : top) {
            try {
                com.metrolist.music.models.MediaMetadata md = Nv120.md(it.id);
                if (md == null) continue;
                Nv120List.Info info = Nv120List.info(md);
                if (info != null) {
                    if (info.genre != null && info.genre.trim().length() > 0) it.genre = info.genre.trim();
                    if (it.year <= 0 && info.year > 0) it.year = info.year;
                }
            } catch (Throwable ignored) {}
        }
        try { Nv120List.saveInfoCache(); } catch (Throwable ignored) {}

        int n = top.size();
        String[] gnames = new String[n]; long[] gw = new long[n];
        int[] yrs = new int[n]; long[] yw = new long[n];
        long[] mood = new long[6];
        for (int i = 0; i < n; i++) {
            Item it = top.get(i);
            gnames[i] = it.genre; gw[i] = it.ms; yrs[i] = it.year; yw[i] = it.ms;
            int mi = Nv302RcPure.moodIndex(Nv120List.mood(it.genre));
            if (mi >= 0) mood[mi] += it.ms;
            for (Item f : d.fav) if (f.id != null && f.id.equals(it.id)) { f.genre = it.genre; if (f.year <= 0) f.year = it.year; }
        }
        d.genreTotal = Nv302RcPure.genreCount(gnames, gw);
        d.genres = Nv302RcPure.genreRank(gnames, gw, 5);
        d.genreSongs = new ArrayList<Item>();
        for (Nv302RcPure.GenreRank g : d.genres) {
            Item best = null;
            for (Item it : top) if (it.genre != null && it.genre.equalsIgnoreCase(g.name)
                    && (best == null || it.plays > best.plays)) best = it;
            d.genreSongs.add(best);
        }
        long moodTot = 0; for (long v : mood) moodTot += v;
        if (moodTot > 0) { d.moodMs = mood; d.moodReal = true; }
        int dated = 0; for (int y : yrs) if (y >= 1900) dated++;
        double avg = Nv302RcPure.avgYear(yrs, yw);
        if (Nv302RcPure.tasteKnown(dated, Nv302RcPure.yearCoverage(yrs, yw))) {
            d.tasteAge = Nv302RcPure.tasteAge(avg, d.year);
            d.era = Nv302RcPure.eraDecade(avg);
        }
        d.enriched = true;
        finish302(d);
    }


    static void finish302(Data d) {
        long tot = Math.max(1, d.totalMs);
        double topShare = d.genres.isEmpty() ? 0 : d.genres.get(0).weight / (double) tot;
        long[] mood = d.moodMs;
        if (!d.moodReal) {
            mood = new long[6];
            for (int h = 0; h < 24; h++) {
                if (h >= 22 || h < 4) mood[Nv302RcPure.MOOD_CALM] += d.hourMs[h];
                else if (h < 10) mood[Nv302RcPure.MOOD_HAPPY] += d.hourMs[h];
                else if (h < 17) mood[Nv302RcPure.MOOD_ENERGY] += d.hourMs[h];
                else mood[Nv302RcPure.MOOD_RELAX] += d.hourMs[h];
            }
        }
        d.status = Nv302RcPure.status(d.genreTotal, topShare, mood);
        long night = 0, dawn = 0;
        for (int h = 0; h < 24; h++) {
            if (h >= 22 || h < 4) night += d.hourMs[h];
            if (h >= 4 && h < 10) dawn += d.hourMs[h];
        }
        d.location = Nv302RcPure.location(mood, night / (double) tot, dawn / (double) tot);
    }
}
