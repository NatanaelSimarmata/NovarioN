package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * NovarioN 1.23 r2 task 21 (Nova 2026-12-12 13:06 + decisions 13:10, worker dic) — lyric settings of the Dynamic
 * Island EXPANDED card + its own translation fetcher.
 *
 * Settings (page rows built by {@link #rows}, inserted into Nv145Di.page by the coordinator):
 *  (a) Animasi lirik  — the card's 8 animations (Pudar … 3 baris, Kotak). Pref dic153_anim; unset = follows ly147_anim
 *      (the floating lyrics panel), exactly the 1.12–1.23 behaviour, so nothing changes until the user picks one here.
 *  (b) Lirik / Terjemahan / Keduanya — pref dic153_mode.
 *  (c) Bahasa terjemahan — only for Terjemahan + Keduanya; the 7 codes of the player's 'Bahasa target' picker
 *      (NovarionLocale.aiTargetCodes: id, en, en-GB, fr, hu, ja, zh-HK). Pref dic153_lang; unset = player's
 *      translateLanguage (normalized like NovarionLocale.aiTarget).
 *  (d) Warna lirik — 8 swatches + custom (hue / saturation / brightness sliders, no keyboard). Pref dic153_col; 0 = default.
 *
 * Translation: the SAME Google path as the player's 'Terjemahan lirik AI' engine (LyricsTranslationHelper with
 * aiProvider Google → GoogleTranslateService: keyless gtx endpoint, per line, same parameters, same Nv112.gtl target
 * mapping, response parsed by GoogleTranslateService.parse). It is called line-by-line from here instead of through
 * LyricsTranslationHelper.translateLyrics, because that helper cancels the player's running translation job (global
 * static), flips the global status, clears the player's per-line flows and stores into LyricsEntity with ITS language —
 * the DI card may use another language than the player. No Gemini / NovarioN AI, no AI 8/day counter, no account
 * check (guests work). Each song+language+lyrics is translated once: memory LRU + small files in files/nv153dic/.
 */
public final class Nv153DiCard {
    private Nv153DiCard() {}
    static final String TAG = "Nv153DiCard";

    static final String K_ANIM = "dic153_anim", K_MODE = "dic153_mode", K_LANG = "dic153_lang", K_COL = "dic153_col";

