package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;   // r18-perf
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.09 item 19 (Nova 23:16): "NovarioN Waves" — 7 visualizer styles on the screen-edge strips
 * (NvVis.Edge). Style 0 = the existing wave (Sound Wave). Same audio source as before (NvVis.Engine:
 * loudness, bass, kick, phase — from the ExoPlayer audio processor, no microphone / no new permission).
 * Colours: >= 3 colours from the current song cover (NvVis.Engine.colors, padded by hue shifts).
 * Landscape: strips are re-laid out to sit just inside the navigation bar / camera cutout.
 */
public final class Nv109W {
    private Nv109W() {}

    static final String TAG = "NovarioN";
    static final String PREF = "nv109_wave_style";
    static final int N = 7;
    static final String[] KEYS = {"w109_sound", "w109_beat", "w109_freq", "w109_particle", "w109_ring", "w109_energy", "w109_aurora"};

    static {
        Nv105T.p("w109_title", "NovarioN Waves style", "Gaya NovarioN Waves", "Style NovarioN Waves", "NovarioN Waves stílus", "NovarioN Waves のスタイル", "NovarioN Waves 樣式");
        Nv105T.p("w109_sound", "Sound Wave", "Sound Wave", "Sound Wave", "Sound Wave", "Sound Wave", "Sound Wave");
        Nv105T.p("w109_beat", "Beat Sync", "Beat Sync", "Beat Sync", "Beat Sync", "Beat Sync", "Beat Sync");
        Nv105T.p("w109_freq", "Frequency Spectrum", "Frequency Spectrum", "Frequency Spectrum", "Frequency Spectrum", "Frequency Spectrum", "Frequency Spectrum");
        Nv105T.p("w109_particle", "Particle Flow", "Particle Flow", "Particle Flow", "Particle Flow", "Particle Flow", "Particle Flow");
        Nv105T.p("w109_ring", "Neon Ring", "Neon Ring", "Neon Ring", "Neon Ring", "Neon Ring", "Neon Ring");
        Nv105T.p("w109_energy", "Energy Bars", "Energy Bars", "Energy Bars", "Energy Bars", "Energy Bars", "Energy Bars");
        Nv105T.p("w109_aurora", "Aurora Flow", "Aurora Flow", "Aurora Flow", "Aurora Flow", "Aurora Flow", "Aurora Flow");
        Nv105T.p("w109_sound_d", "Classic wave that follows the loudness.", "Gelombang klasik yang mengikuti kekuatan suara.", "Vague classique qui suit le volume.", "Klasszikus hullám, amely a hangerőt követi.", "音の強さに合わせて動くクラシックな波。", "隨音量起伏的經典波浪。");
        Nv105T.p("w109_beat_d", "Animation that moves with the beat.", "Animasi yang bergerak selaras dengan ketukan.", "Animation qui bouge au rythme.", "Az ütemre mozgó animáció.", "ビートに合わせて動くアニメーション。", "隨節拍律動的動畫。");
        Nv105T.p("w109_freq_d", "Separate response for bass, mid and treble.", "Respons visual terpisah untuk bass, mid, dan treble.", "Réponse séparée pour basses, médiums et aigus.", "Külön reakció basszusra, középre és magasra.", "低音・中音・高音を別々に表示。", "低音、中音、高音分開顯示。");
        Nv105T.p("w109_particle_d", "Dynamic particles that follow the rhythm.", "Partikel dinamis yang mengikuti irama musik.", "Particules dynamiques qui suivent le rythme.", "A ritmust követő részecskék.", "リズムに合わせて動くパーティクル。", "跟隨節奏的動態粒子。");
        Nv105T.p("w109_ring_d", "Neon rings that react to the music.", "Lingkaran neon yang bereaksi dengan musik.", "Anneaux néon qui réagissent à la musique.", "Zenére reagáló neongyűrűk.", "音楽に反応するネオンリング。", "隨音樂反應的霓虹光環。");
        Nv105T.p("w109_energy_d", "Modern energy bars with smooth transitions.", "Bar energi modern dengan transisi yang halus.", "Barres d'énergie modernes aux transitions fluides.", "Modern energiasávok lágy átmenettel.", "なめらかに変化するモダンなエナジーバー。", "過渡順滑的現代能量條。");
        Nv105T.p("w109_aurora_d", "Soft waves with a stunning glow.", "Gelombang lembut dengan efek cahaya yang memukau.", "Vagues douces à la lueur saisissante.", "Lágy hullámok lenyűgöző fénnyel.", "幻想的な光をまとうやわらかな波。", "帶有迷人光芒的柔和波浪。");
    }

