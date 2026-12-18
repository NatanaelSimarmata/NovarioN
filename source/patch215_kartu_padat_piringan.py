#!/usr/bin/env python3
"""215 (Nova tes 1.15h 16:59: 1 Nt, 2 T, 3 T, 4 T, 5 T, 6 T; penegasan 17:01):
- Bayangan/pantulan/kabut/glow Kartu sinkron semua arah termasuk atas-bawah
  (sebanding sudut seretan, spring sentuh lebih cepat tanpa lag).
- Kartu padat tebal dua sisi sejak awal: depan foto lagu, belakang logo
  NovarioN selalu ditempel, sisi ketebalan terisi penuh; tidak kopong/
  terpisah di sudut mana pun termasuk flip. Logo langsung ada begitu sisi
  belakang terlihat, tidak menunggu seretan selesai.
- Piringan opak penuh tidak tembus latar, groove/tepi tajam, kesan tebal
  (rim + bayangan + ring lebih lebar), latar HD tetap tajam di luarnya.
Back tidak diubah. Run once on 1.15i."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK215', name)

edit('Nv145PlView.java', [
# ---- solid card: quad with local z offset (front z=0, back z=-thickness)
("""        float[] kartuQuadPts(float cardX, float cy0, float cardW, float cardH) {
            float cx = cardX + cardW / 2f, cy = cy0 + cardH / 2f;""",
 """        float[] kartuQuadPts(float cardX, float cy0, float cardW, float cardH) {
            return kartuQuadPtsZ(cardX, cy0, cardW, cardH, 0f);   // 215
        }

        /** 215: same quad for a face offset in local z (back face of the
         *  solid card), so front/back/sides form one thick card. */
        float[] kartuQuadPtsZ(float cardX, float cy0, float cardW, float cardH, float z0) {
            float cx = cardX + cardW / 2f, cy = cy0 + cardH / 2f;"""),
("""                double x = base[i][0], y = base[i][1];
                double z = -x * sy;              // rotate Y
                double x2 = x * cyr;""",
 """                double x = base[i][0], y = base[i][1];
                double z = -x * sy + z0 * cyr;   // rotate Y (215 local z)
                double x2 = x * cyr + z0 * sy;"""),
# ---- shadow sync: faster spring while touching, proportional both axes
("            float spring = kartuTouch ? 0.35f : 0.12f;",
 "            float spring = kartuTouch ? 0.55f : 0.12f;   // 215 sinkron tanpa lag"),
("""            float shX = (float) Math.sin(Math.toRadians(kartuRotY)) * dp(42)
                    + kartuRotY * dp(0.25f), shY = -kartuRotX * dp(1.1f);   // 214 flip""",
 """            // 215: sebanding sudut di SEMUA arah (atas-bawah sama kuatnya
            // dengan kiri-kanan; dulu shY kecil, bayangan nyaris diam ke atas)
            float shX = (float) Math.sin(Math.toRadians(kartuRotY)) * dp(46)
                    + kartuRotY * dp(0.2f);
            float shY = -(float) Math.sin(Math.toRadians(kartuRotX)) * dp(46)
                    - kartuRotX * dp(0.2f);"""),
("            float tilt = Math.min(1f, (Math.abs(kartuRotY) + Math.abs(kartuRotX)) / 36f);",
 "            float tilt = Math.min(1f, (Math.abs(kartuRotY) + Math.abs(kartuRotX)) / 70f);   // 215"),
("""            glow(c, w / 2f + shX, cy1 + dp(10) + shY, cardW * (0.55f + tilt * 0.10f),
                    0xFF000000, 170 + (int) (tilt * 60));""",
 """            glow(c, w / 2f + shX, cy1 + dp(10) + shY, cardW * (0.52f + tilt * 0.16f),
                    0xFF000000, 150 + (int) (tilt * 95));   // 215 skala+kepekatan ikut sudut"""),
# reflection strips + ripples + mist follow vertically too
("""                        kartuDst.set(cardX + dx, cy1 + dp(2) + i * stripH,
                                cardX + cardW + dx, cy1 + dp(2) + (i + 1) * stripH + 1);""",
 """                        float dy = shY * (0.25f + t * 0.55f);   // 215 pantulan ikut atas-bawah
                        kartuDst.set(cardX + dx, cy1 + dp(2) + i * stripH + dy,
                                cardX + cardW + dx, cy1 + dp(2) + (i + 1) * stripH + 1 + dy);"""),
("                    float ry = cy1 + dp(4) + i * (reflH - dp(8)) / 13f;",
 "                    float ry = cy1 + dp(4) + i * (reflH - dp(8)) / 13f + shY * 0.45f;   // 215"),
("""                float mx = w * (0.08f + 0.14f * i)
                        + (float) Math.sin(ph * 0.5f + i * 1.7f) * dp(22);
                float my = cy1 + dp(2 + (i % 3) * 12)
                        + (float) Math.cos(ph * 0.4f + i * 2.3f) * dp(6);""",
 """                float mx = w * (0.08f + 0.14f * i)
                        + (float) Math.sin(ph * 0.5f + i * 1.7f) * dp(22) + shX * 0.5f;   // 215
                float my = cy1 + dp(2 + (i % 3) * 12)
                        + (float) Math.cos(ph * 0.4f + i * 2.3f) * dp(6) + shY * 0.5f;"""),
])

