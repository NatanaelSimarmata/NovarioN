package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 1.23 vc23 worker "yt" (C4): the watch-page ⚙ as a YouTube-style settings sheet (tasks/next-1.23-yt-watch-gear.jpg):
 *   Kualitas · current        -> the existing quality picker (unchanged behaviour)
 *   Teks · current            -> Nonaktif / every caption track (incl. auto-generated) / Terjemahkan otomatis › language
 *   Kecepatan pemutaran · x   -> 0.25 0.5 0.75 Normal 1.25 1.5 1.75 2 2.5 3 (pitch kept)
 * Captions choice is remembered across videos and app restarts (prefs nv152_cc). Speed follows YouTube: it stays for the
 * following videos of this app session (watch page only, not Shorts); a live stream starts at Normal.
 * Live rule (Nova 21:48): slower anytime (falls behind -> "Kembali ke LIVE"), faster only while behind the live edge, back to
 * Normal automatically at the edge (engine.tickLive).
 */
final class Nv152YtSheet {
    private Nv152YtSheet() {}

    static final String TAG = "Nv152YtSheet";
    /** Speed of this app session for watch-page videos (YouTube keeps the chosen speed for the next videos). */
    static volatile float sessionSpeed = 1f;
    static boolean autoplay() { try { return NvCtx.prefs().getBoolean("nv247_yt_autoplay", true); } catch (Throwable t) { return true; } }

    static String t(String k) { return Nv105T.t(k); }

    static String speedLabel(float s) { return Nv152YtPure.speedLabel(s, t("yt152_normal"), Nv152Yt.comma()); }

    /** "Otomatis" / "Otomatis (720p)" are the engine's internal labels -> shown in the app language. */
    static String qDisplay(String l) {
        if (l == null) return "";
        if (l.startsWith("Otomatis")) return t("pl140_auto") + l.substring("Otomatis".length());
        return l;
    }

    // ================================================================== ⚙ sheet
    static void gear(final Nv140PlView v) {
        final Activity a = v.a;
        final Nv140PlKit.Pal p = Nv140PlKit.Pal.of(a);
        try {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(0, Nv140PlKit.dp(a, 8), 0, Nv140PlKit.dp(a, 12));
            final Dialog[] d = new Dialog[1];
            col.addView(row(a, p, "tune", Nv140PlKit.t("pl140_quality"), qDisplay(v.eng.currentLabel()), new View.OnClickListener() { public void onClick(View x) {
                dismiss(d[0]); v.qualitySheet();
            }}));
            if (v.ccTracks != null && !v.ccTracks.isEmpty() && !v.minimal) {
                col.addView(row(a, p, "cc", t("yt152_cc"), v.ccSel == null ? Nv140PlKit.t("wt141_cc_off") : v.ccSel.name, new View.OnClickListener() { public void onClick(View x) {
                    dismiss(d[0]); captions(v);
                }}));
            }
            col.addView(row(a, p, "speed", t("yt152_speed"), speedLabel(v.eng.speed), new View.OnClickListener() { public void onClick(View x) {
                dismiss(d[0]); speed(v);
            }}));
            col.addView(row(a, p, "play", "Putar otomatis selanjutnya", autoplay() ? "Aktif" : "Nonaktif", new View.OnClickListener() { public void onClick(View x) {
                try { NvCtx.prefs().edit().putBoolean("nv247_yt_autoplay", !autoplay()).apply(); } catch (Throwable ignored) {}
                dismiss(d[0]); gear(v);
            }}));
            d[0] = Nv140PlSheet.sheet(a, col, 0);
        } catch (Throwable t) { Log.w(TAG, "gear", t); }
    }

    static void dismiss(Dialog d) { try { if (d != null) d.dismiss(); } catch (Throwable ignored) {} }