    static String t(String k) { return Nv105T.t(k); }

    // =================================================================== style preference
    private static volatile int style = -1;

    static int style() {
        int s = style;
        if (s < 0) {
            try { s = NvCtx.prefs().getInt(PREF, 6); } catch (Throwable t) { s = 6; }
            if (s < 0 || s >= N) s = 6; // 1.22 vc30: default Aurora Flow
            style = s;
        }
        return s;
    }

    /** 1.10: Compose state read by the row subtitle -> it updates right after picking. */
    static androidx.compose.runtime.ParcelableSnapshotMutableState STATE;

    static androidx.compose.runtime.ParcelableSnapshotMutableState state() {
        if (STATE == null) STATE = new androidx.compose.runtime.ParcelableSnapshotMutableState(Integer.valueOf(style()), androidx.compose.runtime.NeverEqualPolicy.INSTANCE);
        return STATE;
    }

    static void setStyle(int s) {
        if (s < 0 || s >= N) s = 0;
        style = s;
        try { state().setValue(Integer.valueOf(s)); } catch (Throwable ignored) {}
        try { NvCtx.prefs().edit().putInt(PREF, s).apply(); } catch (Throwable ignored) {}
        try { NvVis.Engine.kick(); } catch (Throwable ignored) {}
    }

    // =================================================================== settings row (inserted after "Gelombang musik")
    static boolean isWavesTitle(Object title) {
        if (title == null) return false;
        Class<?> c = title.getClass();
        if (!c.getName().startsWith("com.novarion.app.nv.NvVis")) return false;
        try {
            for (Field f : c.getDeclaredFields()) {
                if (f.getType() == String.class) {
                    f.setAccessible(true);
                    if ("waves_title".equals(f.get(title))) return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static Object row;
    private static boolean rowLocked;   // r7-set #8

    /** Called by Nv109.filter for normal-mode groups: adds the style picker right after the waves switch. */
    static void addPicker(List<Object> out) {
        for (int i = 0; i < out.size(); i++) {
            Object o = out.get(i);
            if (o instanceof Material3SettingsItem && isWavesTitle(((Material3SettingsItem) o).title)) {
                if (i + 1 < out.size() && out.get(i + 1) == row && row != null) return;
                boolean lk = Nv158Set.locked();   // r7-set #8: dimmed + note in Efisien
                if (row == null || rowLocked != lk) {
                    rowLocked = lk;
                    Painter icon = ((Material3SettingsItem) o).icon;
                    row = new Material3SettingsItem(icon, Nv109.label("w109_title"), desc(), (ComposableLambdaImpl) null,
                            false, false, !lk, new Function0() {
                                public Object invoke() { if (Nv158Set.locked()) Nv158Set.toastLocked(); else pick(); return Unit.INSTANCE; }
                            }, 0);
                }
                out.add(i + 1, row);
                return;
            }
        }
    }

    static Function2 desc() {
        return new Function2() {
            public Object invoke(Object c, Object i) {
                if (Nv158Set.locked()) { com.novarion.app.nvc.NvC.text(Nv158Set.lockedNote(), (Composer) c); return Unit.INSTANCE; }   // r7-set #8
                int k = style();
                try { Object v = state().getValue(); if (v instanceof Integer) k = ((Integer) v).intValue(); } catch (Throwable ignored) {}
                if (k < 0 || k >= N) k = 0;
                com.novarion.app.nvc.NvC.text(t(KEYS[k]), (Composer) c);
                return Unit.INSTANCE;
            }
        };
    }

    static void pick() {
        try {
            Activity a = NvCtx.activity();
            if (a == null) return;
            Nv110W.show(a);
        } catch (Throwable t) {
            Log.w(TAG, "110 waves pick", t);
        }
    }

    // =================================================================== preview values (1.10 picker cards animate without music)
    static volatile boolean PV;
    static float pAmp, pBass, pKick, pPh, pFlow;

    static float eAmp() { return PV ? pAmp : NvVis.Engine.amp; }
    static float eBass() { return PV ? pBass : NvVis.Engine.bassAmp; }
    static float eKick() { return PV ? pKick : NvVis.Engine.kickV; }
    static float ePh() { return PV ? pPh : NvVis.Engine.phase; }
    static float eFlow() { return PV ? pFlow : NvVis.Engine.flow; }

    /** Main-thread only. Draws one strip of style sty with simulated music at time sec. */
    static void preview(Canvas c, St s, int sty, boolean left, int w, int h, float sec) {
        float k = (sec * 2f) % 1f;
        pAmp = 0.34f + 0.2f * (float) Math.sin(sec * 2.1f) + 0.1f * (float) Math.sin(sec * 5.3f);
        pBass = 0.25f + 0.25f * Math.max(0f, (float) Math.sin(sec * 3.1f));
        pKick = (float) Math.exp(-k * 6f) * 0.8f;
        pPh = sec * 1.6f;
        pFlow = sec * 0.3f;
        PV = true;
        try {
            palette(s, w, h);
            switch (sty) {
                case 1: beat(c, s, left, w, h, pAmp); break;
                case 2: freq(c, s, left, w, h, pAmp); break;
                case 3: particlesPv(c, s, left, w, h, pAmp); break;
                case 4: ring(c, s, left, w, h, pAmp); break;
                case 5: energy(c, s, left, w, h, pAmp); break;
                case 6: aurora(c, s, left, w, h, pAmp); break;
                default: sound(c, s, left, w, h, pAmp); break;
            }
        } finally { PV = false; }
    }

    static float DENS = 2.5f;

    static void particlesPv(Canvas c, St s, boolean left, int w, int h, float amp) {
        long now = System.nanoTime();
        float dt = s.lastNs == 0 ? 0.016f : Math.min(0.05f, (now - s.lastNs) / 1e9f);
        s.lastNs = now;
        java.util.Random r = RND;
        int n = 18;
        if (!s.seeded) { for (int i = 0; i < n; i++) seed(s, i, w, h, r, true); s.seeded = true; }
        for (int i = 0; i < n; i++) {
            s.py[i] -= s.pv[i] * (0.35f + amp * 2.2f + pKick) * h * dt;
            s.pa[i] -= dt * 0.35f;
            if (s.py[i] < -10f || s.pa[i] <= 0f) seed(s, i, w, h, r, false);
            float d = s.px[i] * w * (0.35f + 0.65f * clamp(amp * 1.5f + pBass));
            s.fill.setColor(alpha(s.pal[s.pc[i]], (int) (255 * clamp(s.pa[i]))));
            c.drawCircle(x(left, w, d), s.py[i], s.ps[i] * DENS * 0.8f * (1f + pKick * 0.8f), s.fill);
        }
    }

    // =================================================================== drawing
    static final class St {
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        final RectF rect = new RectF();
        int[] colsFor; int hFor; int wFor;
        int[] pal = new int[]{0xff4f7cff, 0xff8a5cff, 0xffd14bff};
        LinearGradient vert;
        final LinearGradient[] aur = new LinearGradient[3];
        // particles
        final float[] px = new float[36], py = new float[36], pv = new float[36], ps = new float[36], pa = new float[36];
        final int[] pc = new int[36];
        boolean seeded;
        long lastNs;
        // smoothed levels per bar
        final float[] lv = new float[40];
        int orient = -1, insetL = -1, insetR = -1;
        long layoutAt;   // r18-perf: layout/insets re-check throttle

        St() {
            fill.setStyle(Paint.Style.FILL);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            glow.setStyle(Paint.Style.STROKE);
            glow.setStrokeCap(Paint.Cap.ROUND);
        }
    }

    private static final Map<View, St> ST = new WeakHashMap<View, St>();

    static St st(View v) {
        St s = ST.get(v);
        if (s == null) { s = new St(); ST.put(v, s); }
        return s;
    }

    /** First instruction of NvVis.Edge.onDraw: true = drawn here (skip original). */
    public static boolean draw(View v, Canvas c) {
        try {
            NvVis.Edge e = (NvVis.Edge) v;
            St s = st(v);
            layout(e, s);
            int sty = style();
            float amp = NvVis.Engine.amp;
            if (amp < 0.004f) return true;
            if (!e.outside && NvVis.Out.shown) return true;
            // 246 (Nova 10:19): Waves di semua layer Kartu/Clasic/Piringan,
            // warna mengikuti lagu (palette sampul). Efisien/Animasi Mati = mati.
            try {
                if (Nv157Mode.efisien() || Nv174Ui.motionMode() == 2) return true;
            } catch (Throwable ignored) {}
            int w = v.getWidth(), h = v.getHeight();
            if (w <= 0 || h <= 0) return true;
            palette(s, w, h);
            boolean left = e.leftSide;
            switch (sty) {
                case 1: beat(c, s, left, w, h, amp); break;
                case 2: freq(c, s, left, w, h, amp); break;
                case 3: particles(v, c, s, left, w, h, amp); break;
                case 4: ring(c, s, left, w, h, amp); break;
                case 5: energy(c, s, left, w, h, amp); break;
                case 6: aurora(c, s, left, w, h, amp); break;
                default: sound(c, s, left, w, h, amp); break;
            }
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "109 waves draw", t);
            return false;
        }
    }

    // ---- landscape / insets: strips sit inside the navigation bar and camera cutout, a bit wider in landscape
    static void layout(final NvVis.Edge e, St s) {
        try {
            if (e.outside) return;
            // r18-perf: insets/orientation only change on rotation or inset change; re-checking
            // root insets on every draw of both strips was pure waste (response delay <= 250 ms)
            long nowMs = SystemClock.uptimeMillis();
            if (!Nv169PerfPure.layoutCheckDue(s.layoutAt, nowMs)) return;
            s.layoutAt = nowMs;
            ViewGroup.LayoutParams lp0 = e.getLayoutParams();
            if (!(lp0 instanceof FrameLayout.LayoutParams)) return;
            int o = e.getResources().getConfiguration().orientation;
            int il = 0, ir = 0;
            WindowInsets wi = e.getRootWindowInsets();
            if (wi != null) {
                android.graphics.Insets in = wi.getInsets(WindowInsets.Type.navigationBars() | WindowInsets.Type.displayCutout());
                il = in.left; ir = in.right;
            }
            if (o == s.orient && il == s.insetL && ir == s.insetR) return;
            s.orient = o; s.insetL = il; s.insetR = ir;
            final FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) lp0;
            final int width = NvUtil.dp(e.getContext(), o == Configuration.ORIENTATION_LANDSCAPE ? 56f : 44f);
            final int ml = e.leftSide ? il : 0, mr = e.leftSide ? 0 : ir;
            if (lp.width == width && lp.leftMargin == ml && lp.rightMargin == mr) return;
            e.post(new Runnable() {
                public void run() {
                    try {
                        lp.width = width; lp.leftMargin = ml; lp.rightMargin = mr;
                        e.setLayoutParams(lp);
                    } catch (Throwable ignored) {}
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "109 waves layout", t);
        }
    }

    // ---- palette: >= 3 colours from the cover
    static void palette(St s, int w, int h) {
        int[] src = NvVis.Engine.colors;
        if (src == s.colsFor && h == s.hFor && w == s.wFor && s.vert != null) return;
        s.colsFor = src; s.hFor = h; s.wFor = w;
        int[] p;
        if (src == null || src.length == 0) p = new int[]{0xff4f7cff, 0xff8a5cff, 0xffd14bff};
        else if (src.length >= 3) p = new int[]{src[0], src[1], src[2]};
        else {
            p = new int[3];
            p[0] = src[0];
            p[1] = src.length > 1 ? src[1] : hue(src[0], 40f);
            p[2] = hue(src[0], -40f);
        }
        for (int i = 0; i < 3; i++) p[i] = vivid(p[i]);
        s.pal = p;
        s.aur[0] = s.aur[1] = s.aur[2] = null;
        s.vert = new LinearGradient(0f, 0f, 0f, h, new int[]{p[0], p[1], p[2], p[0]}, null, Shader.TileMode.MIRROR);
    }

    static int hue(int c, float d) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[0] = (hsv[0] + d + 360f) % 360f;
        return Color.HSVToColor(0xff, hsv);
    }

    static int vivid(int c) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[1] = Math.max(hsv[1], 0.55f);
        hsv[2] = Math.max(hsv[2], 0.75f);
        return Color.HSVToColor(0xff, hsv);
    }

    static int alpha(int c, int a) { return (c & 0x00ffffff) | (Math.max(0, Math.min(255, a)) << 24); }

    static int mix(int[] pal, float t) {
        t = t - (float) Math.floor(t);
        float f = t * 3f;
        int i = (int) f; float k = f - i;
        int a = pal[i % 3], b = pal[(i + 1) % 3];
        return Color.rgb((int) (Color.red(a) + (Color.red(b) - Color.red(a)) * k),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * k),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k));
    }

