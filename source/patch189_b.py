# NovarioN 1.23 r33 worker B guards (tasks 4 Video 4C / 12 Back / 13 share / 14 Turbo).
# Own-code Java only; no smali/manifest/rules change, no new permission.
# Coordinator: register at END of patch137.py (after patch188_r32.py and the other
# r33 workers) with:
#   for _f189b in ['patch189_b.py']:
#       if os.path.exists(os.path.join(B, _f189b)):
#           exec(open(os.path.join(B, _f189b)).read())
import os as _os189b
def _rd189b(rel):
    return open(_os189b.path.join(B, rel), encoding='utf-8').read()
_J189b = 'java/com/novarion/app/nv/'
for _c in ['Nv189BPure', 'Nv189BVid', 'Nv189BTurbo']:
    assert 'public final class ' + _c in _rd189b(_J189b + _c + '.java'), '189b public ' + _c
# 4 Video 4C: portrait video layout over the original surface, landscape steps aside
assert 'LAYOUT_GAMBAR = 3' in _rd189b(_J189b + 'Nv145PlPure.java'), '197 layout const'
assert 'LAYOUT_GAMBAR' in _rd189b(_J189b + 'Nv147PtPure.java'), '197 gambar layout decision'
_plv = _rd189b(_J189b + 'Nv145PlView.java')
for _k in ['drawGambar(c, dt)', 'pt147_phone', 'pt147_from']:
    assert _k in _plv, '197 drawGambar ' + _k
assert 'LIVE VIDEO' not in _plv and 'drawVideo' not in _plv, '197 video UI back'
_pl = _rd189b(_J189b + 'Nv145Pl.java')
assert 'Nv189BVid.restore()' in _pl, '197 stale surface restore'
# 12 Back: frozen Face + hardware layer during collapse follow, no heavy kick/prefs on frame 1
assert 'freezeFace(Nv145Pl.following, Nv145Pl.dragging)' in _plv, '189b back freeze'
assert 'LAYER_TYPE_HARDWARE' in _plv, '189b back layer'
assert 'kickAfter(60)' in _pl, '189b back delayed kick'
# 13 share return guard
assert 'Nv145Pl.shareLaunched()' in _rd189b(_J189b + 'Nv176Player.java'), '189b share arm'
assert 'returnGuardUntilMs' in _pl, '189b share guard'
assert 'isAttachedToWindow()' in _pl, '189b share reattach'
# 14 Turbo: sustained performance + max refresh re-assert, faster loop/lyrics, sharper cover
assert 'setSustainedPerformanceMode(true)' in _rd189b(_J189b + 'Nv189BTurbo.java'), '189b turbo sustained'
assert 'Nv189BTurbo.apply(a)' in _pl, '189b turbo wiring'
assert 'lyricsFallbackMs(Nv157Mode.turbo())' in _plv, '189b turbo lyrics'
LOG.append('OK 189b r33-B: Video 4C fullscreen+glass card (features kept once), Back freeze/layer, share-return guard, Turbo sustained/max-refresh')
