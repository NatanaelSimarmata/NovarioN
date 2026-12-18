#!/usr/bin/env python3
"""203 (Nova 2026-12-15 14:16): third player mode Kartu, pill Kartu|Piringan|Clasic.
Layout D chosen by Nova ("D + air beserta kabutnya ada animasi = perfect",
"harus bener-bener mirip"): tilted 3D cover card floating over animated water
reflection (moving ripples) + animated mist around the card bottom, cover
palette colours, title/artist, heart/moon/chord/... row, one lyric line,
gradient progress, big transport with shuffle/repeat flanking, volume slider,
bottom bar lyrics | Cast (HP ini) | queue. Animation cheap: phase advances
only while playing and not Efisien (Efisien: Kartu selectable, water/mist
still, 4 fps redraw); stops when paused/invisible via the Face anim gate.
Saved state includes Kartu; legacy Video migration untouched. Back one-press
(patch201) covers Kartu via the same overlay path. Run once on build-1.15f."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK203', name)

# ---- pure logic: VIEW_KARTU, 3-segment pill Kartu|Piringan|Clasic
edit('Nv145PlPure.java', [
    ("    public static final int LAYOUT_NONE = 0, LAYOUT_VINYL = 1, LAYOUT_LAND = 2, LAYOUT_GAMBAR = 3;",
     "    public static final int LAYOUT_NONE = 0, LAYOUT_VINYL = 1, LAYOUT_LAND = 2, LAYOUT_GAMBAR = 3, LAYOUT_KARTU = 4;   // 203"),
])
edit('Nv147PtPure.java', [
    ("    public static final int VIEW_AUDIO = 0, VIEW_VINYL = 1, VIEW_GAMBAR = 2;   // 197",
     "    public static final int VIEW_AUDIO = 0, VIEW_VINYL = 1, VIEW_GAMBAR = 2, VIEW_KARTU = 3;   // 197, 203 Kartu"),
    ("    public static int view(int raw) { return raw == VIEW_GAMBAR ? VIEW_GAMBAR : VIEW_VINYL; }",
     "    public static int view(int raw) { return raw == VIEW_GAMBAR || raw == VIEW_KARTU ? raw : VIEW_VINYL; }   // 203"),
    ("    public static int segs(int kind) { return 2; }   // 197",
     "    public static int segs(int kind) { return 3; }   // 203 Kartu|Piringan|Clasic"),
    ("    public static int dispSel(int kind, int origIdx, int view) { return view(view) == VIEW_GAMBAR ? 1 : 0; }   // 197",
     "    public static int dispSel(int kind, int origIdx, int view) {   // 203: 0 Kartu, 1 Piringan, 2 Clasic\n"
     "        int v = view(view);\n"
     "        return v == VIEW_KARTU ? 0 : v == VIEW_GAMBAR ? 2 : 1;\n"
     "    }"),
    ("    public static int vinylIdx(int kind) { return 0; }",
     "    public static int vinylIdx(int kind) { return 1; }   // 203: Piringan is the middle segment"),
    ("    public static float width(int kind, float base) { return kind == KIND_TWO ? base * 0.62f : base; }",
     "    public static float width(int kind, float base) { return 252f; }   // 203: three segments"),
    ("        return new int[]{disp == 1 ? VIEW_GAMBAR : VIEW_VINYL, videoMode ? ORIG_AUDIO : -1};",
     "        return new int[]{disp == 0 ? VIEW_KARTU : disp == 2 ? VIEW_GAMBAR : VIEW_VINYL,   // 203\n"
     "                videoMode ? ORIG_AUDIO : -1};"),
    ("""    public static int layoutView(int effStyle, boolean landscape, boolean landscapeOn, int view) {
        if (!landscape && view(view) == VIEW_GAMBAR) return Nv145PlPure.LAYOUT_GAMBAR;""",
     """    public static int layoutView(int effStyle, boolean landscape, boolean landscapeOn, int view) {
        if (!landscape && view(view) == VIEW_KARTU) return Nv145PlPure.LAYOUT_KARTU;   // 203
        if (!landscape && view(view) == VIEW_GAMBAR) return Nv145PlPure.LAYOUT_GAMBAR;"""),
    ("""    public static String[] labels(int kind, String audio, String gambar, String vinyl) {
        return new String[]{vinyl, gambar};   // 197: Piringan | Gambar
    }""",
     """    public static String[] labels(int kind, String kartu, String gambar, String vinyl) {
        return new String[]{kartu, vinyl, gambar};   // 203: Kartu | Piringan | Clasic
    }"""),
    ("    public static int code(int kind, int view) { return kind * 2 + view(view); }",
     "    public static int code(int kind, int view) { return kind * 4 + view(view); }   // 203"),
    ("    public static int codeKind(int code) { int k = code / 2; return k < 0 || k > 2 ? KIND_ORIG : k; }",
     "    public static int codeKind(int code) { int k = code / 4; return k < 0 || k > 2 ? KIND_ORIG : k; }   // 203"),
    ("    public static int codeView(int code) { int v = code % 2; return v == 0 ? VIEW_VINYL : VIEW_GAMBAR; }   // 197",
     "    public static int codeView(int code) { int v = code % 4; return v == 2 ? VIEW_GAMBAR : v == 3 ? VIEW_KARTU : VIEW_VINYL; }   // 203"),
])
edit('Nv147Pt.java', [
    ('        Nv105T.p("pt147_gambar", "Clasic", "Clasic", "Clasic", "Clasic", "Clasic", "Clasic");   // 197, renamed Clasic (Nova 2026-12-15 13:51, exact spelling)',
     '        Nv105T.p("pt147_gambar", "Clasic", "Clasic", "Clasic", "Clasic", "Clasic", "Clasic");   // 197, renamed Clasic (Nova 2026-12-15 13:51, exact spelling)\n'
     '        Nv105T.p("pt147_kartu", "Card", "Kartu", "Carte", "Kártya", "カード", "卡片");   // 203'),
    ('            String[] l = Nv147PtPure.labels(k, String.valueOf(orig.get(0)), t("pt147_gambar"), vinylLabel());   // 197',
     '            String[] l = Nv147PtPure.labels(k, t("pt147_kartu"), t("pt147_gambar"), vinylLabel());   // 203'),
    ('        return Nv147PtPure.labels(kind, "", t("pt147_gambar"), t("pt147_vinyl"));   // 197: Piringan | Gambar',
     '        return Nv147PtPure.labels(kind, t("pt147_kartu"), t("pt147_gambar"), t("pt147_vinyl"));   // 203: Kartu | Piringan | Clasic'),
])

# ---- Cast bottom-centre also in Kartu; edge waves off in Kartu too
edit('Nv149CastUi.java', [
    ("        boolean gambar = overlay && v.layout == Nv145PlPure.LAYOUT_GAMBAR;   // 197: bottom-centre door",
     "        boolean gambar = overlay && (v.layout == Nv145PlPure.LAYOUT_GAMBAR\n"
     "                || v.layout == Nv145PlPure.LAYOUT_KARTU);   // 197/203: bottom-centre door"),
])
edit('Nv145Pl.java', [
    ("            return v != null && v.layout == Nv145PlPure.LAYOUT_GAMBAR && v.active",
     "            return v != null && (v.layout == Nv145PlPure.LAYOUT_GAMBAR\n"
     "                    || v.layout == Nv145PlPure.LAYOUT_KARTU) && v.active   // 203"),
])

# ---- Nv145PlView: Kartu background, dispatch, anim gate, touch, drawKartu
edit('Nv145PlView.java', [
    # background blur for Kartu too, darker
    ("        if (layout == Nv145PlPure.LAYOUT_GAMBAR && gamBlur != null) {",
     "        if ((layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU) && gamBlur != null) {   // 203"),
    ("        if (layout == Nv145PlPure.LAYOUT_GAMBAR) {\n            // 200 Gambar",
     "        if (layout == Nv145PlPure.LAYOUT_KARTU) {\n"
     "            // 203 Kartu: dark cover-colour backdrop (card + water drawn by Face)\n"
     "            scP.setShader(null);\n"
     "            scP.setColor(0x73000000);\n"
     "            c.drawRect(0, 0, w, h, scP);\n"
     "        } else if (layout == Nv145PlPure.LAYOUT_GAMBAR) {\n            // 200 Gambar"),
    # dispatch + anim gate
    ("            else if (layout == Nv145PlPure.LAYOUT_GAMBAR) drawGambar(c, dt);",
     "            else if (layout == Nv145PlPure.LAYOUT_GAMBAR) drawGambar(c, dt);\n"
     "            else if (layout == Nv145PlPure.LAYOUT_KARTU) drawKartu(c, dt);   // 203"),
    ("""            boolean anim = active && !Nv189BPure.freezeFace(Nv145Pl.following, Nv145Pl.dragging)
                    && ((!efisien && Nv145PlPure.spinning(spinV, now.playing)) || lyricsVisible() || tmode == T_SEEK || (quickOn && now.playing)
                    );""",
     """            boolean anim = active && !Nv189BPure.freezeFace(Nv145Pl.following, Nv145Pl.dragging)
                    && ((!efisien && Nv145PlPure.spinning(spinV, now.playing)) || lyricsVisible() || tmode == T_SEEK || (quickOn && now.playing)
                    // 203: Kartu water/mist animate while playing (Efisien: 4 fps stepped, phase frozen);
                    // Clasic/Kartu progress keeps stepping in Efisien too
                    || (now.playing && (layout == Nv145PlPure.LAYOUT_KARTU || layout == Nv145PlPure.LAYOUT_GAMBAR))
                    );"""),
    # touch: horizontal seek/volume in Kartu
    ("                    else if ((layout == Nv145PlPure.LAYOUT_LAND || layout == Nv145PlPure.LAYOUT_GAMBAR)",
     "                    else if ((layout == Nv145PlPure.LAYOUT_LAND || layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU)   // 203"),
    ("                    else if (vt2.contains(x, y)) { tmode = T_VOL; setVol(layout == Nv145PlPure.LAYOUT_GAMBAR",
     "                    else if (vt2.contains(x, y)) { tmode = T_VOL; setVol(layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU   // 203"),
    ("                    else if (tmode == T_VOL) { setVol(layout == Nv145PlPure.LAYOUT_GAMBAR",
     "                    else if (tmode == T_VOL) { setVol(layout == Nv145PlPure.LAYOUT_GAMBAR || layout == Nv145PlPure.LAYOUT_KARTU   // 203"),
])

# drawKartu appended after drawGambar (before landscape section)
p = os.path.join(NV, 'Nv145PlView.java'); s = open(p).read()
anchor = "        // -------------------------------------------------------------- landscape\n"
assert anchor in s and 'void drawKartu' not in s
kartu = '''        // -------------------------------------------------------------- 203 Kartu (layout D, own code)
        float kartuPhase;   // water/mist animation phase (frozen in Efisien / paused)
        final Path kartuQuad = new Path(), kartuRipple = new Path();
        final Matrix kartuM = new Matrix(), kartuMistM = new Matrix();
        RadialGradient kartuMist; int kartuMistTint;
        LinearGradient kartuRefl; float kartuReflY = -1f, kartuReflH = -1f;

        void drawKartu(Canvas c, long dt) {
            float w = getWidth(), h = getHeight();
            placeVideo(0, 0, 0, false);
            float pad = dp(24);
            boolean animate = now.playing && !Nv157Mode.efisien();   // 203: Efisien = still water/mist
            if (animate) kartuPhase += Math.min(dt, 50) * 0.0016f;
            float ph = kartuPhase;
            // handle + Playing from + pill (Kartu | Piringan | Clasic)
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
            if (pk >= 0) drawModePill(c, pk, w / 2f, top + dp(62), w - dp(48), dt);
            // bottom block measured from photo D (title ~63% H, artist 67%,
            // lyric 70%, progress 73%, transport 80%, volume 88%, bar 92-98%)
            float B = h - insetB;
            float labelY = B - dp(40);
            float iconCy = B - dp(82);          // Cast centre matches Nv149CastUi
            float volY = B - dp(132);
            float yTransport = B - dp(198);
            float yProg = B - dp(262);
            float yLyric = B - dp(290);
            float yArtist = B - dp(320);
            float yTitle = B - dp(348);
            // ---- 3D card: tilted perspective quad, floating (gentle bob)
            float cardTop = top + dp(96);
            float cardBot = yTitle - dp(78);
            float cardH = Math.max(dp(120), cardBot - cardTop);
            float cardW = Math.min(w - dp(64), cardH * 1.22f);
            float cardX = (w - cardW) / 2f;
            float bob = animate || kartuPhase > 0 ? (float) Math.sin(ph * 0.9f) * dp(3) : 0f;
            float cy0 = cardTop + bob, cy1 = cy0 + cardH;
            // quad corners TL TR BR BL (top edge recedes right, left edge slants)
            float[] q = {cardX + dp(20), cy0 + dp(16), cardX + cardW - dp(4), cy0,
                    cardX + cardW - dp(22), cy1, cardX, cy1 - dp(12)};
            // mist behind/around card bottom (animated drift, cover tint)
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
            p.setShader(null);
            // water reflection: flipped card strip under the card, fading down
            float reflH = Math.min(dp(58), yTitle - dp(30) - cy1);
            if (cover != null && reflH > dp(14)) {
                int sc = c.save();
                c.clipRect(cardX - dp(10), cy1 + dp(2), cardX + cardW + dp(10), cy1 + reflH);
                c.translate(0, 2f * (cy1 + dp(2)));
                c.scale(1f, -0.42f);
                kartuM.reset();
                float cs = cardW / (float) cover.getWidth();
                kartuM.setScale(cs, cs);
                kartuM.postTranslate(cardX, cy1 - cover.getHeight() * cs + dp(2));
                bgP.setShader(null); bgP.setAlpha(120);
                c.drawBitmap(cover, kartuM, bgP);
                bgP.setAlpha(255);
                c.restoreToCount(sc);
                if (kartuRefl == null || kartuReflY != cy1 || kartuReflH != reflH) {
                    kartuReflY = cy1; kartuReflH = reflH;
                    kartuRefl = new LinearGradient(0, cy1, 0, cy1 + reflH,
                            0x00000000, 0xD9000000, Shader.TileMode.CLAMP);
                }
                scP.setShader(kartuRefl);
                c.drawRect(cardX - dp(10), cy1, cardX + cardW + dp(10), cy1 + reflH, scP);
                scP.setShader(null);
                // animated ripples: thin sine strokes drifting over the reflection
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 13; i++) {
                    float ry = cy1 + dp(5) + i * (reflH - dp(8)) / 12f;
                    float amp = dp(1.6f) + i * dp(0.14f);
                    float a = 0.16f + 0.30f * (0.5f + 0.5f * (float) Math.sin(ph * 2.1f - i * 0.85f));
                    p.setStrokeWidth(dp(1.1f));
                    p.setColor((gamB & 0x00FFFFFF) | ((int) (a * 255) << 24));
                    kartuRipple.rewind();
                    float x0 = cardX + dp(6), x1 = cardX + cardW - dp(6);
                    for (float x = x0; x <= x1; x += dp(14)) {
                        float yy = ry + (float) Math.sin(x / dp(38) + ph * 3.2f + i * 1.3f) * amp;
                        if (x == x0) kartuRipple.moveTo(x, yy); else kartuRipple.lineTo(x, yy);
                    }
                    c.drawPath(kartuRipple, p);
                }
                p.setStrokeCap(Paint.Cap.BUTT);
                p.setStyle(Paint.Style.FILL);
            }
            // card depth edge + glow, then the cover inside the quad
            kartuQuad.rewind();
            kartuQuad.moveTo(q[0] + dp(9), q[1] + dp(7));
            kartuQuad.lineTo(q[2] + dp(9), q[3] + dp(7));
            kartuQuad.lineTo(q[4] + dp(9), q[5] + dp(7));
            kartuQuad.lineTo(q[6] + dp(9), q[7] + dp(7));
            kartuQuad.close();
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            p.setColor((gamA & 0x00FFFFFF) | 0xB3000000);
            c.drawPath(kartuQuad, p);
            kartuQuad.rewind();
            kartuQuad.moveTo(q[0], q[1]); kartuQuad.lineTo(q[2], q[3]);
            kartuQuad.lineTo(q[4], q[5]); kartuQuad.lineTo(q[6], q[7]);
            kartuQuad.close();
            if (cover != null) {
                int sc = c.save();
                c.clipPath(kartuQuad);
                kartuM.reset();
                float[] src = {0, 0, cover.getWidth(), 0, cover.getWidth(), cover.getHeight(), 0, cover.getHeight()};
                kartuM.setPolyToPoly(src, 0, q, 0, 4);
                bgP.setShader(null); bgP.setAlpha(255);
                c.drawBitmap(cover, kartuM, bgP);
                c.restoreToCount(sc);
            } else {
                p.setColor((gamA & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(5));
            p.setColor((gamB & 0x00FFFFFF) | 0x40000000);
            c.drawPath(kartuQuad, p);
            p.setStrokeWidth(dp(1.6f));
            p.setColor((gamB & 0x00FFFFFF) | 0xCC000000);
            c.drawPath(kartuQuad, p);
            p.setStyle(Paint.Style.FILL);
            // ---- title + artist (tint) left; heart/moon/chord/... row right
            float tw = w - pad - dp(150);
            text(c, fit(now.title, dp(27), w - pad * 2, true), pad, yTitle, dp(27), 0xFFFFFFFF, true, Paint.Align.LEFT);
            String art = now.artist;
            try { if (from != null) art = art + " \\u2022 " + from; } catch (Throwable ignored) {}
            text(c, fit(art, dp(15.5f), tw, false), pad, yArtist, dp(15.5f),
                    (gamTint & 0x00FFFFFF) | 0xE6000000, false, Paint.Align.LEFT);
            float ry = yArtist - dp(5);
            float mx = w - dp(40);
            glassCircle(c, mx, ry, dp(16));
            icon(c, "moreh", mx, ry, dp(17), 0xF2FFFFFF);
            hit("more", mx, ry, dp(23));
            drawChordLogo(c, mx - dp(42), ry);
            icon(c, "moon", mx - dp(80), ry, dp(19), 0xFFC4B5FD);
            hit("ambient", mx - dp(80), ry, dp(22));
            icon(c, now.liked ? "heart_on" : "heart", mx - dp(114), ry, dp(20),
                    now.liked ? 0xFFFF4D6D : gamTint);
            hit("heart", mx - dp(114), ry, dp(22));
            // one lyric line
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
            text(c, fit(line, dp(14.5f), w - pad * 2, false), pad, yLyric, dp(14.5f),
                    (gamTint & 0x00FFFFFF) | 0xD9000000, false, Paint.Align.LEFT);
            hitRect("lyrics", pad - dp(8), yLyric - dp(26), w - pad, yLyric + dp(10));
            // progress gradient with times at both ends + knob (photo D)
            if (barGrad == null || barGradAccent != (gamA ^ gamB ^ gamC) || barGradW != w) {
                barGradAccent = gamA ^ gamB ^ gamC; barGradW = w;
                barGrad = new LinearGradient(pad, 0, w - pad, 0,
                        new int[]{gamA, gamB, gamC}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }
            float f = seekF >= 0 ? seekF : (now.dur > 0 ? pos() / (float) now.dur : 0f);
            f = Nv145PlPure.clamp01(f);
            barRect.set(pad + dp(46), yProg - dp(2.5f), w - pad - dp(46), yProg + dp(2.5f));
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            p.setColor((gamTint & 0x00FFFFFF) | 0x40000000);
            c.drawRoundRect(barRect, dp(3), dp(3), p);
            tmpR.set(barRect.left, barRect.top, barRect.left + barRect.width() * f, barRect.bottom);
            p.setShader(barGrad);
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            p.setShader(null);
            p.setColor(gamB);
            c.drawCircle(barRect.left + barRect.width() * f, yProg, dp(7), p);
            try { Nv149Ab.drawBarRegion(c, barRect, now.id, now.dur, p, d); } catch (Throwable ignored) {}
            long curMs = (long) (f * now.dur);
            text(c, Nv145PlPure.time(curMs), pad, yProg + dp(5), dp(12.5f), gamTint, false, Paint.Align.LEFT);
            text(c, Nv145PlPure.time(now.dur), w - pad, yProg + dp(5), dp(12.5f), gamTint, false, Paint.Align.RIGHT);
            // transport: shuffle | prev | big play circle | next | repeat (photo D)
            icon(c, "shuffle", pad + dp(8), yTransport, dp(22), now.shuffle ? gamB : gamTint);
            hit("shuffle", pad + dp(8), yTransport, dp(24));
            if (now.shuffle) { p.setColor(gamB); c.drawCircle(pad + dp(8), yTransport + dp(17), dp(2), p); }
            glassCircle(c, w * 0.27f, yTransport, dp(31));
            icon(c, "prev", w * 0.27f, yTransport, dp(34), 0xFFFFFFFF);
            hit("prev", w * 0.27f, yTransport, dp(36));
            p.setShader(barGrad);
            c.drawCircle(w / 2f, yTransport, dp(35), p);
            p.setShader(null);
            icon(c, now.playing ? "pause" : "play", w / 2f, yTransport, dp(36), 0xFF201409);
            hit("play", w / 2f, yTransport, dp(40));
            glassCircle(c, w * 0.73f, yTransport, dp(31));
            icon(c, "next", w * 0.73f, yTransport, dp(34), 0xFFFFFFFF);
            hit("next", w * 0.73f, yTransport, dp(36));
            icon(c, now.repeat == 1 ? "repeat1" : "repeat", w - pad - dp(8), yTransport, dp(22),
                    now.repeat != 0 ? gamB : gamTint);
            hit("repeat", w - pad - dp(8), yTransport, dp(24));
            if (now.repeat != 0) { p.setColor(gamB); c.drawCircle(w - pad - dp(8), yTransport + dp(17), dp(2), p); }
            // volume slider with speaker ends
            icon(c, "spk_lo", pad + dp(2), volY, dp(17), (gamTint & 0x00FFFFFF) | 0xB3000000);
            icon(c, "spk_hi", w - pad - dp(2), volY, dp(19), gamB);
            volTrack.set(pad + dp(30), volY - dp(2.5f), w - pad - dp(30), volY + dp(2.5f));
            p.setColor((gamTint & 0x00FFFFFF) | 0x40000000);
            c.drawRoundRect(volTrack, dp(3), dp(3), p);
            tmpR.set(volTrack.left, volTrack.top,
                    volTrack.left + volTrack.width() * volFrac(), volTrack.bottom);
            p.setShader(barGrad);
            c.drawRoundRect(tmpR, dp(3), dp(3), p);
            p.setShader(null);
            p.setColor(gamB);
            c.drawCircle(volTrack.left + volTrack.width() * volFrac(), volY, dp(6), p);
            // bottom bar: lyrics | Cast (Nv149CastUi centre) | queue, with labels
            tmpR.set(dp(14), B - dp(112), w - dp(14), B - dp(14));
            glass(c, tmpR, dp(20), 0x59000000);
            icon(c, "lyricq", w * 0.20f, iconCy, dp(26), lyricsOpen ? 0xFFFFFFFF : gamTint);
            hit("lyrics", w * 0.20f, iconCy, dp(28));
            text(c, t("pl145_lyrics"), w * 0.20f, labelY, dp(12.5f), gamTint, false, Paint.Align.CENTER);
            icon(c, "list", w * 0.80f, iconCy, dp(26), gamTint);
            hit("queue", w * 0.80f, iconCy, dp(28));
            text(c, t("pl145_queue"), w * 0.80f, labelY, dp(12.5f), gamTint, false, Paint.Align.CENTER);
            String dev = Nv149Cast.ready() && Nv149Cast.devName().length() > 0
                    ? Nv149Cast.devName() : Nv147Pt.t("pt147_phone");
            text(c, fit(dev, dp(12.5f), w - dp(80), false), w / 2f, labelY, dp(12.5f),
                    gamTint, false, Paint.Align.CENTER);
            if (lyricsOpen) {
                lyrRect.set(dp(14), insetT + dp(104), w - dp(14), yLyric - dp(36));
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
s = s.replace(anchor, kartu + anchor, 1)
open(p, 'w').write(s); print('OK203 drawKartu')
print('done')
