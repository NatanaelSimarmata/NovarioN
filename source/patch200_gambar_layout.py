#!/usr/bin/env python3
"""200 (Nova 2026-12-15 13:44): Gambar mode layout matched to the BitChord
reference photo (same song compared side by side; 1.15d was NOT identical).
Cover at natural width proportion fading by alpha gradient into the full-screen
cover-colour blur (no hard black edge / plain black bottom); handle + Playing
from; smaller title/artist, small horizontal ... circle; heart/moon/chord small;
thicker gradient progress + volume with speaker ends; bottom row one line
lyrics | Cast | queue with the device label BELOW the Cast icon.
Best Part pill still never faked. Run once on the build-1.15d tree."""
import os, re
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK200', name)

# ---- icons: horizontal ..., speaker small/large, quote-lyrics, plain list
edit('Nv145PlIc.java', [
    ("""            default:
                break;""",
     """            case "moreh":   // 200: horizontal ... (Gambar reference)
                fill(p);
                c.drawCircle(5.5f * u, 12 * u, 1.9f * u, p);
                c.drawCircle(12 * u, 12 * u, 1.9f * u, p);
                c.drawCircle(18.5f * u, 12 * u, 1.9f * u, p);
                break;
            case "spk_lo":   // 200: speaker, small (volume left end)
            case "spk_hi": { // 200: speaker, large with waves (volume right end)
                fill(p);
                h.moveTo(3.5f * u, 9.8f * u); h.lineTo(7.5f * u, 9.8f * u);
                h.lineTo(12.5f * u, 5.5f * u); h.lineTo(12.5f * u, 18.5f * u);
                h.lineTo(7.5f * u, 14.2f * u); h.lineTo(3.5f * u, 14.2f * u); h.close();
                c.drawPath(h, p);
                if (k.equals("spk_hi")) {
                    stroke(p, 1.8f * u);
                    c.drawArc(new RectF(11.5f * u, 8.5f * u, 18.5f * u, 15.5f * u), -55, 110, false, p);
                    c.drawArc(new RectF(11.5f * u, 5.5f * u, 21.5f * u, 18.5f * u), -55, 110, false, p);
                }
                break;
            }
            case "lyricq":   // 200: quote bubble (Gambar bottom-left, reference)
                stroke(p, 1.8f * u);
                c.drawRoundRect(new RectF(3.5f * u, 5 * u, 20.5f * u, 16.5f * u), 3 * u, 3 * u, p);
                h.moveTo(8 * u, 16.5f * u); h.lineTo(8 * u, 20.5f * u); h.lineTo(13 * u, 16.5f * u);
                c.drawPath(h, p);
                fill(p);
                c.drawCircle(9 * u, 10.8f * u, 1.5f * u, p);
                c.drawCircle(15 * u, 10.8f * u, 1.5f * u, p);
                break;
            case "list":   // 200: plain list lines (Gambar bottom-right, reference)
                stroke(p, 1.9f * u);
                c.drawLine(8.5f * u, 6 * u, 20.5f * u, 6 * u, p);
                c.drawLine(8.5f * u, 12 * u, 20.5f * u, 12 * u, p);
                c.drawLine(8.5f * u, 18 * u, 20.5f * u, 18 * u, p);
                fill(p);
                c.drawCircle(4.5f * u, 6 * u, 1.4f * u, p);
                c.drawCircle(4.5f * u, 12 * u, 1.4f * u, p);
                c.drawCircle(4.5f * u, 18 * u, 1.4f * u, p);
                break;
            default:
                break;"""),
])

# ---- background: natural-proportion cover alpha-fading into full blur
p = os.path.join(NV, 'Nv145PlView.java'); s = open(p).read()
for old, new in [
    ("import android.graphics.Path;",
     "import android.graphics.Path;\nimport android.graphics.PorterDuff;\nimport android.graphics.PorterDuffXfermode;"),
    ("    LinearGradient vidGrad; int vidGradH = -1, vidBandTop = -1;   // r33 task 4 (4C band)",
     "    LinearGradient vidGrad; int vidGradH = -1, vidBandTop = -1;   // r33 task 4 (4C band)\n"
     "    LinearGradient gamFade, gamTop, gamBot; int gamH = -1; float gamCh = -1;   // 200 Gambar fades\n"
     "    final Paint gamP = new Paint(Paint.ANTI_ALIAS_FLAG);"),
    ("            bgP.setAlpha(layout == Nv145PlPure.LAYOUT_LAND ? 120 : 235);",
     "            bgP.setAlpha(layout == Nv145PlPure.LAYOUT_LAND ? 120\n"
     "                    : layout == Nv145PlPure.LAYOUT_GAMBAR ? 255 : 235);   // 200: blur fills Gambar"),
    ("        RadialGradient labGrad; int labGradAccent; float labCx, labCy, labR = -1f;",
     "        RadialGradient labGrad; int labGradAccent; float labCx, labCy, labR = -1f;\n"
     "        LinearGradient barGrad; int barGradAccent; float barGradW = -1f;   // 200 Gambar progress/volume"),
]:
    assert old in s, old[:70]; s = s.replace(old, new, 1)

