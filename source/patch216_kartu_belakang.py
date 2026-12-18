#!/usr/bin/env python3
"""216 (Nova varian 3 + koreksi 17:05): belakang kartu gradien mengikuti
tema lagu (bukan cyan tetap), logo headset N asli NovarioN bercahaya warna
lagu ditempel sejak awal, sisi kiri punggung buku tebal bertepi cahaya
dengan garis jilidan, sisi lain terisi ketebalan. Depan foto lagu."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK216', name)

edit('Nv145PlView.java', [
("import android.graphics.PorterDuff;",
 "import android.graphics.PorterDuff;\nimport android.graphics.PorterDuffColorFilter;   // 216"),
# cached headset-N logo bitmap + back gradient
("        final Rect kartuSrc = new Rect(); final RectF kartuDst = new RectF();   // 206",
 """        final Rect kartuSrc = new Rect(); final RectF kartuDst = new RectF();   // 206
        Bitmap kartuLogo; boolean kartuLogoTried;   // 216 headset N asli
        LinearGradient kartuBackGrad; int kartuBackKey;   // 216 gradien tema lagu
        Bitmap kartuLogoBmp() {
            if (!kartuLogoTried) {
                kartuLogoTried = true;
                try {
                    java.io.InputStream in = Nv145PlView.class.getClassLoader()
                            .getResourceAsStream("novarion_logo.png");
                    if (in != null) { kartuLogo = BitmapFactory.decodeStream(in); in.close(); }
                } catch (Throwable ignored) {}
            }
            return kartuLogo;
        }
        /** 216: belakang kartu = gradien tema lagu + logo headset N. */
        void drawKartuBack(Canvas c, float[] quad, float cardW) {
            float bcx = (quad[0] + quad[2] + quad[4] + quad[6]) / 4f;
            float bcy = (quad[1] + quad[3] + quad[5] + quad[7]) / 4f;
            float bw = Math.abs(quad[2] - quad[0]);
            float bh = Math.abs(quad[7] - quad[1]);
            int key = gamA ^ gamB ^ gamC ^ (int) bh;
            if (kartuBackGrad == null || kartuBackKey != key) {
                kartuBackKey = key;
                int dk = Color.rgb(Color.red(gamA) / 4, Color.green(gamA) / 4,
                        Color.blue(gamA) / 4);
                kartuBackGrad = new LinearGradient(0, bcy - bh / 2f, 0, bcy + bh / 2f,
                        new int[]{(gamB & 0x00FFFFFF) | 0xFF000000,
                                (gamA & 0x00FFFFFF) | 0xFF000000,
                                (dk & 0x00FFFFFF) | 0xFF000000},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            }
            int scb = c.save(); c.clipPath(kartuQuad);
            p.setShader(kartuBackGrad); p.setStyle(Paint.Style.FILL);
            c.drawRect(bcx - cardW, bcy - bh, bcx + cardW, bcy + bh, p);
            p.setShader(null);
            // gelombang halus tema lagu di belakang (varian 3)
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.1f));
            for (int i = 0; i < 7; i++) {
                float wy = bcy + bh * (0.08f + i * 0.055f);
                p.setColor((gamC & 0x00FFFFFF) | ((70 - i * 8) << 24));
                kartuRipple.rewind();
                for (float x = bcx - cardW / 2f; x <= bcx + cardW / 2f; x += dp(14)) {
                    float yy = wy + (float) Math.sin(x / dp(38) + i * 0.9f) * dp(5);
                    if (x == bcx - cardW / 2f) kartuRipple.moveTo(x, yy);
                    else kartuRipple.lineTo(x, yy);
                }
                c.drawPath(kartuRipple, p);
            }
            p.setStyle(Paint.Style.FILL);
            c.restoreToCount(scb);
            if (bw > dp(40)) {
                float la = Math.min(1f, bw / (cardW * 0.55f));
                glow(c, bcx, bcy - dp(16), bw * 0.36f, gamB, (int) (140 * la));
                Bitmap lg = kartuLogoBmp();
                if (lg != null) {
                    float ls = bw * 0.62f;
                    kartuDst.set(bcx - ls / 2f, bcy - dp(20) - ls / 2f,
                            bcx + ls / 2f, bcy - dp(20) + ls / 2f);
                    bgP.setShader(null); bgP.setAlpha((int) (255 * la));
                    bgP.setColorFilter(new PorterDuffColorFilter(
                            (gamB & 0x00FFFFFF) | 0x59000000, PorterDuff.Mode.SRC_ATOP));
                    c.drawBitmap(lg, null, kartuDst, bgP);
                    bgP.setColorFilter(null); bgP.setAlpha(255);
                } else {
                    text(c, "\\u25C9", bcx, bcy - dp(34), dp(30),
                            ((int) (255 * la) << 24) | (gamB & 0x00FFFFFF),
                            true, Paint.Align.CENTER);
                }
                text(c, "NovarioN", bcx, bcy + bw * 0.34f, dp(24),
                        ((int) (255 * la) << 24) | 0x00FFFFFF, true, Paint.Align.CENTER);
            }
        }"""),
# thicker card
("float[] qb = kartuQuadPtsZ(cardX, cy0, cardW, cardH, -dp(18));",
 "float[] qb = kartuQuadPtsZ(cardX, cy0, cardW, cardH, -dp(22));   // 216 buku tebal"),
# far back face uses themed back too (attached from start)
("""            } else {
                p.setColor((dk215 & 0x00FFFFFF) | 0xFF000000);
                c.drawPath(kartuQuad, p);
            }
            // solid thickness:""",
 """            } else {
                drawKartuBack(c, far, cardW);   // 216 belakang tema lagu sejak awal
            }
            // solid thickness:"""),
# left spine: book binding lines on side i==3 after side faces loop
("""            // near face: cover in front, logo back when flipped (logo is""",
 """            // 216 sisi kiri punggung buku tebal: garis jilidan + tepi cahaya
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 1; i <= 3; i++) {
                float t = i / 4f;
                float x1 = q[6] + (qb[6] - q[6]) * t, y1 = q[7] + (qb[7] - q[7]) * t;
                float x2 = q[0] + (qb[0] - q[0]) * t, y2 = q[1] + (qb[1] - q[1]) * t;
                p.setStrokeWidth(dp(1.3f));
                p.setColor((gamB & 0x00FFFFFF) | ((i == 2 ? 230 : 130) << 24));
                c.drawLine(x1, y1, x2, y2, p);
            }
            p.setStrokeCap(Paint.Cap.BUTT); p.setStyle(Paint.Style.FILL);
            // near face: cover in front, logo back when flipped (logo is"""),
# near back face themed
("""            if (kartuBack) {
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
            } else if (cover != null) {""",
 """            if (kartuBack) {
                drawKartuBack(c, near, cardW);   // 216 gradien lagu + headset N
            } else if (cover != null) {"""),
])
print('patch216 done')
