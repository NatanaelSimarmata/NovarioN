package com.novarion.app.nv;

import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.22 vc31 task 5: per-layer animations (our own set, not copied from any app).
 * Tabs: Masuk (in) / Keluar (out) / Kombinasi (loop). Categories: Dasar / Cahaya / Glitch / 3D.
 * Every layer (photo, video, lyrics block, song sticker, playlist list) owns one Set; all default empty (off).
 * Effects can be stacked. The same eval() feeds the preview and the export, so both look the same.
 */
final class Nv131Anim {
    static final int IN = 0, OUT = 1, LOOP = 2;
    static final long UNTIL_END = -1;

    // effect types
    static final int FADE = 0, SL_L = 1, SL_R = 2, SL_U = 3, SL_D = 4, ZOOM_IN = 5, ZOOM_OUT = 6, SPIN = 7, BOUNCE = 8,
            FLASH = 9, BRIGHT = 10, FLICKER = 11,
            GLITCH = 12, SHAKE = 13, SIGNAL = 14,
            FLIP_X = 15, FLIP_Y = 16, SWING = 17, DEPTH = 18, N = 19;
    static final int[] CAT = {0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 2, 2, 2, 3, 3, 3, 3};
    static final String[] KEY = {"an131_fade", "an131_sl_l", "an131_sl_r", "an131_sl_u", "an131_sl_d", "an131_zin", "an131_zout", "an131_spin", "an131_bounce",
            "an131_flash", "an131_bright", "an131_flicker", "an131_glitch", "an131_shake", "an131_signal",
            "an131_flipx", "an131_flipy", "an131_swing", "an131_depth"};
    static final long[] DUR = {500, 1000, 2000, 3000, 5000, 10000, 30000, 60000, 120000, 180000, UNTIL_END};