    /** Icon · label ............ value (grey), like YouTube's player settings rows. */
    static View row(Activity a, Nv140PlKit.Pal p, String icon, String label, String value, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Nv140PlKit.dp(a, 16);
        r.setPadding(pad, Nv140PlKit.dp(a, 13), pad, Nv140PlKit.dp(a, 13));
        Nv152Yt.Ic ic = Nv152Yt.icon(a, icon, p.text);
        r.addView(ic, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 24), Nv140PlKit.dp(a, 24)));
        TextView tv = Nv140PlKit.tv(a, label, 15, p.text, false);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2); tl.leftMargin = Nv140PlKit.dp(a, 20);
        r.addView(tv, tl);
        TextView val = Nv140PlKit.lines(Nv140PlKit.tv(a, value == null || value.length() == 0 ? "" : "  \u00B7  " + value, 14, p.text2, false), 1);
        r.addView(val, new LinearLayout.LayoutParams(0, -2, 1f));
        Nv152Yt.Ic ch = Nv152Yt.icon(a, "chev", p.text2);
        r.addView(ch, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 20), Nv140PlKit.dp(a, 20)));
        Nv140PlKit.press(r, p.press, 0, 0);
        r.setOnClickListener(l);
        return r;
    }

    // ================================================================== speed
    static void speed(final Nv140PlView v) {
        final List<String> labels = new ArrayList<String>();
        for (float s : Nv152YtPure.SPEEDS) labels.add(speedLabel(s));
        String sel = speedLabel(v.eng.speed);
        Nv140PlSheet.choice(v.a, t("yt152_speed"), labels, sel, new Nv140PlSheet.Pick() { public void on(String s) {
            int i = labels.indexOf(s);
            if (i < 0) return;
            float sp = Nv152YtPure.SPEEDS[i];
            int r = v.eng.requestSpeed(sp);
            if (r == 1) { Nv140PlKit.toast(t("yt152_speed_edge")); return; }
            if (r == 2) { Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); return; }
            if (!v.eng.live && !v.minimal) sessionSpeed = sp;
            v.speedChanged();
        }});
    }

    // ================================================================== captions
    static void captions(final Nv140PlView v) {
        if (v.ccTracks == null || v.ccTracks.isEmpty()) return;
        final List<String> labels = new ArrayList<String>();
        final List<Nv140WtCc.Track> map = new ArrayList<Nv140WtCc.Track>();
        labels.add(Nv140PlKit.t("wt141_cc_off")); map.add(null);
        if (v.ccSel != null && v.ccSel.tlang != null) { labels.add(v.ccSel.name); map.add(v.ccSel); }   // current translation stays listed
        for (Nv140WtCc.Track t : v.ccTracks) { labels.add(t.name); map.add(t); }
        final Nv140WtCc.Track src = source(v);
        final String trLabel = t("yt152_auto_tr") + "  \u203A";
        boolean canTr = src != null;
        if (canTr) { labels.add(trLabel); map.add(null); }
        String sel = v.ccSel == null ? labels.get(0) : v.ccSel.name;
        Nv140PlSheet.choice(v.a, t("yt152_cc"), labels, sel, new Nv140PlSheet.Pick() { public void on(String s) {
            int i = labels.indexOf(s);
            if (i < 0) return;
            if (s.equals(trLabel)) { translate(v, src); return; }
            Nv140WtCc.Track tr = map.get(i);
            if (tr == null) { v.ccOff(); save(null); return; }
            v.selectCc(tr, true);
        }});
    }

    /** Track to translate from: the selected one (its original), else the first manual track, else the first auto-generated. */
    static Nv140WtCc.Track source(Nv140PlView v) {
        List<Nv140WtCc.Track> ts = v.ccTracks;
        if (ts == null || ts.isEmpty()) return null;
        if (v.ccSel != null) for (Nv140WtCc.Track t : ts) if (t.lang.equals(v.ccSel.lang) && t.asr == v.ccSel.asr && t.translatable) return t;
        for (Nv140WtCc.Track t : ts) if (!t.asr && t.translatable) return t;
        for (Nv140WtCc.Track t : ts) if (t.translatable) return t;
        return null;
    }

    static Locale appLocale() {
        int c = 0; try { c = Nv105T.col(); } catch (Throwable ignored) {}
        switch (c) { case 1: return new Locale("id"); case 2: return Locale.FRENCH; case 3: return new Locale("hu"); case 4: return Locale.JAPANESE; case 5: return Locale.forLanguageTag("zh-HK"); default: return Locale.ENGLISH; }
    }

    /** Language name in the app language (YouTube's own name as fallback). */
    static String langName(String code, String yt) {
        try {
            Locale l = Locale.forLanguageTag(Nv152YtPure.localeTag(code));
            Locale ui = appLocale();
            String n = l.getDisplayName(ui);
            if (n != null && n.length() > 0 && !n.equalsIgnoreCase(code)) return n.substring(0, 1).toUpperCase(ui) + n.substring(1);
        } catch (Throwable ignored) {}
        return yt != null && yt.length() > 0 ? yt : code;
    }

    static final String[][] FALLBACK = {{"id", ""}, {"en", ""}, {"ja", ""}, {"zh-Hant", ""}, {"zh-Hans", ""}, {"fr", ""}, {"hu", ""}, {"ko", ""},
            {"es", ""}, {"de", ""}, {"pt", ""}, {"ru", ""}, {"ar", ""}, {"hi", ""}, {"th", ""}, {"vi", ""}, {"ms", ""}, {"it", ""}, {"tr", ""}, {"nl", ""}};

    static void translate(final Nv140PlView v, final Nv140WtCc.Track src) {
        List<String[]> raw = src.tls != null && !src.tls.isEmpty() ? src.tls : java.util.Arrays.asList(FALLBACK);
        final List<String[]> langs = new ArrayList<String[]>();
        for (String[] x : raw) langs.add(new String[]{x[0], langName(x[0], x[1])});
        final Locale ui = appLocale();
        Collections.sort(langs, new Comparator<String[]>() { public int compare(String[] x, String[] y) { return x[1].compareToIgnoreCase(y[1]); } });
        // the app language first (most likely choice), like YouTube puts the device language on top
        String mine = ui.getLanguage();
        for (int i = 0; i < langs.size(); i++) if (langs.get(i)[0].equals(mine) || mine.equals("zh") && langs.get(i)[0].equals("zh-Hant")) { langs.add(0, langs.remove(i)); break; }
        final List<String> labels = new ArrayList<String>();
        for (String[] x : langs) labels.add(x[1]);
        String sel = null;
        if (v.ccSel != null && v.ccSel.tlang != null) for (String[] x : langs) if (x[0].equals(v.ccSel.tlang)) sel = x[1];
        Nv140PlSheet.choice(v.a, t("yt152_tr_pick"), labels, sel, new Nv140PlSheet.Pick() { public void on(String s) {
            int i = labels.indexOf(s);
            if (i < 0) return;
            v.selectCc(translated(src, langs.get(i)[0], langs.get(i)[1]), true);
        }});
    }

    static Nv140WtCc.Track translated(Nv140WtCc.Track src, String code, String name) {
        Nv140WtCc.Track t = new Nv140WtCc.Track();
        t.lang = src.lang; t.asr = src.asr; t.tls = src.tls; t.translatable = src.translatable;
        t.url = Nv152YtPure.withTlang(src.url, code);
        t.tlang = code;
        t.name = Nv105T.f("yt152_tr_of", name);
        return t;
    }

    // ---- persistence
    static void save(Nv140WtCc.Track t) {
        try { Nv152Yt.prefs().edit().putString(Nv152Yt.K_CC, t == null ? "off" : Nv152YtPure.ccEncode(t.lang, t.asr, t.tlang)).apply(); } catch (Throwable ignored) {}
        Nv140WtCc.sessionLang = t == null ? null : t.lang;
        Nv140WtCc.sessionAsr = t != null && t.asr;
    }

    /** New video: the remembered caption choice (or null = captions stay off). */
    static Nv140WtCc.Track remembered(List<Nv140WtCc.Track> ts) {
        if (ts == null || ts.isEmpty()) return null;
        String raw = null;
        try { raw = Nv152Yt.prefs().getString(Nv152Yt.K_CC, null); } catch (Throwable ignored) {}
        if (raw == null) {   // never chosen in 1.23: the old session-only choice of this run still applies
            return Nv140WtCc.sessionLang == null ? null : Nv140WtCc.pick(ts, Nv140WtCc.sessionLang, Nv140WtCc.sessionAsr);
        }
        String[] d = Nv152YtPure.ccDecode(raw);
        if (d == null) return null;
        String tl = d[2];
        if (tl.length() > 0) {
            for (Nv140WtCc.Track t : ts) if (!t.asr && tl.equals(t.lang)) return t;          // a real track in the target language wins
            Nv140WtCc.Track base = Nv140WtCc.pick(ts, d[0], "1".equals(d[1]));
            if (base == null || !base.translatable) {
                base = null;
                for (Nv140WtCc.Track t : ts) if (!t.asr && t.translatable) { base = t; break; }
                if (base == null) for (Nv140WtCc.Track t : ts) if (t.translatable) { base = t; break; }
            }
            if (base == null) return null;
            String yt = null;
            if (base.tls != null) for (String[] x : base.tls) if (x[0].equals(tl)) yt = x[1];
            return translated(base, tl, langName(tl, yt));
        }
        return Nv140WtCc.pick(ts, d[0], "1".equals(d[1]));
    }
}
