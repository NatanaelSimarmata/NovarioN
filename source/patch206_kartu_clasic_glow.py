#!/usr/bin/env python3
"""206 (Nova 2026-12-15 14:55 + 14:57): Kartu mahal + Clasic blur/glow.
Nova compared 1.15f vs references: Kartu water invisible (thin lines in a
dark box), mist invisible, backdrop plain vertical-streak blur, card flat;
Clasic blur = bright vertical streaks (gamBlur 64x64 stretched non-uniform
to a tall screen), buttons/progress/volume not glowing.
Fix: aspect-fill blur (uniform scale, centre crop) so no streaks; Kartu
real water (flipped cover drawn in horizontal strips, each strip offset by
a travelling sine, fading down, over a full-width dark water surface with
bright ripple segments), thick drifting mist over the water, ambient glow
+ particles + vignette backdrop, card rim-light/gloss/shadow, glowing play
circle; Clasic/Kartu transport halo, progress+volume filled gradient with
spreading glow + glowing knob. Back path (204) untouched: Nova confirmed
Back at Ukuran tampilan 100% NORMAL/T on 1.15f (14:57). Run once on 1.15g."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK206', name)

edit('Nv145PlView.java', [
# ---- blur generation: richer saturation, slightly darker (206)
("""                            hsv[1] = Math.min(1f, hsv[1] * 1.18f);
                            hsv[2] *= 0.94f;""",
 """                            hsv[1] = Math.min(1f, hsv[1] * 1.28f);   // 206 richer
                            hsv[2] *= 0.90f;"""),
# ---- background: aspect-fill (uniform scale) instead of non-uniform stretch
("""        if ((layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU) && gamBlur != null) {   // 203
            // 202: smooth Clasic blur stretched over the whole screen (no blobs)
            gamDst.set(0, 0, w, h);
            bgP.setShader(null);
            bgP.setAlpha(255);
            c.drawBitmap(gamBlur, null, gamDst, bgP);""",
 """        if ((layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU) && gamBlur != null) {   // 203
            // 206: aspect-fill with UNIFORM scale (centre crop). The old
            // non-uniform stretch to a tall screen smeared the 64x64 blur
            // into bright vertical streaks (Nova 14:55 vs BitChord).
            float gs = Math.max(w / (float) gamBlur.getWidth(),
                    h / (float) gamBlur.getHeight()) * 1.12f;
            bgM.reset();
            bgM.setScale(gs, gs);
            bgM.postTranslate((w - gamBlur.getWidth() * gs) / 2f,
                    (h - gamBlur.getHeight() * gs) / 2f);
            bgP.setShader(null);
            bgP.setAlpha(255);
            c.drawBitmap(gamBlur, bgM, bgP);"""),
# ---- Kartu backdrop: rich dark gradient over blur (ambient/particles in Face)
("""        if (layout == Nv145PlPure.LAYOUT_KARTU) {
            // 203 Kartu: dark cover-colour backdrop (card + water drawn by Face)
            scP.setShader(null);
            scP.setColor(0x73000000);
            c.drawRect(0, 0, w, h, scP);""",
 """        if (layout == Nv145PlPure.LAYOUT_KARTU) {
            // 206 Kartu: rich dark backdrop — deep gradient (darker top and
            // bottom, cover colour breathing in the middle), not flat black
            if (kartuBg == null || kartuBgH != h || kartuBgA != gamA) {
                kartuBgH = h; kartuBgA = gamA;
                int dk = Color.rgb(Color.red(gamA) / 4, Color.green(gamA) / 4,
                        Color.blue(gamA) / 4);
                kartuBg = new LinearGradient(0, 0, 0, h,
                        new int[]{0xB3000000, (dk & 0x00FFFFFF) | 0x59000000,
                                0x8C000000, 0xE6000000},
                        new float[]{0f, 0.38f, 0.68f, 1f}, Shader.TileMode.CLAMP);
            }
            scP.setShader(kartuBg);
            c.drawRect(0, 0, w, h, scP);
            scP.setShader(null);"""),
("""    LinearGradient gamShade; int gamShadeA;   // 202 palette shade over the Clasic blur""",
 """    LinearGradient gamShade; int gamShadeA;   // 202 palette shade over the Clasic blur
    LinearGradient kartuBg; int kartuBgH = -1, kartuBgA;   // 206 Kartu rich backdrop"""),
# ---- Clasic shade: even dark cover-colour bottom like BitChord (206)
("""                gamShade = new LinearGradient(0, h * 0.40f, 0, h,
                        0x00000000, (dk & 0x00FFFFFF) | 0x66000000, Shader.TileMode.CLAMP);""",
 """                gamShade = new LinearGradient(0, h * 0.34f, 0, h,   // 206 even fog
                        0x00000000, (dk & 0x00FFFFFF) | 0x99000000, Shader.TileMode.CLAMP);"""),
("""            scP.setShader(gamShade);   // 202: bottom colour follows the cover
            c.drawRect(0, h * 0.40f, w, h, scP);""",
 """            scP.setShader(gamShade);   // 202: bottom colour follows the cover
            c.drawRect(0, h * 0.34f, w, h, scP);"""),
# ---- glow helper + fields in Face (206)
("""        // -------------------------------------------------------------- 203 Kartu (layout D, own code)""",
 """        // 206 glow halo (cached radial, local-matrix scaled like the mist)
        RadialGradient glowGrad; int glowCol;
        final Matrix glowM = new Matrix();
        void glow(Canvas c, float cx, float cy, float r, int col, int alpha) {
            if (glowGrad == null || glowCol != col) {
                glowCol = col;
                glowGrad = new RadialGradient(0, 0, 1f,
                        new int[]{(col & 0x00FFFFFF) | 0xFF000000,
                                (col & 0x00FFFFFF) | 0x00000000},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            }
            glowM.reset();
            glowM.setScale(r, r);
            glowM.postTranslate(cx, cy);
            glowGrad.setLocalMatrix(glowM);
            p.setShader(glowGrad);
            p.setAlpha(alpha);
            c.drawCircle(cx, cy, r, p);
            p.setAlpha(255);
            p.setShader(null);
        }
        /** 206 glowing filled bar: wide soft halo under a bright gradient core. */
        void glowBar(Canvas c, RectF track, float frac, float cy) {
            float fx = track.left + track.width() * Nv145PlPure.clamp01(frac);
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor((gamTint & 0x00FFFFFF) | 0x38000000);
            c.drawRoundRect(track, dp(3), dp(3), p);
            if (fx > track.left + dp(2)) {
                tmpR.set(track.left, cy - dp(7), fx, cy + dp(7));
                p.setShader(barGrad); p.setAlpha(90);   // spreading halo
                c.drawRoundRect(tmpR, dp(7), dp(7), p);
                tmpR.set(track.left, cy - dp(4.5f), fx, cy + dp(4.5f));
                p.setAlpha(150);
                c.drawRoundRect(tmpR, dp(5), dp(5), p);
                tmpR.set(track.left, track.top, fx, track.bottom);
                p.setAlpha(255);   // bright core
                c.drawRoundRect(tmpR, dp(3), dp(3), p);
                p.setShader(null);
            }
            glow(c, fx, cy, dp(17), gamB, 170);   // glowing knob
            p.setColor(0xFFFFFFFF);
            c.drawCircle(fx, cy, dp(4.2f), p);
            p.setColor(gamB);
            c.drawCircle(fx, cy, dp(2.6f), p);
        }

        // -------------------------------------------------------------- 203 Kartu (layout D, own code)"""),
])

# ---- Clasic: glowing progress/volume + transport halo (206)
edit('Nv145PlView.java', [
("""            barRect.set(pad, yProg - dp(2.5f), w - pad, yProg + dp(2.5f));
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            p.setColor((gamTint & 0x00FFFFFF) | 0x40000000);   // 202: tinted track
            c.drawRoundRect(barRect, dp(3), dp(3), p);
            tmpR.set(barRect.left, barRect.top, barRect.left + barRect.width() * f, barRect.bottom);
            p.setShader(barGrad);
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            p.setShader(null);
            try { Nv149Ab.drawBarRegion(c, barRect, now.id, now.dur, p, d); } catch (Throwable ignored) {}""",
 """            barRect.set(pad, yProg - dp(3f), w - pad, yProg + dp(3f));
            glowBar(c, barRect, f, yProg);   // 206: duration bar glows (Nova 14:57)
            try { Nv149Ab.drawBarRegion(c, barRect, now.id, now.dur, p, d); } catch (Throwable ignored) {}"""),
("""            // big transport in the blur area
            icon(c, "prev", w * 0.21f, yTransport, dp(46), 0xFFFFFFFF);
            hit("prev", w * 0.21f, yTransport, dp(36));
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(52), 0xFFFFFFFF);
            hit("play", w / 2f, yTransport, dp(40));
            icon(c, "next", w * 0.79f, yTransport, dp(46), 0xFFFFFFFF);
            hit("next", w * 0.79f, yTransport, dp(36));""",
 """            // big transport in the blur area, glowing like BitChord (206)
            glow(c, w * 0.21f, yTransport, dp(46), gamB, 110);
            glow(c, w / 2f, yTransport, dp(58), gamB, 160);
            glow(c, w * 0.79f, yTransport, dp(46), gamB, 110);
            icon(c, "prev", w * 0.21f, yTransport, dp(48), 0xFFFFFFFF);
            hit("prev", w * 0.21f, yTransport, dp(36));
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(56), 0xFFFFFFFF);
            hit("play", w / 2f, yTransport, dp(40));
            icon(c, "next", w * 0.79f, yTransport, dp(48), 0xFFFFFFFF);
            hit("next", w * 0.79f, yTransport, dp(36));"""),
("""            volTrack.set(pad + dp(30), volY - dp(2.5f), w - pad - dp(30), volY + dp(2.5f));
            p.setColor((gamTint & 0x00FFFFFF) | 0x40000000);
            c.drawRoundRect(volTrack, dp(3), dp(3), p);
            tmpR.set(volTrack.left, volTrack.top,
                    volTrack.left + volTrack.width() * volFrac(), volTrack.bottom);
            p.setShader(barGrad);
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            p.setShader(null);""",
 """            volTrack.set(pad + dp(30), volY - dp(3f), w - pad - dp(30), volY + dp(3f));
            glowBar(c, volTrack, volFrac(), volY);   // 206 volume glows too"""),
("""            icon(c, "lyricq", w * 0.20f, iconCy, dp(27), lyricsOpen ? 0xFFFFFFFF : gamTint);   // 202""",
 """            glow(c, w * 0.20f, iconCy, dp(30), gamB, 80);   // 206 bottom icons glow
            glow(c, w * 0.80f, iconCy, dp(30), gamB, 80);
            glow(c, w / 2f, iconCy, dp(30), gamB, 80);
            icon(c, "lyricq", w * 0.20f, iconCy, dp(27), lyricsOpen ? 0xFFFFFFFF : gamTint);   // 202"""),
])

# ---- Kartu: ambient/particles, real water, thick mist, card light, glow bars
edit('Nv145PlView.java', [
("""            float cardTop = top + dp(96);
            float cardBot = yTitle - dp(78);""",
 """            float cardTop = top + dp(96);
            float cardBot = yTitle - dp(98);   // 206: taller water under the card"""),
("""            // mist behind/around card bottom (animated drift, cover tint)
            if (kartuMist == null || kartuMistTint != gamTint) {
                kartuMistTint = gamTint;
                kartuMist = new RadialGradient(0, 0, 1f,
                        new int[]{(gamTint & 0x00FFFFFF) | 0x30000000, (gamTint & 0x00FFFFFF) | 0x00000000},
                        null, Shader.TileMode.CLAMP);
            }
            p.setShader(kartuMist);
            for (int i = 0; i < 5; i++) {
                float mx = w * (0.16f + 0.17f * i) + (float) Math.sin(ph * 0.55f + i * 1.7f) * dp(16);
                float my = cy1 + dp(6) + (float) Math.cos(ph * 0.42f + i * 2.3f) * dp(7);
                float mr = dp(64 + (i % 3) * 22);
                kartuMistM.reset();
                kartuMistM.setScale(mr, mr * 0.36f);
                kartuMistM.postTranslate(mx, my);
                kartuMist.setLocalMatrix(kartuMistM);
                c.drawCircle(mx, my, mr, p);
            }
            p.setShader(null);""",
 """            // 206 rich backdrop: ambient cover glow behind the card,
            // twinkling particles, vignette — the reference's "mahal" depth
            glow(c, w / 2f, (cy0 + cy1) / 2f, cardW * 0.95f, gamA, 130);
            glow(c, w / 2f, cy1, cardW * 0.72f, gamB, 90);
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 46; i++) {
                float px = ((i * 137.5f) % 100f) / 100f * w;
                float py = cardTop - dp(30) + ((i * 89.3f) % 100f) / 100f * (cardH + dp(120));
                float tw2 = 0.25f + 0.75f * (0.5f + 0.5f
                        * (float) Math.sin(ph * 1.4f + i * 2.39f));
                p.setColor((gamB & 0x00FFFFFF) | ((int) (tw2 * 150) << 24));
                c.drawCircle(px, py, dp(0.9f + (i % 3) * 0.7f), p);
            }
            // soft shadow the floating card casts on the water
            glow(c, w / 2f, cy1 + dp(10), cardW * 0.55f, 0xFF000000, 170);"""),
])

src = open(os.path.join(NV, 'Nv145PlView.java')).read()
old_water = src[src.index("            // water reflection: flipped card strip"):
                src.index("            // card depth edge + glow")]
new_water = """            // 206 REAL water: full-width dark surface, flipped cover drawn
            // in horizontal strips, each strip shifted by a travelling sine
            // (distortion grows downward), fading into the dark; bright
            // ripple segments on top; thick mist drifting over the water.
            float reflH = Math.min(dp(86), yTitle - dp(14) - cy1);
            if (reflH > dp(16)) {
                if (kartuRefl == null || kartuReflY != cy1 || kartuReflH != reflH
                        || kartuReflA != gamA) {
                    kartuReflY = cy1; kartuReflH = reflH; kartuReflA = gamA;
                    int dk = Color.rgb(Color.red(gamA) / 3, Color.green(gamA) / 3,
                            Color.blue(gamA) / 3);
                    kartuRefl = new LinearGradient(0, cy1, 0, cy1 + reflH,
                            new int[]{(dk & 0x00FFFFFF) | 0xCC000000, 0xE6000000,
                                    0x00000000},
                            new float[]{0f, 0.75f, 1f}, Shader.TileMode.CLAMP);
                }
                scP.setShader(kartuRefl);
                c.drawRect(0, cy1, w, cy1 + reflH, scP);
                scP.setShader(null);
                if (cover != null) {
                    float cs = cardW / (float) cover.getWidth();
                    int strips = 26;
                    float stripH = reflH / strips;
                    float srcStrip = stripH / (cs * 0.55f);
                    bgP.setShader(null);
                    for (int i = 0; i < strips; i++) {
                        float t = i / (float) strips;
                        float dx = (float) Math.sin(ph * 2.6f - i * 0.55f)
                                * dp(2 + t * 9);
                        int sy1 = (int) (cover.getHeight() - i * srcStrip);
                        int sy0 = (int) (sy1 - srcStrip - 1);
                        if (sy0 < 0) break;
                        kartuSrc.set(0, sy0, cover.getWidth(), sy1);
                        kartuDst.set(cardX + dx, cy1 + dp(2) + i * stripH,
                                cardX + cardW + dx, cy1 + dp(2) + (i + 1) * stripH + 1);
                        bgP.setAlpha((int) (185 * (1f - t * 0.92f)));
                        c.drawBitmap(cover, kartuSrc, kartuDst, bgP);
                    }
                    bgP.setAlpha(255);
                }
                // bright ripple segments (broken sine strokes, cover light)
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 14; i++) {
                    float ry = cy1 + dp(4) + i * (reflH - dp(8)) / 13f;
                    float amp = dp(1.2f) + i * dp(0.22f);
                    float a = 0.30f + 0.55f * (0.5f + 0.5f
                            * (float) Math.sin(ph * 2.2f - i * 0.8f));
                    p.setStrokeWidth(dp(1.5f));
                    p.setColor((gamB & 0x00FFFFFF) | ((int) (a * 255) << 24));
                    kartuRipple.rewind();
                    float seg = dp(46 + (i % 4) * 26);
                    float xStart = ((i * 61f + ph * 14f) % (w + seg)) - seg;
                    for (float x = xStart; x <= xStart + seg; x += dp(12)) {
                        float yy = ry + (float) Math.sin(x / dp(30) + ph * 3.4f + i * 1.3f) * amp;
                        if (x == xStart) kartuRipple.moveTo(x, yy); else kartuRipple.lineTo(x, yy);
                    }
                    c.drawPath(kartuRipple, p);
                }
                p.setStrokeCap(Paint.Cap.BUTT);
                p.setStyle(Paint.Style.FILL);
            }
            // 206 thick mist over the water + around the card bottom
            // (clearly visible, drifting; still in Efisien/pause)
            if (kartuMist == null || kartuMistTint != gamTint) {
                kartuMistTint = gamTint;
                kartuMist = new RadialGradient(0, 0, 1f,
                        new int[]{(gamTint & 0x00FFFFFF) | 0x8C000000,
                                (gamTint & 0x00FFFFFF) | 0x00000000},
                        new float[]{0f, 1f}, Shader.TileMode.CLAMP);
            }
            p.setShader(kartuMist);
            for (int i = 0; i < 7; i++) {
                float mx = w * (0.08f + 0.14f * i)
                        + (float) Math.sin(ph * 0.5f + i * 1.7f) * dp(22);
                float my = cy1 + dp(2 + (i % 3) * 12)
                        + (float) Math.cos(ph * 0.4f + i * 2.3f) * dp(6);
                float mr = dp(78 + (i % 3) * 30);
                kartuMistM.reset();
                kartuMistM.setScale(mr, mr * 0.34f);
                kartuMistM.postTranslate(mx, my);
                kartuMist.setLocalMatrix(kartuMistM);
                p.setAlpha(200);
                c.drawCircle(mx, my, mr, p);
            }
            p.setAlpha(255);
            p.setShader(null);
"""
assert old_water in src
src = src.replace(old_water, new_water, 1)
open(os.path.join(NV, 'Nv145PlView.java'), 'w').write(src)
print('OK206 water/mist')

edit('Nv145PlView.java', [
("""        LinearGradient kartuRefl; float kartuReflY = -1f, kartuReflH = -1f;""",
 """        LinearGradient kartuRefl; float kartuReflY = -1f, kartuReflH = -1f; int kartuReflA;
        final Rect kartuSrc = new Rect(); final RectF kartuDst = new RectF();   // 206"""),
# card rim light / gloss (206)
("""            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(5));
            p.setColor((gamB & 0x00FFFFFF) | 0x40000000);
            c.drawPath(kartuQuad, p);
            p.setStrokeWidth(dp(1.6f));
            p.setColor((gamB & 0x00FFFFFF) | 0xCC000000);
            c.drawPath(kartuQuad, p);
            p.setStyle(Paint.Style.FILL);""",
 """            // 206 card light: layered rim glow + bright edge + gloss sweep
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(20));
            p.setColor((gamB & 0x00FFFFFF) | 0x1F000000);
            c.drawPath(kartuQuad, p);
            p.setStrokeWidth(dp(11));
            p.setColor((gamB & 0x00FFFFFF) | 0x38000000);
            c.drawPath(kartuQuad, p);
            p.setStrokeWidth(dp(5));
            p.setColor((gamB & 0x00FFFFFF) | 0x73000000);
            c.drawPath(kartuQuad, p);
            p.setStrokeWidth(dp(2f));
            p.setColor((gamB & 0x00FFFFFF) | 0xF2000000);
            c.drawPath(kartuQuad, p);
            p.setStyle(Paint.Style.FILL);
            if (cover != null) {
                int sc2 = c.save();
                c.clipPath(kartuQuad);
                LinearGradient gloss = new LinearGradient(cardX, cy0,
                        cardX + cardW, cy1, 0x2EFFFFFF, 0x00FFFFFF,
                        Shader.TileMode.CLAMP);
                p.setShader(gloss);
                c.drawRect(cardX, cy0, cardX + cardW, cy1, p);
                p.setShader(null);
                c.restoreToCount(sc2);
            }"""),
# Kartu glowing progress + volume + play halo (206)
("""            barRect.set(pad + dp(46), yProg - dp(2.5f), w - pad - dp(46), yProg + dp(2.5f));
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            p.setColor((gamTint & 0x00FFFFFF) | 0x40000000);
            c.drawRoundRect(barRect, dp(3), dp(3), p);
            tmpR.set(barRect.left, barRect.top, barRect.left + barRect.width() * f, barRect.bottom);
            p.setShader(barGrad);
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            p.setShader(null);
            p.setColor(gamB);
            c.drawCircle(barRect.left + barRect.width() * f, yProg, dp(7), p);""",
 """            barRect.set(pad + dp(46), yProg - dp(3f), w - pad - dp(46), yProg + dp(3f));
            glowBar(c, barRect, f, yProg);   // 206: duration bar glows (Nova 14:57)"""),
("""            glassCircle(c, w * 0.27f, yTransport, dp(31));
            icon(c, "prev", w * 0.27f, yTransport, dp(34), 0xFFFFFFFF);
            hit("prev", w * 0.27f, yTransport, dp(36));
            p.setShader(barGrad);
            c.drawCircle(w / 2f, yTransport, dp(35), p);
            p.setShader(null);""",
 """            glow(c, w * 0.27f, yTransport, dp(48), gamB, 100);   // 206 halos
            glow(c, w * 0.73f, yTransport, dp(48), gamB, 100);
            glow(c, w / 2f, yTransport, dp(66), gamB, 190);
            glassCircle(c, w * 0.27f, yTransport, dp(31));
            icon(c, "prev", w * 0.27f, yTransport, dp(34), 0xFFFFFFFF);
            hit("prev", w * 0.27f, yTransport, dp(36));
            p.setShader(barGrad);
            c.drawCircle(w / 2f, yTransport, dp(35), p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2));
            p.setColor((gamB & 0x00FFFFFF) | 0xCC000000);
            c.drawCircle(w / 2f, yTransport, dp(36), p);
            p.setStyle(Paint.Style.FILL);"""),
("""            volTrack.set(pad + dp(58), volY - dp(2.5f), w - pad - dp(58), volY + dp(2.5f));
            p.setColor((gamTint & 0x00FFFFFF) | 0x40000000);
            c.drawRoundRect(volTrack, dp(3), dp(3), p);
            tmpR.set(volTrack.left, volTrack.top,
                    volTrack.left + volTrack.width() * volFrac(), volTrack.bottom);
            p.setShader(barGrad);
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            p.setShader(null);
            p.setColor(gamB);
            c.drawCircle(volTrack.left + volTrack.width() * volFrac(), volY, dp(6), p);""",
 """            volTrack.set(pad + dp(58), volY - dp(3f), w - pad - dp(58), volY + dp(3f));
            glowBar(c, volTrack, volFrac(), volY);   // 206 volume glows too"""),
])
print('patch206 done')