    static float x(boolean left, int w, float d) { return left ? d : w - d; }

    static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    // ---- 0 Sound Wave (1.10): crisp oscilloscope lines (thin glowing strokes), one per cover colour, follow the loudness
    static void sound(Canvas c, St s, boolean left, int w, int h, float amp) {
        float ph = ePh(), kick = eKick();
        int seg = 48;
        float unit = Math.max(1f, w / 44f);
        for (int k = 0; k < 3; k++) {
            float reach = w * (0.22f + 0.7f * clamp(amp * 1.25f + kick * 0.25f)) * (1f - k * 0.2f);
            float f1 = (float) (Math.PI * 2 * (3.0 + k * 1.3) / h), f2 = (float) (Math.PI * 2 * (7.0 + k * 2.1) / h);
            float off = ph * (1.4f + k * 0.5f) + k * 2.1f + (left ? 0f : 1.7f);
            s.path.reset();
            for (int i = 0; i <= seg; i++) {
                float y = h * i / (float) seg;
                float env = (float) Math.sin(Math.PI * i / seg);
                float wv = 0.5f + 0.32f * (float) Math.sin(y * f1 + off) + 0.18f * (float) Math.sin(y * f2 - off * 1.3f);
                float d = Math.max(0f, reach * env * wv);
                float xx = x(left, w, d);
                if (i == 0) s.path.moveTo(xx, y); else s.path.lineTo(xx, y);
            }
            int col = s.pal[k];
            s.glow.setStrokeWidth(unit * 5f);
            s.glow.setColor(alpha(col, 50));
            c.drawPath(s.path, s.glow);
            s.stroke.setStrokeWidth(unit * (1.6f - k * 0.3f));
            s.stroke.setColor(alpha(col, 240));
            c.drawPath(s.path, s.stroke);
        }
    }

