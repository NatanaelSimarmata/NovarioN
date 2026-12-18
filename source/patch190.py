


import os as _os190
def _rd190(rel):
    return open(_os190.path.join(B, rel), encoding='utf-8').read()
_J190 = 'java/com/novarion/app/nv/'
_plv190 = _rd190(_J190 + 'Nv145PlView.java')
for _k190 in ['drawGambar', 'LAYOUT_GAMBAR', 'pt147_phone']:
    assert _k190 in _plv190, '197 gambar ' + _k190
assert 'LIVE VIDEO' not in _plv190 and 'drawVideo' not in _plv190, '197 video UI back'
_cast190 = _rd190(_J190 + 'Nv149CastUi.java')
for _k190 in ['v.layout == Nv145PlPure.LAYOUT_GAMBAR']:
    assert _k190 in _cast190, '197 cast ' + _k190

LOG.append('OK 190 r33: Video 4C card alpha 0xE6 (195: no opaque band, blurred cover + scrim, Cast under LIVE pill); Pengaturan slot swap REMOVED (crash, see patch191)')
