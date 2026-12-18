package com.novarion.app.nv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * NovarioN 1.23 r8 (worker tmpl, Nova 12:27 + item 8): shared lyric controls for EVERY template
 * (the Lirik panel no longer says "this template styles the lyrics itself"), the Visualizer
 * background-brightness / silhouette-size sliders, and the generic editor-effects overlay
 * (Bintang / Kilau / Pecah / Awan / Cahaya matahari) so the editor effects work over every
 * built-in template frame, not only Kode / Visualizer. Defaults are neutral: nothing changes
 * until the user touches a control. TEXT_CLASSES: add "Nv159Tmpl" (auto-generated at build).
 */
final class Nv159Tmpl {
    private Nv159Tmpl() {}

    static {
        Nv105T.p("tmpl159_lyr_on", "Show lyrics", "Tampilkan lirik", "Afficher les paroles", "Dalszöveg mutatása",
                "歌詞を表示", "顯示歌詞");
        Nv105T.p("tmpl159_lyr_on_s", "Synced lyrics of the playing song, in this template's own style until you change it below",
                "Lirik sinkron lagu yang diputar, dengan gaya bawaan template ini sampai kamu ubah di bawah",
                "Paroles synchronisées du titre, dans le style du template jusqu'à ce que tu le changes ci-dessous",
                "A dal szinkron szövege, a sablon saját stílusában, amíg lent meg nem változtatod",
                "再生中の曲の同期歌詞。下で変更するまではテンプレート本来のスタイルです",
                "正在播放歌曲的同步歌詞，在下方變更前使用範本本身的樣式");
        Nv105T.p("tmpl159_lyr_def", "Template default", "Bawaan template", "Défaut du template", "Sablon alapértelmezett",
                "テンプレート標準", "範本預設");
        Nv105T.p("tmpl159_lyr_size", "Lyric size", "Ukuran lirik", "Taille des paroles", "Dalszöveg mérete",
                "歌詞の大きさ", "歌詞大小");
        Nv105T.p("tmpl159_lyr_y", "Lyric position (up / down)", "Posisi lirik (atas / bawah)", "Position des paroles (haut / bas)",
                "Dalszöveg helye (fel / le)", "歌詞の位置（上／下）", "歌詞位置（上／下）");
        Nv105T.p("tmpl159_lyr_reset", "Reset lyric style", "Atur ulang gaya lirik", "Réinitialiser le style des paroles",
                "Dalszövegstílus visszaállítása", "歌詞スタイルをリセット", "重設歌詞樣式");
        Nv105T.p("tmpl159_viz_bg", "Background brightness", "Kecerahan latar", "Luminosité du fond", "Háttér fényereje",
                "背景の明るさ", "背景亮度");
        Nv105T.p("tmpl159_viz_bg_s", "How clearly the background picture shows behind the silhouette and ring",
                "Seberapa jelas gambar latar tampil di belakang siluet dan cincin",
                "À quel point l'image de fond se voit derrière la silhouette et l'anneau",
                "Mennyire látszik a háttérkép a sziluett és a gyűrű mögött",
                "シルエットとリングの後ろで背景画像がどれだけはっきり見えるか",
                "背景圖片在剪影與圓環後方顯示的清晰程度");
        Nv105T.p("tmpl159_viz_sil", "Silhouette size", "Ukuran siluet", "Taille de la silhouette", "Sziluett mérete",
                "シルエットの大きさ", "剪影大小");
        Nv105T.p("tmpl159_viz_sil_s", "Size of the dark figure under the ring",
                "Ukuran sosok gelap di bawah cincin",
                "Taille de la silhouette sombre sous l'anneau",
                "A gyűrű alatti sötét alak mérete",
                "リングの下の暗い姿の大きさ",
                "圓環下方暗色身影的大小");
    }
    static void init() {}

