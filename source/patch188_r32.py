# NovarioN 1.23 r32 (3 tasks). Own-code Java only, no smali hooks.
import os as _os188
def _rd188(rel):
    return open(_os188.path.join(B, rel), encoding='utf-8').read()
_J188 = 'java/com/novarion/app/nv/'
assert 'public final class Nv188Pure' in _rd188(_J188 + 'Nv188Pure.java'), '188 public Nv188Pure'
# 1 template Import UI removed (dead code unreachable, gallery/downloader stay)
_gal = _rd188(_J188 + 'Nv138Gal.java')
assert 'askImport' not in _gal and 'gal180_import' not in _gal, '188 import entry gone'
assert 'Nv180Gal.local()' in _gal, '188 Punyaku stays'
# 2 DI equal landscape sizes: real size, unified scale, natural top window, exact TopBg
_di = _rd188(_J188 + 'Nv137Di.java')
for _k in ['realSize(c, w)', 'Nv188Pure.diSig', 'Nv188Pure.expScale', 'expScaleFor(c, cw, ch)',
           'expScaleFor(c, v.cardW', 'wlp.width = Math.max(1, v.topE.viewW)']:
    assert _k in _di, '188 DI ' + _k
assert 'expandedScale(cw' not in _di, '188 old 42% shrink gone'
assert 'getDefaultSize(getSuggestedMinimumWidth(), ws)' not in _rd188(_J188 + 'Nv137DiView.java'), '188 TopBg exact width'
# 3 koran camera + lyrics inside + export floor
_kr = _rd188(_J188 + 'Nv186TpKoran.java')
for _k in ['Nv188Pure.cam(scene, occ, prog', 'Nv188Pure.whip(plan, in.t)', 'c.skew(cam[4]']:
    assert _k in _kr, '188 koran ' + _k
assert 'H * (0.815f + in.lyrY)' not in _kr and 'H * (0.905f' not in _kr, '188 lyric below card gone'
assert 'Nv188Pure.exportFloor(W, H)' in _rd188(_J188 + 'Nv121Export.java'), '188 export floor 1080'
LOG.append('OK 188 r32: import UI removed, DI equal landscape sizes (real metrics), koran camera + lyrics inside + 1080 floor')
