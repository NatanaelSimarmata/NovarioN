package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.SystemClock;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.style.StyleSpan;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

/**
 * NovarioN 1.08 vc45 worker "fx", task 5: White Holes greeting card drawn like Nova's mockup
 * (tasks/next-1.08-di-mockup-4-whitehole.jpg, bottom half): ornate cosmic frame with crown + orb (the White Hole animation),
 * gold serif title "White Holes Special", subtitle, warning box, italic quote, body, gold closing box.
 * Text = assets nv134/wh_card.txt VERBATIM (Nv134.cardText, split by Nv145FxPure.parse; every character kept, never translated).
 * Owners (Google account, White Holes owned) get "Bagikan": the same drawing rendered to a PNG with the owner's name + ID
 * (∞ stays ∞) and shared through the Android share sheet (existing FileProvider "<pkg>.FileProvider", cache-path).
 * Only Canvas/Paint/Shader, no new assets; animation (stars twinkle, orb frames, ribbons) ~30 fps only while visible.
 */
public final class Nv145FxCard {
    private Nv145FxCard() {}

    static final String TAG = "Nv145FxCard";

    static {
        Nv105T.p("fx145_share", "Share", "Bagikan", "Partager", "Megosztás", "共有", "分享");
        Nv105T.p("fx145_share_t", "Share White Holes", "Bagikan White Holes", "Partager White Holes", "White Holes megosztása", "White Holes を共有", "分享 White Holes");
        Nv105T.p("fx145_share_fail", "Couldn't make the image", "Gagal membuat gambar", "Impossible de créer l’image", "Nem sikerült a kép", "画像を作成できませんでした", "整唔到圖片");
        Nv105T.p("fx145_owner", "Owner", "Pemilik", "Propriétaire", "Tulajdonos", "所有者", "擁有者");
    }

    static void strings() {}

