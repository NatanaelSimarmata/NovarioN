#!/usr/bin/env python3
"""209 (Nova 2026-12-15 15:13): Kartu card is interactive 3D — drag on the
card rotates/tilts it IN PLACE (X/Y rotation with perspective, rim light
and gloss follow the angle, water/mist stay below), card never moves from
its spot; release springs it back to the rest angle. Angle clamped so the
cover stays readable, never flips. Touch outside the card unchanged:
swipe-down minimise, buttons, lyric scroll all as before (T_KARTU only
when the finger starts on the card and lyrics panel is closed).
Works paused/Efisien (manual drag is cheap). Back 204 untouched."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK209', name)

edit('Nv145PlView.java', [
("""        static final int T_NONE = 0, T_SEEK = 1, T_VOL = 2, T_BTN = 3, T_GEST = 4, T_LYR = 5;""",
 """        static final int T_NONE = 0, T_SEEK = 1, T_VOL = 2, T_BTN = 3, T_GEST = 4, T_LYR = 5, T_KARTU = 6;   // 209"""),
# fields + rect (set every drawKartu)
("""        float kartuPhase;   // water/mist animation phase (frozen in Efisien / paused)""",
 """        float kartuPhase;   // water/mist animation phase (frozen in Efisien / paused)
        // 209 interactive 3D: drag rotates the card in place, spring back on release
        final RectF kartuRect = new RectF();
        float kartuRotX, kartuRotY, kartuTgtX, kartuTgtY;
        boolean kartuTouch;"""),
# drawKartu: spring toward target/0, perspective quad from rotation
("""            float bob = animate || kartuPhase > 0 ? (float) Math.sin(ph * 0.9f) * dp(3) : 0f;
            float cy0 = cardTop + bob, cy1 = cy0 + cardH;
            // quad corners TL TR BR BL (top edge recedes right, left edge slants)
            float[] q = {cardX + dp(20), cy0 + dp(16), cardX + cardW - dp(4), cy0,
                    cardX + cardW - dp(22), cy1, cardX, cy1 - dp(12)};""",
 """            float bob = animate || kartuPhase > 0 ? (float) Math.sin(ph * 0.9f) * dp(3) : 0f;
            float cy0 = cardTop + bob, cy1 = cy0 + cardH;
            kartuRect.set(cardX, cy0, cardX + cardW, cy1);   // 209 touch area
            // 209 spring: follow the finger while touching, ease back to rest
            float spring = kartuTouch ? 0.35f : 0.12f;
            kartuRotX += ((kartuTouch ? kartuTgtX : 0f) - kartuRotX) * spring;
            kartuRotY += ((kartuTouch ? kartuTgtY : 0f) - kartuRotY) * spring;
            if (!kartuTouch && Math.abs(kartuRotX) < 0.05f) kartuRotX = 0f;
            if (!kartuTouch && Math.abs(kartuRotY) < 0.05f) kartuRotY = 0f;
            // quad corners TL TR BR BL: rest tilt + interactive X/Y rotation
            // with perspective around the card centre (position never moves)
            float[] q = kartuQuadPts(cardX, cy0, cardW, cardH);"""),
# quad helper before drawKartu
("""        void drawKartu(Canvas c, long dt) {""",
 """        /** 209: card quad = rest tilt rotated by kartuRotX/Y (degrees,
         *  clamped by touch) with perspective; centre fixed in place. */
        float[] kartuQuadPts(float cardX, float cy0, float cardW, float cardH) {
            float cx = cardX + cardW / 2f, cy = cy0 + cardH / 2f;
            float[][] base = {{-cardW / 2f + dp(20), -cardH / 2f + dp(16)},
                    {cardW / 2f - dp(4), -cardH / 2f},
                    {cardW / 2f - dp(22), cardH / 2f},
                    {-cardW / 2f, cardH / 2f - dp(12)}};
            double ax = Math.toRadians(kartuRotX), ay = Math.toRadians(kartuRotY);
            double sx = Math.sin(ax), cxr = Math.cos(ax), sy = Math.sin(ay), cyr = Math.cos(ay);
            float focal = dp(900);
            float[] q = new float[8];
            for (int i = 0; i < 4; i++) {
                double x = base[i][0], y = base[i][1];
                double z = -x * sy;              // rotate Y
                double x2 = x * cyr;
                double y2 = y * cxr - z * sx;    // rotate X
                double z2 = y * sx + z * cxr;
                double s = focal / (focal + z2);
                q[i * 2] = cx + (float) (x2 * s);
                q[i * 2 + 1] = cy + (float) (y2 * s);
            }
            return q;
        }

        void drawKartu(Canvas c, long dt) {"""),
