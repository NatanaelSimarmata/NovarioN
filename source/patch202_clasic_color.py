#!/usr/bin/env python3
"""202 (Nova 2026-12-15 14:08 + 14:09): Clasic blur + song colours + Efisien unlock.
Compared side by side: Clasic 1.15e (Blinding Lights) vs BitChord (Blinding
Lights + STAY). 1.15e bottom blur was patchy dark/red blobs with an orange
wavy edge frame; progress/volume bars dull grey-brown (average-colour accent);
artist white. BitChord: smooth even blur gradient filling the screen, vivid
cover-colour gradient bars (red->gold / teal->cyan), pale cover-tint artist,
times and bottom icons. Fix: dedicated heavily-downscaled Clasic blur stretched
full-screen + palette shade; vibrant hue-bucket palette from the cover (not the
average) for bars/artist/times/icons/label/Cast; edge waves hidden in Clasic.
14:09: Efisien no longer locks Clasic (legacy Video lock) — pill Piringan|Clasic
both selectable in Efisien, saved Clasic choice kept; other Efisien locks
(Waves/DI off, display size, theme, landscape overlay) untouched.
Run once on the build-1.15e tree (copied to build-1.15f)."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK202', name)

# ---- Nv145PlView: Clasic palette + smooth blur + coloured bars/artist/icons
edit('Nv145PlView.java', [
    ("    Bitmap cover, blur, centerBmp;\n    int accent = 0xFF6FA8B8;",
     "    Bitmap cover, blur, centerBmp;\n    int accent = 0xFF6FA8B8;\n"
     "    // 202 Clasic: dedicated smooth blur + vibrant cover palette (not the average)\n"
     "    Bitmap gamBlur;\n"
     "    int gamA = 0xFF2E7D8C, gamB = 0xFF7FE0E8, gamC = 0xFF3FA8BC, gamTint = 0xFFCDEFF2;"),
    ("""                        int bp = Nv189BPure.blurPx(turbo);
                        bl = Bitmap.createScaledBitmap(tiny, bp, bp, true);""",
     """                        int bp = Nv189BPure.blurPx(turbo);
                        bl = Bitmap.createScaledBitmap(tiny, bp, bp, true);
                        // 202 Clasic blur: crush to 8x8 then upscale in steps so no
                        // cell blobs survive; slight saturation lift for richness.
                        Bitmap g8 = Bitmap.createScaledBitmap(b, 8, 8, true);
                        Bitmap g24 = Bitmap.createScaledBitmap(g8, 24, 24, true);
                        gbl = Bitmap.createScaledBitmap(g24, 64, 64, true);
                        int[] px = new int[64 * 64];
                        gbl.getPixels(px, 0, 64, 0, 0, 64, 64);
                        float[] hsv = new float[3];
                        for (int i = 0; i < px.length; i++) {
                            Color.colorToHSV(px[i] | 0xFF000000, hsv);
                            hsv[1] = Math.min(1f, hsv[1] * 1.18f);
                            hsv[2] *= 0.94f;
                            px[i] = Color.HSVToColor(hsv);
                        }
                        gbl = Bitmap.createBitmap(px, 64, 64, Bitmap.Config.ARGB_8888);
                        gpal = gamPalette(b);"""),
    ("                Bitmap b = null, bl = null;",
     "                Bitmap b = null, bl = null, gbl = null;\n                int[] gpal = null;   // 202"),
    ("""                final Bitmap fb = b, fbl = bl;
                final int fac = liven(ac);
                post(new Runnable() { public void run() {
                    if (!url.equals(coverUrl)) return;
                    cover = fb; blur = fbl; accent = fac;""",
     """                final Bitmap fb = b, fbl = bl, fgbl = gbl;
                final int[] fgpal = gpal;
                final int fac = liven(ac);
                post(new Runnable() { public void run() {
                    if (!url.equals(coverUrl)) return;
                    cover = fb; blur = fbl; accent = fac;
                    gamBlur = fgbl;   // 202: palette + blur follow the song
                    if (fgpal != null) { gamA = fgpal[0]; gamB = fgpal[1]; gamC = fgpal[2]; gamTint = fgpal[3]; }
                    face.barGrad = null; gamShade = null;"""),
    # palette extractor, inserted after liven()
    ("""    File centerFile() {""",
     """    /** 202 Clasic palette: vibrant hue buckets of the cover (the average colour
     *  was dull grey-brown). Returns {barLeft, barMid(light), barRight, paleTint}.
     *  Blinding Lights -> red/gold/orange; STAY -> teal/cyan. Dark covers are
     *  lifted so bars and tint stay visible. */
    static int[] gamPalette(Bitmap b) {
        Bitmap s = Bitmap.createScaledBitmap(b, 28, 28, true);
        double[] wsum = new double[12], hsum = new double[12], ssum = new double[12];
        float[] hsv = new float[3];
        for (int y = 0; y < 28; y++) for (int x = 0; x < 28; x++) {
            Color.colorToHSV(s.getPixel(x, y) | 0xFF000000, hsv);
            if (hsv[1] < 0.25f || hsv[2] < 0.12f) continue;   // skip grey/black
            int bk = (int) ((hsv[0] + 15f) / 30f) % 12;
            double w = hsv[1] * hsv[1] * (0.25 + 0.75 * hsv[2]);
            double hh = hsv[0];
            if (bk == 0 && hh > 180f) hh -= 360f;   // red bucket wraps
            wsum[bk] += w; hsum[bk] += w * hh; ssum[bk] += w * hsv[1];
        }
        int top = -1, second = -1;
        for (int i = 0; i < 12; i++) if (top < 0 || wsum[i] > wsum[top]) top = i;
        if (top < 0 || wsum[top] <= 0) return new int[]{0xFF2E7D8C, 0xFF7FE0E8, 0xFF3FA8BC, 0xFFCDEFF2};
        for (int i = 0; i < 12; i++) {
            if (i == top) continue;
            int dist = Math.min(Math.abs(i - top), 12 - Math.abs(i - top));
            if (dist < 2) continue;   // need a clearly different hue (>= ~45 deg)
            if (wsum[i] < wsum[top] * 0.12) continue;
            if (second < 0 || wsum[i] > wsum[second]) second = i;
        }
        float hTop = (float) (hsum[top] / wsum[top]);
        float sTop = (float) (ssum[top] / wsum[top]);
        float hA, hC;
        if (second >= 0) {
            float hSec = (float) (hsum[second] / wsum[second]);
            // order hues ascending (short way round) so red -> gold, teal -> cyan
            float d = ((hSec - hTop) % 360f + 360f) % 360f;
            if (d <= 180f) { hA = hTop; hC = hTop + d; } else { hA = hSec; hC = hSec + (360f - d); }
        } else { hA = hTop - 18f; hC = hTop + 18f; }
        float hMid = (hA + hC) / 2f;
        int barA = Color.HSVToColor(new float[]{(hA + 360f) % 360f, Math.max(0.72f, Math.min(0.95f, sTop)), 0.85f});
        int barB = Color.HSVToColor(new float[]{(hMid + 360f) % 360f, Math.max(0.55f, Math.min(0.85f, sTop)), 0.98f});
        int barC = Color.HSVToColor(new float[]{(hC + 360f) % 360f, Math.max(0.72f, Math.min(0.95f, sTop)), 0.90f});
        int tint = Color.HSVToColor(new float[]{(hMid + 360f) % 360f, 0.38f, 0.97f});
        return new int[]{barA, barB, barC, tint};
    }

    File centerFile() {"""),
    # background: Clasic uses its smooth blur stretched full-screen
    ("    LinearGradient gamFade, gamTop, gamBot; int gamH = -1; float gamCh = -1;   // 200 Gambar fades",
     "    LinearGradient gamFade, gamTop, gamBot; int gamH = -1; float gamCh = -1;   // 200 Gambar fades\n"
     "    LinearGradient gamShade; int gamShadeA;   // 202 palette shade over the Clasic blur\n"
     "    final RectF gamDst = new RectF();"),
    ("""        Bitmap b = blur;
        if (b != null) {""",
     """        Bitmap b = blur;
        if (layout == Nv145PlPure.LAYOUT_GAMBAR && gamBlur != null) {
            // 202: smooth Clasic blur stretched over the whole screen (no blobs)
            gamDst.set(0, 0, w, h);
            bgP.setShader(null);
            bgP.setAlpha(255);
            c.drawBitmap(gamBlur, null, gamDst, bgP);
        } else if (b != null) {"""),
    # palette shade + softer black scrim in the Gambar block
    ("""            if (gamH != h) {
                gamH = h;
                gamTop = new LinearGradient(0, 0, 0, h * 0.20f,
                        0x4D000000, 0x00000000, Shader.TileMode.CLAMP);
                gamBot = new LinearGradient(0, h * 0.52f, 0, h,
                        0x00000000, 0x59000000, Shader.TileMode.CLAMP);
            }
            scP.setShader(gamTop);
            c.drawRect(0, 0, w, h * 0.20f, scP);
            scP.setShader(gamBot);
            c.drawRect(0, h * 0.52f, w, h, scP);
            scP.setShader(null);""",
     """            if (gamH != h) {
                gamH = h;
                gamTop = new LinearGradient(0, 0, 0, h * 0.20f,
                        0x4D000000, 0x00000000, Shader.TileMode.CLAMP);
                gamBot = new LinearGradient(0, h * 0.52f, 0, h,
                        0x00000000, 0x40000000, Shader.TileMode.CLAMP);   // 202: softer, colour shows
                gamShade = null;
            }
            if (gamShade == null || gamShadeA != gamA) {
                gamShadeA = gamA;
                int dk = Color.rgb(Color.red(gamA) * 45 / 100, Color.green(gamA) * 45 / 100,
                        Color.blue(gamA) * 45 / 100);
                gamShade = new LinearGradient(0, h * 0.40f, 0, h,
                        0x00000000, (dk & 0x00FFFFFF) | 0x66000000, Shader.TileMode.CLAMP);
            }
            scP.setShader(gamShade);   // 202: bottom colour follows the cover
            c.drawRect(0, h * 0.40f, w, h, scP);
            scP.setShader(gamTop);
            c.drawRect(0, 0, w, h * 0.20f, scP);
            scP.setShader(gamBot);
            c.drawRect(0, h * 0.52f, w, h, scP);
            scP.setShader(null);"""),
    # drawGambar colours
    ('            text(c, fit(now.artist, dp(17), tw, false), pad, yArtist, dp(17), 0xCCFFFFFF, false, Paint.Align.LEFT);',
     '            text(c, fit(now.artist, dp(17), tw, false), pad, yArtist, dp(17),\n'
     '                    (gamTint & 0x00FFFFFF) | 0xE6000000, false, Paint.Align.LEFT);   // 202: artist = pale cover tint'),
    ("""            if (barGrad == null || barGradAccent != accent || barGradW != w) {
                barGradAccent = accent; barGradW = w;
                barGrad = new LinearGradient(pad, 0, w - pad, 0,
                        new int[]{accent, accentOn(), lighter(accentOn())},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }""",
     """            if (barGrad == null || barGradAccent != (gamA ^ gamB ^ gamC) || barGradW != w) {
                barGradAccent = gamA ^ gamB ^ gamC; barGradW = w;
                // 202: vivid cover palette (red->gold / teal->cyan), not the average
                barGrad = new LinearGradient(pad, 0, w - pad, 0,
                        new int[]{gamA, gamB, gamC},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }"""),
    ("""            barRect.set(pad, yProg - dp(2.5f), w - pad, yProg + dp(2.5f));
            p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0x33FFFFFF);""",
     """            barRect.set(pad, yProg - dp(2.5f), w - pad, yProg + dp(2.5f));
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            p.setColor((gamTint & 0x00FFFFFF) | 0x40000000);   // 202: tinted track"""),
    ("""            text(c, Nv145PlPure.time(curMs), pad, yTimes, dp(12.5f), accentOn(), false, Paint.Align.LEFT);
            text(c, "-" + Nv145PlPure.time(Math.max(0, now.dur - curMs)), w - pad, yTimes, dp(12.5f),
                    accentOn(), false, Paint.Align.RIGHT);""",
     """            text(c, Nv145PlPure.time(curMs), pad, yTimes, dp(12.5f), gamTint, false, Paint.Align.LEFT);   // 202
            text(c, "-" + Nv145PlPure.time(Math.max(0, now.dur - curMs)), w - pad, yTimes, dp(12.5f),
                    gamTint, false, Paint.Align.RIGHT);"""),
    ("""            icon(c, "spk_lo", pad + dp(2), volY, dp(17), 0xB3FFFFFF);
            icon(c, "spk_hi", w - pad - dp(2), volY, dp(19), accentOn());
            volTrack.set(pad + dp(30), volY - dp(2.5f), w - pad - dp(30), volY + dp(2.5f));
            p.setColor(0x33FFFFFF);""",
     """            icon(c, "spk_lo", pad + dp(2), volY, dp(17), (gamTint & 0x00FFFFFF) | 0xB3000000);   // 202
            icon(c, "spk_hi", w - pad - dp(2), volY, dp(19), gamB);
            volTrack.set(pad + dp(30), volY - dp(2.5f), w - pad - dp(30), volY + dp(2.5f));
            p.setColor((gamTint & 0x00FFFFFF) | 0x40000000);"""),
    ("""            icon(c, "lyricq", w * 0.20f, iconCy, dp(27), lyricsOpen ? accentOn() : 0xD9FFFFFF);
            hit("lyrics", w * 0.20f, iconCy, dp(28));
            icon(c, "list", w * 0.80f, iconCy, dp(27), accentOn());""",
     """            icon(c, "lyricq", w * 0.20f, iconCy, dp(27), lyricsOpen ? 0xFFFFFFFF : gamTint);   // 202
            hit("lyrics", w * 0.20f, iconCy, dp(28));
            icon(c, "list", w * 0.80f, iconCy, dp(27), gamTint);"""),
    ("""            text(c, fit(dev, dp(13), w - dp(80), false), w / 2f, labelY, dp(13),
                    0xB3FFFFFF, false, Paint.Align.CENTER);""",
     """            text(c, fit(dev, dp(13), w - dp(80), false), w / 2f, labelY, dp(13),
                    (gamTint & 0x00FFFFFF) | 0xCC000000, false, Paint.Align.CENTER);   // 202"""),
])

# ---- Nv145Pl: clasicShown() for the edge-wave gate
edit('Nv145Pl.java', [
    ("    static Nv145PlView view() { return VIEW.get(); }",
     "    static Nv145PlView view() { return VIEW.get(); }\n\n"
     "    /** 202: Clasic overlay is the visible player (edge waves stay off there). */\n"
     "    public static boolean clasicShown() {\n"
     "        try {\n"
     "            Nv145PlView v = VIEW.get();\n"
     "            return v != null && v.layout == Nv145PlPure.LAYOUT_GAMBAR && v.active\n"
     "                    && v.getVisibility() == android.view.View.VISIBLE && v.getAlpha() > 0.5f;\n"
     "        } catch (Throwable t) { return false; }\n"
     "    }"),
])

# ---- Nv109W: no wavy edge frame over Clasic
edit('Nv109W.java', [
    ("            if (!e.outside && NvVis.Out.shown) return true;",
     "            if (!e.outside && NvVis.Out.shown) return true;\n"
     "            if (!e.outside && Nv145Pl.clasicShown()) return true;   // 202: clean Clasic, no edge frame"),
])

# ---- Nv149CastUi: Cast icon in the Clasic row takes the cover tint
edit('Nv149CastUi.java', [
    ("            int col = on ? TEAL : 0xF2FFFFFF;",
     "            int col = on ? TEAL : 0xF2FFFFFF;\n"
     "            if (gambar && !on) {   // 202: cover tint like the rest of the row\n"
     "                try { Nv145PlView pv = Nv145Pl.view(); if (pv != null) col = pv.gamTint; } catch (Throwable ignored) {}\n"
     "            }"),
])

# ---- Efisien unlock (14:09): Clasic selectable in Efisien, saved choice kept
edit('Nv176PlayerPure.java', [
    ("        return efisienLocked ? Nv147PtPure.VIEW_VINYL : Nv147PtPure.view(rawView);   // 197: Efisien locks Piringan",
     "        return Nv147PtPure.view(rawView);   // 202: Efisien no longer locks Clasic (legacy Video lock removed)"),
])
edit('Nv147Pt.java', [
    ("""    static int nativeKind() {
        if (Nv159Set.locked()) return -1;   // 197: Efisien locks to Piringan, no pill
        return Nv147PtPure.KIND_THREE;
    }""",
     """    static int nativeKind() {
        return Nv147PtPure.KIND_THREE;   // 202: pill Piringan|Clasic also in Efisien
    }"""),
])
print('done')
