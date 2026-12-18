#!/usr/bin/env python3
"""222 (Nova tes 1.15i 18:02: 1 T, 2 Nt, 3 T Rendah&Normal + Nt Tinggi,
4 T, 5 T; "Per tebal lagi"; contoh foto Tinggi 18:03):
1. Piringan jauh lebih tebal + opak penuh. Sumber tembus yang terlihat di
   foto Sunflower: label sampul lr=0.79r menutupi hampir seluruh piringan,
   ring hitam cuma 0.21r sehingga latar/sampul tampak menembus di kiri.
   lr -> 0.52r (ring hitam 0.48r), rim berlapis jauh lebih tebal, badan
   hitam opak digambar penuh sebelum gradien/groove/sheen.
2. Jumlah kaca Tinggi sebanyak contoh Nova: sebab kurang kaca =
   Nv119Ui.readable() berjalan SETELAH glassify221 dan box() memaksa
   container opak lagi. Urutan dibalik (readable dulu, glassify terakhir)
   dan alpha diturunkan jauh (0x26-0x66) termasuk surface/primary/
   secondary/tertiary agar tab/menu/obrolan/pesan/tombol/kartu/mini
   player/bilah bawah/sheet/dialog benar-benar kaca bening; sebagian
   tetap lebih pekat (inverse/highest) bergradasi halus, teks terbaca.
   Normal persis sekarang, Rendah polos solid: tidak diubah.
Back tidak diubah. Run once on 1.15j."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK222', name)

edit('Nv145PlPure.java', [
("        out[0] = 0f; out[1] = 0f; out[2] = r; out[3] = 0.79f * r;   // 215 ring piringan lebih lebar/tebal",
 "        out[0] = 0f; out[1] = 0f; out[2] = r; out[3] = 0.52f * r;   // 222 ring hitam jauh lebih tebal (label kecil, tidak tembus)"),
])

edit('Nv145PlView.java', [
# opaque body: full disc black first (incl. under label edge), thicker shadow
("""            // 215 piringan opak penuh + tebal: bayangan jatuh, badan hitam
            // pekat dulu (latar HD tidak tembus), baru gradien di atasnya
            p.setStyle(Paint.Style.FILL); p.setShader(null);
            p.setColor(0x8C000000);
            c.drawCircle(cx + dp(7), cy + dp(12), r, p);
            p.setColor(0xFF0A0A0D);
            c.drawPath(ring, p);""",
 """            // 222 piringan JAUH lebih tebal + opak 100%: bayangan jatuh
            // besar, badan hitam pekat lingkaran PENUH dulu (tidak ada
            // jalur latar/sampul menembus di bagian mana pun), baru
            // gradien/groove/sheen di atasnya; label hanya 0.52r
            p.setStyle(Paint.Style.FILL); p.setShader(null);
            p.setColor(0xA6000000);
            c.drawCircle(cx + dp(10), cy + dp(18), r, p);
            p.setColor(0xFF050506);
            c.drawCircle(cx, cy, r, p);
            p.setColor(0xFF0A0A0D);
            c.drawPath(ring, p);"""),
# much thicker layered rim
("""            // outer rim + label edge (215: rim tebal berlapis, tepi tegas)
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(5));
            p.setColor(0xFF050506);
            c.drawCircle(cx, cy, r - dp(2.5f), p);
            p.setStrokeWidth(dp(2.2f));
            p.setColor(0x8CFFFFFF);
            c.drawCircle(cx, cy, r - dp(1.1f), p);
            p.setStrokeWidth(dp(1.4f));
            p.setColor(0x40FFFFFF);
            c.drawCircle(cx, cy, r - dp(6), p);
            p.setColor(0x66000000);
            p.setStrokeWidth(dp(3));
            c.drawCircle(cx, cy, lr + dp(1.5f), p);""",
 """            // outer rim + label edge (222: rim JAUH lebih tebal berlapis)
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(16));
            p.setColor(0xFF030304);
            c.drawCircle(cx, cy, r - dp(8), p);
            p.setStrokeWidth(dp(9));
            p.setColor(0xFF141419);
            c.drawCircle(cx, cy, r - dp(12.5f), p);
            p.setStrokeWidth(dp(3.2f));
            p.setColor(0xB3FFFFFF);
            c.drawCircle(cx, cy, r - dp(1.6f), p);
            p.setStrokeWidth(dp(2.2f));
            p.setColor(0x59FFFFFF);
            c.drawCircle(cx, cy, r - dp(17), p);
            p.setStrokeWidth(dp(1.6f));
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, r - dp(24), p);
            p.setColor(0xFF000000);
            p.setStrokeWidth(dp(7));
            c.drawCircle(cx, cy, lr + dp(3.5f), p);
            p.setColor(0x66FFFFFF);
            p.setStrokeWidth(dp(2));
            c.drawCircle(cx, cy, lr + dp(7.5f), p);"""),
# grooves stronger over wider ring
("                p.setColor((i % 3 == 0) ? 0x30FFFFFF : 0x1AFFFFFF);",
 "                p.setColor((i % 3 == 0) ? 0x40FFFFFF : 0x22FFFFFF);   // 222 groove tegas"),
# player glass() surfaces: Tinggi much clearer + bright edge (Normal untouched)
("""        void glass(Canvas c, RectF r, float rad, int fill) {
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(fill);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            p.setColor(0x26FFFFFF);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.FILL);
        }""",
 """        void glass(Canvas c, RectF r, float rad, int fill) {
            // 222 Jumlah kaca Tinggi: jauh lebih bening + tepi terang +
            // kilau atas; Normal persis seperti sebelumnya, Rendah solid
            int amt = Nv174Ui.glassAmtMode();
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            if (amt == 0) p.setColor((fill & 0x00FFFFFF) | 0x2E000000);
            else if (amt == 2) p.setColor((fill & 0x00FFFFFF) | 0xFF000000);
            else p.setColor(fill);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(amt == 0 ? 1.8f : 1));
            p.setColor(amt == 0 ? 0x80FFFFFF : 0x26FFFFFF);
            c.drawRoundRect(r, rad, rad, p);
            if (amt == 0) {
                p.setStrokeWidth(dp(2.4f)); p.setColor(0x59FFFFFF);
                tmpR.set(r.left + rad * 0.4f, r.top + dp(2), r.right - rad * 0.4f, r.top + dp(2));
                c.drawLine(tmpR.left, tmpR.top, tmpR.right, tmpR.top, p);
            }
            p.setStyle(Paint.Style.FILL);
        }"""),
])

edit('Nv105Theme.java', [
# readable BEFORE glassify: readable/box forced containers opaque again
("""        ColorScheme r = adjustB(cs);
        if (r != null && Nv174Ui.glassAmtMode() == 2) r = flatten220(r);   // 220 Rendah solid
        else if (r != null && Nv174Ui.glassAmtMode() == 0) r = glassify221(r);   // 221 Tinggi bening
        try { if (r != null) r = Nv119Ui.readable(r); } catch (Throwable t) { Log.w(NvCtx.TAG, "119 readable", t); }""",
 """        ColorScheme r = adjustB(cs);
        // 222: readable dulu (box() memaksa opak), glassify TERAKHIR agar
        // kaca Tinggi tidak diopakkan lagi; Normal/Rendah hasil sama
        try { if (r != null) r = Nv119Ui.readable(r); } catch (Throwable t) { Log.w(NvCtx.TAG, "119 readable", t); }
        if (r != null && Nv174Ui.glassAmtMode() == 2) r = flatten220(r);   // 220 Rendah solid
        else if (r != null && Nv174Ui.glassAmtMode() == 0) r = glassify221(r);   // 222 Tinggi bening sebanyak contoh Nova"""),
