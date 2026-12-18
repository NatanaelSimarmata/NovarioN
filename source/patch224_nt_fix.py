#!/usr/bin/env python3
"""224 (Nova 18:36): 1 Piringan foto ditebalkan opak label besar wajar;
2 Jumlah kaca Tinggi gelembung kaca jelas di banyak tempat;
3 Unduhan Pintar menu tidak muncul layar menggelap.
Run once on build-1.15k."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK224', name)

# 1) Piringan: label besar lagi, FOTO yang ditebalkan opak, rim wajar
edit('Nv145PlPure.java', [
 ("out[3] = 0.52f * r;   // 222 ring hitam jauh lebih tebal (label kecil, tidak tembus)",
  "out[3] = 0.74f * r;   // 224 label foto besar seperti semula, foto ditebalkan opak"),
])
edit('Nv145PlView.java', [
 ("float r = size / 2f, lr = r * 0.52f;   // 222 ring tebal landscape juga",
  "float r = size / 2f, lr = r * 0.74f;   // 224 label foto besar landscape juga"),
 # rim wajar, tidak ketebalan
 ("""            p.setStrokeWidth(dp(16));
            p.setColor(0xFF030304);
            c.drawCircle(cx, cy, r - dp(8), p);
            p.setStrokeWidth(dp(9));
            p.setColor(0xFF141419);
            c.drawCircle(cx, cy, r - dp(12.5f), p);""",
  """            p.setStrokeWidth(dp(6));   // 224 rim wajar, jangan ketebalan
            p.setColor(0xFF030304);
            c.drawCircle(cx, cy, r - dp(3), p);
            p.setStrokeWidth(dp(3.5f));
            p.setColor(0xFF141419);
            c.drawCircle(cx, cy, r - dp(7), p);"""),
 ("""            p.setColor(0xFF000000);
            p.setStrokeWidth(dp(7));
            c.drawCircle(cx, cy, lr + dp(3.5f), p);
            p.setColor(0x66FFFFFF);
            p.setStrokeWidth(dp(2));
            c.drawCircle(cx, cy, lr + dp(7.5f), p);""",
  """            // 224 tepi FOTO tebal tegas: cincin hitam pekat + garis terang
            p.setColor(0xFF000000);
            p.setStrokeWidth(dp(9));
            c.drawCircle(cx, cy, lr + dp(4.5f), p);
            p.setColor(0x99FFFFFF);
            p.setStrokeWidth(dp(2.4f));
            c.drawCircle(cx, cy, lr + dp(9.5f), p);"""),
 # foto opak penuh: alas hitam pekat di bawah foto + alpha dipaksa 255
 ("""            m.postTranslate(cx, cy);
            sh.setLocalMatrix(m);
            p.setShader(sh);
            c.drawCircle(cx, cy, lr, p);
            p.setShader(null);""",
  """            m.postTranslate(cx, cy);
            sh.setLocalMatrix(m);
            // 224 foto ditebalkan sampai opak: alas hitam pekat penuh di
            // bawah foto, alpha foto dipaksa 255, tidak tembus ke latar
            p.setShader(null); p.setAlpha(255); p.setColor(0xFF000000);
            c.drawCircle(cx, cy, lr + dp(2), p);
            p.setShader(sh); p.setAlpha(255);
            c.drawCircle(cx, cy, lr, p);
            p.setShader(null);"""),
 # 2) glass() pemutar: gelembung kaca jelas di Tinggi
 ("""            if (amt == 0) {
                p.setStrokeWidth(dp(2.4f)); p.setColor(0x59FFFFFF);
                tmpR.set(r.left + rad * 0.4f, r.top + dp(2), r.right - rad * 0.4f, r.top + dp(2));
                c.drawLine(tmpR.left, tmpR.top, tmpR.right, tmpR.top, p);
            }""",
  """            if (amt == 0) {
                // 224 gelembung kaca: tepi terang tebal, sorotan atas
                // cembung, kilau diagonal, pantulan bawah halus
                c.save();
                Path clip = new Path(); clip.addRoundRect(r, rad, rad, Path.Direction.CW);
                c.clipPath(clip);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x3DFFFFFF);
                tmpR.set(r.left + dp(3), r.top + dp(2), r.right - dp(3), r.top + r.height() * 0.46f);
                c.drawRoundRect(tmpR, rad, rad, p);
                p.setColor(0x26FFFFFF);
                Path shine = new Path();
                shine.moveTo(r.left + r.width() * 0.08f, r.bottom);
                shine.lineTo(r.left + r.width() * 0.42f, r.top);
                shine.lineTo(r.left + r.width() * 0.62f, r.top);
                shine.lineTo(r.left + r.width() * 0.28f, r.bottom);
                shine.close(); c.drawPath(shine, p);
                p.setColor(0x1AFFFFFF);
                tmpR.set(r.left + dp(6), r.bottom - r.height() * 0.22f, r.right - dp(6), r.bottom - dp(2));
                c.drawRoundRect(tmpR, rad, rad, p);
                c.restore();
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(2.6f)); p.setColor(0xB3FFFFFF);
                c.drawRoundRect(r, rad, rad, p);
                p.setStrokeWidth(dp(1.2f)); p.setColor(0x66FFFFFF);
                tmpR.set(r.left + dp(2), r.top + dp(2), r.right - dp(2), r.bottom - dp(2));
                c.drawRoundRect(tmpR, rad, rad, p);
            }"""),
])

# 2) Nv120.box: gelembung kaca di Tinggi untuk kartu/tombol/baris/chip app-wide
edit('Nv120.java', [
 ("""    static GradientDrawable box(int fill, float rPx, int stroke, int strokePx) {
        GradientDrawable g = new GradientDrawable();
        // r21: Sudut kartu (Tajam/Lembut/Bulat) scales own card/sheet radii; default Lembut = unchanged
        try { rPx = Nv174UiPure.scaledRadius(rPx, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}
        g.setColor(fill); g.setCornerRadius(rPx);
        if (stroke != 0) g.setStroke(Math.max(1, strokePx), stroke);
        return g;
    }""",
  """    static GradientDrawable box(int fill, float rPx, int stroke, int strokePx) {
        GradientDrawable g = new GradientDrawable();
        // r21: Sudut kartu (Tajam/Lembut/Bulat) scales own card/sheet radii; default Lembut = unchanged
        try { rPx = Nv174UiPure.scaledRadius(rPx, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}
        // 224 Jumlah kaca Tinggi = gelembung kaca jelas di banyak tempat:
        // permukaan cembung gradien terang-atas ke bening ke gelap-bawah,
        // tepi terang tebal. Normal persis, Rendah polos, tidak diubah.
        boolean bubble = false;
        try { bubble = Nv174Ui.glassAmtMode() == 0; } catch (Throwable ignored) {}
        if (bubble) {
            int rgb = fill & 0x00FFFFFF;
            int a = (fill >>> 24);
            if (a == 0) a = 0x66;
            g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
            g.setColors(new int[]{
                    0x66FFFFFF,
                    (Math.min(a, 0x59) << 24) | rgb,
                    (Math.min(a, 0x40) << 24) | rgb,
                    0x26000000 | rgb});
            g.setCornerRadius(rPx);
            g.setStroke(Math.max(3, strokePx + 2), 0x99FFFFFF);
            return g;
        }
        g.setColor(fill); g.setCornerRadius(rPx);
        if (stroke != 0) g.setStroke(Math.max(1, strokePx), stroke);
        return g;
    }"""),
])

# 2) Neon: gelembung kaca (kartu Unduhan Pintar, sheet, dialog neon)
edit('Nv105Draw.java', [
 ("""            fill.setShader(new LinearGradient(0, b.top, 0, b.bottom, top, bottom, Shader.TileMode.CLAMP));
            cv.drawRoundRect(b, r, r, fill);
            cv.drawRoundRect(b, r, r, stroke);""",
  """            fill.setShader(new LinearGradient(0, b.top, 0, b.bottom, top, bottom, Shader.TileMode.CLAMP));
            cv.drawRoundRect(b, r, r, fill);
            // 224 gelembung kaca Tinggi: sorotan atas cembung + kilau
            // diagonal + tepi terang tebal, seperti contoh Nova
            boolean bubble = false;
            try { bubble = Nv174Ui.glassAmtMode() == 0; } catch (Throwable ignored) {}
            if (bubble) {
                cv.save();
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(b, r, r, android.graphics.Path.Direction.CW);
                cv.clipPath(clip);
                Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
                hi.setColor(0x38FFFFFF);
                cv.drawRoundRect(new RectF(b.left + 3, b.top + 2, b.right - 3,
                        b.top + b.height() * 0.46f), r, r, hi);
                hi.setColor(0x24FFFFFF);
                android.graphics.Path shine = new android.graphics.Path();
                shine.moveTo(b.left + b.width() * 0.08f, b.bottom);
                shine.lineTo(b.left + b.width() * 0.42f, b.top);
                shine.lineTo(b.left + b.width() * 0.62f, b.top);
                shine.lineTo(b.left + b.width() * 0.28f, b.bottom);
                shine.close(); cv.drawPath(shine, hi);
                hi.setColor(0x18FFFFFF);
                cv.drawRoundRect(new RectF(b.left + 6, b.bottom - b.height() * 0.22f,
                        b.right - 6, b.bottom - 2), r, r, hi);
                cv.restore();
                Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
                edge.setStyle(Paint.Style.STROKE);
                edge.setStrokeWidth(Math.max(sw, 3.2f));
                edge.setColor(0xA6FFFFFF);
                cv.drawRoundRect(b, r, r, edge);
            }
            cv.drawRoundRect(b, r, r, stroke);"""),
])

# 3) Unduhan Pintar: panel software layer raksasa -> blank di HP Nova;
#    lepas software layer panel/kartu/ubin, scrim wajar, konten pasti tampil
edit('Nv105Dl.java', [
 ("        panel.setLayerType(View.LAYER_TYPE_SOFTWARE, null);",
  "        // 224 jangan software layer: panel tinggi melebihi batas tekstur\n        // layer di HP Nova -> menu blank, hanya scrim gelap yang tampil"),
 ("        root.setBackgroundColor(0xD902060D);",
  "        root.setBackgroundColor(0x9902060D);   // 224 scrim wajar, konten di atasnya"),
 ("        sv.setClipToPadding(false);",
  "        sv.setClipToPadding(false);\n        sv.setFillViewport(true);   // 224"),
 ("""        Window w = d.getWindow();
        if (w != null) {
            w.setLayout(-1, -1);
            w.setBackgroundDrawable(new ColorDrawable(0));
        }
        d.show();""",
  """        Window w = d.getWindow();
        if (w != null) {
            w.setLayout(-1, -1);
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setDimAmount(0.45f);   // 224
        }
        d.show();
        // 224 jaga-jaga: pastikan panel terukur & terlihat setelah tampil
        panel.post(new Runnable() { public void run() {
            try {
                if (panel.getHeight() == 0 || panel.getVisibility() != View.VISIBLE) {
                    panel.setVisibility(View.VISIBLE);
                    panel.requestLayout(); sv.requestLayout(); root.requestLayout();
                }
                sv.scrollTo(0, 0);
            } catch (Throwable ignored) {}
        }});"""),
])
# lepas software layer kartu/ubin di layar ini saja (baris 630/754/841)
p = os.path.join(NV, 'Nv105Dl.java'); s = open(p).read()
s = s.replace("        l.setLayerType(View.LAYER_TYPE_SOFTWARE, null);\n        l.setBackground(new Nv105Draw.Neon",
              "        l.setBackground(new Nv105Draw.Neon")
s = s.replace("            t.setLayerType(View.LAYER_TYPE_SOFTWARE, null);\n            t.setPadding",
              "            t.setPadding")
open(p, 'w').write(s); print('OK224 Nv105Dl layers')
print('patch224 done')