    // ---- 1 Beat Sync: stacked horizontal bars
    static void beat(Canvas c, St s, boolean left, int w, int h, float amp) {
        int n = 30;
        float rowH = h / (float) n, bh = rowH * 0.58f;
        float ph = ePh(), kick = eKick(), bass = eBass();
        s.fill.setShader(s.vert);
        s.fill.setAlpha(225);
        for (int i = 0; i < n; i++) {
            float env = (float) Math.sin(Math.PI * (i + 0.5) / n) * 0.6f + 0.4f;
            float wob = (float) (0.5 + 0.5 * Math.sin(i * 0.9 + ph * 2.2 + (left ? 0 : 1.3)));
            float target = clamp((0.12f + amp * 1.1f * wob + kick * 0.35f + bass * 0.3f) * env);
            s.lv[i] += (target - s.lv[i]) * 0.35f;
            float len = (w * 0.94f) * s.lv[i];
            float y = i * rowH + (rowH - bh) / 2f;
            if (left) s.rect.set(0f, y, len, y + bh); else s.rect.set(w - len, y, w, y + bh);
            c.drawRoundRect(s.rect, bh / 2f, bh / 2f, s.fill);
        }
        s.fill.setShader(null);
    }

    // ---- 2 Frequency Spectrum: dotted columns rising from the bottom (outer = bass, middle = mid, inner = treble)
    static void freq(Canvas c, St s, boolean left, int w, int h, float amp) {
        float bass = eBass(), kick = eKick(), ph = ePh();
        int cols = 6;
        float cw = w / (float) cols, dot = Math.max(2f, cw * 0.62f), gap = dot * 0.45f;
        for (int k = 0; k < cols; k++) {
            float band;
            if (k < 2) band = bass * 1.4f + kick * 0.5f;
            else if (k < 4) band = amp * 1.15f;
            else band = Math.max(0f, amp - bass * 0.4f) * 1.3f;
            band *= (float) (0.75 + 0.25 * Math.sin(ph * (2.4 + k * 0.5) + k));
            float target = clamp(0.1f + band);
            s.lv[k] += (target - s.lv[k]) * 0.4f;
            float top = h - h * 0.72f * s.lv[k];
            float cx = x(left, w, cw * (k + 0.5f));
            int col = s.pal[Math.min(2, k / 2)];
            for (float y = h - dot; y > top; y -= dot + gap) {
                float rel = (h - y) / (h * 0.72f);
                s.fill.setColor(alpha(col, (int) (110 + 145 * clamp(1f - rel * 0.6f))));
                s.rect.set(cx - dot / 2f, y, cx + dot / 2f, y + dot);
                c.drawRoundRect(s.rect, dot * 0.25f, dot * 0.25f, s.fill);
            }
        }
    }

