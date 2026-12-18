#!/usr/bin/env python3
"""198: Gambar mode drawing (BitChord-like layout, own Canvas code) + touch.
Cover fullscreen fading into cover-colour blur; Playing from (album, if any);
title/artist + ...; one lyric line; coloured progress + times; big transport;
volume slider; lyrics | Cast (Nv149CastUi bottom-centre) | queue + device label.
No Best Part pill (NovarioN has no real best-part data)."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
p = os.path.join(NV, 'Nv145PlView.java')
s = open(p).read()

# parent onDraw: sharp cover on top fading into the blur for Gambar
old = """        if (layout == Nv145PlPure.LAYOUT_LAND) {
            scP.setShader(null);
            scP.setColor(0x99000000);
            c.drawRect(0, 0, w, h, scP);
        } else {"""
new = """        if (layout == Nv145PlPure.LAYOUT_GAMBAR) {
            // 197 Gambar: sharp cover fullscreen on top, fading by gradient
            // into the cover-colour blur below (reference layout).
            Bitmap cv = cover;
            if (cv != null) {
                float cs = Math.max(w / (float) cv.getWidth(), (h * 0.66f) / cv.getHeight());
                bgM.reset();
                bgM.setScale(cs, cs);
                bgM.postTranslate((w - cv.getWidth() * cs) / 2f, 0f);
                bgP.setShader(null);
                bgP.setAlpha(255);
                c.save();
                c.clipRect(0, 0, w, h * 0.66f);
                c.drawBitmap(cv, bgM, bgP);
                c.restore();
            }
            if (vidGrad == null || vidGradH != h) {
                vidGradH = h;
                vidGrad = new LinearGradient(0, h * 0.30f, 0, h * 0.72f,
                        new int[]{0x00000000, 0x66000000, 0xD9000000},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }
            scP.setShader(vidGrad);
            c.drawRect(0, 0, w, h, scP);
            scP.setShader(null);
        } else if (layout == Nv145PlPure.LAYOUT_LAND) {
            scP.setShader(null);
            scP.setColor(0x99000000);
            c.drawRect(0, 0, w, h, scP);
        } else {"""
assert old in s; s = s.replace(old, new, 1)

# face dispatch
old = """            } else if (layout == Nv145PlPure.LAYOUT_LAND) drawLand(c, dt);
            else drawVinyl(c, dt);"""
new = """            } else if (layout == Nv145PlPure.LAYOUT_LAND) drawLand(c, dt);
            else if (layout == Nv145PlPure.LAYOUT_GAMBAR) drawGambar(c, dt);
            else drawVinyl(c, dt);"""
assert old in s; s = s.replace(old, new, 1)

# touch: horizontal progress + volume in Gambar
old = """                    else if (layout == Nv145PlPure.LAYOUT_LAND
                            && expand(barRect, dp(16)).contains(x, y)) { tmode = T_SEEK; seekF = barFrac(x); }
                    else if (vt2.contains(x, y)) { tmode = T_VOL; setVol(Nv145PlPure.vFrac(y, volTrack.top, volTrack.bottom)); }"""
new = """                    else if ((layout == Nv145PlPure.LAYOUT_LAND || layout == Nv145PlPure.LAYOUT_GAMBAR)
                            && expand(barRect, dp(16)).contains(x, y)) { tmode = T_SEEK; seekF = barFrac(x); }
                    else if (vt2.contains(x, y)) { tmode = T_VOL; setVol(layout == Nv145PlPure.LAYOUT_GAMBAR
                            ? Nv145PlPure.clamp01((x - volTrack.left) / Math.max(1f, volTrack.width()))
                            : Nv145PlPure.vFrac(y, volTrack.top, volTrack.bottom)); }"""
assert old in s; s = s.replace(old, new, 1)
old = """                    else if (tmode == T_VOL) { setVol(Nv145PlPure.vFrac(y, volTrack.top, volTrack.bottom)); invalidate(); }"""
new = """                    else if (tmode == T_VOL) { setVol(layout == Nv145PlPure.LAYOUT_GAMBAR
                            ? Nv145PlPure.clamp01((x - volTrack.left) / Math.max(1f, volTrack.width()))
                            : Nv145PlPure.vFrac(y, volTrack.top, volTrack.bottom)); invalidate(); }"""
assert old in s; s = s.replace(old, new, 1)

draw = '''
        // -------------------------------------------------------------- 197 Gambar (BitChord-like, own code)
        void drawGambar(Canvas c, long dt) {
            float w = getWidth(), h = getHeight();
            placeVideo(0, 0, 0, false);
            float pad = dp(28);
            // handle + Playing from <album> (only when the data exists)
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
            if (pk >= 0) drawModePill(c, pk, w / 2f, top + dp(62), w - dp(120), dt);
            // bottom block geometry (reference proportions)
            float labelY = h - insetB - dp(46);
            float iconCy = h - insetB - dp(104);
            float volY = iconCy - dp(66);
            float yTransport = volY - dp(88);
            float yTimes = yTransport - dp(66);
            float yProg = yTimes - dp(20);
            float yLyric = yProg - dp(24);
            float yArtist = yLyric - dp(56);
            float yTitle = yArtist - dp(36);
            // title + artist left, ... circle right, heart + sleep beside it, chord logo under ...
            float tw = w - pad - dp(150);
            text(c, fit(now.title, dp(27), tw, true), pad, yTitle, dp(27), 0xFFFFFFFF, true, Paint.Align.LEFT);
            text(c, fit(now.artist, dp(20), tw, false), pad, yArtist, dp(20), 0xB3FFFFFF, false, Paint.Align.LEFT);
            float mx = w - dp(52), my = yTitle - dp(6);
            glassCircle(c, mx, my, dp(24));
            icon(c, "more", mx, my, dp(22), 0xF2FFFFFF);
            hit("more", mx, my, dp(28));
            icon(c, now.liked ? "heart_on" : "heart", mx - dp(104), my, dp(24),
                    now.liked ? 0xFFFF4D6D : 0xE6FFFFFF);
            hit("heart", mx - dp(104), my, dp(24));
            icon(c, "moon", mx - dp(56), my, dp(22), 0xFFC4B5FD);
            hit("ambient", mx - dp(56), my, dp(24));
            drawChordLogo(c, mx, my + dp(52));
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
            text(c, fit(line, dp(17), w - pad * 2, false), pad, yLyric, dp(17), 0xCCFFFFFF, false, Paint.Align.LEFT);
            hitRect("lyrics", pad - dp(8), yLyric - dp(26), w - pad, yLyric + dp(10));
            // progress: thin, cover-accent coloured, times under both ends
            float f = seekF >= 0 ? seekF : (now.dur > 0 ? pos() / (float) now.dur : 0f);
            f = Nv145PlPure.clamp01(f);
            barRect.set(pad, yProg - dp(3), w - pad, yProg + dp(3));
            p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0x40FFFFFF);
            c.drawRoundRect(barRect, dp(3), dp(3), p);
            tmpR.set(barRect.left, barRect.top, barRect.left + barRect.width() * f, barRect.bottom);
            p.setColor(accentOn());
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            try { Nv149Ab.drawBarRegion(c, barRect, now.id, now.dur, p, d); } catch (Throwable ignored) {}
            long curMs = (long) (f * now.dur);
            text(c, Nv145PlPure.time(curMs), pad, yTimes, dp(13), accentOn(), false, Paint.Align.LEFT);
            text(c, "-" + Nv145PlPure.time(Math.max(0, now.dur - curMs)), w - pad, yTimes, dp(13),
                    accentOn(), false, Paint.Align.RIGHT);
            // big transport
            icon(c, "prev", w * 0.22f, yTransport, dp(52), 0xFFFFFFFF);
            hit("prev", w * 0.22f, yTransport, dp(36));
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(58), 0xFFFFFFFF);
            hit("play", w / 2f, yTransport, dp(40));
            icon(c, "next", w * 0.78f, yTransport, dp(52), 0xFFFFFFFF);
            hit("next", w * 0.78f, yTransport, dp(36));
            // volume slider with speaker ends (minus/plus glyphs of the icon set)
            icon(c, "minus", pad + dp(4), volY, dp(18), 0xB3FFFFFF);
            icon(c, "plus", w - pad - dp(4), volY, dp(18), 0xE6FFFFFF);
            volTrack.set(pad + dp(34), volY - dp(3), w - pad - dp(34), volY + dp(3));
            p.setColor(0x40FFFFFF);
            c.drawRoundRect(volTrack, dp(3), dp(3), p);
            tmpR.set(volTrack.left, volTrack.top,
                    volTrack.left + volTrack.width() * volFrac(), volTrack.bottom);
            p.setColor(accentOn());
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            // bottom row: lyrics | Cast (Nv149CastUi view, bottom-centre) | queue + device label
            icon(c, "lyrics", w * 0.20f, iconCy, dp(30), lyricsOpen ? accentOn() : 0xD9FFFFFF);
            hit("lyrics", w * 0.20f, iconCy, dp(28));
            icon(c, "queue", w * 0.80f, iconCy, dp(30), accentOn());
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
anchor = '        // -------------------------------------------------------------- landscape\n'
assert anchor in s
s = s.replace(anchor, draw + anchor, 1)
open(p, 'w').write(s)
print('OK198 drawGambar')
