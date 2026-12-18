package com.novarion.app.nv;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function3;
import org.json.JSONArray;
import org.json.JSONObject;

/** TUGAS 10 (free): sung words -> speech-to-text -> lyrics search, and "Songs matching lyrics" in search results. */
public final class Nv105Lyrics {
    private Nv105Lyrics() {}

    public static volatile String query;
    static final Map<String, List<Hit>> CACHE = new HashMap<String, List<Hit>>();

    public static void setQuery(String q) { query = q; }

    public static final class Hit {
        public NvYtm.Item item;
        public String line;
        public float score;
    }

    // ------------------------------------------------------------------ text helpers
    static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
        n = n.replaceAll("[^\\p{L}\\p{N}\\s']", " ").replace("'", "");
        return n.replaceAll("\\s+", " ").trim();
    }

    static List<String> tokens(String s) {
        List<String> t = new ArrayList<String>();
        String n = norm(s);
        if (n.isEmpty()) return t;
        boolean cjk = n.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN
                || Character.UnicodeScript.of(cp) == Character.UnicodeScript.HIRAGANA || Character.UnicodeScript.of(cp) == Character.UnicodeScript.KATAKANA);
        if (cjk) {
            String c = n.replace(" ", "");
            for (int i = 0; i + 1 < c.length(); i++) t.add(c.substring(i, i + 2)); // bigrams for CJK
            return t;
        }
        for (String w : n.split(" ")) if (!w.isEmpty()) t.add(w);
        return t;
    }

    /** true when the text looks like a lyric fragment rather than a title / artist search. */
    static boolean lyricLike(String q) {
        List<String> t = tokens(q);
        if (t.size() >= 4) return true;
        return t.size() >= 3 && norm(q).length() >= 14;
    }

    /** best matching line + score (0..1 share of query tokens found, in order bonus). */
    static Object[] bestLine(String lyrics, List<String> q) {
        if (lyrics == null || q.isEmpty()) return null;
        String[] lines = lyrics.split("\n");
        float best = 0; String bl = null;
        for (int i = 0; i < lines.length; i++) {
            String raw = lines[i].replaceAll("^\\[[0-9:.]+\\]\\s*", "").trim();
            if (raw.isEmpty()) continue;
            // window of this line + next to allow fragments spanning two lines
            String win = raw + (i + 1 < lines.length ? " " + lines[i + 1].replaceAll("^\\[[0-9:.]+\\]\\s*", "") : "");
            List<String> lt = tokens(win);
            if (lt.isEmpty()) continue;
            Set<String> set = new HashSet<String>(lt);
            int hit = 0;
            for (String w : q) if (set.contains(w)) hit++;
            float sc = hit / (float) q.size();
            if (norm(win).contains(norm(TextUtils.join(" ", q)))) sc += 0.3f;
            if (sc > best) { best = sc; bl = raw; }
        }
        return bl == null ? null : new Object[]{bl, Float.valueOf(Math.min(1f, best))};
    }

    static String get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        c.setRequestProperty("User-Agent", "NovarioN/1.15 (https://github.com/NatanaelSimarmata/NovarioN)");
        c.setRequestProperty("Accept", "application/json");
        try {
            if (c.getResponseCode() != 200) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[16384]; int r;
            while ((r = in.read(buf)) > 0) b.write(buf, 0, r);
            in.close();
            return b.toString("UTF-8");
        } finally { c.disconnect(); }
    }

    static List<String[]> lrclib(String q) {
        List<String[]> rows = new ArrayList<String[]>();
        try {
            String body = get("https://lrclib.net/api/search?q=" + URLEncoder.encode(q, "UTF-8"));
            if (body == null) return rows;
            JSONArray a = new JSONArray(body);
            for (int i = 0; i < a.length() && i < 25; i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                String lyr = o.isNull("plainLyrics") ? null : o.optString("plainLyrics", null);
                if (lyr == null || lyr.isEmpty()) lyr = o.isNull("syncedLyrics") ? null : o.optString("syncedLyrics", null);
                rows.add(new String[]{o.optString("trackName", ""), o.optString("artistName", ""), lyr == null ? "" : lyr,
                        o.optBoolean("instrumental") ? "1" : "0"});
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "lrclib " + q, t); }
        return rows;
    }

    static float best(List<Nv105LyricsCore.Cand> c) {
        float b = 0;
        for (Nv105LyricsCore.Cand x : c) if (x.score > b) b = x.score;
        return b;
    }

    /** Typed lyrics in the search box: LRCLIB only (normal YouTube Music results are already on screen). */
    public static List<Hit> search(String q) {
        List<String> one = new ArrayList<String>();
        one.add(q);
        return find(one, false);
    }

    /**
     * Blocking: speech alternatives (or typed text) -> LRCLIB (whole phrase + word windows, so one misheard word
     * doesn't kill the search) + YouTube Music search with the transcript, fuzzy-ranked and merged, resolved to songs.
     */
    public static List<Hit> find(List<String> input, boolean sung) {
        List<String> alts = Nv105LyricsCore.alts(input);
        List<Hit> out = new ArrayList<Hit>();
        if (alts.isEmpty()) return out;
        String key = (sung ? "s:" : "t:") + Nv105LyricsCore.norm(alts.get(0));
        synchronized (CACHE) { if (CACHE.containsKey(key)) return CACHE.get(key); }
        boolean netOk = false;
        List<Nv105LyricsCore.Cand> all = new ArrayList<Nv105LyricsCore.Cand>();
        int calls = 0;
        for (int ai = 0; ai < alts.size(); ai++) {
            String alt = alts.get(ai);
            for (String v : Nv105LyricsCore.variants(alt, ai == 0)) {
                if (calls >= 8) break;
                calls++;
                List<String[]> rows = lrclib(v);
                if (!rows.isEmpty()) netOk = true;
                all.addAll(Nv105LyricsCore.fromLrclib(rows, alt));
                if (best(all) >= 1.0f && calls >= 1 && ai == 0 && v.equals(alt)) break; // whole phrase matched well
            }
            if (best(all) >= 0.95f) break;
        }
        if (sung) {
            for (int ai = 0; ai < alts.size() && ai < 2; ai++) {
                try {
                    List<NvYtm.Item> s = NvYtm.searchSongs(alts.get(ai));
                    netOk = true;
                    int rank = 0;
                    for (NvYtm.Item it : s) {
                        if (it == null || it.id == null || it.title == null) continue;
                        Nv105LyricsCore.Cand c = Nv105LyricsCore.fromYtm(it.title, it.artistName != null ? it.artistName : it.subtitle, rank + ai * 2, alts.get(ai));
                        c.ref = it;
                        all.add(c);
                        if (++rank >= 5) break;
                    }
                } catch (Throwable e) { Log.w(NvCtx.TAG, "lyrics ytm", e); }
            }
        }
        List<Nv105LyricsCore.Cand> ranked = Nv105LyricsCore.merge(all, 10);
        Set<String> ids = new HashSet<String>();
        int resolves = 0;
        for (Nv105LyricsCore.Cand c : ranked) {
            if (out.size() >= 6) break;
            if (c.score < (sung ? 0.45f : 0.6f)) continue;
            NvYtm.Item song = c.ref instanceof NvYtm.Item ? (NvYtm.Item) c.ref : null;
            if (song == null && resolves < 6) {
                resolves++;
                try {
                    List<NvYtm.Item> s = NvYtm.searchSongs(c.title + " " + c.artist);
                    netOk = true;
                    String nt = Nv105LyricsCore.norm(c.title.replaceAll("\\s*[(\\[].*?[)\\]]", ""));
                    for (NvYtm.Item it : s) {
                        if (it == null || it.id == null) continue;
                        if (song == null) song = it;
                        String n2 = Nv105LyricsCore.norm(it.title);
                        if (!nt.isEmpty() && (n2.contains(nt) || nt.contains(n2))) { song = it; break; }
                    }
                } catch (Throwable e) { Log.w(NvCtx.TAG, "lyrics resolve", e); }
            }
            if (song == null || !ids.add(song.id)) continue;
            Hit h = new Hit();
            h.item = song; h.line = c.line; h.score = c.score;
            out.add(h);
        }
        if (netOk) synchronized (CACHE) { CACHE.put(key, out); } // offline -> don't cache, retry later
        return out;
    }

    // ------------------------------------------------------------------ result rows
    static View row(final Context c, final List<Hit> hits, final int i) {
        Hit h = hits.get(i);
        int fg = NvUtil.fg(c), fg2 = NvUtil.fg2(c);
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int p = NvUtil.dp(c, 16);
        r.setPadding(p, NvUtil.dp(c, 8), p, NvUtil.dp(c, 8));
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable bg = new Nv225Gd();
        bg.setCornerRadius(NvUtil.dp(c, 6));
        bg.setColor(0x22888888);
        iv.setBackground(bg);
        iv.setClipToOutline(true);
        int sz = NvUtil.dp(c, 52);
        r.addView(iv, new LinearLayout.LayoutParams(sz, sz));
        try { NvUtil.image(iv, h.item.thumb, sz); } catch (Throwable ignored) {}
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(c);
        t.setText(h.item.title); t.setTextColor(fg); t.setTextSize(15.5f); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        TextView a = new TextView(c);
        a.setText(h.item.artistName != null ? h.item.artistName : (h.item.subtitle != null ? h.item.subtitle : ""));
        a.setTextColor(fg2); a.setTextSize(13); a.setSingleLine(true); a.setEllipsize(TextUtils.TruncateAt.END);
        TextView l = new TextView(c);
        l.setText(h.line == null ? "" : "“" + h.line + "”"); if (h.line == null) l.setVisibility(View.GONE); l.setTextColor(fg2); l.setTextSize(13); l.setTypeface(Typeface.defaultFromStyle(Typeface.ITALIC));
        l.setMaxLines(2); l.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(t); col.addView(a); col.addView(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = NvUtil.dp(c, 14);
        r.addView(col, lp);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            List<NvYtm.Item> list = new ArrayList<NvYtm.Item>();
            for (Hit x : hits) list.add(x.item);
            try { NvUtil.play(list, i, Nv105T.t("ly_section")); } catch (Throwable e) { Log.w(NvCtx.TAG, "lyrics play", e); }
        }});
        android.util.TypedValue tv = new android.util.TypedValue();
        if (c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) r.setForeground(c.getDrawable(tv.resourceId));
        return r;
    }

    // ------------------------------------------------------------------ search results section
    static final class Section extends LinearLayout {
        String shown;
        boolean shownWant;
        Section(Context c) { super(c); setOrientation(VERTICAL); setVisibility(GONE); }
        void bind(final String q) {
            // r10 (BitChord title+lyrics): also run when Nv161Srch forces this query
            // (title search found no exact song), not only for lyricLike queries.
            boolean want = q != null && (Nv105LyricsCore.lyricLike(q)
                    || q.equals(Nv161Srch.forceLyricQuery));
            if (q == null || (q.equals(shown) && want == shownWant)) return;
            shown = q;
            shownWant = want;
            removeAllViews();
            setVisibility(GONE);
            if (!want) return;
            NvUtil.NET.execute(new Runnable() { public void run() {
                final List<Hit> hits = search(q);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (!q.equals(shown)) return;
                    removeAllViews();
                    if (hits.isEmpty()) { setVisibility(GONE); return; }
                    Context c = getContext();
                    TextView h = new TextView(c);
                    h.setText(Nv105T.t("ly_section"));
                    h.setTextColor(NvUtil.fg(c));
                    h.setTextSize(20);
                    h.setTypeface(Typeface.DEFAULT_BOLD);
                    h.setPadding(NvUtil.dp(c, 16), NvUtil.dp(c, 14), NvUtil.dp(c, 16), NvUtil.dp(c, 6));
                    addView(h);
                    for (int i = 0; i < hits.size(); i++) addView(row(c, hits, i));
                    setVisibility(VISIBLE);
                }});
            }});
        }
    }

    static final Function1 SEC_FACTORY = new Function1() { public Object invoke(Object o) { Section s = new Section((Context) o); s.bind(query); return s; } };
    // r19 (NOTES-170): fresh update lambda per invoke — a static update
    // constant is skipped forever by AndroidView, so a new query in a
    // retained result entry kept the old lyric section.
    public static final ComposableLambdaImpl SECTION = new ComposableLambdaImpl(true, 0x4e5d1051, new Function3() {
        public Object invoke(Object scope, Object composer, Object flags) {
            AndroidView_androidKt.AndroidView(SEC_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f),
                    new Function1() { public Object invoke(Object o) { try { ((Section) o).bind(query); } catch (Throwable ignored) {} return Unit.INSTANCE; } },
                    (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    });

    // ------------------------------------------------------------------ recognition "no match" state
    public static void noMatch(final String message, final Function0 retry, Composer composer) {
        Function1 factory = new Function1() { public Object invoke(Object o) { return new NoMatch((Context) o, message, retry); } };
        Function1 update = new Function1() { public Object invoke(Object o) { try { ((NoMatch) o).retry = retry; } catch (Throwable ignored) {} return Unit.INSTANCE; } };
        AndroidView_androidKt.AndroidView(factory, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), update, composer, 0, 0);
    }

    static TextView pillButton(Context c, String text, boolean filled) {
        TextView b = new TextView(c);
        b.setText(text);
        b.setGravity(Gravity.CENTER);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        int acc = 0xFF3DF5C4;
        try {
            android.util.TypedValue tv = new android.util.TypedValue();
            if (c.getTheme().resolveAttribute(android.R.attr.colorAccent, tv, true)) acc = tv.data;
        } catch (Throwable ignored) {}
        GradientDrawable g = new Nv225Gd();
        g.setCornerRadius(NvUtil.dp(c, 26));
        if (filled) { g.setColor(acc); b.setTextColor(NvBg.luminance(acc) > 0.55f ? 0xFF101010 : 0xFFFFFFFF); }
        else { g.setStroke(NvUtil.dp(c, 1.5f), NvUtil.fg2(c)); b.setTextColor(NvUtil.fg(c)); }
        b.setBackground(g);
        int p = NvUtil.dp(c, 22);
        b.setPadding(p, NvUtil.dp(c, 12), p, NvUtil.dp(c, 12));
        return b;
    }

    static final class NoMatch extends LinearLayout {
        Function0 retry;
        final TextView status;
        final LinearLayout results;
        SpeechRecognizer sr;

        NoMatch(final Context c, String message, Function0 r) {
            super(c);
            retry = r;
            try { NvCtx.init(c); } catch (Throwable ignored) {}
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_HORIZONTAL);
            int p = NvUtil.dp(c, 24);
            setPadding(p, p, p, p);
            int fg = NvUtil.fg(c), fg2 = NvUtil.fg2(c);
            Nv105Draw.Icon ic = new Nv105Draw.Icon(c, "mic", fg2);
            ic.glow = false;
            addView(ic, new LayoutParams(NvUtil.dp(c, 56), NvUtil.dp(c, 56)));
            TextView t = new TextView(c);
            t.setText(message != null && !message.isEmpty() ? message : Nv105T.t("ly_nomatch"));
            t.setTextColor(fg); t.setTextSize(18); t.setTypeface(Typeface.DEFAULT_BOLD); t.setGravity(Gravity.CENTER);
            addView(t, lp(c, 12));
            TextView h = new TextView(c);
            h.setText(Nv105T.t("ly_hint"));
            h.setTextColor(fg2); h.setTextSize(14); h.setGravity(Gravity.CENTER);
            addView(h, lp(c, 8));
            LinearLayout br = new LinearLayout(c);
            br.setOrientation(HORIZONTAL);
            br.setGravity(Gravity.CENTER);
            TextView sing = pillButton(c, Nv105T.t("ly_btn"), true);
            TextView again = pillButton(c, Nv105T.t("ly_retry"), false);
            br.addView(sing);
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, -2);
            al.leftMargin = NvUtil.dp(c, 12);
            br.addView(again, al);
            addView(br, lp(c, 18));
            status = new TextView(c);
            status.setTextColor(fg2); status.setTextSize(13.5f); status.setGravity(Gravity.CENTER);
            status.setVisibility(GONE);
            addView(status, lp(c, 14));
            results = new LinearLayout(c);
            results.setOrientation(VERTICAL);
            addView(results, new LayoutParams(-1, -2));
            sing.setOnClickListener(new OnClickListener() { public void onClick(View v) { listen(); } });
            again.setOnClickListener(new OnClickListener() { public void onClick(View v) {
                stop();
                try { if (retry != null) retry.invoke(); } catch (Throwable e) { Log.w(NvCtx.TAG, "retry", e); }
            }});
        }

        static LayoutParams lp(Context c, int top) {
            LayoutParams l = new LayoutParams(-2, -2);
            l.topMargin = NvUtil.dp(c, top);
            return l;
        }

        void say(String s) { status.setText(s); status.setVisibility(VISIBLE); }

        void stop() { try { if (sr != null) { sr.cancel(); sr.destroy(); } } catch (Throwable ignored) {} sr = null; }

        @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }

        ArrayList<String> partial;
        boolean autoTried;

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            // build 2: no extra tap needed - after "no match by sound" NovarioN starts listening for the sung words itself
            if (autoTried) return;
            autoTried = true;
            postDelayed(new Runnable() { public void run() {
                try {
                    Context c = getContext();
                    if (isAttachedToWindow() && sr == null
                            && c.checkSelfPermission("android.permission.RECORD_AUDIO") == PackageManager.PERMISSION_GRANTED
                            && SpeechRecognizer.isRecognitionAvailable(c)) listen();
                } catch (Throwable t) { Log.w(NvCtx.TAG, "auto listen", t); }
            }}, 700);
        }

        static android.content.ComponentName googleService(Context c) {
            try {
                List<android.content.pm.ResolveInfo> l = c.getPackageManager().queryIntentServices(
                        new Intent(android.speech.RecognitionService.SERVICE_INTERFACE), 0);
                if (l == null) return null;
                for (android.content.pm.ResolveInfo ri : l) {
                    if (ri.serviceInfo == null) continue;
                    if ("com.google.android.googlequicksearchbox".equals(ri.serviceInfo.packageName)
                            || "com.google.android.tts".equals(ri.serviceInfo.packageName))
                        return new android.content.ComponentName(ri.serviceInfo.packageName, ri.serviceInfo.name);
                }
            } catch (Throwable ignored) {}
            return null;
        }

        static String devTag(Context c) {
            try {
                Locale l = c.getResources().getConfiguration().getLocales().get(0);
                if (l != null && l.getLanguage().length() > 0) return l.toLanguageTag();
            } catch (Throwable ignored) {}
            return "id-ID";
        }

        void listen() {
            final Context c = getContext();
            results.removeAllViews();
            partial = null;
            if (c.checkSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) {
                say(Nv105T.t("ly_mic"));
                try { android.app.Activity a = NvCtx.activity(); if (a != null) a.requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 19971); } catch (Throwable ignored) {}
                return;
            }
            if (!SpeechRecognizer.isRecognitionAvailable(c)) { say(Nv105T.t("ly_stt_na")); return; }
            stop();
            try {
                android.content.ComponentName g = googleService(c);
                sr = g != null ? SpeechRecognizer.createSpeechRecognizer(c, g) : SpeechRecognizer.createSpeechRecognizer(c);
                sr.setRecognitionListener(new RecognitionListener() {
                    public void onReadyForSpeech(Bundle b) { say(Nv105T.t("ly_listening")); }
                    public void onBeginningOfSpeech() {}
                    public void onRmsChanged(float v) {}
                    public void onBufferReceived(byte[] b) {}
                    public void onEndOfSpeech() {}
                    public void onError(int e) {
                        // singing often ends with ERROR_NO_MATCH / SPEECH_TIMEOUT although words were heard: use them
                        ArrayList<String> p = partial;
                        stop();
                        if (p != null && !p.isEmpty() && p.get(0).trim().length() > 0) { found(p); return; }
                        say(Nv105T.t(e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ? "ly_mic" : "ly_noheard") + " (" + e + ")");
                    }
                    public void onPartialResults(Bundle b) {
                        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if (r != null && !r.isEmpty() && r.get(0).trim().length() > 0) {
                            if (partial == null || r.get(0).length() >= partial.get(0).length()) partial = new ArrayList<String>(r);
                            say(Nv105T.f("ly_heard", r.get(0)));
                        }
                    }
                    public void onEvent(int t, Bundle b) {}
                    public void onResults(Bundle b) {
                        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        ArrayList<String> p = partial;
                        stop();
                        ArrayList<String> all = new ArrayList<String>();
                        if (r != null) all.addAll(r);
                        if (p != null) all.addAll(p); // longest partial can hold words the final result dropped
                        if (all.isEmpty() || all.get(0).trim().isEmpty()) {
                            if (p != null && !p.isEmpty()) { found(p); return; }
                            say(Nv105T.t("ly_noheard")); return;
                        }
                        found(all);
                    }
                });
                Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
                // songs are mostly English even on Indonesian phones: English first, phone language + Indonesian as extra
                String dev = devTag(c);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US");
                i.putExtra("android.speech.extra.EXTRA_ADDITIONAL_LANGUAGES", new String[]{dev, "id-ID"});
                if (android.os.Build.VERSION.SDK_INT >= 34) {
                    i.putExtra("android.speech.extra.ENABLE_LANGUAGE_DETECTION", true);
                    i.putStringArrayListExtra("android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES",
                            new ArrayList<String>(java.util.Arrays.asList("en-US", dev, "id-ID")));
                    i.putExtra("android.speech.extra.ENABLE_LANGUAGE_SWITCH", "balanced");
                }
                i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 4000L);
                i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
                i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L);
                i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, c.getPackageName());
                sr.startListening(i);
            } catch (Throwable t) {
                Log.w(NvCtx.TAG, "stt", t);
                say(Nv105T.t("ly_stt_na"));
            }
        }

        void found(final List<String> alts) {
            final String heard = alts.get(0);
            say(Nv105T.f("ly_heard", heard) + "\n" + Nv105T.t("ly_searching"));
            NvUtil.NET.execute(new Runnable() { public void run() {
                List<Hit> hits = new ArrayList<Hit>();
                try { hits = find(alts, true); } catch (Throwable t) { Log.w(NvCtx.TAG, "lyrics find", t); }
                final List<Hit> fh = hits;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (!isAttachedToWindow()) return;
                    results.removeAllViews();
                    if (fh.isEmpty()) { say(Nv105T.f("ly_heard", heard) + "\n" + Nv105T.t("ly_none")); return; }
                    say(Nv105T.f("ly_heard", heard));
                    Context c = getContext();
                    TextView h = new TextView(c);
                    h.setText(Nv105T.t("ly_section"));
                    h.setTextColor(NvUtil.fg(c)); h.setTextSize(17); h.setTypeface(Typeface.DEFAULT_BOLD);
                    h.setPadding(0, NvUtil.dp(c, 12), 0, NvUtil.dp(c, 4));
                    results.addView(h);
                    for (int i = 0; i < fh.size(); i++) results.addView(row(c, fh, i), new LayoutParams(-1, -2));
                }});
            }});
        }
    }
}