old_block = re.search(r"        if \(layout == Nv145PlPure\.LAYOUT_GAMBAR\) \{.*?\n        \} else if \(layout == Nv145PlPure\.LAYOUT_LAND\) \{",
                      s, re.S)
assert old_block, 'gambar bg block'
new_block = """        if (layout == Nv145PlPure.LAYOUT_GAMBAR) {
            // 200 Gambar (reference proportions): sharp cover at natural width
            // proportion on top, alpha-fading into the cover-colour blur that
            // fills the whole screen. No hard edge, no plain-black bottom.
            Bitmap cv = cover;
            if (cv != null) {
                float cs = w / (float) cv.getWidth();
                float ch = cv.getHeight() * cs;
                if (ch > h * 0.62f) { cs = (h * 0.62f) / cv.getHeight(); ch = h * 0.62f; }
                bgM.reset();
                bgM.setScale(cs, cs);
                bgM.postTranslate((w - cv.getWidth() * cs) / 2f, 0f);
                bgP.setShader(null);
                bgP.setAlpha(255);
                if (gamFade == null || gamCh != ch) {
                    gamCh = ch;
                    gamFade = new LinearGradient(0, ch * 0.52f, 0, ch,
                            0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
                }
                int sc = c.saveLayer(0, 0, w, ch, null);
                c.drawBitmap(cv, bgM, bgP);
                gamP.setShader(gamFade);
                gamP.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
                c.drawRect(0, 0, w, ch, gamP);
                gamP.setXfermode(null);
                gamP.setShader(null);
                c.restoreToCount(sc);
            }
            if (gamH != h) {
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
            scP.setShader(null);
        } else if (layout == Nv145PlPure.LAYOUT_LAND) {"""
s = s[:old_block.start()] + new_block + s[old_block.end():]

