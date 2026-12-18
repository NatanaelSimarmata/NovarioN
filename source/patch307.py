# 307 Zoom Kartu + putar Piringan manual (Nova 2026-12-17 13:07):
# cubit dua jari 0,8-2,5x tetap, ketuk dua kali reset; seret melingkar
# memutar Piringan, lepas ramp ke normal. Ambient BUKAN crossfade dan
# tidak diubah; zoom/putar bukan crossfade — NOTES-307-zoom-putar.md.
# Guard read-only/idempoten; TIDAK didaftarkan di patch137.py (tugas 307).
_nv307 = 'java/com/novarion/app/nv/'
_pure307 = open(os.path.join(B, _nv307 + 'Nv307Pure.java'), encoding='utf-8').read()
_view307 = open(os.path.join(B, _nv307 + 'Nv145PlView.java'), encoding='utf-8').read()
_amb307 = open(os.path.join(B, _nv307 + 'Nv119Ambient.java'), encoding='utf-8').read()
assert 'public final class Nv307Pure' in _pure307, '307 pure hilang/PUBLIC'
assert 'ZOOM_MIN = 0.8f, ZOOM_MAX = 2.5f' in _pure307, '307 jepit zoom berubah'
for _n in ['case MotionEvent.ACTION_POINTER_DOWN:',
           'Nv307Pure.pinchAllowed(',
           'zoom307 = zoomTgt307 = Nv307Pure.pinchZoom(',
           'Nv307Pure.isDoubleTap(',
           'if (tmode == T_KARTU || tmode == T_PINCH) tmode = T_LOCK;',
           'float zCardW = cardW * zoom307, zCardH = cardH * zoom307;',
           'Nv307Pure.onDisc((float) Math.hypot(x - vin[0], y - vin[1]),',
           'spinA = Nv307Pure.norm360(spinA + dAng307);',
           'spinV = Nv307Pure.releaseVel(',
           'kartuTgtY = Math.max(-180f, Math.min(180f, dx / dp(3.2f)));']:
    assert _n in _view307, '307 PlView missing ' + _n
# ambient tetap seperti semula, tidak disentuh 307
assert 'Nv307Pure' not in _amb307, '307 ambient disentuh'
LOG.append('307 zoom kartu + putar piringan guard ok')
