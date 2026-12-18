


_pl261 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv145PlView.java'),
              encoding='utf-8').read()

for _n in ['else if (lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) drawWideLyrics(c, dt);   // 282: lebar hanya Clasic',
           'void drawWideLyrics(Canvas c, long dt) {',
           'drawLyrics(c, lyrRect, lyrSize, dt, true);',
           'icon(c, "globe", pad + dp(2), metaCy, dp(22), trOn ? 0xFFFFFFFF : 0x99FFFFFF);',
           'hit("lyrtrans", pad + dp(2), metaCy, dp(24));',
           'hitRect("lyrmore", creditX - dp(6), metaCy - dp(20),',
           'hitRect("lyrsync", tmpR.left, tmpR.top - dp(6), tmpR.right, tmpR.bottom + dp(6));',
           'else if ("lyrtrans".equals(k)) {   // 261 globe: terjemahan on/off (latch bersama)',
           'else if ("lyrsync".equals(k)) { face.manualAt = 0; }   // 261 kembali sinkron',
           'wideTgt = wideOpening() || wideFrac > 0.45f ? 1f : 0f;',
           'boolean ctlHits = fr < 0.35f;']:
    assert _n in _pl261, '261-lirik PlView missing ' + _n


assert _pl261.count('drawLyrics(c, lyrRect, dp(21), dt)') == 2, '282 panel Kartu/Piringan'
assert _pl261.count('drawWideLyrics(c, dt)') == 1, '261-lirik dispatch dobel'

for _n in ['if (wide && i == cur && drawWideActive(c, r.left + padX, y, width, hh, i, a)) continue;',
           'manual = Math.max(lo, Math.min(hi, manual));',
           'boolean still = efisien || Nv157Mode.efisien() || mot == 2;   // 261 Efisien/animasi Mati']:
    assert _n in _pl261, '261-lirik renderer missing ' + _n
_ic261 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv145PlIc.java'),
              encoding='utf-8').read()
assert 'case "globe":   // 261: terjemahan lirik (mode lirik lebar)' in _ic261, '261-lirik ikon globe hilang'
_pl159 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv159Pl.java'),
              encoding='utf-8').read()
assert 'static void toggleTranslation(boolean on, String songId) {' in _pl159, '261-lirik toggle hilang'
_pl145 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv145Pl.java'),
              encoding='utf-8').read()
for _n in ['Nv105T.p("pl261_source",', 'Nv105T.p("pl261_sync",',
           'static boolean closeWideLyrics() {']:
    assert _n in _pl145, '261-lirik Pl missing ' + _n

_b201 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv201Back.java'),
             encoding='utf-8').read()
assert 'if (p != null && progress(p) > 0.35f && Nv145Pl.closeWideLyrics()) return;' in _b201, '261-lirik Back201 hilang'
assert 'Nv169Back.collapseVerified(p);' in _b201, '261-lirik collapse201 berubah'
_b168 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv168Back.java'),
             encoding='utf-8').read()
assert 'if (act == Nv170BackPure.ACT_COLLAPSE_SELF && Nv145Pl.closeWideLyrics()) return;' in _b168, '261-lirik Back168 hilang'
LOG.append('261 lirik lebar guard ok')