# ---- drawGambar: reference geometry
draw = '''        // -------------------------------------------------------------- 200 Gambar (reference proportions, own code)
        void drawGambar(Canvas c, long dt) {
            float w = getWidth(), h = getHeight();
            placeVideo(0, 0, 0, false);
            float pad = dp(26);
            // handle + Playing from <album> (only when the data exists); the
            // Piringan|Gambar pill sits neatly under it (NovarioN mode switch).
            float top = insetT + dp(10);
            p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0x99FFFFFF);
            tmpR.set(w / 2f - dp(20), top, w / 2f + dp(20), top + dp(4.5f));
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            hitRect("collapse", w / 2f - dp(60), top - dp(10), w / 2f + dp(60), top + dp(30));
            String from = null;
            try { if (now.md != null && now.md.album != null && now.md.album.title != null
                    && now.md.album.title.length() > 0) from = now.md.album.title; } catch (Throwable ignored) {}
            if (from != null)
                text(c, fit(String.format(Nv147Pt.t("pt147_from"), from), dp(13), w - dp(80), false),
                        w / 2f, top + dp(30), dp(13), 0xE6FFFFFF, false, Paint.Align.CENTER);
            int pk = Nv147Pt.nativeKind();
            if (pk >= 0) drawModePill(c, pk, w / 2f, top + dp(60), w - dp(120), dt);
            // bottom block geometry measured from the reference photo
            // (title ~52% H, lyric ~60%, progress ~63%, transport ~72%,
            // volume ~82%, bottom row ~87%, device label ~92%).
            float B = h - insetB;
            float labelY = B - dp(40);
            float iconCy = B - dp(82);
            float volY = B - dp(120);
            float yTransport = B - dp(194);
            float yTimes = B - dp(252);
            float yProg = B - dp(268);
            float yLyric = B - dp(292);
            float yArtist = B - dp(340);
            float yTitle = B - dp(366);
            // title + artist left at reference size; small horizontal ... circle
            // right, heart + sleep small beside it, chord logo small under ...
            float tw = w - pad - dp(150);
            text(c, fit(now.title, dp(22), tw, true), pad, yTitle, dp(22), 0xFFFFFFFF, true, Paint.Align.LEFT);
            text(c, fit(now.artist, dp(17), tw, false), pad, yArtist, dp(17), 0xCCFFFFFF, false, Paint.Align.LEFT);
            float mx = w - dp(43), my = yTitle - dp(7);
            glassCircle(c, mx, my, dp(17));
            icon(c, "moreh", mx, my, dp(18), 0xF2FFFFFF);
            hit("more", mx, my, dp(24));
            icon(c, now.liked ? "heart_on" : "heart", mx - dp(44), my, dp(20),
                    now.liked ? 0xFFFF4D6D : 0xE6FFFFFF);
            hit("heart", mx - dp(44), my, dp(22));
            icon(c, "moon", mx - dp(78), my, dp(19), 0xFFC4B5FD);
            hit("ambient", mx - dp(78), my, dp(22));
            drawChordLogo(c, mx, my + dp(44));
            // one running lyric line (real synced line; loading text until it exists)
            String line = null;
            try {
                Nv121Lrc.Lyrics L = lyrL;
                if (L != null && L.synced && !L.empty()) {
                    int cur = L.at(lyrPos());
                    if (cur >= 0 && L.lines.get(cur).text != null && L.lines.get(cur).text.trim().length() > 0)
                        line = L.lines.get(cur).text.trim();
                }
            } catch (Throwable ignored) {}
            if (line == null) line = Nv147Pt.t("pt147_lyrload");
            text(c, fit(line, dp(15.5f), w - pad * 2, false), pad, yLyric, dp(15.5f), 0xCCFFFFFF, false, Paint.Align.LEFT);
            hitRect("lyrics", pad - dp(8), yLyric - dp(26), w - pad, yLyric + dp(10));
            // cover-colour gradient shared by progress + volume (reference)
            if (barGrad == null || barGradAccent != accent || barGradW != w) {
                barGradAccent = accent; barGradW = w;
                barGrad = new LinearGradient(pad, 0, w - pad, 0,
                        new int[]{accent, accentOn(), lighter(accentOn())},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }
            // progress: thicker, gradient, times under both ends
            float f = seekF >= 0 ? seekF : (now.dur > 0 ? pos() / (float) now.dur : 0f);
            f = Nv145PlPure.clamp01(f);
            barRect.set(pad, yProg - dp(2.5f), w - pad, yProg + dp(2.5f));
            p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0x33FFFFFF);
            c.drawRoundRect(barRect, dp(3), dp(3), p);
            tmpR.set(barRect.left, barRect.top, barRect.left + barRect.width() * f, barRect.bottom);
            p.setShader(barGrad);
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            p.setShader(null);
            try { Nv149Ab.drawBarRegion(c, barRect, now.id, now.dur, p, d); } catch (Throwable ignored) {}
            long curMs = (long) (f * now.dur);
            text(c, Nv145PlPure.time(curMs), pad, yTimes, dp(12.5f), accentOn(), false, Paint.Align.LEFT);
            text(c, "-" + Nv145PlPure.time(Math.max(0, now.dur - curMs)), w - pad, yTimes, dp(12.5f),
                    accentOn(), false, Paint.Align.RIGHT);
            // big transport in the blur area
            icon(c, "prev", w * 0.21f, yTransport, dp(46), 0xFFFFFFFF);
            hit("prev", w * 0.21f, yTransport, dp(36));
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(52), 0xFFFFFFFF);
            hit("play", w / 2f, yTransport, dp(40));
            icon(c, "next", w * 0.79f, yTransport, dp(46), 0xFFFFFFFF);
            hit("next", w * 0.79f, yTransport, dp(36));
            // volume slider with speaker ends (small left, large right)
            icon(c, "spk_lo", pad + dp(2), volY, dp(17), 0xB3FFFFFF);
            icon(c, "spk_hi", w - pad - dp(2), volY, dp(19), accentOn());
            volTrack.set(pad + dp(30), volY - dp(2.5f), w - pad - dp(30), volY + dp(2.5f));
            p.setColor(0x33FFFFFF);
            c.drawRoundRect(volTrack, dp(3), dp(3), p);
            tmpR.set(volTrack.left, volTrack.top,
                    volTrack.left + volTrack.width() * volFrac(), volTrack.bottom);
            p.setShader(barGrad);
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            p.setShader(null);
            // bottom row, one line: lyrics | Cast (Nv149CastUi view, centre) |
            // queue; device label BELOW the Cast icon, never overlapping it
            icon(c, "lyricq", w * 0.20f, iconCy, dp(27), lyricsOpen ? accentOn() : 0xD9FFFFFF);
            hit("lyrics", w * 0.20f, iconCy, dp(28));
            icon(c, "list", w * 0.80f, iconCy, dp(27), accentOn());
            hit("queue", w * 0.80f, iconCy, dp(28));
            String dev = Nv149Cast.ready() && Nv149Cast.devName().length() > 0
                    ? Nv149Cast.devName() : Nv147Pt.t("pt147_phone");
            text(c, fit(dev, dp(13), w - dp(80), false), w / 2f, labelY, dp(13),
                    0xB3FFFFFF, false, Paint.Align.CENTER);
            if (lyricsOpen) {
                lyrRect.set(dp(14), insetT + dp(96), w - dp(14), yLyric - dp(36));
                glass(c, lyrRect, dp(22), 0xB30B0C12);
                drawLyrics(c, lyrRect, dp(21), dt);
                float xx = lyrRect.right - dp(22), yy = lyrRect.top + dp(22);
                icon(c, "close", xx, yy, dp(18), 0xCCFFFFFF);
                hit("lyrics", xx, yy, dp(22));
                float mx2 = xx - dp(40);
                icon(c, "more", mx2, yy, dp(18), 0xCCFFFFFF);
                hit("lyrmore", mx2, yy, dp(18));
            }
        }

'''
m = re.search(r"        // -+ 197 Gambar \(BitChord-like, own code\)\n        void drawGambar\(Canvas c, long dt\) \{.*?\n        \}\n\n(?=        // -+ landscape\n)", s, re.S)
assert m, 'drawGambar block'
s = s[:m.start()] + draw + s[m.end():]
open(p, 'w').write(s); print('OK200 Nv145PlView')