# far clearer glass, wider coverage (surface + primaries too)
("""        java.util.function.LongUnaryOperator a59 = v -> (v & 0x00FFFFFFL) | 0x59000000L;
        java.util.function.LongUnaryOperator a66 = v -> (v & 0x00FFFFFFL) | 0x66000000L;
        java.util.function.LongUnaryOperator a80 = v -> (v & 0x00FFFFFFL) | 0x80000000L;
        java.util.function.LongUnaryOperator a99 = v -> (v & 0x00FFFFFFL) | 0x99000000L;
        return new ColorScheme(
                o.primary, o.onPrimary, a80.applyAsLong(o.primaryContainer), o.onPrimaryContainer, o.inversePrimary,
                o.secondary, o.onSecondary, a80.applyAsLong(o.secondaryContainer), o.onSecondaryContainer,
                o.tertiary, o.onTertiary, a80.applyAsLong(o.tertiaryContainer), o.onTertiaryContainer,
                o.background, o.onBackground, o.surface, o.onSurface,
                a59.applyAsLong(o.surfaceVariant), o.onSurfaceVariant, o.surfaceTint,
                a99.applyAsLong(o.inverseSurface), o.inverseOnSurface,
                o.error, o.onError, a80.applyAsLong(o.errorContainer), o.onErrorContainer,
                o.outline, a66.applyAsLong(o.outlineVariant), o.scrim,
                a66.applyAsLong(o.surfaceBright), a59.applyAsLong(o.surfaceDim),
                a66.applyAsLong(o.surfaceContainer), a80.applyAsLong(o.surfaceContainerHigh),
                a99.applyAsLong(o.surfaceContainerHighest), a59.applyAsLong(o.surfaceContainerLow),
                a59.applyAsLong(o.surfaceContainerLowest),""",
 """        // 222: sebanyak contoh Nova 18:03 — bening nyata di semua
        // permukaan; sebagian (inverse/highest) tetap lebih pekat
        java.util.function.LongUnaryOperator a26 = v -> (v & 0x00FFFFFFL) | 0x26000000L;
        java.util.function.LongUnaryOperator a33 = v -> (v & 0x00FFFFFFL) | 0x33000000L;
        java.util.function.LongUnaryOperator a40 = v -> (v & 0x00FFFFFFL) | 0x40000000L;
        java.util.function.LongUnaryOperator a4D = v -> (v & 0x00FFFFFFL) | 0x4D000000L;
        java.util.function.LongUnaryOperator a66 = v -> (v & 0x00FFFFFFL) | 0x66000000L;
        java.util.function.LongUnaryOperator a8C = v -> (v & 0x00FFFFFFL) | 0x8C000000L;
        java.util.function.LongUnaryOperator aD9 = v -> (v & 0x00FFFFFFL) | 0xD9000000L;
        return new ColorScheme(
                aD9.applyAsLong(o.primary), o.onPrimary, a4D.applyAsLong(o.primaryContainer), o.onPrimaryContainer, o.inversePrimary,
                aD9.applyAsLong(o.secondary), o.onSecondary, a4D.applyAsLong(o.secondaryContainer), o.onSecondaryContainer,
                aD9.applyAsLong(o.tertiary), o.onTertiary, a4D.applyAsLong(o.tertiaryContainer), o.onTertiaryContainer,
                o.background, o.onBackground, a40.applyAsLong(o.surface), o.onSurface,
                a33.applyAsLong(o.surfaceVariant), o.onSurfaceVariant, o.surfaceTint,
                a66.applyAsLong(o.inverseSurface), o.inverseOnSurface,
                o.error, o.onError, a4D.applyAsLong(o.errorContainer), o.onErrorContainer,
                a8C.applyAsLong(o.outline), a66.applyAsLong(o.outlineVariant), o.scrim,
                a40.applyAsLong(o.surfaceBright), a26.applyAsLong(o.surfaceDim),
                a33.applyAsLong(o.surfaceContainer), a40.applyAsLong(o.surfaceContainerHigh),
                a4D.applyAsLong(o.surfaceContainerHighest), a26.applyAsLong(o.surfaceContainerLow),
                a26.applyAsLong(o.surfaceContainerLowest),"""),
])
print('patch222 done')
