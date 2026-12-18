package com.novarion.app.nv;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.util.Log;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.22 vc32 — Poster song cards.
 * Task 2: 7 styles = 6 NovarioN designs (Aurora, Kaca 3D, Vinyl, Kaset, Tiket, Polaroid) + the old pre-vc31 card
 * ("Klasik", drawn by the original poster card painter that is still in the app) as the last option; Sembunyikan stays.
 * Task 4: "Acak posisi kartu lagu" — 5 hand-tuned layouts for each of the 8 sizes (40), placed inside the free area of
 * the poster (safe margins, never over the quote, texts, QR or brand); manual drag moves the whole arrangement.
 */
final class Nv132Cards {
    static final String TAG = "NvCards";

    /** Chip order in the Lagu tab (Sembunyikan last). */
    static final int[] ORDER = {Nv131PosterR.CARD_GLASS, Nv131PosterR.CARD_3D, Nv131PosterR.CARD_VINYL, Nv131PosterR.CARD_SMALL,
            Nv131PosterR.CARD_TIKET, Nv131PosterR.CARD_POLA, Nv131PosterR.CARD_KLASIK, Nv131PosterR.CARD_NONE};
    static final String[] KEYS = {"po132_c_aurora", "po131_c_3d", "po132_c_vinyl", "po132_c_kaset", "po132_c_tiket", "po132_c_pola", "po132_c_klasik", "po131_c_none"};

    static void init() {
        Nv105T.p("po132_c_aurora", "Aurora", "Aurora", "Aurore", "Aurora", "オーロラ", "極光");
        Nv105T.p("po132_c_vinyl", "Vinyl", "Vinyl", "Vinyle", "Bakelit", "レコード", "黑膠");
        Nv105T.p("po132_c_kaset", "Cassette", "Kaset", "Cassette", "Kazetta", "カセット", "卡帶");
        Nv105T.p("po132_c_tiket", "Ticket", "Tiket", "Billet", "Jegy", "チケット", "票券");
        Nv105T.p("po132_c_pola", "Polaroid", "Polaroid", "Polaroid", "Polaroid", "ポラロイド", "拍立得");
        Nv105T.p("po132_c_klasik", "Classic", "Klasik", "Classique", "Klasszikus", "クラシック", "經典");
        Nv105T.p("po132_shuffle", "Shuffle song card positions", "Acak posisi kartu lagu", "Disposition aléatoire des cartes", "Kártyák elrendezése", "曲カードの配置をシャッフル", "隨機排列歌曲卡片");
        Nv105T.p("po132_lay", "Layout %1$d of 5", "Tata letak %1$d dari 5", "Disposition %1$d sur 5", "%1$d. elrendezés (5)", "レイアウト %1$d / 5", "版面 %1$d / 5");
        Nv105T.p("po132_lay_off", "Back to the normal column", "Kembali ke susunan biasa", "Revenir à la colonne", "Vissza az oszlophoz", "通常の並びに戻す", "回到一般排列");
    }

    /** width / height of one card. */
    static float aspect(int st) {
        switch (st) {
            case Nv131PosterR.CARD_3D: return 4.0f;
            case Nv131PosterR.CARD_VINYL: return 3.5f;
            case Nv131PosterR.CARD_SMALL: return 1.58f;   // Kaset
            case Nv131PosterR.CARD_TIKET: return 2.9f;
            case Nv131PosterR.CARD_POLA: return 0.80f;
            case Nv131PosterR.CARD_KLASIK: return Nv156PsPure.klasikAspect();   // r5-ps: real portrait face 440x660 (was 1.5 -> clipped)
            default: return 4.4f;                          // Aurora
        }
    }

    static final class Slot { final RectF r; final float rot; Slot(RectF r, float rot) { this.r = r; this.rot = rot; } }

    // =================================================================== layouts (task 4)
    static final int STACK = 0, CASCADE = 1, FAN = 2, GRID = 3, SCATTER = 4, ROW = 5;
    /** [ratio][layout] = {type, a, b, c} ratio order = Nv122LvR.St.RN: 9:16, 1:1, 16:9, 4:5, 3:4, 4:3, 2:3, 3:2 */
    static final float[][][] LAY = {
            {{STACK, .18f, 3}, {CASCADE, .12f, .78f, -4}, {GRID, 2, .35f, 3}, {FAN, 36, 3.2f}, {SCATTER, 0, 1}},          // 9:16
            {{GRID, 2, 0, 0}, {CASCADE, .22f, .64f, 0}, {FAN, 50, 2.6f}, {SCATTER, 1, 1}, {STACK, .10f, 2}},              // 1:1
            {{ROW, .25f, 4}, {GRID, 3, 0, 2}, {CASCADE, .55f, .28f, -3}, {FAN, 60, 2.2f}, {SCATTER, 2, 1}},               // 16:9
            {{STACK, .14f, 2}, {GRID, 2, .25f, 0}, {CASCADE, .16f, .72f, 3}, {FAN, 44, 2.8f}, {SCATTER, 0, .8f}},         // 4:5
            {{CASCADE, .10f, .74f, -2}, {STACK, .22f, 4}, {GRID, 2, .5f, 4}, {FAN, 40, 3.0f}, {SCATTER, 1, 1.2f}},        // 3:4
            {{GRID, 3, .3f, 0}, {ROW, .15f, 3}, {CASCADE, .4f, .36f, 0}, {FAN, 54, 2.4f}, {SCATTER, 2, .8f}},             // 4:3
            {{STACK, .16f, 0}, {CASCADE, .14f, .76f, 4}, {GRID, 2, 0, 3}, {FAN, 38, 3.0f}, {SCATTER, 0, 1.1f}},           // 2:3
            {{ROW, .3f, 2}, {CASCADE, .5f, .3f, 3}, {GRID, 3, .25f, 2}, {FAN, 56, 2.3f}, {SCATTER, 2, 1}},                // 3:2
    };
    /** hand-placed scatter sets: x, y (0..1 in the set's box), rotation; box size in card widths/heights. */
    static final float[][][] SC = {
            {{.30f, .10f, -6}, {.70f, .30f, 5}, {.32f, .50f, 4}, {.68f, .70f, -5}, {.42f, .90f, 2}},
            {{.28f, .22f, -7}, {.72f, .20f, 6}, {.50f, .52f, -2}, {.26f, .82f, 5}, {.74f, .80f, -4}},
            {{.14f, .32f, -5}, {.38f, .68f, 4}, {.60f, .30f, -3}, {.84f, .64f, 6}, {.50f, .92f, 0}},
    };
    static final float[][] SCBOX = {{2.3f, 5.6f}, {2.4f, 3.6f}, {4.6f, 2.6f}};

