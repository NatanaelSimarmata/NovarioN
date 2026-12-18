# 294 lirik Clasic SELALU membesar ala BitChord — NOTES-294-lirik-clasic.md
# Akar 1.20: 289 hanya membesarkan AREA (wideTgt=1, terbukti di dex),
# huruf tetap 24dp dan baris aktif menyusut 24->17sp (Nv151LyR fit),
# sub terjemahan 0,72x; plus seret/sentuh turun saat animasi buka
# membatalkan wideTgt permanen (move wideTgt=wideFrac, lepas <0,45
# snap 0) sehingga fr berhenti 0 (kontrol+dock terlihat di frame).
# 294: huruf lebar ~30dp (min(dp30, w*0,082)), aktif 30sp lantai
# 24sp, sub 0,60x, wideUserDown + jendela buka 900ms + penegasan
# wideTgt=1 di drawWideLyrics. Kartu/Piringan panel 21dp utuh,
# transisi Piringan tidak disentuh. Murni java/ sesama paket nv,
# tanpa method public/izin/kelas baru. Read-only/idempotent guard.
_pl294 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv145PlView.java'),
              encoding='utf-8').read()
for _n in ['face.wideUserDown = false;   // 294: buka = selalu membesar',
           'boolean wideUserDown;',
           'float wideFontDp = 30f;',
           'boolean wideOpening() {',
           'if (!wideUserDown && tmode != T_LYR && wideTgt < 1f) wideTgt = 1f;',
           'float lyrSize = Math.min(dp(30), w * 0.082f);',
           'drawLyrics(c, lyrRect, lyrSize, dt, true);',
           'RelativeSizeSpan(left ? 0.60f : 0.72f)',
           'wideSubPaint.setTextSize(dp(wideFontDp * 0.60f));',
           'wideFontDp * 0.80f, false);',
           'wideTgt = wideOpening() || wideFrac > 0.45f ? 1f : 0f;',
           'wideUserDown = wideTgt == 0f;',
           # jalur buka 289 tetap: hanya Clasic yang wideTgt=1 dari act
           '&& layout == Nv145PlPure.LAYOUT_GAMBAR ? 1f : 0f;',
           # Kartu/Piringan panel lama utuh
           'else if (lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) drawWideLyrics(c, dt);']:
    assert _n in _pl294, '294 PlView missing ' + _n
assert 'drawLyrics(c, lyrRect, dp(24), dt, true);' not in _pl294, '294 huruf lebar masih 24dp'
assert 'Layout.Alignment.ALIGN_NORMAL, 4, 24f, 17f, false' not in _pl294, '294 aktif masih 24->17sp'
assert _pl294.count('drawLyrics(c, lyrRect, dp(21), dt)') == 2, '294 panel Kartu+Piringan berubah'
assert _pl294.count('drawWideLyrics(c, dt)') == 1, '294 dispatch lebar dobel'
_pl145_294 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv145Pl.java'),
                  encoding='utf-8').read()
assert _pl145_294.count('v.face.wideUserDown = false;') == 2, '294 reset Back hilang'
LOG.append('294 lirik Clasic membesar guard ok')