# ---- Cast button: same row as lyrics/queue, plain icon, label drawn below by overlay
edit('Nv149CastUi.java', [
    ("""        int insetT = 0;
        try { WindowInsets wi = content.getRootWindowInsets(); if (wi != null) insetT = wi.getSystemWindowInsetTop(); } catch (Throwable ignored) {}""",
     """        int insetT = 0, insetB = 0;
        try { WindowInsets wi = content.getRootWindowInsets(); if (wi != null) { insetT = wi.getSystemWindowInsetTop(); insetB = wi.getSystemWindowInsetBottom(); } } catch (Throwable ignored) {}"""),
    ("        int top = gambar ? decor.getHeight() - Math.round(118 * dd)",
     "        int top = gambar ? decor.getHeight() - insetB - Math.round(100 * dd)   // 200: centre on the bottom row (iconCy = B-82)"),
    ("        b.vinyl = vinyl || gambar;",
     "        b.vinyl = vinyl || gambar;\n"
     "        if (b.gambar != gambar) { b.gambar = gambar; b.requestLayout(); }   // 200: plain icon, no inner label"),
    ("        boolean vinyl;",
     "        boolean vinyl;\n        boolean gambar;   // 200"),
    ("""        String label() {
            if (Nv149Cast.state == Nv149Cast.S_READY) return Nv149Cast.devName();
            return null;
        }""",
     """        String label() {
            if (gambar) return null;   // 200: device label is drawn below the icon by the overlay
            if (Nv149Cast.state == Nv149Cast.S_READY) return Nv149Cast.devName();
            return null;
        }"""),
    ("""            // glass (same look as the vinyl overlay's round buttons)
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? 0x5A0E3B34 : 0x4D000000);
            c.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f * d);
            p.setColor(on ? 0x997FE0C8 : 0x38FFFFFF);
            c.drawRoundRect(new RectF(0.5f * d, 0.5f * d, w - 0.5f * d, h - 0.5f * d), r, r, p);
            int col = on ? TEAL : 0xF2FFFFFF;""",
     """            // glass (same look as the vinyl overlay's round buttons);
            // 200 Gambar: plain icon on the blur, like the reference row
            if (!gambar) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(on ? 0x5A0E3B34 : 0x4D000000);
                c.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1f * d);
                p.setColor(on ? 0x997FE0C8 : 0x38FFFFFF);
                c.drawRoundRect(new RectF(0.5f * d, 0.5f * d, w - 0.5f * d, h - 0.5f * d), r, r, p);
            }
            int col = on ? TEAL : 0xF2FFFFFF;"""),
    ("            icon(c, r, r, 20 * d, col, on, phase);",
     "            icon(c, r, r, (gambar ? 27 : 20) * d, col, on, phase);   // 200: match row icons"),
])
print('done')
