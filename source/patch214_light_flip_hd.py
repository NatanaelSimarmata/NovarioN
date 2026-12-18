#!/usr/bin/env python3
"""214 (Nova 15:54/15:56/15:58):
- Efisien jauh lebih ringan: Clasic latar gradien statis warna sampul
  (tanpa bitmap blur layar penuh, tanpa saveLayer fade), sampul kecil,
  tanpa proses blur HSV, redraw 2 fps. Fitur tetap, efek diringankan.
- Kartu interaksi lebih sensitif sampai terbalik: rotY flip penuh 180,
  rotX lebih bebas; sisi belakang rapi (logo NovarioN di latar gelap
  warna sampul + tepi cahaya), bayangan/pantulan mengikuti; lepas
  spring kembali ke depan. Hanya Efek 3D=3D.
- Efek piringan Penuh: latar HD tajam (sampul 1080 aspect-fill + scrim
  gelap halus), bukan blur 240px burik. Normal hemat seperti sekarang."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK214', name)

edit('Nv176PlayerPure.java', [
("""        return efisien && !seeking ? 250L : 0L;""",
 """        return efisien && !seeking ? 500L : 0L;   // 214: 2 fps redraw Efisien"""),
])

edit('Nv145PlView.java', [
# cover fetch: HD for Piringan Penuh/Turbo, small for Efisien; skip blur work in Efisien
("""        final boolean turbo = Nv157Mode.turbo();
        final String fetch = turbo ? Nv157Mode.imgUrl(url, Nv189BPure.coverPx(true)) : url;""",
 """        final boolean turbo = Nv157Mode.turbo();
        final boolean eff = Nv157Mode.efisien();   // 214
        final boolean hd = turbo || Nv174Ui.fxVinylMode() == 0;   // 214 Piringan Penuh HD
        final String fetch = eff ? Nv157Mode.imgUrl(url, 360)
                : hd ? Nv157Mode.imgUrl(url, Nv189BPure.coverPx(true)) : url;"""),
("""                        int bp = Nv189BPure.blurPx(turbo);
                        bl = Bitmap.createScaledBitmap(tiny, bp, bp, true);""",
 """                        int bp = eff ? 48 : Nv189BPure.blurPx(turbo);   // 214
                        bl = Bitmap.createScaledBitmap(tiny, bp, bp, true);"""),
("""                        Bitmap g8 = Bitmap.createScaledBitmap(b, 8, 8, true);
                        Bitmap g24 = Bitmap.createScaledBitmap(g8, 24, 24, true);
                        gbl = Bitmap.createScaledBitmap(g24, 64, 64, true);
                        int[] px = new int[64 * 64];
                        gbl.getPixels(px, 0, 64, 0, 0, 64, 64);
                        float[] hsv = new float[3];
                        for (int i = 0; i < px.length; i++) {
                            Color.colorToHSV(px[i] | 0xFF000000, hsv);
                            hsv[1] = Math.min(1f, hsv[1] * 1.28f);   // 206 richer
                            hsv[2] *= 0.90f;
                            px[i] = Color.HSVToColor(hsv);
                        }
                        gbl = Bitmap.createBitmap(px, 64, 64, Bitmap.Config.ARGB_8888);""",
 """                        if (eff) {
                            gbl = Bitmap.createScaledBitmap(tiny, 24, 24, true);   // 214 cheapest
                        } else {
                        Bitmap g8 = Bitmap.createScaledBitmap(b, 8, 8, true);
                        Bitmap g24 = Bitmap.createScaledBitmap(g8, 24, 24, true);
                        gbl = Bitmap.createScaledBitmap(g24, 64, 64, true);
                        int[] px = new int[64 * 64];
                        gbl.getPixels(px, 0, 64, 0, 0, 64, 64);
                        float[] hsv = new float[3];
                        for (int i = 0; i < px.length; i++) {
                            Color.colorToHSV(px[i] | 0xFF000000, hsv);
                            hsv[1] = Math.min(1f, hsv[1] * 1.28f);   // 206 richer
                            hsv[2] *= 0.90f;
                            px[i] = Color.HSVToColor(hsv);
                        }
                        gbl = Bitmap.createBitmap(px, 64, 64, Bitmap.Config.ARGB_8888);
                        }"""),
# backdrop: Efisien static gradient; Piringan Penuh HD sharp cover
("""        Bitmap b = blur;
        if ((layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU) && gamBlur != null) {   // 203""",
 """        Bitmap b = blur;
        if (efisien && layout == Nv145PlPure.LAYOUT_GAMBAR) {
            // 214 Efisien paling ringan: latar gradien statis warna sampul,
            // tanpa bitmap blur layar penuh; sampul kecil di atas tanpa layer
            if (kartuBg == null || kartuBgH != h || kartuBgA != gamA) {
                kartuBgH = h; kartuBgA = gamA;
                int dk = Color.rgb(Color.red(gamA) / 3, Color.green(gamA) / 3, Color.blue(gamA) / 3);
                kartuBg = new LinearGradient(0, 0, 0, h,
                        new int[]{(dk & 0x00FFFFFF) | 0xFF000000, 0xFF05070C},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            }
            scP.setShader(kartuBg); c.drawRect(0, 0, w, h, scP); scP.setShader(null);
            Bitmap cv = cover;
            if (cv != null) {
                float cs = w / (float) cv.getWidth();
                float ch = Math.min(cv.getHeight() * cs, h * 0.52f);
                bgM.reset(); bgM.setScale(cs, cs);
                bgM.postTranslate((w - cv.getWidth() * cs) / 2f, 0f);
                bgP.setShader(null); bgP.setAlpha(255);
                c.save(); c.clipRect(0, 0, w, ch); c.drawBitmap(cv, bgM, bgP); c.restore();
                if (gamBot == null || gamH != h) {
                    gamH = h;
                    gamBot = new LinearGradient(0, ch * 0.55f, 0, ch, 0x00000000, 0xE605070C, Shader.TileMode.CLAMP);
                }
                scP.setShader(gamBot); c.drawRect(0, ch * 0.55f, w, ch, scP); scP.setShader(null);
            }
        } else if (layout != Nv145PlPure.LAYOUT_GAMBAR && layout != Nv145PlPure.LAYOUT_KARTU
                && layout != Nv145PlPure.LAYOUT_LAND && Nv174Ui.fxVinylMode() == 0 && cover != null) {
            // 214 Piringan Penuh: latar HD tajam dari sampul resolusi tinggi
            Bitmap cv = cover;
            float gs = Math.max(w / (float) cv.getWidth(), h / (float) cv.getHeight()) * 1.05f;
            bgM.reset(); bgM.setScale(gs, gs);
            bgM.postTranslate((w - cv.getWidth() * gs) / 2f, (h - cv.getHeight() * gs) / 2f);
            bgP.setShader(null); bgP.setAlpha(255);
            c.drawBitmap(cv, bgM, bgP);
            if (scGrad == null || scGradH != h) {
                scGradH = h;
                scGrad = new LinearGradient(0, 0, 0, h,
                        new int[]{0x59000000, 0x33000000, 0xB3000000},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
            }
            scP.setShader(scGrad); c.drawRect(0, 0, w, h, scP); scP.setShader(null);
        } else if ((layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU) && gamBlur != null) {   // 203"""),
# skip the saveLayer cover fade in Efisien (already drawn above)
("""        } else if (layout == Nv145PlPure.LAYOUT_GAMBAR) {
            // 200 Gambar (reference proportions): sharp cover at natural width""",
 """        } else if (layout == Nv145PlPure.LAYOUT_GAMBAR && !efisien) {
            // 200 Gambar (reference proportions): sharp cover at natural width"""),
# flip sensitivity + clamps
("""                    else if (tmode == T_KARTU) {   // 209 clamped, cover stays readable
                        kartuTgtY = Math.max(-28f, Math.min(28f, dx / dp(9)));
                        kartuTgtX = Math.max(-20f, Math.min(20f, -dy / dp(9)));""",
 """                    else if (tmode == T_KARTU) {   // 214 sensitif: flip penuh sampai terbalik
                        kartuTgtY = Math.max(-180f, Math.min(180f, dx / dp(3.2f)));
                        kartuTgtX = Math.max(-70f, Math.min(70f, -dy / dp(5)));"""),
# back face when flipped
("""            if (cover != null) {
                int sc = c.save();
                c.clipPath(kartuQuad);
                kartuM.reset();
                float[] src = {0, 0, cover.getWidth(), 0, cover.getWidth(), cover.getHeight(), 0, cover.getHeight()};
                kartuM.setPolyToPoly(src, 0, q, 0, 4);
                bgP.setShader(null); bgP.setAlpha(255);
                c.drawBitmap(cover, kartuM, bgP);
                c.restoreToCount(sc);
            } else {""",
 """            boolean kartuBack = Math.cos(Math.toRadians(kartuRotY)) < 0;   // 214 terbalik
            if (kartuBack) {
                // 214 sisi belakang rapi: latar gelap warna sampul + logo
                int dk = Color.rgb(Color.red(gamA) / 3, Color.green(gamA) / 3, Color.blue(gamA) / 3);
                p.setShader(null); p.setStyle(Paint.Style.FILL);
                p.setColor((dk & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
                float bcx = (q[0] + q[2] + q[4] + q[6]) / 4f;
                float bcy = (q[1] + q[3] + q[5] + q[7]) / 4f;
                float bw = Math.abs(q[2] - q[0]);
                if (bw > dp(70)) {
                    glow(c, bcx, bcy - dp(14), bw * 0.34f, gamB, 120);
                    text(c, "NovarioN", bcx, bcy, dp(26), 0xFFFFFFFF, true, Paint.Align.CENTER);
                    text(c, "\\u25C9", bcx, bcy - dp(34), dp(30), gamB, true, Paint.Align.CENTER);
                }
            } else if (cover != null) {
                int sc = c.save();
                c.clipPath(kartuQuad);
                kartuM.reset();
                float[] src = {0, 0, cover.getWidth(), 0, cover.getWidth(), cover.getHeight(), 0, cover.getHeight()};
                kartuM.setPolyToPoly(src, 0, q, 0, 4);
                bgP.setShader(null); bgP.setAlpha(255);
                c.drawBitmap(cover, kartuM, bgP);
                c.restoreToCount(sc);
            } else {"""),
# gloss only on front face
("""            p.setStyle(Paint.Style.FILL);
            if (cover != null) {
                int sc2 = c.save();
                c.clipPath(kartuQuad);
                float gx = kartuRotY / 28f * cardW * 0.6f;   // 209 gloss follows angle""",
 """            p.setStyle(Paint.Style.FILL);
            if (cover != null && !kartuBack) {
                int sc2 = c.save();
                c.clipPath(kartuQuad);
                float gx = kartuRotY / 60f * cardW * 0.6f;   // 209/214 gloss follows angle"""),
# shadow follows flip too (sin so it swings and returns)
("""            float shX = kartuRotY * dp(1.5f), shY = -kartuRotX * dp(1.1f);""",
 """            float shX = (float) Math.sin(Math.toRadians(kartuRotY)) * dp(42)
                    + kartuRotY * dp(0.25f), shY = -kartuRotX * dp(1.1f);   // 214 flip"""),
])
print('patch214 done')
