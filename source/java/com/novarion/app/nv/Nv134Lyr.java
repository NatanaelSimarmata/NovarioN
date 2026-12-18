package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.22 vc33 task 1: "Pilih dari lirik" opens a full-screen view made like the player lyrics screen
 * (blurred song cover background, big bold app font, player lyric size / spacing / position / blur settings,
 * lines of the moment lit, others dimmed). Tap a line = start, tap another = end (Nv132Moment.tap: 5 s – 5 min limits (297),
 * the trimmer still works). The ⋮ sheet (same items and texts as the player lyrics menu) opens ONLY from ⋮.
 */
final class Nv134Lyr {
    private Nv134Lyr() {}

    static final String TAG = NvCtx.TAG;

    static {
        Nv105T.p("ly134_done", "Done", "Selesai", "Terminé", "Kész", "完了", "完成");
        Nv105T.p("ly134_range", "%1$s – %2$s · %3$d s", "%1$s – %2$s · %3$d dtk", "%1$s – %2$s · %3$d s", "%1$s – %2$s · %3$d mp", "%1$s – %2$s · %3$d 秒", "%1$s – %2$s · %3$d 秒");
        Nv105T.p("ly134_edit_hint", "One line per lyric line, e.g. [00:41.20] text", "Satu baris per lirik, mis. [00:41.20] teks",
                "Une ligne par parole, ex. [00:41.20] texte", "Soronként egy sor, pl. [00:41.20] szöveg", "1 行ずつ、例 [00:41.20] 歌詞", "每行一句，例如 [00:41.20] 歌詞");
        Nv105T.p("ly134_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
        Nv105T.p("ly134_title", "Title", "Judul", "Titre", "Cím", "タイトル", "標題");
        Nv105T.p("ly134_artist", "Artist", "Artis", "Artiste", "Előadó", "アーティスト", "歌手");
        Nv105T.p("ly134_copied", "Lyrics copied", "Lirik disalin", "Paroles copiées", "Dalszöveg másolva", "歌詞をコピーしました", "已複製歌詞");
        Nv105T.p("ly134_loading", "Loading lyrics…", "Memuat lirik…", "Chargement des paroles…", "Dalszöveg betöltése…", "歌詞を読み込み中…", "正在載入歌詞…");
        Nv105T.p("ly134_player_only", "Applied in the player lyrics", "Berlaku di lirik pemutar", "Appliqué aux paroles du lecteur",
                "A lejátszó dalszövegében érvényes", "プレーヤーの歌詞に適用", "套用於播放器歌詞");
    }

    static String t(String k) { return Nv105T.t(k); }

    /** App string resource by name (same texts as the player menu). */
    static String rs(Context c, String name, String fb) {
        if (!(c instanceof android.app.Activity)) { String s152 = Nv152Tx.res(name); if (s152 != null) return s152; }   // 1.23 C8
        try { int id = c.getResources().getIdentifier(name, "string", c.getPackageName()); if (id != 0) return c.getString(id); } catch (Throwable ignored) {}
        return fb;
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static Typeface font(Context c) {
        try {
            int id = c.getResources().getIdentifier("plus_jakarta_sans", "font", c.getPackageName());
            if (id != 0) {
                Typeface f = c.getResources().getFont(id);
                if (Build.VERSION.SDK_INT >= 28) return Typeface.create(f, 700, false);
                return Typeface.create(f, Typeface.BOLD);
            }
        } catch (Throwable ignored) {}
        return Typeface.create("sans-serif", Typeface.BOLD);
    }

    static boolean bool(Context c, String k, boolean def) {
        try { Boolean b = NvPrefs.bool(c, k); return b == null ? def : b.booleanValue(); } catch (Throwable t) { return def; }
    }

    static void putBool(String k, boolean v) { try { NvDs.putAsync(k, Boolean.valueOf(v), null); } catch (Throwable t) { Log.w(TAG, "134 lyr pref", t); } }

    // ================================================================== open
    static void open(final Nv122Ed ed, final Nv122.Clip c, final Runnable refreshCard) {
        final Activity a = ed.a;
        final Dialog d = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFF101114);
        // song background (blurred cover, like the player)
        ImageView bg = new ImageView(a);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap cov = c.cover;
        if (cov != null && !cov.isRecycled()) {
            if (Build.VERSION.SDK_INT >= 31) {
                bg.setImageBitmap(cov);
                try { bg.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(dp(a, 40), dp(a, 40), android.graphics.Shader.TileMode.CLAMP)); } catch (Throwable ignored) {}
            } else {
                try { bg.setImageBitmap(Bitmap.createScaledBitmap(cov, 16, 16, true)); } catch (Throwable ignored) { bg.setImageBitmap(cov); }
            }
        }
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        View scrim = new View(a);
        scrim.setBackgroundColor(0x80000000);
        root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

        final Context ctx = a;
        final float size = readSize(ctx);
        final float spacing = readSpacing(ctx);
        String pos = "CENTER";
        try { String p = NvPrefs.string(ctx, "lyricsTextPosition"); if (p != null) pos = p; } catch (Throwable ignored) {}
        final int grav = "LEFT".equalsIgnoreCase(pos) ? Gravity.START : "RIGHT".equalsIgnoreCase(pos) ? Gravity.END : Gravity.CENTER_HORIZONTAL;
        final Typeface tf = font(ctx);

        final ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(a, 24), dp(a, 96), dp(a, 24), dp(a, 220));
        sv.addView(list);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        // top bar: close, song, ⋮
        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(a, 8), dp(a, 28), dp(a, 8), dp(a, 8));
        TextView close = icon(a, "\u2715");
        top.addView(close, new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)));
        LinearLayout tt = new LinearLayout(a);
        tt.setOrientation(LinearLayout.VERTICAL);
        tt.setGravity(Gravity.CENTER);
        TextView ti = new TextView(a); ti.setText(c.s.title); ti.setTextColor(0xFFFFFFFF); ti.setTextSize(15f); ti.setTypeface(tf); ti.setSingleLine(true); ti.setGravity(Gravity.CENTER);
        TextView ar = new TextView(a); ar.setText(c.s.artist); ar.setTextColor(0xB3FFFFFF); ar.setTextSize(13f); ar.setSingleLine(true); ar.setGravity(Gravity.CENTER);
        tt.addView(ti); tt.addView(ar);
        top.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView more = icon(a, "\u22EE");
        top.addView(more, new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)));
        GradientDrawable tg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xB3000000, 0x00000000});
        top.setBackground(tg);
        root.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        // bottom: hint + range + Selesai
        LinearLayout bot = new LinearLayout(a);
        bot.setOrientation(LinearLayout.VERTICAL);
        bot.setGravity(Gravity.CENTER_HORIZONTAL);
        bot.setPadding(dp(a, 20), dp(a, 28), dp(a, 20), dp(a, 22));
        bot.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xCC000000, 0x00000000}));
        final TextView hint = new TextView(a); hint.setTextColor(0xFFFFFFFF); hint.setTextSize(14f); hint.setGravity(Gravity.CENTER);
        final TextView range = new TextView(a); range.setTextColor(0xB3FFFFFF); range.setTextSize(13f); range.setGravity(Gravity.CENTER);
        TextView done = new TextView(a); done.setText(t("ly134_done")); done.setTextColor(0xFF111111); done.setTextSize(15f); done.setTypeface(Typeface.DEFAULT_BOLD);
        done.setGravity(Gravity.CENTER); done.setPadding(dp(a, 30), dp(a, 11), dp(a, 30), dp(a, 11));
        GradientDrawable dg = new Nv225Gd(); dg.setColor(0xFFFFFFFF); dg.setCornerRadius(dp(a, 24)); done.setBackground(dg);
        bot.addView(hint); bot.addView(range);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2); dl.topMargin = dp(a, 12);
        bot.addView(done, dl);
        root.addView(bot, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        final List<TextView> rows = new ArrayList<TextView>();
        final List<Integer> rowLine = new ArrayList<Integer>();
        final boolean[] first = {true};
        final Runnable[] refresh = new Runnable[1];
        final Runnable build = new Runnable() { public void run() {
            list.removeAllViews(); rows.clear(); rowLine.clear();
            Nv121Lrc.Lyrics L = c.L;
            if (!Nv132Moment.usable(L)) {
                TextView n = new TextView(ctx); n.setText(Nv105T.t("mo132_none")); n.setTextColor(0xCCFFFFFF); n.setTextSize(16f); n.setGravity(Gravity.CENTER);
                list.addView(n);
                return;
            }
            boolean interval = bool(ctx, "showIntervalIndicator", true);
            List<Nv121Lrc.Line> lines = L.lines;
            for (int i = 0; i < lines.size(); i++) {
                final int k = i;
                Nv121Lrc.Line ln = lines.get(i);
                if (interval && i > 0) {
                    long gap = ln.t - lines.get(i - 1).t;
                    if (gap >= 12000 && (lines.get(i - 1).text == null || lines.get(i - 1).text.trim().length() > 0)) {
                        TextView dots = new TextView(ctx); dots.setText("\u2022 \u2022 \u2022"); dots.setTextColor(0x66FFFFFF);
                        dots.setTextSize(TypedValue.COMPLEX_UNIT_SP, size * 0.7f); dots.setGravity(grav);
                        dots.setPadding(0, dp(ctx, 4), 0, dp(ctx, 4));
                        list.addView(dots, new LinearLayout.LayoutParams(-1, -2));
                    }
                }
                String tx = ln.text == null || ln.text.trim().isEmpty() ? "\u266A" : ln.text.trim();
                TextView r = new TextView(ctx);
                r.setText(tx);
                r.setTypeface(tf);
                r.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
                r.setLineSpacing(0, spacing);
                r.setGravity(grav);
                r.setPadding(0, dp(ctx, 10), 0, dp(ctx, 10));
                r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    Nv132Moment.tap(ed, c, k);
                    refresh[0].run();
                    if (refreshCard != null) refreshCard.run();
                } });
                list.addView(r, new LinearLayout.LayoutParams(-1, -2));
                rows.add(r); rowLine.add(k);
            }
        } };
        refresh[0] = new Runnable() { public void run() {
            Nv121Lrc.Lyrics L = c.L;
            boolean blur = bool(ctx, "lyricsBlur", false);
            Integer pend = Nv132Moment.PEND.get(c);
            long s = c.start, e = c.start + c.len;
            int firstIn = -1;
            if (Nv132Moment.usable(L)) {
                List<Nv121Lrc.Line> lines = L.lines;
                int n = lines.size();
                for (int j = 0; j < rows.size(); j++) {
                    int i = rowLine.get(j);
                    Nv121Lrc.Line ln = lines.get(i);
                    long le = i + 1 < n ? lines.get(i + 1).t : ln.end;
                    boolean in = ln.t < e && le > s && ln.t >= s - 400;
                    boolean p = pend != null && pend == i;
                    if (in && firstIn < 0) firstIn = j;
                    TextView r = rows.get(j);
                    int col = p ? (Nv110W.accent() | 0xFF000000) : in ? 0xFFFFFFFF : 0x59FFFFFF;
                    r.setTextColor(col);
                    if (Build.VERSION.SDK_INT >= 31) {
                        try { r.setRenderEffect(blur && !in && !p ? android.graphics.RenderEffect.createBlurEffect(dp(ctx, 2.5f), dp(ctx, 2.5f), android.graphics.Shader.TileMode.DECAL) : null); } catch (Throwable ignored) {}
                    }
                }
                hint.setText(pend != null && pend >= 0 && pend < n ? Nv105T.f("mo132_pick_end", Nv122Ui.mmss(lines.get(pend).t)) : Nv105T.t("mo132_hint"));
            } else hint.setText("");
            range.setText(Nv105T.f("ly134_range", Nv122Ui.mmss(s), Nv122Ui.mmss(e), (int) Math.round(c.len / 1000.0)));
            if (first[0] && firstIn >= 0) {
                first[0] = false;
                final int fi = firstIn;
                sv.post(new Runnable() { public void run() { try { sv.scrollTo(0, Math.max(0, rows.get(fi).getTop() - sv.getHeight() / 3)); } catch (Throwable ignored) {} } });
            }
        } };
        build.run();
        refresh[0].run();

        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        done.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        more.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            menu(ed, c, new Runnable() { public void run() { first[0] = true; build.run(); refresh[0].run(); if (refreshCard != null) refreshCard.run(); } });
        } });
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface x) { if (refreshCard != null) refreshCard.run(); }
        });
        d.setContentView(root);
        try {
            Window w = d.getWindow();
            if (w != null) { w.setLayout(-1, -1); w.setStatusBarColor(0x00000000); w.setNavigationBarColor(0xFF000000); }
        } catch (Throwable ignored) {}
        d.show();
    }

    static TextView icon(Context c, String s) {
        TextView v = new TextView(c);
        v.setText(s); v.setTextColor(0xFFFFFFFF); v.setTextSize(22f); v.setGravity(Gravity.CENTER);
        return v;
    }

    static float readSize(Context c) {
        Float f = Nv134.readFloat(c, "lyricsTextSize");
        float v = f == null ? 31f : f.floatValue();
        return v < 12 || v > 60 ? 31f : v;
    }

    static float readSpacing(Context c) {
        Float f = Nv134.readFloat(c, "lyricsLineSpacing");
        float v = f == null ? 1.1f : f.floatValue();
        return v < 0.8f || v > 3f ? 1.1f : v;
    }

    // ================================================================== ⋮ sheet (same items as the player lyrics menu)
    static void menu(final Nv122Ed ed, final Nv122.Clip c, final Runnable changed) {
        final Activity a = ed.a;
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final int sheet = 0xF2DCE3EA, card = 0x33FFFFFF, fg = 0xFF15181C, fg2 = 0xCC15181C;
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(a, 16), dp(a, 10), dp(a, 16), dp(a, 24));
        GradientDrawable sg = new Nv225Gd(); sg.setColor(sheet);
        float rr = dp(a, 28); sg.setCornerRadii(new float[]{rr, rr, rr, rr, 0, 0, 0, 0});
        col.setBackground(sg);
        View handle = new View(a);
        GradientDrawable hg = new Nv225Gd(); hg.setColor(0x6615181C); hg.setCornerRadius(dp(a, 3)); handle.setBackground(hg);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 36), dp(a, 5)); hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 16);
        col.addView(handle, hl);
        // four tiles
        LinearLayout tiles = new LinearLayout(a);
        // r6-lyr: Search tile removed — manual search lives only inside the Lyrics source sheet (Nv157Lyr), no duplicate
        String[][] T = {{"\u270E", rs(a, "edit", "Ubah")}, {"\u21BB", rs(a, "refetch", "Muat ulang")}, {"\u2750", rs(a, "copy", "Salin")}};   // r6-lyr
        for (int i = 0; i < T.length; i++) {   // r6-lyr
            final int k = i;
            LinearLayout tl = new LinearLayout(a);
            tl.setOrientation(LinearLayout.VERTICAL); tl.setGravity(Gravity.CENTER);
            tl.setPadding(dp(a, 4), dp(a, 14), dp(a, 4), dp(a, 14));
            GradientDrawable g = new Nv225Gd(); g.setColor(card); g.setCornerRadius(dp(a, 20)); tl.setBackground(g);
            TextView ic = new TextView(a); ic.setText(T[i][0]); ic.setTextSize(22f); ic.setTextColor(fg); ic.setGravity(Gravity.CENTER);
            TextView lb = new TextView(a); lb.setText(T[i][1]); lb.setTextSize(14f); lb.setTextColor(fg); lb.setGravity(Gravity.CENTER);
            tl.addView(ic); tl.addView(lb);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f); if (i > 0) lp.leftMargin = dp(a, 8);
            tiles.addView(tl, lp);
            tl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                d.dismiss();
                if (k == 0) editDialog(ed, c, changed);
                else if (k == 1) Nv157Lyr.refetch(ed, c, changed);   // r6-lyr: chosen source again (or Automatic)
                else copy(a, c);   // r6-lyr: k == 2
            } });
        }
        col.addView(tiles);
        // rows card
        LinearLayout rows = new LinearLayout(a);
        rows.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable rg = new Nv225Gd(); rg.setColor(card); rg.setCornerRadius(dp(a, 22)); rows.setBackground(rg);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = dp(a, 18);
        col.addView(rows, rl);
        // 323: toggle Terjemahan lirik AI dihapus (pref tidak pernah dibaca; terjemahan asli per lagu di pemutar)
        switchRow(a, rows, rs(a, "respect_agent_positioning", "Ikuti posisi agen"), rs(a, "respect_agent_positioning_desc", null), "\u2637",
                bool(a, "respectAgentPositioning", true), fg, fg2, new Cb() { public void on(boolean v) { putBool("respectAgentPositioning", v); } });
        switchRow(a, rows, rs(a, "show_interval_indicator", "Tampilkan indikator interval"), rs(a, "show_interval_indicator_desc", null), "\u2637",
                bool(a, "showIntervalIndicator", true), fg, fg2, new Cb() { public void on(boolean v) { putBool("showIntervalIndicator", v); changed.run(); } });
        Nv121Lrc.Lyrics L = c.L;
        valueRow(a, rows, rs(a, "novarion_lyrics_sources_title", "Sumber lirik"), L != null && L.source != null ? L.source : "\u2014", "\u2315", fg, new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); Nv157Lyr.sheet(ed, c, changed); } });   // r6-lyr: the player's Lyrics source sheet
        final long off = OFFSET.containsKey(c) ? OFFSET.get(c) : 0L;
        valueRow(a, rows, rs(a, "novarion_lyrics_timing_title", "Waktu lirik"), off == 0 ? rs(a, "novarion_lyrics_timing_value_zero", "Tidak digeser") : (off > 0 ? "+" : "") + (off / 1000.0) + " s", "\u23E9", fg,
                new View.OnClickListener() { public void onClick(View v) { d.dismiss(); timingDialog(ed, c, changed); } });
        // 323: toggle Romanisasi dihapus (pref tidak pernah dibaca; romanisasi asli per lagu di pemutar)
        d.setContentView(col);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(-1, -2);
            w.setGravity(Gravity.BOTTOM);
            WindowManager.LayoutParams p = w.getAttributes(); p.dimAmount = 0.25f; w.setAttributes(p);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    interface Cb { void on(boolean v); }

    static void switchRow(Context a, LinearLayout rows, String title, String desc, String ic, boolean on, int fg, int fg2, final Cb cb) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(a, 18), dp(a, 14), dp(a, 14), dp(a, 14));
        LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = new TextView(a); t1.setText(title); t1.setTextSize(17f); t1.setTextColor(fg); tx.addView(t1);
        if (desc != null) { TextView t2 = new TextView(a); t2.setText(desc); t2.setTextSize(14f); t2.setTextColor(fg2); tx.addView(t2); }
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        final Switch s = new Switch(a);
        s.setChecked(on);
        s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean v) { try { cb.on(v); } catch (Throwable ignored) {} } });
        r.addView(s);
        TextView i = new TextView(a); i.setText(ic); i.setTextSize(18f); i.setTextColor(fg); i.setPadding(dp(a, 12), 0, 0, 0);
        r.addView(i);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { s.toggle(); } });
        if (rows.getChildCount() > 0) rows.addView(div(a));
        rows.addView(r);
    }

    static void valueRow(Context a, LinearLayout rows, String title, String val, String ic, int fg, View.OnClickListener cl) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(a, 18), dp(a, 16), dp(a, 14), dp(a, 16));
        TextView t1 = new TextView(a); t1.setText(title); t1.setTextSize(17f); t1.setTextColor(fg);
        r.addView(t1, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView v = new TextView(a); v.setText(val); v.setTextSize(16f); v.setTextColor(fg);
        r.addView(v);
        TextView i = new TextView(a); i.setText(ic); i.setTextSize(18f); i.setTextColor(fg); i.setPadding(dp(a, 12), 0, 0, 0);
        r.addView(i);
        r.setOnClickListener(cl);
        if (rows.getChildCount() > 0) rows.addView(div(a));
        rows.addView(r);
    }

    static View div(Context a) {
        View d = new View(a); d.setBackgroundColor(0x1F15181C);
        d.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1))));
        return d;
    }

    // ------------------------------------------------------------------ actions (only for this project's copy of the lyrics)
    static final java.util.Map<Nv122.Clip, Long> OFFSET = new java.util.WeakHashMap<Nv122.Clip, Long>();

    static void copy(Context a, Nv122.Clip c) {
        try {
            StringBuilder b = new StringBuilder();
            if (c.L != null) for (Nv121Lrc.Line ln : c.L.lines) if (ln.text != null) b.append(ln.text.trim()).append('\n');
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("lyrics", b.toString().trim()));
            NvUtil.toast(t("ly134_copied"));
        } catch (Throwable t) { Log.w(TAG, "134 copy", t); }
    }

    static void reload(final Nv122Ed ed, final Nv122.Clip c, final String title, final String artist, final Runnable changed) {
        NvUtil.toast(t("ly134_loading"));
        NvUtil.NET.execute(new Runnable() { public void run() {
            Nv121Lrc.Lyrics ly = null;
            try { ly = Nv121Lrc.load(c.s.id, title, artist, c.s.dur); } catch (Throwable t) { Log.w(TAG, "134 reload", t); }
            final Nv121Lrc.Lyrics f = ly;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (f != null && !f.empty()) { c.L = f; OFFSET.remove(c); Nv132Moment.PEND.remove(c); }
                else NvUtil.toast(Nv105T.t("mo132_none"));
                changed.run();
            } });
        } });
    }

    static void searchDialog(final Nv122Ed ed, final Nv122.Clip c, final Runnable changed) {
        Activity a = ed.a;
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), 0);
        final EditText ti = new EditText(a); ti.setHint(t("ly134_title")); ti.setText(c.s.title); ti.setSingleLine(true);
        final EditText ar = new EditText(a); ar.setHint(t("ly134_artist")); ar.setText(c.s.artist); ar.setSingleLine(true);
        col.addView(ti); col.addView(ar);
        new android.app.AlertDialog.Builder(a).setTitle(rs(a, "search", "Cari")).setView(col)
                .setPositiveButton(rs(a, "search", "Cari"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { reload(ed, c, ti.getText().toString().trim(), ar.getText().toString().trim(), changed); } })
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    static void editDialog(final Nv122Ed ed, final Nv122.Clip c, final Runnable changed) {
        Activity a = ed.a;
        StringBuilder b = new StringBuilder();
        if (c.L != null) for (Nv121Lrc.Line ln : c.L.lines) {
            long ms = Math.max(0, ln.t);
            b.append(String.format(java.util.Locale.ROOT, "[%02d:%02d.%02d] ", ms / 60000, (ms / 1000) % 60, (ms % 1000) / 10))
                    .append(ln.text == null ? "" : ln.text.trim()).append('\n');
        }
        final EditText et = new EditText(a);
        et.setText(b.toString());
        et.setHint(t("ly134_edit_hint"));
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setMinLines(8); et.setMaxLines(14);
        et.setGravity(Gravity.TOP | Gravity.START);
        new android.app.AlertDialog.Builder(a).setTitle(rs(a, "edit", "Ubah")).setView(et)
                .setPositiveButton(t("ly134_save"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            Nv121Lrc.Lyrics L = Nv121Lrc.parse(et.getText().toString(), c.durMs());
                            if (L != null && !L.empty()) { L.source = c.L != null ? c.L.source : null; c.L = L; Nv132Moment.PEND.remove(c); }
                        } catch (Throwable t) { Log.w(TAG, "134 edit", t); }
                        changed.run();
                    } })
                .setNegativeButton(android.R.string.cancel, null).show();
    }

    static void timingDialog(final Nv122Ed ed, final Nv122.Clip c, final Runnable changed) {
        Activity a = ed.a;
        final long[] steps = {-1000, -500, -250, 0, 250, 500, 1000};
        String[] items = new String[steps.length];
        for (int i = 0; i < steps.length; i++) items[i] = steps[i] == 0 ? rs(a, "novarion_lyrics_timing_value_zero", "Tidak digeser") : (steps[i] > 0 ? "+" : "") + (steps[i] / 1000.0) + " s";
        new android.app.AlertDialog.Builder(a).setTitle(rs(a, "novarion_lyrics_timing_title", "Waktu lirik"))
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        long cur = OFFSET.containsKey(c) ? OFFSET.get(c) : 0L;
                        long want = steps[w];
                        long delta = want - cur;
                        if (delta != 0 && c.L != null) {
                            for (Nv121Lrc.Line ln : c.L.lines) {
                                ln.t = Math.max(0, ln.t + delta);
                                if (ln.end > 0 && ln.end < Long.MAX_VALUE / 8) ln.end = Math.max(0, ln.end + delta);
                                if (ln.wt != null) for (int k = 0; k < ln.wt.length; k++) ln.wt[k] = Math.max(0, ln.wt[k] + delta);
                                if (ln.we != null) for (int k = 0; k < ln.we.length; k++) ln.we[k] = Math.max(0, ln.we[k] + delta);
                                ln.ks = null; ln.ke = null;
                            }
                        }
                        if (want == 0) OFFSET.remove(c); else OFFSET.put(c, want);
                        changed.run();
                    } }).show();
    }
}