    static {
        p("dic153_sec", "Lyrics on the expanded card", "Lirik di kartu diperluas", "Paroles sur la carte agrandie", "Dalszöveg a kibontott kártyán", "展開カードの歌詞", "展開卡片上的歌詞");
        p("dic153_anim", "Lyric animation", "Animasi lirik", "Animation des paroles", "Dalszöveg-animáció", "歌詞アニメーション", "歌詞動畫");
        p("dic153_show", "Show", "Tampilkan", "Afficher", "Megjelenítés", "表示", "顯示");
        p("dic153_m_lyr", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        p("dic153_m_tr", "Translation", "Terjemahan", "Traduction", "Fordítás", "翻訳", "翻譯");
        p("dic153_m_both", "Both", "Keduanya", "Les deux", "Mindkettő", "両方", "兩者");
        p("dic153_m_d", "Both = smaller text, original on top and the translation below.",
                "Keduanya = teks lebih kecil, lirik asli di atas dan terjemahan di bawah.",
                "Les deux = texte plus petit, original en haut et traduction en dessous.",
                "Mindkettő = kisebb szöveg, fent az eredeti, alatta a fordítás.",
                "両方 = 小さめの文字で、上に原文、下に翻訳。", "兩者 = 字體較小，上方為原文、下方為翻譯。");
        p("dic153_lang", "Translation language", "Bahasa terjemahan", "Langue de traduction", "Fordítás nyelve", "翻訳言語", "翻譯語言");
        p("dic153_lang_d", "Free Google translation, the same engine as the player's lyrics translation. Each song is translated once and kept.",
                "Terjemahan Google gratis, mesin yang sama dengan terjemahan lirik di pemutar. Tiap lagu diterjemahkan sekali lalu disimpan.",
                "Traduction Google gratuite, le même moteur que la traduction des paroles du lecteur. Chaque titre est traduit une fois puis gardé.",
                "Ingyenes Google-fordítás, ugyanaz a motor, mint a lejátszó dalszöveg-fordítása. Minden dal egyszer fordítódik le, és megmarad.",
                "無料の Google 翻訳（プレーヤーの歌詞翻訳と同じエンジン）。各曲は一度だけ翻訳して保存します。",
                "免費 Google 翻譯，與播放器歌詞翻譯相同的引擎。每首歌只翻譯一次並保存。");
        p("dic153_col", "Lyric colour", "Warna lirik", "Couleur des paroles", "Dalszöveg színe", "歌詞の色", "歌詞顏色");
        p("dic153_custom", "Custom", "Kustom", "Personnalisée", "Egyéni", "カスタム", "自訂");
        p("dic153_hue", "Hue", "Rona", "Teinte", "Árnyalat", "色相", "色相");
        p("dic153_sat", "Saturation", "Saturasi", "Saturation", "Telítettség", "彩度", "飽和度");
        p("dic153_val", "Brightness", "Kecerahan", "Luminosité", "Fényerő", "明るさ", "亮度");
        p("dic153_ok", "Apply", "Terapkan", "Appliquer", "Alkalmaz", "適用", "套用");
        p("dic153_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        p("dic153_c_def", "Default", "Bawaan", "Par défaut", "Alapértelmezett", "デフォルト", "預設");
        p("dic153_c_gold", "Gold", "Emas", "Or", "Arany", "ゴールド", "金色");
        p("dic153_c_mint", "Mint", "Mint", "Menthe", "Menta", "ミント", "薄荷");
        p("dic153_c_sky", "Sky", "Langit", "Ciel", "Égkék", "スカイ", "天藍");
        p("dic153_c_pink", "Pink", "Merah muda", "Rose", "Rózsaszín", "ピンク", "粉紅");
        p("dic153_c_violet", "Violet", "Ungu", "Violet", "Ibolya", "バイオレット", "紫羅蘭");
        p("dic153_c_orange", "Orange", "Oranye", "Orange", "Narancs", "オレンジ", "橙色");
        p("dic153_c_lime", "Lime", "Hijau limau", "Citron vert", "Lime", "ライム", "萊姆綠");
        // task 22 panel (Nv153DiFx) texts live here too, so one text class covers both
        p("dic153_fail", "Can't show the panel over other apps", "Panel tidak bisa tampil di atas aplikasi lain",
                "Impossible d'afficher le panneau par-dessus les autres applis", "A panel nem jeleníthető meg más alkalmazások felett",
                "他のアプリの上にパネルを表示できません", "無法在其他應用程式上方顯示面板");
        p("dic153_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        p("dic153_nosong", "Nothing is playing", "Tidak ada lagu yang diputar", "Rien en cours de lecture", "Semmi sem szól", "再生中の曲はありません", "目前沒有播放");
        p("dic153_bass", "Bass", "Bass", "Basses", "Mély", "低音", "低音");
        p("dic153_virt", "Surround", "Surround", "Surround", "Térhatás", "サラウンド", "環繞");
        p("dic153_album", "Album", "Album", "Album", "Album", "アルバム", "專輯");
        p("dic153_dur", "Duration", "Durasi", "Durée", "Hossz", "長さ", "長度");
    }

    // ---- hooks of worker di (Nv153DiHook loads this class by name; no edit in di's files needed)
    static {
        try {
            Nv153DiHook.lyr = new Nv153DiHook.Lyr() {
                public Nv121Lrc.Lyrics map(String songId, Nv121Lrc.Lyrics timed) {
                    // the card line draws translation / Keduanya itself (Nv153DiCardLy); here only warm the translation
                    try { if (timed != null && Nv153DiCardPure.needsTranslation(mode())) lines(songId, timed, lang()); } catch (Throwable ignored) {}
                    return timed;
                }
                public void style(View lyricView, boolean preview) { install(lyricView, preview); }
            };
        } catch (Throwable t) { Log.w(TAG, "hook", t); }
    }

    /** Puts a Nv153DiCardLy right after the island's Nv149DiLy (same parent, same layout params) and hides the original. */
    static void install(View v, boolean preview) {
        try {
            if (!(v instanceof Nv149DiLy) || !(v.getParent() instanceof android.view.ViewGroup)) return;
            android.view.ViewGroup p = (android.view.ViewGroup) v.getParent();
            for (int i = 0; i < p.getChildCount(); i++) {
                View c = p.getChildAt(i);
                if (c instanceof Nv153DiCardLy && ((Nv153DiCardLy) c).src == v) {   // restyle(): already there
                    v.setVisibility(View.GONE);
                    ((Nv153DiCardLy) c).readAnim(true);
                    c.invalidate();
                    return;
                }
            }
            Nv153DiCardLy mine = new Nv153DiCardLy(v.getContext(), preview, (Nv149DiLy) v);
            android.view.ViewGroup.LayoutParams lp = v.getLayoutParams();
            android.view.ViewGroup.LayoutParams copy;
            if (lp instanceof LinearLayout.LayoutParams) copy = new LinearLayout.LayoutParams((LinearLayout.LayoutParams) lp);
            else if (lp instanceof android.view.ViewGroup.MarginLayoutParams) copy = new android.view.ViewGroup.MarginLayoutParams((android.view.ViewGroup.MarginLayoutParams) lp);
            else if (lp != null) copy = new android.view.ViewGroup.LayoutParams(lp);
            else copy = new LinearLayout.LayoutParams(-1, -2);
            p.addView(mine, p.indexOfChild(v) + 1, copy);
            v.setVisibility(View.GONE);
        } catch (Throwable t) { Log.w(TAG, "install", t); try { v.setVisibility(View.VISIBLE); } catch (Throwable ignored) {} }
    }

    static void p(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }
    static String t(String k) { return Nv105T.t(k); }
    /** Forces this class (and its texts) to load. */
    static void touch() {}

    static SharedPreferences sp() { return NvCtx.prefs(); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== prefs (read by Nv153DiCardLy ~2.5x/s)
    static int anim() { return Nv149DiPure.A_KARAOKE; }   // r24 task 2: Animasi lirik menu deleted, karaoke default

    static int mode() { try { return Nv153DiCardPure.normMode(sp().getInt(K_MODE, 0)); } catch (Throwable t) { return 0; } }

    static int color() { try { return Nv153DiCardPure.normColor(sp().getInt(K_COL, 0)); } catch (Throwable t) { return Nv153DiCardPure.DEFAULT_COLOR; } }

    static volatile String playerLang;     // player's translateLanguage (DataStore), read in the background
    static volatile long playerLangAt;

    static String lang() {
        String own = null;
        try { own = sp().getString(K_LANG, null); } catch (Throwable ignored) {}
        if (Nv153DiCardPure.langIndex(own) < 0) refreshPlayerLang();
        return Nv153DiCardPure.effectiveLang(own, playerLang);
    }

    static void refreshPlayerLang() {
        long now = SystemClock.uptimeMillis();
        if (playerLangAt != 0 && now - playerLangAt < 10000) return;
        playerLangAt = now;
        try {
            NvUtil.IMG.execute(new Runnable() { public void run() {
                try {
                    Context c = NvCtx.ctx();
                    String l = c == null ? null : NvPrefs.string(c, "translateLanguage");
                    if (l == null) try { l = com.metrolist.music.constants.PreferenceKeysKt.getDefaultTranslateLanguage(); } catch (Throwable ignored) {}
                    playerLang = l;
                } catch (Throwable t) { Log.w(TAG, "plang", t); }
            }});
        } catch (Throwable ignored) {}
    }

    // ================================================================== translation cache + fetch
    static final int MEM_MAX = 24, DISK_MAX = 200;
    static final Map<String, String[]> MEM = new LinkedHashMap<String, String[]>(32, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, String[]> e) { return size() > MEM_MAX; }
    };
    static final HashMap<String, Integer> ROUNDS = new HashMap<String, Integer>();
    static final HashMap<String, Long> FAILED_AT = new HashMap<String, Long>();
    static final java.util.HashSet<String> RUNNING = new java.util.HashSet<String>();
    static volatile long blockedUntil;     // HTTP 429 from the endpoint = stop asking for a while (no hammering)
    static final ExecutorService JOB = Executors.newSingleThreadExecutor();
    static final ExecutorService LINES = Executors.newFixedThreadPool(3);

    // last lookup (cheap path for every frame)
    static Nv121Lrc.Lyrics lastL; static String lastLang, lastKey; static List<String> lastTexts;

    /**
     * Per-line translations for the card's lyrics (index = L.lines index, null = none / not yet), or null while
     * nothing is known yet. Starts a background translation when needed. Main thread, cheap. Never throws.
     */
    static String[] lines(String songId, Nv121Lrc.Lyrics L, String lang) {
        try {
            if (L == null || L.empty()) return null;
            String key;
            List<String> texts;
            synchronized (MEM) {
                if (L == lastL && lang.equals(lastLang)) { key = lastKey; texts = lastTexts; }
                else {
                    texts = new ArrayList<String>(L.lines.size());
                    for (Nv121Lrc.Line ln : L.lines) texts.add(ln.text);
                    key = Nv153DiCardPure.cacheKey(songId, lang, texts);
                    lastL = L; lastLang = lang; lastKey = key; lastTexts = texts;
                }
                String[] hit = MEM.get(key);
                if (hit != null && Nv153DiCardPure.countMissing(texts, hit) == 0) return hit;
                start(key, texts, lang);
                return hit;
            }
        } catch (Throwable t) { Log.w(TAG, "lines", t); return null; }
    }

    /** Background prefetch for the playing song (optional hook from the island tick; the card also asks itself). */
    public static void prefetch(String songId) {
        try {
            if (!Nv153DiCardPure.needsTranslation(mode())) return;
            Nv121Lrc.Lyrics L = Nv148DiLy.lyrics(songId);
            if (L != null) lines(songId, L, lang());
        } catch (Throwable ignored) {}
    }

    /** Call with MEM locked. */
    static void start(final String key, final List<String> texts, final String lang) {
        if (RUNNING.contains(key)) return;
        long now = SystemClock.uptimeMillis();
        if (now < blockedUntil) return;
        Integer r = ROUNDS.get(key);
        int rounds = r == null ? 0 : r;
        long wait = Nv153DiCardPure.againAfter(rounds);
        if (wait < 0) return;                                   // gave up for this session
        Long f = FAILED_AT.get(key);
        if (f != null && now - f < wait) return;
        RUNNING.add(key);
        ROUNDS.put(key, rounds + 1);
        JOB.execute(new Runnable() { public void run() {
            String[] out = null;
            try { out = translate(key, texts, lang); } catch (Throwable t) { Log.w(TAG, "job", t); }
            synchronized (MEM) {
                RUNNING.remove(key);
                if (out != null) MEM.put(key, out);
                if (out == null || Nv153DiCardPure.countMissing(texts, out) > 0) FAILED_AT.put(key, SystemClock.uptimeMillis());
            }
        }});
    }

    static File dir() {
        try {
            Context c = NvCtx.ctx();
            if (c == null) return null;
            File d = new File(c.getFilesDir(), "nv153dic");
            if (!d.isDirectory()) d.mkdirs();
            return d;
        } catch (Throwable t) { return null; }
    }

    /** Background. Disk cache first, then the Google path line by line (unique lines, 3 at a time). */
    static String[] translate(String key, List<String> texts, final String lang) throws Exception {
        File d = dir();
        File f = d == null ? null : new File(d, Nv153DiCardPure.fileName(key));
        if (f != null && f.isFile()) {
            String[] st = Nv153DiCardPure.decode(key, read(f));
            if (st != null && st.length == texts.size()) {
                try { f.setLastModified(System.currentTimeMillis()); } catch (Throwable ignored) {}
                return st;
            }
        }
        List<String> uniq = Nv153DiCardPure.unique(texts);
        final Map<String, String> tr = new HashMap<String, String>();
        synchronized (MEM) {   // keep what an earlier partial round already got
            String[] prev = MEM.get(key);
            if (prev != null) for (int i = 0; i < prev.length && i < texts.size(); i++)
                if (prev[i] != null && texts.get(i) != null) tr.put(texts.get(i).trim(), prev[i]);
        }
        List<Future<?>> fs = new ArrayList<Future<?>>();
        for (final String s : uniq) {
            if (tr.containsKey(s)) continue;
            fs.add(LINES.submit(new Runnable() { public void run() {
                String v = one(s, lang);
                if (v != null) synchronized (tr) { tr.put(s, v); }
            }}));
        }
        for (Future<?> x : fs) try { x.get(); } catch (Throwable ignored) {}
        String[] out;
        synchronized (tr) { out = Nv153DiCardPure.mapBack(texts, tr); }
        if (Nv153DiCardPure.countMissing(texts, out) == 0 && f != null) {
            write(f, Nv153DiCardPure.encode(key, out));
            prune(d);
        }
        return out;
    }

    /** One line through the engine's Google path (same URL + parameters as GoogleTranslateService.fetchLine). */
    static String one(String text, String lang) {
        for (int attempt = 0; ; attempt++) {
            if (SystemClock.uptimeMillis() < blockedUntil) return null;
            HttpURLConnection c = null;
            try {
                String q = "client=gtx&sl=auto&tl=" + URLEncoder.encode(Nv153DiCardPure.gtxTarget(lang), "UTF-8")
                        + "&dt=t&dt=rm&q=" + URLEncoder.encode(text, "UTF-8");
                c = (HttpURLConnection) new URL("https://translate.googleapis.com/translate_a/single?" + q).openConnection();
                c.setRequestProperty("User-Agent", "Mozilla/5.0");
                c.setConnectTimeout(10000); c.setReadTimeout(15000);
                int code = c.getResponseCode();
                if (code == 429 || code == 403) { blockedUntil = SystemClock.uptimeMillis() + 15 * 60000L; return null; }   // hard stop
                if (code == 200) {
                    InputStream in = c.getInputStream();
                    String json = new String(NvUtil.readAll(in), "UTF-8");
                    in.close();
                    String r = null;
                    try { r = com.metrolist.music.api.GoogleTranslateService.parse(json, null, false); } catch (Throwable ignored) { r = Nv153DiCardPure.parseGtx(json); }
                    r = Nv153DiCardPure.clean(r);
                    if (r != null && r.length() > 0) return r;
                }
            } catch (Throwable t) { Log.w(TAG, "line"); }
            finally { try { if (c != null) c.disconnect(); } catch (Throwable ignored) {} }
            long w = Nv153DiCardPure.retryDelay(attempt);
            if (w < 0) return null;
            try { Thread.sleep(w); } catch (InterruptedException e) { return null; }
        }
    }

    static String read(File f) {
        try { FileInputStream in = new FileInputStream(f); try { return new String(NvUtil.readAll(in), "UTF-8"); } finally { in.close(); } }
        catch (Throwable t) { return null; }
    }

    static void write(File f, String s) {
        try {
            File tmp = new File(f.getPath() + ".tmp");
            FileOutputStream o = new FileOutputStream(tmp);
            try { o.write(s.getBytes("UTF-8")); } finally { o.close(); }
            if (!tmp.renameTo(f)) tmp.delete();
        } catch (Throwable t) { Log.w(TAG, "write", t); }
    }

    static void prune(File d) {
        try {
            File[] all = d.listFiles();
            if (all == null || all.length <= DISK_MAX) return;
            Arrays.sort(all, new java.util.Comparator<File>() { public int compare(File a, File b) { return Long.compare(a.lastModified(), b.lastModified()); } });
            for (int i = 0; i < all.length - DISK_MAX; i++) all[i].delete();
        } catch (Throwable ignored) {}
    }

    // ================================================================== settings rows (Dynamic Island page)
    /**
     * The section for Nv145Di.page: a label + one card with the 4 rows. `changed` (may be null) runs after every change
     * (e.g. the page's refresh, so the on-screen preview follows). The live island reads the prefs by itself.
     */
    public static View rows(final Activity a, final Nv120.Th th, final Runnable changed) {
        final LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        TextView lab = Nv120.tv(a, t("dic153_sec"), 16f, th.fg2, true);
        lab.setPadding(dp(a, 6), 0, 0, 0);
        wrap.addView(lab);
        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(a, 18), dp(a, 14), dp(a, 18), dp(a, 14));
        card.setBackground(Nv120.box(th.card, dp(a, 24), 0, 0));
        wrap.addView(card, lp(a, 6));
        final Runnable[] build = {null};
        build[0] = new Runnable() { public void run() {
            try { fillCard(a, th, card, build[0], changed); } catch (Throwable t) { Log.w(TAG, "rows", t); }
        }};
        build[0].run();
        return wrap;
    }

    static LinearLayout.LayoutParams lp(Context a, int topDp) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2);
        l.topMargin = dp(a, topDp);
        return l;
    }

