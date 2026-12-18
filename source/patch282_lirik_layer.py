# 282 koreksi Nova 2026-12-17 07:16: lirik lebar ala BitChord (261)
# HANYA Clasic seperti foto; Kartu & Piringan kembali perilaku sebelum
# 261 = panel lirik kaca 21dp rata tengah di dalam layer (Piringan di
# bawah busur piringan tetap terlihat; Kartu menutupi kartu+air),
# ✕ tutup + ⋮ sheet lirik asal, baris lirik cepat + animasi 7 gaya di
# baris cepat tetap, terjemahan/romanisasi sub-baris tetap. Back:
# lebar Clasic ditutup dulu; panel Kartu/Piringan Back collapse
# seperti dulu (state panel tidak dibersihkan). Landscape tidak
# berubah. Murni java/ Nv145PlView + Nv145Pl, tanpa kelas/method
# public/izin baru. Read-only/idempotent guard.
_pl282 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv145PlView.java'),
              encoding='utf-8').read()
# dispatch: lebar hanya Clasic; Kartu/Piringan gambar layer+panel sendiri
for _n in ['else if (lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) drawWideLyrics(c, dt);   // 282: lebar hanya Clasic',
           'drawLyrics(c, lyrRect, lyrSize, dt, true);',   # 294: ~30dp, lihat patch294   # lebar Clasic ~30dp kiri (294)
           'lyrRect.set(dp(14), lyrPanelTop, w - dp(14), lyrPanelBottom);',   # panel Piringan
           'lyrRect.set(dp(14), insetT + dp(104), w - dp(14), yLyric - dp(36));',   # panel Kartu
           'if (!lyricsOpen) drawTopPart(c, w - dp(16), top + dp(108));',
           'if (lyricsOpen && layout == Nv145PlPure.LAYOUT_GAMBAR) {   // 282 expand hanya lebar Clasic']:
    assert _n in _pl282, '282 PlView missing ' + _n
assert _pl282.count('drawLyrics(c, lyrRect, dp(21), dt)') == 2, '282 panel 21dp Kartu+Piringan'
assert _pl282.count('glass(c, lyrRect, dp(22), 0xE60B0C12);') == 2, '282 panel pekat 240'
assert _pl282.count('hit("lyrmore", mx2, yy, dp(24));') == 2, '282 hit sheet 258'
assert 'lyricsOpen && layout != Nv145PlPure.LAYOUT_LAND' not in _pl282, '282 lebar bocor ke Kartu/Piringan'
# Back: closeWideLyrics hanya mengonsumsi di Clasic
_pl145_282 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv145Pl.java'),
                  encoding='utf-8').read()
assert '|| v.layout != Nv145PlPure.LAYOUT_GAMBAR) return false;   // 282 lebar hanya Clasic' in _pl145_282, '282 Back Pl'
LOG.append('282 lirik per layer guard ok')