    static {
        Nv105T.p("an131_title", "Layer animation", "Animasi lapisan", "Animation de calque", "Réteganimáció", "レイヤーアニメーション", "圖層動畫");
        Nv105T.p("an131_sub", "Pick a layer, then tap animations to add or remove them (they can be combined). All off by default.",
                "Pilih lapisan, lalu ketuk animasi untuk menambah atau melepasnya (bisa digabung). Semua mati secara bawaan.",
                "Choisissez un calque, puis touchez des animations pour les ajouter ou retirer (combinables). Tout est désactivé par défaut.",
                "Válassz réteget, majd koppints az animációkra a hozzáadáshoz vagy eltávolításhoz (kombinálhatók). Alapból mind ki van kapcsolva.",
                "レイヤーを選び、アニメーションをタップして追加／解除します（組み合わせ可）。初期状態はすべてオフ。",
                "選擇圖層，再點動畫來新增或移除（可組合）。預設全部關閉。");
        Nv105T.p("an131_in", "In", "Masuk", "Entrée", "Be", "イン", "進場");
        Nv105T.p("an131_out", "Out", "Keluar", "Sortie", "Ki", "アウト", "出場");
        Nv105T.p("an131_loop", "Combo (loop)", "Kombinasi (berulang)", "Combo (boucle)", "Kombó (ismétlődő)", "コンボ（ループ）", "組合（循環）");
        Nv105T.p("an131_c0", "Basic", "Dasar", "Base", "Alap", "基本", "基本");
        Nv105T.p("an131_c1", "Light", "Cahaya", "Lumière", "Fény", "ライト", "光線");
        Nv105T.p("an131_c2", "Glitch", "Glitch", "Glitch", "Glitch", "グリッチ", "故障風");
        Nv105T.p("an131_c3", "3D", "3D", "3D", "3D", "3D", "3D");
        Nv105T.p("an131_dur", "Duration", "Durasi", "Durée", "Időtartam", "長さ", "時長");
        Nv105T.p("an131_end", "Until the video ends", "Sampai video habis", "Jusqu'à la fin", "A videó végéig", "動画の最後まで", "直到影片結束");
        Nv105T.p("an131_none", "No animation on this layer", "Belum ada animasi di lapisan ini", "Aucune animation sur ce calque", "Nincs animáció ezen a rétegen", "このレイヤーにはアニメーションなし", "此圖層沒有動畫");
        Nv105T.p("an131_on", "Active: %1$s", "Aktif: %1$s", "Actif : %1$s", "Aktív: %1$s", "有効: %1$s", "已啟用：%1$s");
        Nv105T.p("an131_clear", "Remove all", "Hapus semua", "Tout retirer", "Összes törlése", "すべて解除", "全部移除");
        Nv105T.p("an131_sticker", "Song sticker", "Stiker lagu", "Sticker du titre", "Dalmatrica", "曲ステッカー", "歌曲貼紙");
        Nv105T.p("an131_list", "Song list", "Daftar lagu", "Liste des titres", "Dallista", "曲リスト", "歌曲清單");
        Nv105T.p("an131_fade", "Fade", "Pudar", "Fondu", "Áttűnés", "フェード", "淡化");
        Nv105T.p("an131_sl_l", "Slide left", "Geser kiri", "Glisser à gauche", "Csúszás balra", "左へスライド", "向左滑");
        Nv105T.p("an131_sl_r", "Slide right", "Geser kanan", "Glisser à droite", "Csúszás jobbra", "右へスライド", "向右滑");
        Nv105T.p("an131_sl_u", "Rise", "Naik", "Monter", "Emelkedés", "上昇", "上升");
        Nv105T.p("an131_sl_d", "Drop", "Turun", "Descendre", "Süllyedés", "下降", "下降");
        Nv105T.p("an131_zin", "Grow", "Membesar", "Agrandir", "Nagyítás", "拡大", "放大");
        Nv105T.p("an131_zout", "Shrink", "Mengecil", "Rétrécir", "Kicsinyítés", "縮小", "縮小");
        Nv105T.p("an131_spin", "Spin", "Putar", "Rotation", "Forgás", "回転", "旋轉");
        Nv105T.p("an131_bounce", "Bounce", "Memantul", "Rebond", "Pattogás", "バウンド", "彈跳");
        Nv105T.p("an131_flash", "Flash", "Kilat", "Éclair", "Villanás", "フラッシュ", "閃光");
        Nv105T.p("an131_bright", "Glow pulse", "Pendar", "Pulsation lumineuse", "Fénylüktetés", "発光パルス", "光暈脈動");
        Nv105T.p("an131_flicker", "Flicker", "Berkedip", "Scintillement", "Villódzás", "ちらつき", "閃爍");
        Nv105T.p("an131_glitch", "RGB split", "Pecah RGB", "Séparation RVB", "RGB-csúszás", "RGBずれ", "RGB 錯位");
        Nv105T.p("an131_shake", "Shake", "Getar", "Secousse", "Rázkódás", "振動", "震動");
        Nv105T.p("an131_signal", "Broken signal", "Sinyal rusak", "Signal brouillé", "Rossz jel", "電波不良", "訊號干擾");
        Nv105T.p("an131_flipx", "Flip up", "Balik atas", "Bascule haut", "Átfordulás fel", "縦フリップ", "上下翻轉");
        Nv105T.p("an131_flipy", "Flip side", "Balik samping", "Bascule côté", "Átfordulás oldalra", "横フリップ", "左右翻轉");
        Nv105T.p("an131_swing", "Door swing", "Ayun pintu", "Porte battante", "Ajtólendülés", "ドアスイング", "開門擺動");
        Nv105T.p("an131_depth", "From the depth", "Dari kedalaman", "Depuis la profondeur", "A mélyből", "奥から", "從深處");
    }

    static final class E { int kind, type; E(int k, int t) { kind = k; type = t; } }

    static final class Set {
        final List<E> list = new ArrayList<E>();
        final long[] dur = {1000, 1000, 2000};
        boolean any() { return !list.isEmpty(); }
        boolean has(int kind, int type) { for (E e : list) if (e.kind == kind && e.type == type) return true; return false; }
        void toggle(int kind, int type) {
            for (int i = 0; i < list.size(); i++) { E e = list.get(i); if (e.kind == kind && e.type == type) { list.remove(i); return; } }
            list.add(new E(kind, type));
        }
        Set copy() { Set s = new Set(); for (E e : list) s.list.add(new E(e.kind, e.type)); System.arraycopy(dur, 0, s.dur, 0, 3); return s; }
    }

    /** Result of eval: offsets in units of min(W, H), scale, degrees, alpha 0..1, brightness 0..1, glitch 0..1. */
    static final class S {
        float dx, dy, sc = 1, rot, rx, ry, alpha = 1, bright, glitch; int seed;
        void reset() { dx = dy = rot = rx = ry = bright = glitch = 0; sc = 1; alpha = 1; }
        boolean identity() { return dx == 0 && dy == 0 && sc == 1 && rot == 0 && rx == 0 && ry == 0 && alpha >= 1 && bright == 0 && glitch == 0; }
    }