    // =================================================================== dialog
    /** Full-screen card. Returns false if the text has an unexpected shape (caller then shows the old simple card). */
    public static boolean show(final Activity a, final Runnable onDismiss) {
        try {
            final Nv145FxPure.Card card = Nv145FxPure.parse(Nv134.cardText());
            if (card == null || a == null || a.isFinishing()) return false;
            final Dialog d = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            FrameLayout root = new FrameLayout(a);
            root.addView(new Space(a), new FrameLayout.LayoutParams(-1, -1));
            ScrollView sv = new ScrollView(a);
            sv.setFillViewport(true);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(a, 10), dp(a, 22), dp(a, 10), dp(a, 26));
            sv.addView(col);
            root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
            col.addView(new CardView(a, card), new LinearLayout.LayoutParams(-1, -2));

            LinearLayout btns = new LinearLayout(a);
            btns.setGravity(Gravity.CENTER);
            boolean share = canShare();
            if (share) {
                TextView sh = button(a, "\u2197  " + t("fx145_share"), true);
                sh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { share(a, card); } });
                btns.addView(sh, new LinearLayout.LayoutParams(-2, -2));
            }
            TextView ok = button(a, t("g134_close"), false);
            ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
            LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-2, -2);
            if (share) ol.leftMargin = dp(a, 14);
            btns.addView(ok, ol);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 18);
            col.addView(btns, bl);

            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface x) { if (onDismiss != null) try { onDismiss.run(); } catch (Throwable ignored) {} }
            });
            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            d.show();
            return true;
        } catch (Throwable t) { Log.w(TAG, "show", t); return false; }
    }

    static boolean canShare() {
        try { return Nv145FxPure.canShare(Nv134.whOwned(), Nv137Guest.isGuest(), Nv122Id.id()); } catch (Throwable t) { return false; }
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView button(Context c, String s, boolean gold) {
        TextView b = new TextView(c);
        b.setText(s);
        b.setTextSize(16f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 26), dp(c, 12), dp(c, 26), dp(c, 12));
        GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.LEFT_RIGHT,
                gold ? new int[]{0xFFFFE9A8, 0xFFF2C14E, 0xFFC98B26} : new int[]{0x33FFFFFF, 0x22FFFFFF});
        g.setCornerRadius(dp(c, 26));
        if (!gold) g.setStroke(dp(c, 1), 0x88F2C14E);
        b.setBackground(g);
        b.setTextColor(gold ? 0xFF1B1030 : 0xFFF6E7C1);
        return b;
    }

    /** Page behind the card (dialog background): deep violet space. */
    static final class Space extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Space(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) { drawPage(c, getWidth(), getHeight(), p); }
    }

    static void drawPage(Canvas c, float w, float h, Paint p) {
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF0A0718, 0xFF140B2C, 0xFF07050F}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(new RadialGradient(w * 0.5f, h * 0.18f, Math.max(w, h) * 0.6f, 0x553D2A8C, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }

    // =================================================================== the card view
    static final class CardView extends View {
        final Renderer r;
        CardView(Context c, Nv145FxPure.Card card) { super(c); r = new Renderer(c, card); }
        @Override protected void onMeasure(int ws, int hs) {
            int w = MeasureSpec.getSize(ws);
            if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
            setMeasuredDimension(w, Math.round(r.measure(w, null)));
        }
        @Override protected void onDraw(Canvas c) {
            float ph = (SystemClock.uptimeMillis() % 120000L) / 1000f;
            try { r.draw(c, getWidth(), ph, null); } catch (Throwable t) { Log.w(TAG, "draw", t); }
            if (isShown()) postInvalidateDelayed(Nv157Mode.frameDelay(33));   // ~30 fps, stops when hidden; r19-perf: Efisien half
        }
    }

    // =================================================================== renderer (screen + share image)
    static final class Renderer {
        final Context ctx;
        final Nv145FxPure.Card card;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final Typeface title, serif, serifI, serifB, cond, condB;
        // layout (for width lw)
        float lw = -1; String lfoot;
        StaticLayout lTitle, lSub, lW0, lW1, lQuote, lBody, lClose, lFoot;
        float yTitle, ySub, yWarn, hWarn, yQuote, yBody, yClose, hClose, yFoot, hTotal, frameTop, frameBot;
        float[] stars;
        float wIndent, wBlock;   // warning box: line 2 starts under line 1's text (after the ⚠️), block centred   // x, y, r, phase (normalised)

        Renderer(Context c, Nv145FxPure.Card card) {
            ctx = c; this.card = card;
            Typeface tt = null;
            try { tt = Typeface.createFromAsset(c.getAssets(), "nv122/nv122_Cinzel.ttf"); } catch (Throwable ignored) {}
            title = tt != null ? Typeface.create(tt, Typeface.BOLD) : Typeface.create(Typeface.SERIF, Typeface.BOLD);
            serif = Typeface.create(Typeface.SERIF, Typeface.NORMAL);
            serifI = Typeface.create(Typeface.SERIF, Typeface.ITALIC);
            serifB = Typeface.create(Typeface.SERIF, Typeface.BOLD);
            cond = Typeface.create("sans-serif-condensed", Typeface.NORMAL);
            condB = Typeface.create("sans-serif-condensed", Typeface.BOLD);
            Random rnd = new Random(137);
            stars = new float[4 * 170];
            for (int i = 0; i < 170; i++) {
                stars[i * 4] = rnd.nextFloat(); stars[i * 4 + 1] = rnd.nextFloat();
                stars[i * 4 + 2] = 0.6f + rnd.nextFloat() * (rnd.nextFloat() < 0.12f ? 2.6f : 1.2f);
                stars[i * 4 + 3] = rnd.nextFloat();
            }
        }

        StaticLayout lay(CharSequence s, float size, Typeface tf, int color, float width, Layout.Alignment al, float spacing) {
            TextPaint q = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            q.setTextSize(size); q.setTypeface(tf); q.setColor(color);
            return StaticLayout.Builder.obtain(s, 0, s.length(), q, Math.max(1, (int) width)).setAlignment(al)
                    .setLineSpacing(0, spacing).setIncludePad(false).build();
        }

        /** Computes the layout for width w; returns the total height. foot = share footer (owner) or null. */
        float measure(float w, String foot) {
            if (w == lw && (foot == null ? lfoot == null : foot.equals(lfoot))) return hTotal;
            lw = w; lfoot = foot;
            float u = w / 1000f;
            float inner = w - 2 * 120 * u;                         // text column
            frameTop = 200 * u;                                    // room above the frame for crown + orb
            yTitle = 342 * u;
            lTitle = lay(Nv145FxPure.TITLE, 74 * u, title, 0xFFF5C451, w - 80 * u, Layout.Alignment.ALIGN_CENTER, 1f);
            ySub = yTitle + lTitle.getHeight() + 14 * u;
            lSub = lay(card.subtitle.trim(), 37 * u, serif, 0xFFF2ECFF, w - 340 * u, Layout.Alignment.ALIGN_CENTER, 1.05f);
            yWarn = ySub + lSub.getHeight() + 34 * u;
            float wpad = 34 * u, wW = w - 2 * 92 * u - 2 * wpad;
            lW0 = lay(card.warning[0], 26.5f * u, condB, 0xFFFFE6A3, wW, Layout.Alignment.ALIGN_NORMAL, 1.05f);
            int sp = card.warning[0].indexOf(' ');
            wIndent = sp > 0 && sp <= 3 ? lW0.getPaint().measureText(card.warning[0], 0, sp + 1) : 0;
            lW1 = lay(card.warning[1], 25 * u, cond, 0xFFF6D88E, wW - wIndent, Layout.Alignment.ALIGN_NORMAL, 1.05f);
            wBlock = Math.max(maxLine(lW0), wIndent + maxLine(lW1));
            hWarn = lW0.getHeight() + 8 * u + lW1.getHeight() + 2 * 26 * u;
            yQuote = yWarn + hWarn + 36 * u;
            lQuote = lay(card.quote, 35 * u, serifI, 0xFFE8DCFF, inner, Layout.Alignment.ALIGN_CENTER, 1.12f);
            yBody = yQuote + lQuote.getHeight() + 26 * u;
            SpannableString body = new SpannableString(card.body);
            int k = card.body.indexOf("White Hole,");
            if (k >= 0) body.setSpan(new StyleSpan(Typeface.ITALIC), k, k + "White Hole".length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            lBody = lay(body, 29 * u, serif, 0xFFEDEAFB, inner + 20 * u, Layout.Alignment.ALIGN_CENTER, 1.18f);
            yClose = yBody + lBody.getHeight() + 40 * u;
            lClose = lay(card.closing, 31 * u, serifI, 0xFFFFD77A, w - 2 * 170 * u, Layout.Alignment.ALIGN_CENTER, 1.12f);
            hClose = lClose.getHeight() + 2 * 30 * u;
            frameBot = yClose + hClose + 110 * u;
            hTotal = frameBot + 24 * u;
            if (foot != null) {
                lFoot = lay(foot, 34 * u, serifB, 0xFFF6E7C1, w - 120 * u, Layout.Alignment.ALIGN_CENTER, 1.1f);
                yFoot = hTotal + 18 * u;
                hTotal = yFoot + lFoot.getHeight() + 70 * u;
            } else lFoot = null;
            return hTotal;
        }

        static float maxLine(StaticLayout l) { float m = 0; for (int i = 0; i < l.getLineCount(); i++) m = Math.max(m, l.getLineWidth(i)); return m; }

        void text(Canvas c, StaticLayout l, float x, float y) { c.save(); c.translate(x, y); l.draw(c); c.restore(); }

        void draw(Canvas c, float w, float ph, String foot) {
            measure(w, foot);
            float u = w / 1000f;
            RectF fr = new RectF(30 * u, frameTop, w - 30 * u, frameBot);
            float rad = 70 * u;
            Path clip = new Path();
            clip.addRoundRect(fr, rad, rad, Path.Direction.CW);

            // ---------- inside: space, nebula, galaxy ribbons, stars
            int sv = c.save();
            c.clipPath(clip);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, fr.top, 0, fr.bottom, new int[]{0xFF0C0824, 0xFF160C38, 0xFF0B0720, 0xFF06040E}, null, Shader.TileMode.CLAMP));
            c.drawRect(fr, p);
            nebula(c, w * 0.18f, fr.top + (fr.height()) * 0.28f, 420 * u, 0x667A3CFF);
            nebula(c, w * 0.86f, fr.top + fr.height() * 0.22f, 380 * u, 0x55406BFF);
            nebula(c, w * 0.80f, fr.top + fr.height() * 0.70f, 420 * u, 0x55A04BFF);
            nebula(c, w * 0.12f, fr.top + fr.height() * 0.82f, 360 * u, 0x443A7BFF);
            nebula(c, w * 0.5f, fr.top + 90 * u, 360 * u, 0x66C9A6FF);
            ribbons(c, w, fr, u, ph);
            starsDraw(c, fr, u, ph);
            crystals(c, fr, u, false);
            crystals(c, fr, u, true);
            p.setShader(null);
            c.restoreToCount(sv);

            // ---------- frame (glow + double gold line) and corner ornaments
            p.setStyle(Paint.Style.STROKE);
            for (int i = 4; i >= 1; i--) {
                p.setStrokeWidth(i * 9 * u);
                p.setShader(null);
                p.setColor(Color.argb(28, 190, 150, 255));
                c.drawRoundRect(fr, rad, rad, p);
            }
            p.setStrokeWidth(6 * u);
            p.setShader(gold(fr.left, fr.top, fr.right, fr.bottom));
            c.drawRoundRect(fr, rad, rad, p);
            RectF in = new RectF(fr.left + 16 * u, fr.top + 16 * u, fr.right - 16 * u, fr.bottom - 16 * u);
            p.setStrokeWidth(2.2f * u);
            p.setShader(null); p.setColor(0xB3E9C774);
            c.drawRoundRect(in, rad - 14 * u, rad - 14 * u, p);
            corners(c, fr, u, ph);
            p.setShader(null);

            // ---------- crown + orb on the top edge
            crown(c, w, u, ph);

            // ---------- title (gold, glow)
            lTitle.getPaint().setShader(new LinearGradient(0, yTitle, 0, yTitle + lTitle.getHeight(),
                    new int[]{0xFFFFF6D2, 0xFFF7CF63, 0xFFD3922E}, null, Shader.TileMode.CLAMP));
            lTitle.getPaint().setShadowLayer(18 * u, 0, 0, 0xCCFFB347);
            text(c, lTitle, 40 * u, yTitle);
            lTitle.getPaint().setShadowLayer(0, 0, 0, 0);

            // ---------- subtitle with the line-and-arrow ornaments
            float sl = lSub.getLineWidth(0), scx = w / 2f, sy = ySub + lSub.getHeight() / 2f;
            text(c, lSub, 170 * u, ySub);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f * u); p.setShader(null); p.setColor(0xFFEFD8A0);
            float gap = Math.min(sl, w - 340 * u) / 2f + 22 * u;
            if (lSub.getLineCount() == 1) {
                c.drawLine(scx - gap - 110 * u, sy, scx - gap, sy, p);
                c.drawLine(scx + gap, sy, scx + gap + 110 * u, sy, p);
                p.setStyle(Paint.Style.FILL);
                diamond(c, scx - gap, sy, 8 * u); diamond(c, scx + gap, sy, 8 * u);
                c.drawCircle(scx - gap - 116 * u, sy, 3.5f * u, p); c.drawCircle(scx + gap + 116 * u, sy, 3.5f * u, p);
            }

            // ---------- warning box
            RectF wb = new RectF(92 * u, yWarn, w - 92 * u, yWarn + hWarn);
            box(c, wb, 46 * u, 0xCC140A26, u, false);
            float wx = Math.max(wb.left + 34 * u, wb.centerX() - wBlock / 2f);
            text(c, lW0, wx, yWarn + 26 * u);
            text(c, lW1, wx + wIndent, yWarn + 26 * u + lW0.getHeight() + 8 * u);

            // ---------- quote + body
            lQuote.getPaint().setShadowLayer(10 * u, 0, 0, 0x887B5CFF);
            text(c, lQuote, 120 * u, yQuote);
            text(c, lBody, 110 * u, yBody);

            // ---------- closing gold box with sparkles
            RectF cb = new RectF(120 * u, yClose, w - 120 * u, yClose + hClose);
            box(c, cb, hClose / 2f, 0xE61E1408, u, true);
            lClose.getPaint().setShader(new LinearGradient(0, yClose, 0, yClose + hClose, new int[]{0xFFFFEDB0, 0xFFF4C14F, 0xFFE0A33A}, null, Shader.TileMode.CLAMP));
            lClose.getPaint().setShadowLayer(10 * u, 0, 0, 0x99FFB347);
            text(c, lClose, 170 * u, yClose + 30 * u);
            float tw = 0.5f + 0.5f * (float) Math.sin(ph * 2.2f);
            sparkle(c, cb.left + 40 * u, cb.centerY(), (20 + 6 * tw) * u, 0xFFFFE7A6);
            sparkle(c, cb.right - 40 * u, cb.centerY(), (20 + 6 * (1 - tw)) * u, 0xFFFFE7A6);
            sparkle(c, w / 2f, fr.bottom - 4 * u, 26 * u, 0xFFFFF2CF);

            // ---------- share footer: owner's name + ID
            if (lFoot != null) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * u); p.setShader(null); p.setColor(0x99EFD8A0);
                c.drawLine(w * 0.3f, yFoot - 4 * u, w * 0.7f, yFoot - 4 * u, p);
                text(c, lFoot, 60 * u, yFoot + 14 * u);
            }
            p.setShader(null); p.setStyle(Paint.Style.FILL);
        }

        Shader gold(float x0, float y0, float x1, float y1) {
            return new LinearGradient(x0, y0, x1, y1, new int[]{0xFFFFF1C2, 0xFFE2A93E, 0xFFFFE6A0, 0xFFB97A22, 0xFFFFEFB8}, null, Shader.TileMode.MIRROR);
        }

        void nebula(Canvas c, float x, float y, float r, int col) {
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(x, y, r, col, col & 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r, p);
            p.setShader(null);
        }

        /** Galaxy ribbons: thin rotated ellipses around the orb, slowly turning (period-exact loop). */
        void ribbons(Canvas c, float w, RectF fr, float u, float ph) {
            p.setStyle(Paint.Style.STROKE);
            float cx = w / 2f, cy = fr.top + 10 * u;
            for (int i = 0; i < 9; i++) {
                float a = (ph * 6f + i * 40f) % 360f;
                float rx = (300 + i * 55) * u, ry = (60 + i * 16) * u;
                p.setStrokeWidth((1.4f + (i % 3)) * u);
                p.setColor(Color.argb(46 - i * 3, 200, 180, 255));
                c.save(); c.rotate(-8 + (i % 2 == 0 ? a * 0.02f : -a * 0.02f), cx, cy);
                c.drawOval(new RectF(cx - rx, cy - ry, cx + rx, cy + ry), p);
                c.restore();
            }
            // side swirls (left / right) like the mockup's purple galaxy arms
            for (int s = 0; s < 2; s++) {
                float x = s == 0 ? fr.left + 60 * u : fr.right - 60 * u, y = fr.top + fr.height() * (s == 0 ? 0.55f : 0.45f);
                for (int i = 0; i < 6; i++) {
                    float r = (90 + i * 46) * u;
                    p.setStrokeWidth((1.2f + i * 0.4f) * u);
                    p.setColor(Color.argb(60 - i * 8, 170, 140, 255));
                    float st = (s == 0 ? 280 : 100) + (ph * 8f) % 360f + i * 14;
                    c.drawArc(new RectF(x - r, y - r, x + r, y + r), st, 120, false, p);
                }
            }
            p.setStyle(Paint.Style.FILL);
        }

        void starsDraw(Canvas c, RectF fr, float u, float ph) {
            p.setStyle(Paint.Style.FILL); p.setShader(null);
            for (int i = 0; i < stars.length / 4; i++) {
                float x = fr.left + stars[i * 4] * fr.width(), y = fr.top + stars[i * 4 + 1] * fr.height();
                float tw = 0.55f + 0.45f * (float) Math.sin((ph * 1.6f + stars[i * 4 + 3] * 6.283f) * (1 + (i % 3) * 0.5f));
                float r = stars[i * 4 + 2] * u * 1.6f;
                p.setColor(Color.argb((int) (90 + 160 * tw), 255, 248 - (i % 4) * 10, 255));
                c.drawCircle(x, y, r, p);
                if (stars[i * 4 + 2] > 1.9f) sparkle(c, x, y, r * 4.5f * tw, 0xFFFFFFFF);
            }
        }

        /** Ice crystal shards in the bottom corners. */
        void crystals(Canvas c, RectF fr, float u, boolean right) {
            float bx = right ? fr.right - 40 * u : fr.left + 40 * u, by = fr.bottom;
            float[][] sh = {{0, 0, 70, 260}, {60, 0, 52, 190}, {-30, 0, 40, 150}, {110, 0, 36, 120}, {150, 0, 30, 80}};
            for (float[] s : sh) {
                float x = bx + (right ? -s[0] : s[0]) * u, hw = s[2] * u / 2f, h = s[3] * u;
                Path pa = new Path();
                pa.moveTo(x - hw, by); pa.lineTo(x - hw * 0.8f, by - h * 0.75f); pa.lineTo(x, by - h); pa.lineTo(x + hw * 0.8f, by - h * 0.75f); pa.lineTo(x + hw, by); pa.close();
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(x, by - h, x, by, 0xCCDCD2FF, 0x553A2E7A, Shader.TileMode.CLAMP));
                c.drawPath(pa, p);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f * u); p.setColor(0xCCFFFFFF);
                c.drawLine(x, by - h, x, by - h * 0.2f, p);
                p.setColor(0x88E9E2FF);
                c.drawPath(pa, p);
            }
            p.setStyle(Paint.Style.FILL);
        }

        void corners(Canvas c, RectF fr, float u, float ph) {
            for (int k = 0; k < 4; k++) {
                float x = k % 2 == 0 ? fr.left : fr.right, y = k < 2 ? fr.top : fr.bottom;
                float sx = k % 2 == 0 ? 1 : -1, sy = k < 2 ? 1 : -1;
                c.save(); c.translate(x, y); c.scale(sx, sy);
                Path pa = new Path();
                pa.moveTo(10 * u, 150 * u);
                pa.cubicTo(-14 * u, 80 * u, 20 * u, 20 * u, 90 * u, 8 * u);
                pa.moveTo(30 * u, 110 * u);
                pa.cubicTo(30 * u, 60 * u, 60 * u, 36 * u, 110 * u, 34 * u);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4 * u);
                p.setShader(gold(0, 0, 120 * u, 120 * u));
                c.drawPath(pa, p);
                p.setShader(null);
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFE6A0);
                diamond(c, 42 * u, 42 * u, 11 * u);
                p.setColor(0xFFD9C8FF);
                c.drawCircle(42 * u, 42 * u, 4 * u, p);
                c.restore();
                float tw = 0.5f + 0.5f * (float) Math.sin(ph * 2f + k);
                sparkle(c, x + sx * 6 * u, y + sy * 6 * u, (16 + 10 * tw) * u, 0xFFFFF1C8);
            }
        }

        void crown(Canvas c, float w, float u, float ph) {
            float cx = w / 2f, oy = 210 * u, or = 74 * u;
            // light rays behind the orb
            p.setStyle(Paint.Style.STROKE); p.setShader(null);
            for (int i = 0; i < 24; i++) {
                double a = Math.toRadians(i * 15 + ph * 4);
                float l = (i % 2 == 0 ? 118 : 78) * u;   // stays inside the view (no hard cut at the top)
                p.setStrokeWidth(2 * u); p.setColor(Color.argb(i % 2 == 0 ? 70 : 40, 255, 230, 170));
                c.drawLine(cx + (float) Math.cos(a) * or, oy + (float) Math.sin(a) * or, cx + (float) Math.cos(a) * (or + l), oy + (float) Math.sin(a) * (or + l), p);
            }
            // flourish wings along the top edge
            for (int s = -1; s <= 1; s += 2) {
                Path pa = new Path();
                pa.moveTo(cx + s * or * 0.9f, oy + 30 * u);
                pa.cubicTo(cx + s * 170 * u, oy + 90 * u, cx + s * 260 * u, oy - 40 * u, cx + s * 380 * u, frameTop - 6 * u);
                pa.moveTo(cx + s * or * 0.8f, oy + 52 * u);
                pa.cubicTo(cx + s * 150 * u, oy + 130 * u, cx + s * 300 * u, oy + 20 * u, cx + s * 330 * u, frameTop + 40 * u);
                p.setStrokeWidth(4.5f * u); p.setShader(gold(cx - 400 * u, 0, cx + 400 * u, 0));
                c.drawPath(pa, p);
                p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFE6A0);
                c.drawCircle(cx + s * 330 * u, frameTop + 40 * u, 5 * u, p);
                diamond(c, cx + s * 380 * u, frameTop - 6 * u, 10 * u);
                p.setStyle(Paint.Style.STROKE);
            }
            // orb glow + White Hole animation + gold ring
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(cx, oy, or * 2.3f, 0xAAC9B5FF, 0x00000000, Shader.TileMode.CLAMP));
            c.drawCircle(cx, oy, or * 2.3f, p);
            p.setShader(new RadialGradient(cx, oy, or, new int[]{0xFFFFFFFF, 0xFFB9A2FF, 0xFF3B1E8C, 0xFF120A2A}, new float[]{0f, 0.25f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, oy, or, p);
            p.setShader(null);
            try { Nv134.drawWhCircle(c, cx, oy, or * 0.94f); } catch (Throwable ignored) {}
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6 * u); p.setShader(gold(cx - or, oy - or, cx + or, oy + or));
            c.drawCircle(cx, oy, or + 4 * u, p);
            p.setStrokeWidth(2 * u); p.setShader(null); p.setColor(0xCCFFF1C8);
            c.drawCircle(cx, oy, or + 14 * u, p);
            // crown above the orb
            float by = oy - or - 2 * u, ch = 70 * u, cw = 120 * u;
            Path cr = new Path();
            cr.moveTo(cx - cw, by);
            cr.lineTo(cx - cw * 1.05f, by - ch * 0.75f);
            cr.lineTo(cx - cw * 0.55f, by - ch * 0.35f);
            cr.lineTo(cx - cw * 0.3f, by - ch * 1.0f);
            cr.lineTo(cx, by - ch * 0.45f);
            cr.lineTo(cx + cw * 0.3f, by - ch * 1.0f);
            cr.lineTo(cx + cw * 0.55f, by - ch * 0.35f);
            cr.lineTo(cx + cw * 1.05f, by - ch * 0.75f);
            cr.lineTo(cx + cw, by);
            cr.quadTo(cx, by + 22 * u, cx - cw, by);
            cr.close();
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(cx, by - ch, cx, by + 20 * u, new int[]{0xFFFFF4C8, 0xFFF2C14E, 0xFFB57620}, null, Shader.TileMode.CLAMP));
            c.drawPath(cr, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * u); p.setColor(0xFF7A4A10);
            c.drawPath(cr, p);
            p.setStyle(Paint.Style.FILL);
            float[] tipsX = {-1.05f, -0.3f, 0.3f, 1.05f}, tipsY = {0.75f, 1.0f, 1.0f, 0.75f};
            for (int i = 0; i < 4; i++) {
                p.setColor(0xFFFFF6DA); c.drawCircle(cx + tipsX[i] * cw, by - tipsY[i] * ch - 6 * u, 8 * u, p);
            }
            p.setColor(0xFF8E6CFF); c.drawCircle(cx, by - ch * 0.08f, 11 * u, p);
            p.setColor(0xFFE9E0FF); c.drawCircle(cx - 3 * u, by - ch * 0.08f - 3 * u, 4 * u, p);
            p.setColor(0xFF6FA8FF); c.drawCircle(cx - cw * 0.55f, by - ch * 0.05f, 7 * u, p); c.drawCircle(cx + cw * 0.55f, by - ch * 0.05f, 7 * u, p);
            float tw = 0.5f + 0.5f * (float) Math.sin(ph * 2.6f);
            sparkle(c, cx, by - ch * 1.15f, (22 + 12 * tw) * u, 0xFFFFFFFF);
        }

        /** Rounded box with gold border + soft outer glow. gold = closing box (warmer, thicker). */
        void box(Canvas c, RectF r, float rad, int fill, float u, boolean warm) {
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            for (int i = 3; i >= 1; i--) {
                p.setStrokeWidth(i * 8 * u);
                p.setColor(warm ? Color.argb(34, 255, 190, 80) : Color.argb(24, 255, 210, 120));
                c.drawRoundRect(r, rad, rad, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, r.top, 0, r.bottom, fill, warm ? 0xF0301E08 : 0xD9100720, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, rad, rad, p);
            p.setShader(gold(r.left, r.top, r.right, r.bottom));
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth((warm ? 4.5f : 3.2f) * u);
            c.drawRoundRect(r, rad, rad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
        }

        void diamond(Canvas c, float x, float y, float r) {
            Path d = new Path();
            d.moveTo(x, y - r); d.lineTo(x + r * 0.6f, y); d.lineTo(x, y + r); d.lineTo(x - r * 0.6f, y); d.close();
            c.drawPath(d, p);
        }

        /** 4-point star sparkle. */
        void sparkle(Canvas c, float x, float y, float r, int col) {
            if (r <= 0) return;
            Paint.Style os = p.getStyle(); Shader osh = p.getShader(); int oc = p.getColor();
            p.setShader(new RadialGradient(x, y, r, col & 0x88FFFFFF, col & 0x00FFFFFF, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x, y, r, p);
            p.setShader(null); p.setColor(col);
            Path s = new Path();
            float k = r * 0.16f;
            s.moveTo(x, y - r); s.quadTo(x + k, y - k, x + r, y); s.quadTo(x + k, y + k, x, y + r); s.quadTo(x - k, y + k, x - r, y); s.quadTo(x - k, y - k, x, y - r); s.close();
            c.drawPath(s, p);
            p.setStyle(os); p.setShader(osh); p.setColor(oc);
        }
    }

    // =================================================================== share (owners only)
    static volatile boolean exporting;

    static void share(final Activity a, final Nv145FxPure.Card card) {
        if (!canShare() || exporting) return;   // gate again at tap time (account may have changed)
        exporting = true;
        final Bitmap b;
        try {
            String id = Nv122Id.id();
            String foot = t("fx145_owner") + ": " + Nv145FxPure.ownerLine(Nv112.name(), id);
            int W = 1080;
            Renderer r = new Renderer(a, card);
            int H = Math.round(r.measure(W, foot));
            b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            drawPage(c, W, H, new Paint(Paint.ANTI_ALIAS_FLAG));
            r.draw(c, W, 2.5f, foot);
        } catch (Throwable e) { exporting = false; Log.w(TAG, "render", e); NvUtil.toast(t("fx145_share_fail")); return; }
        new Thread(new Runnable() { public void run() {
            Uri out = null;
            try {
                File dir = new File(a.getCacheDir(), "nv145");
                dir.mkdirs();
                File f = new File(dir, "NovarioN-White-Holes.png");
                FileOutputStream o = new FileOutputStream(f);
                try { b.compress(Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); }
                b.recycle();
                out = androidx.core.content.FileProvider.getUriForFile(a, f, a.getPackageName() + ".FileProvider");
            } catch (Throwable e) { Log.w(TAG, "export", e); out = null; }
            final Uri fu = out;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                exporting = false;
                if (fu == null) { NvUtil.toast(t("fx145_share_fail")); return; }
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("image/png");
                    i.putExtra(Intent.EXTRA_STREAM, fu);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    a.startActivity(Intent.createChooser(i, t("fx145_share_t")));
                } catch (Throwable e) { Log.w(TAG, "share", e); NvUtil.toast(t("fx145_share_fail")); }
            }});
        }}, "nv145-share").start();
    }
}