    // ---- 3 Particle Flow: particles rising along the edge, speed/size/brightness follow the music
    static void particles(View v, Canvas c, St s, boolean left, int w, int h, float amp) {
        long now = System.nanoTime();
        float dt = s.lastNs == 0 ? 0.016f : Math.min(0.05f, (now - s.lastNs) / 1e9f);
        s.lastNs = now;
        float dp = v.getResources().getDisplayMetrics().density;
        java.util.Random r = RND;
        int n = s.px.length;
        if (!s.seeded) {
            for (int i = 0; i < n; i++) seed(s, i, w, h, r, true);
            s.seeded = true;
        }
        float kick = eKick(), bass = eBass();
        int active = Math.max(8, (int) (n * clamp(0.3f + amp * 1.6f)));
        for (int i = 0; i < n; i++) {
            s.py[i] -= s.pv[i] * (0.35f + amp * 2.2f + kick) * h * dt;
            s.pa[i] -= dt * 0.35f;
            if (s.py[i] < -10f || s.pa[i] <= 0f) seed(s, i, w, h, r, false);
            if (i >= active) continue;
            float d = s.px[i] * w * (0.35f + 0.65f * clamp(amp * 1.5f + bass));
            float rad = s.ps[i] * dp * (1f + kick * 0.8f);
            s.fill.setColor(alpha(s.pal[s.pc[i]], (int) (255 * clamp(s.pa[i]))));
            c.drawCircle(x(left, w, d), s.py[i], rad, s.fill);
        }
    }