    // cached template-default lyric typefaces (no per-frame Typeface.create)
    static final android.graphics.Typeface TF_SANS_BOLD =
            android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD);
    static final android.graphics.Typeface TF_SANS =
            android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.NORMAL);
    static final android.graphics.Typeface TF_COND_BOLD =
            android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD);
    static final android.graphics.Typeface TF_MONO_BOLD =
            android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);

    /** r8-tmpl: lyric typeface for a frame (picked bundled font, else the template's own). */
    static android.graphics.Typeface lyrTypeface(Nv152Tpl.In in, android.graphics.Typeface def) {
        return in != null && in.lyrFont >= 0 ? Nv122Font.get(in.lyrFont) : def;
    }
    static String t(String k) { return Nv105T.t(k); }

    // =================================================================== Lirik panel (built-in templates)
    /** Lyric controls for the chosen built-in template. Called from Nv152VtUi.refresh. */
    static void buildLyric(final Nv152VtUi vt, LinearLayout col) {
        final Nv122Lv e = vt.e;
        final Nv152VtSt tp = vt.tp();
        final String id = tp.id;
        boolean vizFx = !Nv152Tpl.VIZ.equals(id) || (tp.fx() & (1L << Nv152Tpl.FX_VIZ_LYR)) != 0;
        boolean on = Nv159TmplPure.lyricOn(id, tp.lyrOn, vizFx);
        Nv138Style.toggle(vt.ui(), col, "tmpl159_lyr_on", "tmpl159_lyr_on_s", on, new Runnable() { public void run() {
            boolean now = !Nv159TmplPure.lyricOn(id, tp.lyrOn,
                    !Nv152Tpl.VIZ.equals(id) || (tp.fx() & (1L << Nv152Tpl.FX_VIZ_LYR)) != 0);
            tp.lyrOn = now ? Nv159TmplPure.LYR_ON : Nv159TmplPure.LYR_OFF;
            if (Nv152Tpl.VIZ.equals(id)) tp.setFx(Nv152Tpl.FX_VIZ_LYR, now);   // keep r7 toggle in sync, one entry only
            vt.force = true; e.rebuildControls(); e.redraw();
        }});
        if (!on) return;
        // font: template default + the 7 bundled lyric fonts (same list as Standar / Gaya Spotify)
        col.addView(vt.ui().note(t("pj122_font")));
        LinearLayout fr = vt.ui().row(col);
        vt.ui().chip(fr, t("tmpl159_lyr_def"), tp.lyrFont < 0, new View.OnClickListener() {
            public void onClick(View v) { tp.lyrFont = -1; vt.force = true; e.rebuildControls(); e.redraw(); } });
        for (int i = 0; i < Nv122Font.N; i++) {
            final int k = i;
            TextView c = vt.ui().chip(fr, Nv122Font.NAMES[i], tp.lyrFont == i, new View.OnClickListener() {
                public void onClick(View v) { tp.lyrFont = k; vt.force = true; e.rebuildControls(); e.redraw(); } });
            c.setTypeface(Nv122Font.ui(i));
        }
        // colour: template default + swatches + custom
        col.addView(vt.ui().note(t("pj122_lcolor")));
        LinearLayout cr = vt.ui().row(col);
        vt.ui().chip(cr, t("tmpl159_lyr_def"), tp.lyrCol == 0, new View.OnClickListener() {
            public void onClick(View v) { tp.lyrCol = 0; vt.force = true; e.rebuildControls(); e.redraw(); } });
        vt.ui().swatches(cr, new int[]{0xFFFFFFFF, 0xFFFFC24A, 0xFFFF5FA2, 0xFFE53935, 0xFF1ED760, 0xFF3EA6FF, 0xFFB06CFF},
                tp.lyrCol, new Nv120List.Cb<Integer>() { public void on(Integer c) {
                    tp.lyrCol = c | 0xFF000000; vt.force = true; e.rebuildControls(); e.redraw(); } });
        LinearLayout cc = new LinearLayout(e.a); cc.setOrientation(LinearLayout.VERTICAL);
        col.addView(cc, new LinearLayout.LayoutParams(-1, -2));
        vt.ui().customColor(cc, tp.lyrCol == 0 ? 0xFFFFFFFF : tp.lyrCol, new Nv120List.Cb<Integer>() {
            public void on(Integer c) { tp.lyrCol = c | 0xFF000000; e.redraw(); } });
        buildSizeY(e, col);
        LinearLayout rr = vt.ui().row(col);
        vt.ui().chip(rr, t("tmpl159_lyr_reset"), false, new View.OnClickListener() { public void onClick(View v) {
            tp.lyrOn = -1; tp.lyrFont = -1; tp.lyrCol = 0; tp.lyrSize = 100; tp.lyrY = 0;
            if (Nv152Tpl.VIZ.equals(id)) tp.setFx(Nv152Tpl.FX_VIZ_LYR, true);
            vt.force = true; e.rebuildControls(); e.redraw();
        }});
    }

    /** Lyric size + vertical position sliders (shared: built-in templates and Standar / Gaya Spotify). */
    static void buildSizeY(final Nv122Lv e, LinearLayout col) {
        final Nv152VtSt tp = e.st.tp;
        final TextView sizeLab = e.ui.note(t("tmpl159_lyr_size") + " · " + Nv159TmplPure.normSize(tp.lyrSize) + "%");
        col.addView(sizeLab);
        col.addView(e.ui.seek(sizeToSeek(tp.lyrSize), new Nv120List.Cb<Integer>() { public void on(Integer v) {
            tp.lyrSize = seekToSize(v);
            sizeLab.setText(t("tmpl159_lyr_size") + " · " + tp.lyrSize + "%");
            e.redraw();
        }}), new LinearLayout.LayoutParams(-1, e.ui.dp(36)));
        final TextView yLab = e.ui.note(t("tmpl159_lyr_y") + " · " + yText(tp.lyrY));
        col.addView(yLab);
        col.addView(e.ui.seek(yToSeek(tp.lyrY), new Nv120List.Cb<Integer>() { public void on(Integer v) {
            tp.lyrY = seekToY(v);
            yLab.setText(t("tmpl159_lyr_y") + " · " + yText(tp.lyrY));
            e.redraw();
        }}), new LinearLayout.LayoutParams(-1, e.ui.dp(36)));
    }
    static String yText(int y) { y = Nv159TmplPure.normY(y); return y == 0 ? "0%" : (y > 0 ? "+" : "") + y + "%"; }
    static int sizeToSeek(int size) {
        return Math.round((Nv159TmplPure.normSize(size) - Nv159TmplPure.SIZE_MIN) * 100f
                / (Nv159TmplPure.SIZE_MAX - Nv159TmplPure.SIZE_MIN));
    }
    static int seekToSize(int seek) {
        return Nv159TmplPure.normSize(Nv159TmplPure.SIZE_MIN
                + Math.round(Math.max(0, Math.min(100, seek)) * (Nv159TmplPure.SIZE_MAX - Nv159TmplPure.SIZE_MIN) / 100f));
    }
    static int yToSeek(int y) {
        return Math.round((Nv159TmplPure.normY(y) - Nv159TmplPure.Y_MIN) * 100f
                / (Nv159TmplPure.Y_MAX - Nv159TmplPure.Y_MIN));
    }
    static int seekToY(int seek) {
        return Nv159TmplPure.normY(Nv159TmplPure.Y_MIN
                + Math.round(Math.max(0, Math.min(100, seek)) * (Nv159TmplPure.Y_MAX - Nv159TmplPure.Y_MIN) / 100f));
    }

    // =================================================================== Visualizer Overlay sliders (item 8)
    /** Background brightness + silhouette size, under the Visualizer media slots. */
    static void buildVizSliders(final Nv152VtUi vt, LinearLayout col) {
        final Nv122Lv e = vt.e;
        final Nv152VtSt tp = vt.tp();
        col.addView(vt.ui().head(t("tmpl159_viz_bg")));
        col.addView(vt.ui().note(t("tmpl159_viz_bg_s")));
        final TextView bgLab = vt.ui().note(Nv159TmplPure.normVizBg(tp.vizBg) + "%");
        col.addView(bgLab);
        col.addView(vt.ui().seek(Math.round((Nv159TmplPure.normVizBg(tp.vizBg) - Nv159TmplPure.VIZ_BG_MIN) * 100f
                / (Nv159TmplPure.VIZ_BG_MAX - Nv159TmplPure.VIZ_BG_MIN)), new Nv120List.Cb<Integer>() {
            public void on(Integer v) {
                tp.vizBg = Nv159TmplPure.normVizBg(Nv159TmplPure.VIZ_BG_MIN
                        + Math.round(v * (Nv159TmplPure.VIZ_BG_MAX - Nv159TmplPure.VIZ_BG_MIN) / 100f));
                bgLab.setText(tp.vizBg + "%");
                e.redraw();
            }}), new LinearLayout.LayoutParams(-1, vt.dp(36)));
        col.addView(vt.ui().head(t("tmpl159_viz_sil")));
        col.addView(vt.ui().note(t("tmpl159_viz_sil_s")));
        final TextView silLab = vt.ui().note(Nv159TmplPure.normVizSil(tp.vizSil) + "%");
        col.addView(silLab);
        col.addView(vt.ui().seek(Math.round((Nv159TmplPure.normVizSil(tp.vizSil) - Nv159TmplPure.VIZ_SIL_MIN) * 100f
                / (Nv159TmplPure.VIZ_SIL_MAX - Nv159TmplPure.VIZ_SIL_MIN)), new Nv120List.Cb<Integer>() {
            public void on(Integer v) {
                tp.vizSil = Nv159TmplPure.normVizSil(Nv159TmplPure.VIZ_SIL_MIN
                        + Math.round(v * (Nv159TmplPure.VIZ_SIL_MAX - Nv159TmplPure.VIZ_SIL_MIN) / 100f));
                silLab.setText(tp.vizSil + "%");
                e.redraw();
            }}), new LinearLayout.LayoutParams(-1, vt.dp(36)));
    }

    // =================================================================== generic editor effects overlay
    private static final Paint GP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static RadialGradient glowGrad; private static int glowKey;

    /**
     * Editor effects over a built-in template frame (all templates, Nova 12:27): clouds + stars +
     * sunlight (Nv122Fx, deterministic) plus, for templates without their own handling, Kilau as a
     * soft centre glow and Pecah as sparks bursting where a lyric line just ended. Kode keeps its
     * own glow/shatter inside the renderer and Visualizer its ring glow (ownFx = true skips the
     * generic glow/shatter so nothing is doubled). Water is composed by Nv152VtRun (scene mirror).
     */
    static void editorFx(Canvas c, int W, int H, long T, Nv122Fx ef, Nv152Tpl.In in, boolean ownFx, boolean withSun) {
        ef.clouds(c, W, H, T);
        if (!ownFx) {
            float g = ef.a(Nv122Fx.GLOW);
            if (g > 0f) {
                int key = (W * 73856093) ^ (H * 19349663) ^ Math.round(g * 20f);
                if (glowGrad == null || glowKey != key) {
                    glowKey = key;
                    float r = Math.max(W, H) * 0.72f;
                    int a = Math.round(120 * g);
                    glowGrad = new RadialGradient(W / 2f, H * 0.46f, r,
                            new int[]{(a << 24) | 0x00FFFFFF, ((a / 3) << 24) | 0x00FFFFFF, 0x00FFFFFF},
                            new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
                }
                GP.setStyle(Paint.Style.FILL);
                GP.setShader(glowGrad);
                GP.setAlpha(255);
                c.drawRect(0, 0, W, H, GP);
                GP.setShader(null);
            }
            float sh = ef.a(Nv122Fx.SHATTER);
            if (sh > 0f && in != null && in.lyrOn && in.le != null) shatter(c, W, H, T, sh, in);
        }
        ef.stars(c, W, H, T);
        if (withSun) ef.sun(c, W, H, T);
    }

    /** Pecah: sparks burst across the lyric band when a line ends (deterministic from seed + line). */
    private static void shatter(Canvas c, int W, int H, long T, float k, Nv152Tpl.In in) {
        long[] le = in.le;
        for (int i = 0; i < le.length; i++) {
            long age = T - le[i];
            if (age < 0 || age > 650) continue;
            float u = age / 650f;
            int n = 14 + Math.round(30 * k);
            float cy = H * (0.60f + in.lyrY);
            GP.setStyle(Paint.Style.FILL);
            GP.setShader(null);
            for (int j = 0; j < n; j++) {
                long key = i * 977L + j * 31L + 7;
                float rx = Nv152VtPure.rnd(in.seed, key);
                float ang = Nv152VtPure.rnd(in.seed, key + 1) * 6.283f;
                float sp = (0.02f + 0.10f * Nv152VtPure.rnd(in.seed, key + 2)) * Math.min(W, H);
                float x = W * (0.14f + 0.72f * rx) + (float) Math.cos(ang) * sp * u;
                float y = cy + (float) Math.sin(ang) * sp * u + H * 0.05f * u * u;
                float r = Math.min(W, H) * (0.002f + 0.004f * Nv152VtPure.rnd(in.seed, key + 3)) * (1f - 0.6f * u);
                GP.setColor(j % 3 == 0 ? (in.accent | 0xFF000000) : 0xFFFFFFFF);
                GP.setAlpha(Math.round(255 * (1f - u) * (0.5f + 0.5f * k)));
                c.drawCircle(x, y, Math.max(0.6f, r), GP);
            }
            GP.setAlpha(255);
        }
    }
}