    static void fillCard(final Activity a, final Nv120.Th th, final LinearLayout card, final Runnable rebuild, final Runnable changed) {
        card.removeAllViews();
        final SharedPreferences sp = sp();
        // r24 task 2: "Animasi lirik" menu deleted from DI settings (Nova, video proof).
        // (b) mode
        final int mode = mode();
        card.addView(Nv120.tv(a, t("dic153_show"), 15f, th.fg, true));
        card.addView(chips(a, th, new String[]{t("dic153_m_lyr"), t("dic153_m_tr"), t("dic153_m_both")}, mode, 3, new Pick() { public void on(int i) {
            sp.edit().putInt(K_MODE, i).apply(); after(rebuild, changed);
        }}), lp(a, 6));
        card.addView(Nv120.tv(a, t("dic153_m_d"), 12.5f, th.fg2, false), lp(a, 6));
        // (c) language (Terjemahan / Keduanya only)
        if (Nv153DiCardPure.showLang(mode)) {
            card.addView(Nv120.tv(a, t("dic153_lang"), 15f, th.fg, true), lp(a, 16));
            card.addView(chips(a, th, Nv153DiCardPure.LANG_NAMES, Nv153DiCardPure.langIndex(lang()), 2, new Pick() { public void on(int i) {
                sp.edit().putString(K_LANG, Nv153DiCardPure.LANGS[i]).apply(); after(rebuild, changed);
            }}), lp(a, 6));
            card.addView(Nv120.tv(a, t("dic153_lang_d"), 12.5f, th.fg2, false), lp(a, 6));
        }
        // (d) colour
        card.addView(Nv120.tv(a, t("dic153_col"), 15f, th.fg, true), lp(a, 16));
        card.addView(swatches(a, th, rebuild, changed), lp(a, 8));
    }

