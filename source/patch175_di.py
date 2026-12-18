# NovarioN 1.23 r22 worker A tasks 1-5: DI alive landscape/fullscreen + Menyatu di tepi merged pill.
# exec'd from patch137.py (globals: B, W, rd, wr, LOG, os). Guard-only, idempotent: the work itself is
# own-code Java (Nv175Di/Nv175DiPure/Nv175DiView + DI-file hooks), no smali edits, no manifest or
# permission change. Coordinator registration (do NOT edit patch137.py in worker A):
#   for _f175 in ['patch175_di.py']:
#       if os.path.exists(os.path.join(B, _f175)):
#           exec(open(os.path.join(B, _f175)).read())
import os as _os175

def _rd175(rel):
    return open(_os175.path.join(B, rel), encoding='utf-8').read()

_N175 = 'java/com/novarion/app/nv/'
for _cls175 in ('Nv175Di', 'Nv175DiPure', 'Nv175DiView'):
    assert ('public final class %s ' % _cls175) in _rd175(_N175 + _cls175 + '.java'), \
        '175: %s not public' % _cls175

# task 1: never hidden for fullscreen/landscape
assert 'return Nv175DiPure.hidden(statusBarHidden, landscape, demo)' in _rd175(_N175 + 'Nv153DiPure.java'), '175: hidden delegate'
assert 'public static boolean hidden(boolean statusBarHidden, boolean landscape, boolean demo) { return false; }' \
    in _rd175(_N175 + 'Nv175DiPure.java'), '175: hidden always false'

# task 2: 4th position, old values unchanged
_geo175 = _rd175(_N175 + 'Nv148DiGeo.java')
assert 'POS_FLOAT = 0, POS_TOP = 1, POS_SIDE = 2, POS_MERGED = 3' in _geo175, '175: POS_MERGED'
assert 'di175_merged' in _rd175(_N175 + 'Nv145Di.java'), '175: 4th chip'
assert 'v.setMerged(true' in _rd175(_N175 + 'Nv137Di.java'), '175: ensureWin merged'
assert 'merged.setOnTouchListener' in _rd175(_N175 + 'Nv137DiView.java'), '175: merged drag touch'

# task 3: merged anim/content persisted, translation reuses card lang/cache
_di175 = _rd175(_N175 + 'Nv175Di.java')
for _k175 in ('di175_anim', 'di175_content', 'di175_follow', 'di175_merged'):
    assert _k175 in _di175, '175: missing ' + _k175
assert 'Nv153DiCard.lines(songId, lyr, Nv153DiCard.lang())' in _rd175(_N175 + 'Nv175DiView.java'), '175: translation reuse'
assert 'win.expanded || win.mergedMode' in _rd175(_N175 + 'Nv137Di.java'), '175: merged lyrics collapsed'

# task 4/5: drag snap/save + follow-landscape portrait lock
_d175 = _rd175(_N175 + 'Nv137Di.java')
assert 'Nv175Di.saveMerged' in _d175 and 'applyPortraitLock()' in _d175, '175: drag save / portrait lock'
assert 'getBoolean(Nv175DiPure.K_FOLLOW, true)' in _di175, '175: follow default on'

# Efisien still locks the island off (unchanged gate)
assert 'sp().getBoolean(K_ON, false) && !Nv158Set.locked()' in _d175, '175: Efisien gate lost'

# manifest hygiene unchanged: no debuggable (permissions untouched by this patch)
_man175 = rd(_os175.path.join(W, 'AndroidManifest.xml'))
assert 'android:debuggable="true"' not in _man175, '175: debuggable build'

LOG.append('OK 175-di alive landscape/fullscreen + Menyatu di tepi merged pill guards')