    /** Card rectangles (unrotated) + rotation. */
    static List<Slot> slots(Nv131PosterR R, Canvas c, int W, int H, Nv131PosterR.Ps p, int n) {
        float U = Math.min(W, H), a = aspect(p.card);
        List<Slot> out = new ArrayList<Slot>();
        if (p.lay < 0) {
            float cwMax = Math.min(W * 0.86f, U * 0.86f) * p.cs, top = p.cy * H, availH = Math.max(U * 0.2f, H * 0.97f - top);
            if (a >= 2.5f) {   // strips: the vc31 column (Aurora / 3D keep their old height)
                float ch = p.card == Nv131PosterR.CARD_GLASS ? U * 0.14f * p.cs : p.card == Nv131PosterR.CARD_3D ? U * 0.15f * p.cs : cwMax / a;
                float gap = (p.card == Nv131PosterR.CARD_3D ? U * 0.045f : U * 0.022f) * p.cs;
                if (n * ch + (n - 1) * gap > availH && p.card != Nv131PosterR.CARD_GLASS && p.card != Nv131PosterR.CARD_3D) { float k = availH / (n * ch + (n - 1) * gap); ch *= k; gap *= k; }
                float cw = p.card == Nv131PosterR.CARD_GLASS || p.card == Nv131PosterR.CARD_3D ? cwMax : ch * a;
                float left = p.cx * W - cw / 2;
                for (int i = 0; i < n; i++) out.add(new Slot(new RectF(left, top + i * (ch + gap), left + cw, top + i * (ch + gap) + ch), 0));
            } else {           // tall cards: small grid
                int cols = n == 1 ? 1 : n <= 4 ? 2 : 3, rows = (n + cols - 1) / cols;
                float gap = U * 0.03f * p.cs, cw = Math.min((cwMax - gap * (cols - 1)) / cols, U * 0.5f * p.cs), ch = cw / a;
                if (p.card == Nv131PosterR.CARD_KLASIK) { cw *= Nv156PsPure.klasikAspect(); ch = cw / a; }   // r5-ps: same visible size as r4
                if (rows * ch + (rows - 1) * gap > availH) { float k = availH / (rows * ch + (rows - 1) * gap); cw *= k; ch *= k; gap *= k; }
                for (int i = 0; i < n; i++) {
                    int rr = i / cols, cc = i % cols, inRow = Math.min(cols, n - rr * cols);
                    float rowW = inRow * cw + (inRow - 1) * gap, x0 = p.cx * W - rowW / 2;
                    float l = x0 + cc * (cw + gap), t = top + rr * (ch + gap);
                    out.add(new Slot(new RectF(l, t, l + cw, t + ch), p.card == Nv131PosterR.CARD_POLA ? (i % 2 == 0 ? -3f : 3f) : 0));
                }
            }
            return out;
        }
        // ---- shuffled layout: arrangement in card units (h = 1, w = a), then fitted into the free zone
        float[] L = LAY[Math.max(0, Math.min(LAY.length - 1, p.ratio))][Math.max(0, Math.min(4, p.lay))];
        int type = (int) L[0];
        float[][] u = new float[n][3];   // centre x, centre y, rotation
        for (int i = 0; i < n; i++) {
            float x = 0, y = 0, r = 0, s = i % 2 == 0 ? -1 : 1;
            switch (type) {
                case STACK: x = s * L[1] * a; y = i * 1.18f; r = s * L[2]; break;
                case CASCADE: x = i * L[1] * a; y = i * L[2] * 1.25f + (a < 1.6f ? i * 0.35f : 0); r = L[3] + (a < 1f ? s * 2 : 0); break;
                case FAN: {
                    float sp = n == 1 ? 0 : (float) Math.toRadians(L[1]), th = n == 1 ? 0 : -sp / 2 + sp * i / (n - 1), R0 = L[2] * Math.max(1f, a * 0.55f);
                    x = (float) Math.sin(th) * R0; y = -(float) Math.cos(th) * R0; r = (float) Math.toDegrees(th); break;
                }
                case GRID: {
                    int cols = Math.max(1, Math.min((int) L[1], a >= 2.5f ? 2 : (int) L[1])), rr = i / cols, cc = i % cols;
                    x = cc * a * 1.08f + (rr % 2 == 1 ? L[2] * a : 0); y = rr * 1.16f; r = L[3] * (((i * 7) % 3) - 1); break;
                }
                case SCATTER: {
                    int set = (int) L[1]; float[] q = SC[set][i % 5];
                    x = q[0] * SCBOX[set][0] * a; y = q[1] * SCBOX[set][1]; r = q[2] * L[2]; break;
                }
                case ROW: x = i * a * 1.08f; y = (float) Math.sin(i * 1.3) * L[1]; r = s * L[2]; break;
            }
            u[i][0] = x; u[i][1] = y; u[i][2] = r;
        }
        // bounding box incl. rotation
        float bl = 1e9f, bt = 1e9f, br = -1e9f, bb = -1e9f;
        for (int i = 0; i < n; i++) {
            double rad = Math.toRadians(u[i][2]);
            float hw = (float) (Math.abs(Math.cos(rad)) * a / 2 + Math.abs(Math.sin(rad)) * 0.5f), hh = (float) (Math.abs(Math.sin(rad)) * a / 2 + Math.abs(Math.cos(rad)) * 0.5f);
            bl = Math.min(bl, u[i][0] - hw); br = Math.max(br, u[i][0] + hw); bt = Math.min(bt, u[i][1] - hh); bb = Math.max(bb, u[i][1] + hh);
        }
        RectF z = zone(R, c, W, H, p);
        float k = Math.min(z.width() / Math.max(1e-3f, br - bl), z.height() / Math.max(1e-3f, bb - bt));
        k = Math.min(k, Math.min(W * 0.86f, U * 0.86f) / a);       // never wider than the old column card
        k *= Math.min(1f, p.cs);
        float ox = z.centerX() - (bl + br) / 2 * k + p.lx * W, oy = z.centerY() - (bt + bb) / 2 * k + p.ly * H;
        for (int i = 0; i < n; i++) {
            float cx = ox + u[i][0] * k, cy = oy + u[i][1] * k, hw = a * k / 2, hh = k / 2;
            out.add(new Slot(new RectF(cx - hw, cy - hh, cx + hw, cy + hh), u[i][2]));
        }
        return out;
    }