    static final java.util.Random RND = new java.util.Random();

    static void seed(St s, int i, int w, int h, java.util.Random r, boolean anywhere) {
        s.px[i] = (float) Math.pow(r.nextFloat(), 1.6);
        s.py[i] = anywhere ? r.nextFloat() * h : h + r.nextFloat() * h * 0.2f;
        s.pv[i] = 0.08f + r.nextFloat() * 0.18f;
        s.ps[i] = 1.2f + r.nextFloat() * 2.6f;
        s.pa[i] = 0.6f + r.nextFloat() * 0.4f;
        s.pc[i] = r.nextInt(3);
    }

    // ---- 4 Neon Ring: glowing arcs of big circles centred outside the screen edge
    static void ring(Canvas c, St s, boolean left, int w, int h, float amp) {
        float kick = eKick(), bass = eBass(), ph = ePh();
        float base = h * 0.42f;
        for (int k = 0; k < 3; k++) {
            float push = w * (0.25f + 0.55f * clamp(amp * 1.3f + kick * 0.4f)) * (1f - k * 0.28f);
            float r = base * (1f + k * 0.09f) + (float) Math.sin(ph * 1.5 + k) * w * 0.05f;
            float cx = left ? push - r : w - push + r;
            float cy = h / 2f;
            s.rect.set(cx - r, cy - r, cx + r, cy + r);
            int col = s.pal[k];
            float sw = (3.5f - k) * (1f + bass * 1.2f) * w / 44f;
            s.glow.setStrokeWidth(sw * 4.5f);
            s.glow.setColor(alpha(col, (int) (45 + 60 * amp)));
            s.stroke.setStrokeWidth(sw);
            s.stroke.setColor(alpha(col, 235));
            c.drawOval(s.rect, s.glow);
            c.drawOval(s.rect, s.stroke);
        }
    }