    static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    static float easeOut(float x) { x = clamp(x); return 1 - (1 - x) * (1 - x) * (1 - x); }
    static float easeIn(float x) { x = clamp(x); return x * x * x; }
    /** Deterministic noise -1..1 (preview and export give the same values). */
    static float noise(long step, int seed, int ch) {
        long h = step * 0x9E3779B97F4A7C15L + seed * 0xC2B2AE3D27D4EB4FL + ch * 0x165667B19E3779F9L;
        h ^= (h >>> 31); h *= 0xBF58476D1CE4E5B9L; h ^= (h >>> 29);
        return ((h >>> 40) & 0xFFFF) / 32767.5f - 1f;
    }

    /** T = time in the video (ms), total = video length (ms). */
    static void eval(Set set, long T, long total, int seed, S o) {
        o.reset(); o.seed = seed;
        if (set == null || set.list.isEmpty()) return;
        if (total <= 0) total = 1;
        for (E e : set.list) {
            long d = set.dur[e.kind] == UNTIL_END ? total : Math.max(100, set.dur[e.kind]);
            float a; float p;
            if (e.kind == IN) { p = T / (float) d; if (p >= 1) continue; a = 1 - easeOut(p); }
            else if (e.kind == OUT) { long st = total - d; if (T < st) continue; p = (T - st) / (float) d; a = easeIn(p); }
            else { p = (T % d) / (float) d; a = (float) (1 - Math.cos(2 * Math.PI * p)) / 2f; }
            boolean loop = e.kind == LOOP;
            float m = loop ? 0.12f : 1f;   // loops move a little, in/out move all the way
            switch (e.type) {
                case FADE: o.alpha *= loop ? 1 - 0.6f * a : 1 - a; break;
                case SL_L: o.dx += (e.kind == IN ? -0.9f : e.kind == OUT ? -0.9f : -1f) * a * m; break;
                case SL_R: o.dx += 0.9f * a * m; break;
                case SL_U: o.dy += (e.kind == OUT ? -0.9f : 0.9f) * a * m; break;    // in: rises from below; out: leaves upwards
                case SL_D: o.dy += (e.kind == OUT ? 0.9f : -0.9f) * a * m; break;    // in: drops from above; out: falls down
                case ZOOM_IN: o.sc *= loop ? 1 + 0.08f * a : 1 - 0.85f * a; if (!loop) o.alpha *= 1 - 0.5f * a; break;
                case ZOOM_OUT: o.sc *= loop ? 1 - 0.08f * a : 1 + 1.2f * a; if (!loop) o.alpha *= 1 - a; break;
                case SPIN: o.rot += loop ? 360f * p : (e.kind == IN ? -200f : 200f) * a; if (!loop) o.sc *= 1 - 0.6f * a; break;
                case BOUNCE:
                    if (loop) { o.dy -= 0.05f * (float) Math.abs(Math.sin(Math.PI * 2 * p)); }
                    else {
                        float q = e.kind == IN ? clamp(p) : 1 - clamp(p);
                        float s = (float) (1 - Math.exp(-6 * q) * Math.cos(q * 4.5 * Math.PI));   // overshoots then settles
                        o.sc *= Math.max(0f, s);
                    }
                    break;
                case FLASH: o.bright = Math.max(o.bright, a); if (e.kind != LOOP) o.alpha *= clamp(1 - a + 0.35f); break;
                case BRIGHT: o.bright = Math.max(o.bright, 0.55f * a); o.sc *= 1 + 0.04f * a; break;
                case FLICKER: {
                    long step = T / 70;
                    float n = (noise(step, seed, 1) + 1) / 2f;
                    if (n < a * 0.75f) o.alpha *= 0.12f;
                    break;
                }
                case GLITCH: o.glitch = Math.max(o.glitch, loop ? a * 0.6f : a); break;
                case SHAKE: {
                    long step = T / 40;
                    float amp = (loop ? 0.012f : 0.05f) * (loop ? 1f : a);
                    o.dx += noise(step, seed, 2) * amp; o.dy += noise(step, seed, 3) * amp;
                    break;
                }
                case SIGNAL: {
                    long step = T / 90;
                    float n = (noise(step, seed, 4) + 1) / 2f;
                    float g = loop ? a * 0.7f : a;
                    if (n < g * 0.6f) { o.glitch = Math.max(o.glitch, g); o.dx += noise(step, seed, 5) * 0.03f * g; }
                    if (n < g * 0.25f) o.alpha *= 0.3f;
                    break;
                }
                case FLIP_X: o.rx += loop ? 22f * (float) Math.sin(2 * Math.PI * p) : (e.kind == IN ? 90f : -90f) * a; break;
                case FLIP_Y: o.ry += loop ? 360f * p : (e.kind == IN ? -90f : 90f) * a; break;
                case SWING: o.ry += loop ? 28f * (float) Math.sin(2 * Math.PI * p) : 75f * a; if (!loop) o.alpha *= 1 - 0.6f * a; break;
                case DEPTH:
                    if (loop) { o.rx += 14f * (float) Math.sin(2 * Math.PI * p); o.sc *= 1 - 0.06f * a; }
                    else { o.rx += 65f * a; o.sc *= 1 - 0.55f * a; o.dy += 0.25f * a; o.alpha *= 1 - 0.7f * a; }
                    break;
            }
        }
        if (Math.abs(o.rx) > 89.5f && Math.abs(o.rx) < 90.5f) o.rx = o.rx > 0 ? 89.5f : -89.5f;
        if (o.alpha < 0) o.alpha = 0;
    }