    // ---- free zone: poster minus safe margins minus quote / texts / QR / brand (largest empty rectangle)
    static Bitmap dummyB; static Canvas dummyC;
    static RectF zone(Nv131PosterR R, Canvas c, int W, int H, Nv131PosterR.Ps p) {
        float U = Math.min(W, H), m = U * 0.05f;
        List<RectF> ob = new ArrayList<RectF>();
        try {
            if (dummyC == null) { dummyB = Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8); dummyC = new Canvas(dummyB); }
            RectF q0 = new RectF(R.quoteBox), qr0 = new RectF(R.qrBox); List<RectF> t0 = new ArrayList<RectF>(R.textBoxes);
            if (p.quote) { R.quote(dummyC, W, H, p); if (!R.quoteBox.isEmpty()) ob.add(new RectF(R.quoteBox)); }
            R.texts(dummyC, W, H, p); for (RectF t : R.textBoxes) if (!t.isEmpty()) ob.add(new RectF(t));
            R.qr(dummyC, W, H, p); if (!R.qrBox.isEmpty()) ob.add(new RectF(R.qrBox));
            R.quoteBox.set(q0); R.qrBox.set(qr0); R.textBoxes.clear(); R.textBoxes.addAll(t0);
        } catch (Throwable e) { Log.w(TAG, "zone", e); }
        if (p.brand) {
            float bm = U * 0.055f; boolean left = !(p.qr != Nv131PosterR.QR_NONE && p.qrPos == 1);
            float bw = U * 0.26f;
            ob.add(left ? new RectF(bm, H - bm - U * 0.05f, bm + bw, H - bm + U * 0.012f) : new RectF(W - bm - bw, H - bm - U * 0.05f, W - bm, H - bm + U * 0.012f));
        }
        float pad = U * 0.02f;
        for (RectF o : ob) o.inset(-pad, -pad);
        RectF safe = new RectF(m, m, W - m, H - m);
        List<Float> xs = new ArrayList<Float>(), ys = new ArrayList<Float>();
        xs.add(safe.left); xs.add(safe.right); ys.add(safe.top); ys.add(safe.bottom);
        for (RectF o : ob) { xs.add(o.left); xs.add(o.right); ys.add(o.top); ys.add(o.bottom); }
        RectF best = null; float ba = 0;
        for (float l : xs) for (float r : xs) {
            if (r - l < U * 0.2f || l < safe.left - 1 || r > safe.right + 1) continue;
            for (float t : ys) for (float b : ys) {
                if (b - t < U * 0.15f || t < safe.top - 1 || b > safe.bottom + 1) continue;
                float ar = (r - l) * (b - t);
                if (ar <= ba) continue;
                boolean hit = false;
                for (RectF o : ob) if (o.left < r && o.right > l && o.top < b && o.bottom > t) { hit = true; break; }
                if (!hit) { ba = ar; best = new RectF(l, t, r, b); }
            }
        }
        return best != null ? best : safe;
    }

    // =================================================================== drawing
    static void draw(Nv131PosterR R, Canvas c, int W, int H, Nv131PosterR.Ps p, long T) {
        R.cardsBox.setEmpty();
        if (p.card == Nv131PosterR.CARD_NONE || p.songs.isEmpty()) return;
        float U = Math.min(W, H);
        int n = p.songs.size();
        if (p.card == Nv131PosterR.CARD_3D) R.backdrop(W, H, p, T);
        List<Slot> sl = slots(R, c, W, H, p, n);
        R.cardQuads.clear();   // r5-ps
        for (int i = 0; i < n && i < sl.size(); i++) {
            Nv131PosterR.PSong song = p.songs.get(i);
            Slot s = Nv156Ps.adjust(p, song, sl.get(i), W, H); RectF r = s.r;   // r5-ps: Atur sendiri-sendiri
            Nv156Ps.colours(R, p, song);                                       // r5-ps: card / border colour
            int sv = c.save();
            c.rotate(s.rot, r.centerX(), r.centerY());
            RectF box = new RectF(r);
            try {
                switch (p.card) {
                    case Nv131PosterR.CARD_3D: box = R.card3d(c, W, H, r, song, p, U, T, i, n); break;
                    case Nv131PosterR.CARD_VINYL: vinyl(R, c, r, song, p, U, T, i); break;
                    case Nv131PosterR.CARD_SMALL: kaset(R, c, r, song, p, U, T, i); break;
                    case Nv131PosterR.CARD_TIKET: tiket(R, c, r, song, p, U, T, i); break;
                    case Nv131PosterR.CARD_POLA: pola(R, c, r, song, p, U, T, i); break;
                    case Nv131PosterR.CARD_KLASIK: Nv132Old.draw(R, c, W, H, r, song, p); break;
                    default: aurora(R, c, r, song, p, U, T, i);
                }
            } catch (Throwable e) { Log.w(TAG, "card " + p.card, e); }
            c.restoreToCount(sv);
            R.cBody = 0; R.cRim = 0;   // r5-ps
            R.cardQuads.add(new float[]{box.centerX(), box.centerY(), box.width(), box.height(), s.rot});   // r5-ps
            RectF rb = rotBounds(box, s.rot);
            if (i == 0) R.cardsBox.set(rb); else R.cardsBox.union(rb);
        }
    }

    static RectF rotBounds(RectF r, float deg) {
        if (deg == 0) return new RectF(r);
        Matrix m = new Matrix(); m.setRotate(deg, r.centerX(), r.centerY());
        RectF o = new RectF(r); m.mapRect(o); return o;
    }

    static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final TextPaint TP = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    static void cover(Nv131PosterR R, Canvas c, Nv131PosterR.PSong s, RectF cr, float rad, Nv131PosterR.Ps p) {
        Path cl = new Path(); cl.addRoundRect(cr, rad, rad, Path.Direction.CW);
        int sv = c.save(); c.clipPath(cl);
        if (s.cover != null) Nv131PosterR.cropInto(c, s.cover, cr, R.bp);
        else { P.setShader(new LinearGradient(cr.left, cr.top, cr.right, cr.bottom, p.acc | 0xFF000000, Nv120.mix(p.acc, 0xFF000000, 0.5f), Shader.TileMode.CLAMP)); c.drawRect(cr, P); P.setShader(null); }
        c.restoreToCount(sv);
    }

    static String ell(String s, TextPaint tp, float w) { return s == null ? "" : android.text.TextUtils.ellipsize(s, tp, Math.max(10, w), android.text.TextUtils.TruncateAt.END).toString(); }

    static void texts(Canvas c, Nv131PosterR.PSong s, float x, float y1, float y2, float w, float h1, float h2, int col, int col2, Typeface tf) {
        TP.setTypeface(tf == null ? Typeface.create("sans-serif", Typeface.BOLD) : tf);
        TP.setTextSize(h1); TP.setColor(col);
        c.drawText(ell(s.s.title, TP, w), x, y1, TP);
        TP.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        TP.setTextSize(h2); TP.setColor(col2);
        c.drawText(ell(s.s.artist == null ? "" : s.s.artist, TP, w), x, y2, TP);
    }

    /** r5-ps: own border colour (pinggiran) — drawn only when the user picked one (default look unchanged). */
    static void rim(Nv131PosterR R, Canvas c, RectF r, float rad, float h) {
        if (R.cRim == 0) return;
        P.setStyle(Paint.Style.STROKE); P.setStrokeWidth(Math.max(2f, h * 0.03f)); P.setColor(R.cRim | 0xFF000000);
        RectF q = new RectF(r); float in = P.getStrokeWidth() / 2; q.inset(in, in);
        c.drawRoundRect(q, Math.max(0, rad - in), Math.max(0, rad - in), P);
        P.setStyle(Paint.Style.FILL);
    }

    /** 1. Aurora: deep glass strip with a moving aurora gradient, glowing accent edge, cover and live EQ bars. */
    static void aurora(Nv131PosterR R, Canvas c, RectF r, Nv131PosterR.PSong s, Nv131PosterR.Ps p, float U, long T, int i) {
        int acc = R.cBody != 0 ? R.cBody | 0xFF000000 : p.acc | 0xFF000000;   // r5-ps
        float h = r.height(), rad = h * 0.36f;
        P.setColor(Nv120.alpha(acc, 120)); P.setMaskFilter(new BlurMaskFilter(Math.max(1f, h * 0.22f), BlurMaskFilter.Blur.OUTER));
        c.drawRoundRect(r, rad, rad, P); P.setMaskFilter(null);
        float ph = p.live ? (T % 8000) / 8000f : 0.3f;
        float sx = r.left - r.width() * 0.5f + r.width() * 2f * ph;
        P.setShader(new LinearGradient(sx - r.width(), r.top, sx + r.width(), r.bottom,
                new int[]{0xCC0B0820, Nv120.alpha(Nv120.mix(acc, 0xFF35F0C8, 0.45f), 210), Nv120.alpha(Nv120.mix(acc, 0xFFFF5FA2, 0.35f), 200), 0xCC0B0820},
                null, Shader.TileMode.MIRROR));
        c.drawRoundRect(r, rad, rad, P); P.setShader(null);
        P.setColor(0x33000000); c.drawRoundRect(r, rad, rad, P);
        P.setShader(new LinearGradient(r.left, r.top, r.left, r.top + h * 0.55f, 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(r.left, r.top, r.right, r.top + h * 0.6f), rad, rad, P); P.setShader(null);
        P.setStyle(Paint.Style.STROKE); P.setStrokeWidth(Math.max(1.5f, h * 0.03f));
        if (R.cRim != 0) { P.setColor(R.cRim | 0xFF000000); P.setStrokeWidth(Math.max(2f, h * 0.045f)); }   // r5-ps
        else P.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, new int[]{0xFFFFFFFF, Nv120.mix(acc, 0xFFFFFFFF, 0.3f), 0x88FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, P); P.setShader(null); P.setStyle(Paint.Style.FILL);
        float pad = h * 0.16f, cs = h - pad * 2;
        RectF cr = new RectF(r.left + pad * 1.3f, r.top + pad, r.left + pad * 1.3f + cs, r.top + pad + cs);
        cover(R, c, s, cr, cs * 0.5f, p);
        P.setStyle(Paint.Style.STROKE); P.setStrokeWidth(Math.max(1f, h * 0.02f)); P.setColor(0xAAFFFFFF);
        c.drawCircle(cr.centerX(), cr.centerY(), cs / 2, P); P.setStyle(Paint.Style.FILL);
        float tx = cr.right + pad * 1.2f, eq = h * 0.9f, tw = r.right - tx - eq - pad;
        texts(c, s, tx, r.top + h * 0.47f, r.top + h * 0.74f, tw, h * 0.26f, h * 0.18f, 0xFFFFFFFF, 0xCCFFFFFF, null);
        // EQ bars (move in Poster hidup)
        float bx = r.right - pad - eq * 0.8f, bw = eq * 0.12f, base = r.top + h * 0.72f;
        for (int k = 0; k < 5; k++) {
            float v = p.live ? 0.35f + 0.65f * (float) Math.abs(Math.sin(T / (210.0 + k * 37) + k * 1.7 + i)) : new float[]{.5f, .85f, .6f, 1f, .4f}[k];
            float bh = h * 0.46f * v;
            P.setColor(k % 2 == 0 ? 0xFFFFFFFF : Nv120.mix(acc, 0xFFFFFFFF, 0.5f));
            c.drawRoundRect(new RectF(bx + k * bw * 1.6f, base - bh, bx + k * bw * 1.6f + bw, base), bw / 2, bw / 2, P);
        }
    }

    /** 3. Vinyl: album sleeve with the record sliding out (spins in Poster hidup). */
    static void vinyl(Nv131PosterR R, Canvas c, RectF r, Nv131PosterR.PSong s, Nv131PosterR.Ps p, float U, long T, int i) {
        int acc = p.acc | 0xFF000000;
        float h = r.height(), rad = h * 0.12f;
        P.setColor(0x66000000); P.setMaskFilter(new BlurMaskFilter(Math.max(1f, h * 0.08f), BlurMaskFilter.Blur.NORMAL));
        c.drawRoundRect(new RectF(r.left + h * 0.03f, r.top + h * 0.06f, r.right + h * 0.03f, r.bottom + h * 0.06f), rad, rad, P); P.setMaskFilter(null);
        int vb = R.cBody != 0 ? R.cBody | 0xFF000000 : 0;   // r5-ps
        P.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, vb != 0 ? vb : Nv120.mix(0xFF16121F, acc, 0.20f), vb != 0 ? Nv156PsPure.dark(vb, 0.45f) : 0xFF0B0A10, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, P); P.setShader(null);
        rim(R, c, r, rad, h);
        float pad = h * 0.1f, sz = h - pad * 2;
        RectF sleeve = new RectF(r.left + pad, r.top + pad, r.left + pad + sz, r.top + pad + sz);
        // record
        float rcx = sleeve.centerX() + sz * 0.42f, rcy = sleeve.centerY(), rr = sz * 0.47f;
        P.setColor(0xFF070707); c.drawCircle(rcx, rcy, rr, P);
        P.setStyle(Paint.Style.STROKE);
        for (int k = 0; k < 9; k++) { P.setStrokeWidth(Math.max(0.6f, h * 0.006f)); P.setColor(k % 2 == 0 ? 0x22FFFFFF : 0x14FFFFFF); c.drawCircle(rcx, rcy, rr * (0.42f + k * 0.065f), P); }
        P.setStyle(Paint.Style.FILL);
        float ang = p.live ? (T % 1800) / 1800f * 360f : 25f;
        int sv = c.save(); c.rotate(ang, rcx, rcy);
        RectF lab = new RectF(rcx - rr * 0.36f, rcy - rr * 0.36f, rcx + rr * 0.36f, rcy + rr * 0.36f);
        cover(R, c, s, lab, rr * 0.36f, p);
        P.setShader(new LinearGradient(rcx - rr, rcy - rr, rcx + rr, rcy + rr, new int[]{0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF, 0x26FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawCircle(rcx, rcy, rr, P); P.setShader(null);
        c.restoreToCount(sv);
        P.setColor(0xFF000000); c.drawCircle(rcx, rcy, rr * 0.04f, P);
        // sleeve on top
        P.setColor(0x99000000); P.setMaskFilter(new BlurMaskFilter(Math.max(1f, h * 0.05f), BlurMaskFilter.Blur.NORMAL));
        c.drawRect(new RectF(sleeve.left, sleeve.top, sleeve.right + h * 0.03f, sleeve.bottom + h * 0.02f), P); P.setMaskFilter(null);
        cover(R, c, s, sleeve, h * 0.03f, p);
        P.setShader(new LinearGradient(sleeve.left, sleeve.top, sleeve.right, sleeve.bottom, 0x30FFFFFF, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(sleeve, P); P.setShader(null);
        float tx = rcx + rr + pad * 1.1f, tw = r.right - tx - pad;
        Typeface serif = Typeface.create("serif", Typeface.BOLD);
        texts(c, s, tx, r.top + h * 0.45f, r.top + h * 0.68f, tw, h * 0.2f, h * 0.14f, vb != 0 ? Nv156PsPure.ink(vb) : 0xFFFFFFFF, vb != 0 ? Nv156PsPure.ink2(vb) : 0xBBFFFFFF, serif);
        TP.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD)); TP.setTextSize(h * 0.09f); TP.setColor(Nv120.mix(acc, 0xFFFFFFFF, 0.35f));
        TP.setLetterSpacing(0.25f); c.drawText("SIDE A \u00B7 33\u2153", tx, r.top + h * 0.86f, TP); TP.setLetterSpacing(0f);
    }

    /** 4. Kaset: cassette tape with the song on the label and two reels (turn in Poster hidup). */
    static void kaset(Nv131PosterR R, Canvas c, RectF r, Nv131PosterR.PSong s, Nv131PosterR.Ps p, float U, long T, int i) {
        int acc = p.acc | 0xFF000000;
        float w = r.width(), h = r.height(), rad = h * 0.07f;
        P.setColor(0x66000000); P.setMaskFilter(new BlurMaskFilter(Math.max(1f, h * 0.05f), BlurMaskFilter.Blur.NORMAL));
        c.drawRoundRect(new RectF(r.left, r.top + h * 0.03f, r.right, r.bottom + h * 0.04f), rad, rad, P); P.setMaskFilter(null);
        int kb = R.cBody != 0 ? R.cBody | 0xFF000000 : 0;   // r5-ps
        P.setShader(new LinearGradient(r.left, r.top, r.left, r.bottom, kb != 0 ? kb : 0xFF2A2833, kb != 0 ? Nv156PsPure.dark(kb, 0.4f) : 0xFF141319, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, P); P.setShader(null);
        rim(R, c, r, rad, h);
        // screws
        P.setColor(0xFF55525E);
        float sr = h * 0.025f;
        for (float[] q : new float[][]{{.04f, .06f}, {.96f, .06f}, {.04f, .94f}, {.96f, .94f}, {.5f, .94f}}) c.drawCircle(r.left + w * q[0], r.top + h * q[1], sr, P);
        // label
        RectF lb = new RectF(r.left + w * 0.07f, r.top + h * 0.09f, r.right - w * 0.07f, r.top + h * 0.66f);
        P.setColor(0xFFF4EEDF); c.drawRoundRect(lb, h * 0.03f, h * 0.03f, P);
        P.setColor(acc); c.drawRect(new RectF(lb.left, lb.top + lb.height() * 0.30f, lb.right, lb.top + lb.height() * 0.40f), P);
        P.setColor(Nv120.mix(acc, 0xFFFF7A59, 0.5f)); c.drawRect(new RectF(lb.left, lb.top + lb.height() * 0.40f, lb.right, lb.top + lb.height() * 0.46f), P);
        float cs = lb.height() * 0.24f;
        RectF cr = new RectF(lb.left + lb.height() * 0.06f, lb.top + lb.height() * 0.03f, lb.left + lb.height() * 0.06f + cs, lb.top + lb.height() * 0.03f + cs);
        cover(R, c, s, cr, cs * 0.12f, p);
        TP.setTypeface(Typeface.create("casual", Typeface.BOLD)); TP.setTextSize(cs * 0.55f); TP.setColor(0xFF1E1B25);
        float tx = cr.right + cs * 0.3f;
        c.drawText(ell(s.s.title, TP, lb.right - tx - cs * 0.3f), tx, cr.top + cs * 0.62f, TP);
        TP.setTypeface(Typeface.create("casual", Typeface.NORMAL)); TP.setTextSize(cs * 0.36f); TP.setColor(0xFF4A4552);
        c.drawText(ell(s.s.artist == null ? "" : s.s.artist, TP, lb.right - tx - cs * 0.3f), tx, cr.bottom + cs * 0.12f, TP);
        // window with reels
        RectF win = new RectF(lb.left + lb.width() * 0.2f, lb.top + lb.height() * 0.54f, lb.right - lb.width() * 0.2f, lb.bottom - lb.height() * 0.08f);
        P.setColor(0xFF1B1A20); c.drawRoundRect(win, win.height() / 2, win.height() / 2, P);
        float rr = win.height() * 0.42f, ang = p.live ? (T % 2400) / 2400f * 360f : 0f;
        for (int k = 0; k < 2; k++) {
            float rx = k == 0 ? win.left + win.height() * 0.6f : win.right - win.height() * 0.6f, ry = win.centerY();
            P.setColor(0xFF6B4A2E); c.drawCircle(rx, ry, rr * (k == 0 ? 1f : 0.7f), P);
            P.setColor(0xFFE9E4D8); c.drawCircle(rx, ry, rr * 0.45f, P);
            int sv = c.save(); c.rotate(ang, rx, ry);
            P.setColor(0xFF1B1A20);
            for (int t = 0; t < 6; t++) { c.rotate(60, rx, ry); c.drawRect(rx - rr * 0.06f, ry - rr * 0.42f, rx + rr * 0.06f, ry - rr * 0.22f, P); }
            c.restoreToCount(sv);
        }
        P.setColor(0xFF3A3842);
        Path tz = new Path();
        tz.moveTo(r.left + w * 0.22f, r.bottom); tz.lineTo(r.left + w * 0.27f, r.top + h * 0.76f); tz.lineTo(r.right - w * 0.27f, r.top + h * 0.76f); tz.lineTo(r.right - w * 0.22f, r.bottom); tz.close();
        c.drawPath(tz, P);
        TP.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD)); TP.setTextSize(h * 0.07f); TP.setColor(kb != 0 ? Nv156PsPure.ink2(Nv156PsPure.dark(kb, 0.2f)) : 0xCCFFFFFF);
        String b = "NovarioN \u00B7 C60";
        c.drawText(b, r.centerX() - TP.measureText(b) / 2, r.top + h * 0.88f, TP);
    }

    /** 5. Tiket: concert ticket with a perforated stub, barcode and play time. */
    static void tiket(Nv131PosterR R, Canvas c, RectF r, Nv131PosterR.PSong s, Nv131PosterR.Ps p, float U, long T, int i) {
        int acc = p.acc | 0xFF000000;
        float w = r.width(), h = r.height(), rad = h * 0.08f, cut = r.left + w * 0.74f, nr = h * 0.11f;
        Path sh = new Path(); sh.addRoundRect(r, rad, rad, Path.Direction.CW);
        Path holes = new Path(); holes.addCircle(cut, r.top, nr, Path.Direction.CW); holes.addCircle(cut, r.bottom, nr, Path.Direction.CW);
        sh.op(holes, Path.Op.DIFFERENCE);
        P.setColor(0x66000000); P.setMaskFilter(new BlurMaskFilter(Math.max(1f, h * 0.06f), BlurMaskFilter.Blur.NORMAL));
        int sv = c.save(); c.translate(0, h * 0.05f); c.drawPath(sh, P); c.restoreToCount(sv); P.setMaskFilter(null);
        sv = c.save(); c.clipPath(sh);
        int tb = R.cBody != 0 ? R.cBody | 0xFF000000 : 0;   // r5-ps
        P.setShader(new LinearGradient(r.left, r.top, cut, r.bottom, tb != 0 ? tb : Nv120.mix(acc, 0xFFFFFFFF, 0.15f), tb != 0 ? Nv156PsPure.dark(tb, 0.45f) : Nv120.mix(acc, 0xFF120A24, 0.55f), Shader.TileMode.CLAMP));
        c.drawRect(new RectF(r.left, r.top, cut, r.bottom), P);
        P.setShader(null); P.setColor(0xFFF6F1E6); c.drawRect(new RectF(cut, r.top, r.right, r.bottom), P);
        // halftone dots
        P.setColor(0x1FFFFFFF);
        for (int y = 0; y < 6; y++) for (int x = 0; x < 6; x++) c.drawCircle(r.left + w * 0.45f + x * h * 0.09f, r.top + h * 0.12f + y * h * 0.15f, h * 0.012f * (1 + x * 0.4f), P);
        c.restoreToCount(sv);
        P.setStyle(Paint.Style.STROKE); P.setStrokeWidth(Math.max(1f, h * 0.012f)); P.setColor(0x88FFFFFF);
        P.setPathEffect(new android.graphics.DashPathEffect(new float[]{h * 0.04f, h * 0.035f}, 0));
        c.drawLine(cut, r.top + nr * 1.2f, cut, r.bottom - nr * 1.2f, P); P.setPathEffect(null); P.setStyle(Paint.Style.FILL);
        if (R.cRim != 0) { P.setStyle(Paint.Style.STROKE); P.setStrokeWidth(Math.max(2f, h * 0.03f)); P.setColor(R.cRim | 0xFF000000); c.drawPath(sh, P); P.setStyle(Paint.Style.FILL); }   // r5-ps
        float pad = h * 0.14f, cs = h - pad * 2;
        RectF cr = new RectF(r.left + pad, r.top + pad, r.left + pad + cs, r.top + pad + cs);
        cover(R, c, s, cr, cs * 0.08f, p);
        float tx = cr.right + pad, tw = cut - tx - pad * 0.6f;
        boolean tdk = tb != 0 && Nv156PsPure.light(Nv156PsPure.dark(tb, 0.2f));   // r5-ps: dark text on a light ticket
        TP.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD)); TP.setTextSize(h * 0.09f); TP.setColor(tdk ? 0xCC1E1B25 : 0xCCFFFFFF);
        TP.setLetterSpacing(0.3f); c.drawText("NOVARION LIVE", tx, r.top + h * 0.26f, TP); TP.setLetterSpacing(0f);
        texts(c, s, tx, r.top + h * 0.53f, r.top + h * 0.74f, tw, h * 0.2f, h * 0.13f, tdk ? 0xFF1E1B25 : 0xFFFFFFFF, tdk ? 0xDD1E1B25 : 0xDDFFFFFF, Typeface.create("sans-serif-condensed", Typeface.BOLD));
        TP.setTypeface(Typeface.create("monospace", Typeface.NORMAL)); TP.setTextSize(h * 0.09f); TP.setColor(tdk ? 0xAA1E1B25 : 0xAAFFFFFF);
        c.drawText("ROW " + (char) ('A' + i) + "  \u00B7  SEAT " + (12 + i * 7), tx, r.top + h * 0.9f, TP);
        // stub: play time + barcode
        float sx = cut + (r.right - cut) / 2;
        int d = Math.max(0, s.s.dur);
        String tm = d > 0 ? (d / 60) + ":" + (d % 60 < 10 ? "0" : "") + (d % 60) : "\u266A";
        TP.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD)); TP.setTextSize(h * 0.2f); TP.setColor(0xFF1E1830);
        c.drawText(tm, sx - TP.measureText(tm) / 2, r.top + h * 0.36f, TP);
        P.setColor(0xFF1E1830);
        long seed = s.s.id == null ? 7 : s.s.id.hashCode();
        float bx = cut + (r.right - cut) * 0.16f, bwMax = (r.right - cut) * 0.68f, x = 0;
        int k = 0;
        while (x < bwMax) { float bw = h * (0.008f + 0.02f * Nv131PosterR.rnd(seed, k++)); if (k % 2 == 1) c.drawRect(bx + x, r.top + h * 0.48f, bx + x + bw, r.top + h * 0.84f, P); x += bw; }
    }

    /** 6. Polaroid: instant photo of the cover with a handwritten caption and a strip of tape. */
    static void pola(Nv131PosterR R, Canvas c, RectF r, Nv131PosterR.PSong s, Nv131PosterR.Ps p, float U, long T, int i) {
        int acc = p.acc | 0xFF000000;
        float w = r.width(), h = r.height();
        P.setColor(0x73000000); P.setMaskFilter(new BlurMaskFilter(Math.max(1f, w * 0.05f), BlurMaskFilter.Blur.NORMAL));
        c.drawRect(new RectF(r.left + w * 0.02f, r.top + w * 0.04f, r.right + w * 0.02f, r.bottom + w * 0.05f), P); P.setMaskFilter(null);
        int pb = R.cBody != 0 ? R.cBody | 0xFF000000 : 0xFFFBFAF6;   // r5-ps
        P.setColor(pb); c.drawRect(r, P);
        rim(R, c, r, 0, w);
        float m = w * 0.07f;
        RectF ph = new RectF(r.left + m, r.top + m, r.right - m, r.top + m + (w - 2 * m));
        cover(R, c, s, ph, 0, p);
        P.setShader(new RadialGradient(ph.centerX(), ph.centerY(), ph.width() * 0.75f, 0x00000000, 0x55000000, Shader.TileMode.CLAMP));
        c.drawRect(ph, P); P.setShader(null);
        P.setShader(new LinearGradient(ph.left, ph.top, ph.right, ph.bottom, 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)); c.drawRect(ph, P); P.setShader(null);
        float cap = r.bottom - ph.bottom;
        TP.setTypeface(Typeface.create("casual", Typeface.BOLD)); TP.setTextSize(cap * 0.30f); TP.setColor(R.cBody != 0 ? Nv156PsPure.ink(pb) : 0xFF23202A);
        String t = ell(s.s.title, TP, w - 2 * m);
        c.drawText(t, r.centerX() - TP.measureText(t) / 2, ph.bottom + cap * 0.46f, TP);
        TP.setTypeface(Typeface.create("casual", Typeface.NORMAL)); TP.setTextSize(cap * 0.2f); TP.setColor(R.cBody != 0 && !Nv156PsPure.light(pb) ? 0xCCFFFFFF : Nv120.mix(0xFF55505E, acc, 0.35f));
        String ar = ell(s.s.artist == null ? "" : s.s.artist, TP, w - 2 * m);
        c.drawText(ar, r.centerX() - TP.measureText(ar) / 2, ph.bottom + cap * 0.78f, TP);
        // tape
        int sv = c.save(); c.rotate(i % 2 == 0 ? -4 : 5, r.centerX(), r.top);
        P.setColor(Nv120.alpha(Nv120.mix(0xFFFFF4C8, acc, 0.25f), 170));
        c.drawRect(new RectF(r.centerX() - w * 0.17f, r.top - w * 0.05f, r.centerX() + w * 0.17f, r.top + w * 0.06f), P);
        c.restoreToCount(sv);
    }
}