# ---- solid thick two-sided card replaces hollow depth-edge + back/front
p = os.path.join(NV, 'Nv145PlView.java'); s = open(p).read()
start = s.index("            // card depth edge + glow, then the cover inside the quad") \
    if '215 kartu PADAT' not in s else -1
end = s.index("            // 206 card light: layered rim glow") if start >= 0 else -1
new_block = '''            // 215 kartu PADAT tebal dua sisi sejak awal (Nova 17:01):
            // depan foto lagu, belakang logo NovarioN selalu ditempel,
            // sisi ketebalan terisi penuh — satu kartu, tidak kopong.
            float[] qb = kartuQuadPtsZ(cardX, cy0, cardW, cardH, -dp(18));
            boolean kartuBack = Math.cos(Math.toRadians(kartuRotY)) < 0;
            int dk215 = Color.rgb(Color.red(gamA) / 3, Color.green(gamA) / 3,
                    Color.blue(gamA) / 3);
            // far face first (back+logo when front shows, cover when flipped)
            kartuQuad.rewind();
            float[] far = kartuBack ? q : qb;
            kartuQuad.moveTo(far[0], far[1]); kartuQuad.lineTo(far[2], far[3]);
            kartuQuad.lineTo(far[4], far[5]); kartuQuad.lineTo(far[6], far[7]);
            kartuQuad.close();
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            if (kartuBack && cover != null) {
                int scf = c.save(); c.clipPath(kartuQuad);
                kartuM.reset();
                float[] srcf = {0, 0, cover.getWidth(), 0, cover.getWidth(),
                        cover.getHeight(), 0, cover.getHeight()};
                kartuM.setPolyToPoly(srcf, 0, far, 0, 4);
                bgP.setShader(null); bgP.setAlpha(255);
                c.drawBitmap(cover, kartuM, bgP);
                c.restoreToCount(scf);
            } else {
                p.setColor((dk215 & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
            }
            // solid thickness: four side faces joining front and back
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                kartuQuad.rewind();
                kartuQuad.moveTo(q[i * 2], q[i * 2 + 1]);
                kartuQuad.lineTo(q[j * 2], q[j * 2 + 1]);
                kartuQuad.lineTo(qb[j * 2], qb[j * 2 + 1]);
                kartuQuad.lineTo(qb[i * 2], qb[i * 2 + 1]);
                kartuQuad.close();
                int shade = (i % 2 == 0) ? dk215
                        : Color.rgb(Color.red(gamA) / 2, Color.green(gamA) / 2,
                                Color.blue(gamA) / 2);
                p.setColor((shade & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.2f));
                p.setColor((gamB & 0x00FFFFFF) | 0xB3000000);
                c.drawPath(kartuQuad, p);
                p.setStyle(Paint.Style.FILL);
            }
            // near face: cover in front, logo back when flipped (logo is
            // attached from the start, visible the moment the back shows)
            float[] near = kartuBack ? qb : q;
            kartuQuad.rewind();
            kartuQuad.moveTo(near[0], near[1]); kartuQuad.lineTo(near[2], near[3]);
            kartuQuad.lineTo(near[4], near[5]); kartuQuad.lineTo(near[6], near[7]);
            kartuQuad.close();
            if (kartuBack) {
                p.setColor((dk215 & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
                float bcx = (near[0] + near[2] + near[4] + near[6]) / 4f;
                float bcy = (near[1] + near[3] + near[5] + near[7]) / 4f;
                float bw = Math.abs(near[2] - near[0]);
                if (bw > dp(40)) {
                    float la = Math.min(1f, bw / (cardW * 0.55f));
                    glow(c, bcx, bcy - dp(14), bw * 0.34f, gamB, (int) (120 * la));
                    text(c, "NovarioN", bcx, bcy, dp(26),
                            ((int) (255 * la) << 24) | 0x00FFFFFF, true, Paint.Align.CENTER);
                    text(c, "\\u25C9", bcx, bcy - dp(34), dp(30),
                            ((int) (255 * la) << 24) | (gamB & 0x00FFFFFF),
                            true, Paint.Align.CENTER);
                }
            } else if (cover != null) {
                int sc = c.save();
                c.clipPath(kartuQuad);
                kartuM.reset();
                float[] src = {0, 0, cover.getWidth(), 0, cover.getWidth(), cover.getHeight(), 0, cover.getHeight()};
                kartuM.setPolyToPoly(src, 0, near, 0, 4);
                bgP.setShader(null); bgP.setAlpha(255);
                c.drawBitmap(cover, kartuM, bgP);
                c.restoreToCount(sc);
            } else {
                p.setColor((gamA & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
            }
'''
if '215 kartu PADAT' not in s:
    s = s[:start] + new_block + s[end:]
    open(p, 'w').write(s); print('OK215 solid card')