# rim/gloss follow angle
("""            p.setStrokeWidth(dp(2f));
            p.setColor((gamB & 0x00FFFFFF) | 0xF2000000);
            c.drawPath(kartuQuad, p);""",
 """            p.setStrokeWidth(dp(2f));
            int rimA = 200 + (int) Math.min(55, Math.abs(kartuRotY) * 2f);   // 209
            p.setColor((gamB & 0x00FFFFFF) | (rimA << 24));
            c.drawPath(kartuQuad, p);"""),
("""                LinearGradient gloss = new LinearGradient(cardX, cy0,
                        cardX + cardW, cy1, 0x2EFFFFFF, 0x00FFFFFF,
                        Shader.TileMode.CLAMP);""",
 """                float gx = kartuRotY / 28f * cardW * 0.6f;   // 209 gloss follows angle
                LinearGradient gloss = new LinearGradient(cardX + gx, cy0,
                        cardX + cardW + gx, cy1, 0x3DFFFFFF, 0x00FFFFFF,
                        Shader.TileMode.CLAMP);"""),
# anim gate keeps spring frames coming
("""                    || (now.playing && (layout == Nv145PlPure.LAYOUT_KARTU || layout == Nv145PlPure.LAYOUT_GAMBAR))
                    );""",
 """                    || (now.playing && (layout == Nv145PlPure.LAYOUT_KARTU || layout == Nv145PlPure.LAYOUT_GAMBAR))
                    || kartuTouch || kartuRotX != 0f || kartuRotY != 0f   // 209 spring back
                    );"""),
# touch: down on card -> T_KARTU; move rotates; up releases spring
("""                    else if (lyricsVisible() && lyrRect.contains(x, y)) { tmode = T_LYR; }
                    else tmode = T_GEST;""",
 """                    else if (lyricsVisible() && lyrRect.contains(x, y)) { tmode = T_LYR; }
                    else if (layout == Nv145PlPure.LAYOUT_KARTU && !lyricsOpen
                            && kartuRect.contains(x, y)) {   // 209 drag rotates card in place
                        tmode = T_KARTU; kartuTouch = true; kartuTgtX = 0f; kartuTgtY = 0f;
                    }
                    else tmode = T_GEST;"""),
("""                    else if (tmode == T_LYR) {
                        if (Math.abs(dy) > slop) { manualAt = SystemClock.uptimeMillis(); manual = manual - (e.getRawY() - lastRawY); invalidate(); }
                    }""",
 """                    else if (tmode == T_LYR) {
                        if (Math.abs(dy) > slop) { manualAt = SystemClock.uptimeMillis(); manual = manual - (e.getRawY() - lastRawY); invalidate(); }
                    }
                    else if (tmode == T_KARTU) {   // 209 clamped, cover stays readable
                        kartuTgtY = Math.max(-28f, Math.min(28f, dx / dp(9)));
                        kartuTgtX = Math.max(-20f, Math.min(20f, -dy / dp(9)));
                        invalidate();
                    }"""),
("""                    tmode = T_NONE; pressed = null; seekF = -1; dragDown = false; chordFired = false;""",
 """                    kartuTouch = false;   // 209 release: spring back to rest angle
                    tmode = T_NONE; pressed = null; seekF = -1; dragDown = false; chordFired = false;"""),
])
print('patch209 done')