    /** Full transform about pivot (px, py) in a W x H picture (U = min(W, H)); same for canvas, GL corners and TextureView. */
    static Matrix matrix(S s, float px, float py, float U) {
        Matrix m = new Matrix();
        m.postTranslate(-px, -py);
        m.postScale(s.sc, s.sc);
        m.postRotate(s.rot);
        if (s.rx != 0 || s.ry != 0) {
            Camera cam = new Camera();
            cam.setLocation(0, 0, -3.2f * U / 72f);   // camera distance follows the picture size, so preview = export
            cam.rotateX(s.rx);
            cam.rotateY(s.ry);
            Matrix c3 = new Matrix();
            cam.getMatrix(c3);
            m.postConcat(c3);
        }
        m.postTranslate(px + s.dx * U, py + s.dy * U);
        return m;
    }

    static boolean hidden(S s) { return s.alpha <= 0.004f || s.sc <= 0.003f; }

    interface Draw { void draw(Canvas c); }

    final Paint lp = new Paint(Paint.FILTER_BITMAP_FLAG);

    /** Draws one canvas layer with its animation. */
    void draw(Canvas c, Set set, long T, long total, int seed, float px, float py, float U, Draw d) {
        if (set == null || !set.any()) { d.draw(c); return; }
        S s = new S();
        eval(set, T, total, seed, s);
        if (hidden(s)) return;
        int sv = c.save();
        c.concat(matrix(s, px, py, U));
        if (s.glitch > 0.01f) {
            // RGB split: a red copy and a cyan copy shifted sideways, then the normal picture
            float off = U * 0.022f * s.glitch * (noise(T / 60, seed, 7) > 0 ? 1 : -1);
            layer(c, s.alpha * 0.75f, 0, channel(true));
            c.translate(off, 0); d.draw(c); c.translate(-off, 0);
            c.restore();
            layer(c, s.alpha * 0.75f, 0, channel(false));
            c.translate(-off, 0); d.draw(c); c.translate(off, 0);
            c.restore();
        }
        boolean lay = s.alpha < 0.999f || s.bright > 0.01f;
        if (lay) layer(c, s.alpha, s.bright, null);
        d.draw(c);
        if (lay) c.restore();
        c.restoreToCount(sv);
    }

    void layer(Canvas c, float alpha, float bright, ColorMatrix extra) {
        lp.setAlpha(Math.round(255 * clamp(alpha)));
        ColorMatrix cm = null;
        if (bright > 0.01f) {
            cm = new ColorMatrix();
            float b = 1 + bright * 0.9f, add = 255 * bright * 0.55f;
            cm.set(new float[]{b, 0, 0, 0, add, 0, b, 0, 0, add, 0, 0, b, 0, add, 0, 0, 0, 1, 0});
        }
        if (extra != null) { if (cm == null) cm = extra; else cm.postConcat(extra); }
        lp.setColorFilter(cm == null ? null : new ColorMatrixColorFilter(cm));
        c.saveLayer(null, lp);
    }

    static ColorMatrix channel(boolean red) {
        ColorMatrix m = new ColorMatrix();
        if (red) m.set(new float[]{1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0});
        else m.set(new float[]{0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1, 0});
        return m;
    }