edit('Nv145PlView.java', [
# ---- vinyl opaque, sharp, thick
("""            p.setStyle(Paint.Style.FILL);
            p.setShader(discGrad);
            c.drawPath(ring, p);
            p.setShader(null);""",
 """            // 215 piringan opak penuh + tebal: bayangan jatuh, badan hitam
            // pekat dulu (latar HD tidak tembus), baru gradien di atasnya
            p.setStyle(Paint.Style.FILL); p.setShader(null);
            p.setColor(0x8C000000);
            c.drawCircle(cx + dp(7), cy + dp(12), r, p);
            p.setColor(0xFF0A0A0D);
            c.drawPath(ring, p);
            p.setShader(discGrad);
            c.drawPath(ring, p);
            p.setShader(null);"""),
("""            p.setStrokeWidth(Math.max(1f, dp(0.6f)));
            float step = dp(2.6f);
            int i = 0;
            for (float rr = lr + dp(5); rr < r - dp(3); rr += step, i++) {
                p.setColor((i % 3 == 0) ? 0x1CFFFFFF : 0x0DFFFFFF);""",
 """            p.setStrokeWidth(Math.max(1f, dp(0.8f)));   // 215 groove tajam
            float step = dp(2.6f);
            int i = 0;
            for (float rr = lr + dp(5); rr < r - dp(3); rr += step, i++) {
                p.setColor((i % 3 == 0) ? 0x30FFFFFF : 0x1AFFFFFF);"""),
("""            // outer rim + label edge
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.2f));
            p.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, r - dp(0.6f), p);""",
 """            // outer rim + label edge (215: rim tebal berlapis, tepi tegas)
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(5));
            p.setColor(0xFF050506);
            c.drawCircle(cx, cy, r - dp(2.5f), p);
            p.setStrokeWidth(dp(2.2f));
            p.setColor(0x8CFFFFFF);
            c.drawCircle(cx, cy, r - dp(1.1f), p);
            p.setStrokeWidth(dp(1.4f));
            p.setColor(0x40FFFFFF);
            c.drawCircle(cx, cy, r - dp(6), p);"""),
])

edit('Nv145PlPure.java', [
("        out[0] = 0f; out[1] = 0f; out[2] = r; out[3] = 0.84f * r;",
 "        out[0] = 0f; out[1] = 0f; out[2] = r; out[3] = 0.79f * r;   // 215 ring piringan lebih lebar/tebal"),
])
print('patch215 done')