    // ---- 5 Energy Bars: slanted bars stacked along the edge
    static void energy(Canvas c, St s, boolean left, int w, int h, float amp) {
        int n = 16;
        float rowH = h / (float) n, bh = rowH * 0.55f, slant = bh * 0.9f;
        float kick = eKick(), bass = eBass(), ph = ePh();
        for (int i = 0; i < n; i++) {
            float env = (float) Math.sin(Math.PI * (i + 0.5) / n) * 0.5f + 0.5f;
            float wob = (float) (0.6 + 0.4 * Math.sin(i * 0.55 - ph * 1.6 + (left ? 0.4 : 2.0)));
            float target = clamp((0.18f + amp * 0.95f * wob + bass * 0.35f + kick * 0.25f) * env);
            s.lv[i] += (target - s.lv[i]) * 0.22f; // smooth transitions
            float len = w * 0.95f * s.lv[i];
            float y = i * rowH + (rowH - bh) / 2f;
            s.path.reset();
            if (left) {
                s.path.moveTo(0f, y + slant); s.path.lineTo(len, y); s.path.lineTo(len, y + bh); s.path.lineTo(0f, y + bh + slant);
            } else {
                s.path.moveTo(w, y + slant); s.path.lineTo(w - len, y); s.path.lineTo(w - len, y + bh); s.path.lineTo(w, y + bh + slant);
            }
            s.path.close();
            s.fill.setColor(alpha(mix(s.pal, i / (float) n + eFlow() * 0.25f), 230));
            c.drawPath(s.path, s.fill);
        }
    }

    // ---- 6 Aurora Flow: three soft layered ribbons, each in its own cover colour
    static void aurora(Canvas c, St s, boolean left, int w, int h, float amp) {
        float ph = ePh(), bass = eBass(), kick = eKick();
        int seg = 40;
        for (int k = 2; k >= 0; k--) {
            float reach = w * (0.35f + 0.6f * clamp(amp * 1.2f + bass * 0.4f + kick * 0.2f)) * (1f - k * 0.18f);
            float freq = (float) (Math.PI * 2 / (h * (0.7f + k * 0.25f)));
            float off = ph * (0.6f + k * 0.25f) + k * 1.9f + (left ? 0f : 2.4f);
            s.path.reset();
            s.path.moveTo(x(left, w, 0f), 0f);
            for (int i = 0; i <= seg; i++) {
                float y = h * i / (float) seg;
                float env = (float) Math.sin(Math.PI * i / seg) * 0.7f + 0.3f;
                float d = reach * env * (0.55f + 0.45f * (float) Math.sin(y * freq + off));
                s.path.lineTo(x(left, w, Math.max(0f, d)), y);
            }
            s.path.lineTo(x(left, w, 0f), h);
            s.path.close();
            int col = s.pal[k];
            if (s.aur[k] == null) s.aur[k] = new LinearGradient(x(left, w, 0f), 0f, x(left, w, w), 0f,
                    alpha(col, 170 - k * 25), alpha(col, 0), Shader.TileMode.CLAMP);
            s.fill.setShader(s.aur[k]);
            c.drawPath(s.path, s.fill);
        }
        s.fill.setShader(null);
    }
}