    /** Video layers: animated pixel corners (TL, TR, BL, BR) + alpha; returns false when hidden. */
    static boolean corners(Set set, long T, long total, int seed, float[] base, float px, float py, float U, float[] out, float[] alpha) {
        S s = new S();
        eval(set, T, total, seed, s);
        alpha[0] = s.alpha;
        if (hidden(s)) return false;
        Matrix m = matrix(s, px, py, U);
        System.arraycopy(base, 0, out, 0, 8);
        if (s.glitch > 0.01f) {
            float off = U * 0.022f * s.glitch * (noise(T / 60, seed, 7) > 0 ? 1 : -1);
            for (int k = 0; k < 4; k++) out[2 * k] += off * 0.5f;
        }
        m.mapPoints(out);
        return true;
    }

    // =================================================================== editor section
    interface Target { String name(); Set set(); }

    static final class Ui {
        final Nv122Ui ui; final Runnable changed;
        LinearLayout box; int tgt, kind = IN, cat;
        List<Target> targets;
        Ui(Nv122Ui ui, Runnable changed) { this.ui = ui; this.changed = changed; }

        void attach(LinearLayout col) {
            col.addView(ui.head(Nv105T.t("an131_title")));
            col.addView(ui.note(Nv105T.t("an131_sub")));
            box = new LinearLayout(ui.a);
            box.setOrientation(LinearLayout.VERTICAL);
            col.addView(box, new LinearLayout.LayoutParams(-1, -2));
        }

        void setTargets(List<Target> t) { targets = t; if (tgt >= t.size()) tgt = 0; rebuild(); }

        void rebuild() {
            if (box == null || targets == null) return;
            box.removeAllViews();
            if (targets.isEmpty()) return;
            LinearLayout r = ui.row(box);
            for (int i = 0; i < targets.size(); i++) {
                final int k = i;
                Target tg = targets.get(i);
                ui.chip(r, tg.name() + (tg.set().any() ? " \u2022" : ""), tgt == i, new View.OnClickListener() { public void onClick(View v) { tgt = k; rebuild(); } });
            }
            final Set s = targets.get(tgt).set();
            LinearLayout kr = ui.row(box);
            String[] kn = {Nv105T.t("an131_in"), Nv105T.t("an131_out"), Nv105T.t("an131_loop")};
            for (int i = 0; i < 3; i++) { final int k = i; ui.chip(kr, kn[i], kind == i, new View.OnClickListener() { public void onClick(View v) { kind = k; rebuild(); } }); }
            LinearLayout cr = ui.row(box);
            for (int i = 0; i < 4; i++) { final int k = i; ui.chip(cr, Nv105T.t("an131_c" + i), cat == i, new View.OnClickListener() { public void onClick(View v) { cat = k; rebuild(); } }); }
            LinearLayout er = ui.row(box);
            for (int i = 0; i < N; i++) {
                if (CAT[i] != cat) continue;
                final int ty = i;
                ui.chip(er, Nv105T.t(KEY[i]), s.has(kind, i), new View.OnClickListener() { public void onClick(View v) { s.toggle(kind, ty); rebuild(); changed.run(); } });
            }
            box.addView(ui.note(Nv105T.t("an131_dur") + " (" + Nv105T.t(kind == IN ? "an131_in" : kind == OUT ? "an131_out" : "an131_loop") + ")"));
            LinearLayout dr = ui.row(box);
            for (final long d : DUR) {
                String lbl = d == UNTIL_END ? Nv105T.t("an131_end") : d < 60000 ? (d % 1000 == 0 ? (d / 1000) + " s" : (d / 1000f) + " s") : (d / 60000) + " min";
                ui.chip(dr, lbl, s.dur[kind] == d, new View.OnClickListener() { public void onClick(View v) { s.dur[kind] = d; rebuild(); changed.run(); } });
            }
            StringBuilder b = new StringBuilder();
            for (E e : s.list) {
                if (b.length() > 0) b.append(", ");
                b.append(Nv105T.t(KEY[e.type])).append(" (").append(Nv105T.t(e.kind == IN ? "an131_in" : e.kind == OUT ? "an131_out" : "an131_loop")).append(')');
            }
            TextView st = ui.note(s.any() ? Nv105T.f("an131_on", b.toString()) : Nv105T.t("an131_none"));
            box.addView(st);
            if (s.any()) {
                LinearLayout xr = ui.row(box);
                ui.chip(xr, Nv105T.t("an131_clear"), false, new View.OnClickListener() { public void onClick(View v) { s.list.clear(); rebuild(); changed.run(); } });
            }
        }
    }
}
