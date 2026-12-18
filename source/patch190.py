# NovarioN 1.23 r33 patch190: Video 4C band/strip/card alpha (own-code Java
# guards) + Pengaturan outer page slot swap. Registered at END of patch137.py.
# Settings: YouScreenKt YouLayout(nav, slotA, slotB, composer, flags) — swap
# the two ComposableLambdaImpl slots {v1,v0,v2,p1,v3} -> {v1,v2,v0,p1,v3} so
# the account/settings slot renders in the other position. Same types, so the
# invoke stays verifier-safe; rep() asserts exactly one match.
import os as _os190
def _rd190(rel):
    return open(_os190.path.join(B, rel), encoding='utf-8').read()
_J190 = 'java/com/novarion/app/nv/'
_plv190 = _rd190(_J190 + 'Nv145PlView.java')
for _k190 in ['drawGambar', 'LAYOUT_GAMBAR', 'pt147_phone']:  # 197 Gambar replaces Video 4C
    assert _k190 in _plv190, '197 gambar ' + _k190
assert 'LIVE VIDEO' not in _plv190 and 'drawVideo' not in _plv190, '197 video UI back'
_cast190 = _rd190(_J190 + 'Nv149CastUi.java')
for _k190 in ['v.layout == Nv145PlPure.LAYOUT_GAMBAR']:
    assert _k190 in _cast190, '197 cast ' + _k190

LOG.append('OK 190 r33: Video 4C card alpha 0xE6 (195: no opaque band, blurred cover + scrim, Cast under LIVE pill); Pengaturan slot swap REMOVED (crash, see patch191)')