    static void after(Runnable rebuild, Runnable changed) {
        try { if (rebuild != null) rebuild.run(); } catch (Throwable ignored) {}
        try { if (changed != null) changed.run(); } catch (Throwable ignored) {}
    }

    interface Pick { void on(int i); }

    static View chips(Activity a, Nv120.Th th, String[] names, int sel, int perRow, final Pick pick) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (i % perRow == 0) {
                row = new LinearLayout(a);
                box.addView(row, lp(a, i == 0 ? 0 : 6));
            }
            boolean on = i == sel;
            TextView c = Nv120.tv(a, names[i], 13.5f, on ? th.onAcc : th.fg, on);
            c.setGravity(Gravity.CENTER);
            c.setSingleLine(true);
            c.setEllipsize(android.text.TextUtils.TruncateAt.END);
            c.setPadding(dp(a, 8), dp(a, 9), dp(a, 8), dp(a, 9));
            c.setBackground(Nv120.box(on ? th.acc : th.card2, dp(a, 18), on ? 0 : th.line, on ? 0 : 1));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i % perRow != 0) cl.leftMargin = dp(a, 6);
            row.addView(c, cl);
            final int k = i;
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pick.on(k); } });
        }
        if (names.length % perRow != 0 && row != null) {   // keep chip widths equal on the last row
            for (int i = names.length % perRow; i < perRow; i++) {
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, 1, 1f);
                cl.leftMargin = dp(a, 6);
                row.addView(new View(a), cl);
            }
        }
        return box;
    }

    static GradientDrawable dot(Context a, int col, boolean sel, Nv120.Th th) {
        GradientDrawable g = new Nv225Gd();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(col | 0xFF000000);
        g.setStroke(dp(a, sel ? 3 : 1), sel ? th.acc : th.line);
        return g;
    }

    static View swatches(final Activity a, final Nv120.Th th, final Runnable rebuild, final Runnable changed) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int cur = color();
        int sel = Nv153DiCardPure.presetIndex(cur);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(row, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < Nv153DiCardPure.PRESETS.length; i++) {
            View d = new View(a);
            d.setBackground(dot(a, Nv153DiCardPure.PRESETS[i], i == sel, th));
            d.setContentDescription(t(Nv153DiCardPure.PRESET_KEYS[i]));
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, dp(a, 30), 1f);
            l.leftMargin = dp(a, 3); l.rightMargin = dp(a, 3);
            row.addView(d, l);
            final int k = i;
            d.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                sp().edit().putInt(K_COL, k == 0 ? 0 : Nv153DiCardPure.PRESETS[k]).apply();
                after(rebuild, changed);
            }});
        }
        // custom row: current colour + name, opens the HSV picker
        LinearLayout cr = new LinearLayout(a);
        cr.setGravity(Gravity.CENTER_VERTICAL);
        cr.setPadding(dp(a, 12), dp(a, 9), dp(a, 12), dp(a, 9));
        cr.setBackground(Nv120.box(sel < 0 ? th.acc : th.card2, dp(a, 18), sel < 0 ? 0 : th.line, sel < 0 ? 0 : 1));
        View sw = new View(a);
        sw.setBackground(dot(a, cur, false, th));
        cr.addView(sw, new LinearLayout.LayoutParams(dp(a, 22), dp(a, 22)));
        String name = sel >= 0 ? t(Nv153DiCardPure.PRESET_KEYS[sel]) : t("dic153_custom") + "  " + Nv153DiCardPure.hex(cur);
        TextView nm = Nv120.tv(a, sel >= 0 ? name + "  \u00B7  " + t("dic153_custom") + "\u2026" : name, 14f, sel < 0 ? th.onAcc : th.fg, sel < 0);
        nm.setPadding(dp(a, 10), 0, 0, 0);
        cr.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(cr, lp(a, 10));
        cr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { custom(a, th, rebuild, changed); } });
        return box;
    }

    /** Custom colour: hue / saturation / brightness sliders + live swatch (no keyboard). */
    static void custom(final Activity a, final Nv120.Th th, final Runnable rebuild, final Runnable changed) {
        try {
            final float[] hsv = Nv153DiCardPure.toHsv(color());
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(a, 20), dp(a, 16), dp(a, 20), dp(a, 4));
            final TextView hex = Nv120.tv(a, "", 17f, 0xFFFFFFFF, true);
            hex.setGravity(Gravity.CENTER);
            GradientDrawable stage = new Nv225Gd(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF1E2133, 0xFF15182A});
            stage.setCornerRadius(dp(a, 14));
            hex.setBackground(stage);
            col.addView(hex, new LinearLayout.LayoutParams(-1, dp(a, 48)));
            final Runnable show = new Runnable() { public void run() {
                int c = Nv153DiCardPure.hsv(hsv[0], hsv[1], hsv[2]);
                hex.setText("\u266A " + Nv153DiCardPure.hex(c));
                hex.setTextColor(c);
            }};
            String[] labs = {t("dic153_hue"), t("dic153_sat"), t("dic153_val")};
            int[] max = {360, 100, 100};
            for (int i = 0; i < 3; i++) {
                final int k = i;
                col.addView(Nv120.tv(a, labs[i], 13.5f, th.fg2, false), lp(a, 12));
                SeekBar sb = new SeekBar(a);
                sb.setMax(max[i]);
                sb.setProgress(Math.round(i == 0 ? hsv[0] : hsv[i] * 100));
                try {
                    sb.setProgressTintList(android.content.res.ColorStateList.valueOf(th.acc));
                    sb.setThumbTintList(android.content.res.ColorStateList.valueOf(th.acc));
                } catch (Throwable ignored) {}
                sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    public void onProgressChanged(SeekBar s, int v, boolean u) { hsv[k] = k == 0 ? v : v / 100f; show.run(); }
                    public void onStartTrackingTouch(SeekBar s) {}
                    public void onStopTrackingTouch(SeekBar s) {}
                });
                col.addView(sb, new LinearLayout.LayoutParams(-1, -2));
            }
            show.run();
            new AlertDialog.Builder(a)
                    .setTitle(t("dic153_col"))
                    .setView(col)
                    .setNegativeButton(t("dic153_cancel"), null)
                    .setPositiveButton(t("dic153_ok"), new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            int c = Nv153DiCardPure.hsv(hsv[0], hsv[1], hsv[2]);
                            sp().edit().putInt(K_COL, c == 0 ? 1 : c).apply();
                            after(rebuild, changed);
                        }
                    }).show();
        } catch (Throwable t) { Log.w(TAG, "custom", t); }
    }
}
