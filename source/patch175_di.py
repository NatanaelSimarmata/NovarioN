


import os as _os175

def _rd175(rel):
    return open(_os175.path.join(B, rel), encoding='utf-8').read()

_N175 = 'java/com/novarion/app/nv/'
for _cls175 in ('Nv175Di', 'Nv175DiPure', 'Nv175DiView'):
    assert ('public final class %s ' % _cls175) in _rd175(_N175 + _cls175 + '.java'), \
        '175: %s not public' % _cls175


assert 'return Nv175DiPure.hidden(statusBarHidden, landscape, demo)' in _rd175(_N175 + 'Nv153DiPure.java'), '175: hidden delegate'
assert 'public static boolean hidden(boolean statusBarHidden, boolean landscape, boolean demo) { return false; }' \
    in _rd175(_N175 + 'Nv175DiPure.java'), '175: hidden always false'


_geo175 = _rd175(_N175 + 'Nv148DiGeo.java')
assert 'POS_FLOAT = 0, POS_TOP = 1, POS_SIDE = 2, POS_MERGED = 3' in _geo175, '175: POS_MERGED'
assert 'di175_merged' in _rd175(_N175 + 'Nv145Di.java'), '175: 4th chip'
assert 'v.setMerged(true' in _rd175(_N175 + 'Nv137Di.java'), '175: ensureWin merged'
assert 'merged.setOnTouchListener' in _rd175(_N175 + 'Nv137DiView.java'), '175: merged drag touch'


_di175 = _rd175(_N175 + 'Nv175Di.java')
for _k175 in ('di175_anim', 'di175_content', 'di175_follow', 'di175_merged'):
    assert _k175 in _di175, '175: missing ' + _k175
assert 'Nv153DiCard.lines(songId, lyr, Nv153DiCard.lang())' in _rd175(_N175 + 'Nv175DiView.java'), '175: translation reuse'
assert 'win.expanded || win.mergedMode' in _rd175(_N175 + 'Nv137Di.java'), '175: merged lyrics collapsed'


_d175 = _rd175(_N175 + 'Nv137Di.java')
assert 'Nv175Di.saveMerged' in _d175 and 'applyPortraitLock()' in _d175, '175: drag save / portrait lock'
assert 'getBoolean(Nv175DiPure.K_FOLLOW, true)' in _di175, '175: follow default on'


assert 'sp().getBoolean(K_ON, false) && !Nv158Set.locked()' in _d175, '175: Efisien gate lost'


_man175 = rd(_os175.path.join(W, 'AndroidManifest.xml'))
assert 'android:debuggable="true"' not in _man175, '175: debuggable build'

LOG.append('OK 175-di alive landscape/fullscreen + Menyatu di tepi merged pill guards')
