#!/usr/bin/env python3
"""218 (Nova video 2 gaya geser 180, 17:12): pantulan air mengikuti
putaran kartu — lebar pantulan memendek saat kartu edge-on dan melebar
lagi saat belakang tampil, bergeser sinkron; kabut/bayangan sudah ikut
(215). Gaya gerakan contoh, bukan menyalin gambarnya."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
p = os.path.join(NV, 'Nv145PlView.java'); s = open(p).read()
pairs = [
("""                        float dy = shY * (0.25f + t * 0.55f);   // 215 pantulan ikut atas-bawah
                        kartuDst.set(cardX + dx, cy1 + dp(2) + i * stripH + dy,
                                cardX + cardW + dx, cy1 + dp(2) + (i + 1) * stripH + 1 + dy);""",
 """                        float dy = shY * (0.25f + t * 0.55f);   // 215 pantulan ikut atas-bawah
                        // 218 pantulan mengikuti putaran 180: memendek edge-on
                        float fw = Math.max(0.08f,
                                Math.abs((float) Math.cos(Math.toRadians(kartuRotY))));
                        float rw = cardW * fw, rx = cardX + (cardW - rw) / 2f + dx;
                        kartuDst.set(rx, cy1 + dp(2) + i * stripH + dy,
                                rx + rw, cy1 + dp(2) + (i + 1) * stripH + 1 + dy);"""),
]
for old, new in pairs:
    if new in s: continue
    assert old in s, old[:80]
    s = s.replace(old, new, 1)
open(p, 'w').write(s); print('patch218 done')
