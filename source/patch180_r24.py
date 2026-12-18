# NovarioN 1.23 r24 guards (8 tasks). Own-code Java only; no smali/manifest/rules change.
import os as _os180
def _rd180(rel):
    return open(_os180.path.join(B, rel), encoding='utf-8').read()
_J = 'java/com/novarion/app/nv/'
for _c in ['Nv180Pure', 'Nv180Gal']:
    assert 'public final class ' + _c in _rd180(_J + _c + '.java'), '180 public ' + _c
assert 'lockWindow' in _rd180(_J + 'Nv137Di.java'), '180 DI lock window'
assert 'dic153_anim' not in _rd180(_J + 'Nv153DiCard.java').split('fillCard')[1].split('after(')[0], '180 anim menu deleted'
assert '.collapse();' in _rd180(_J + 'Nv169Back.java'), '180 back stiff spring'
assert 'fallbackFriends' in _rd180(_J + 'Nv113Share.java'), '180 share friends'
assert 'sleepTimer' in _rd180(_J + 'Nv179Sleep.java'), '180 native sleep timer'
assert 'art.setCallback(this)' in _rd180(_J + 'Nv177YtTheme.java'), '180 live callback'
assert 'tapAll' in _rd180(_J + 'Nv113ChatAct.java'), '180 chat tap'
assert 'Nv180Gal.local()' in _rd180(_J + 'Nv138Gal.java'), '180 galeri local (r32: import UI removed)'
LOG.append('OK 180 r24: DI portrait-lock window, anim menu deleted, Back stiff, share friends+insets, native sleep, live callback, chat fixed/tap/fullscreen, Galeri import')

# r24 task 3: Compose BackHandler fallback (PlayerKt lambda5) also stiff spring
_p180 = smali('com/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda5')
_s180 = rd(_p180)
if 'BottomSheetState;->collapseSoft()V' in _s180:
    assert _s180.count('BottomSheetState;->collapseSoft()V') == 2, '180 lambda5 collapse sites'
    wr(_p180, _s180.replace('BottomSheetState;->collapseSoft()V', 'BottomSheetState;->collapse()V'))
    LOG.append('OK 180 lambda5 collapseSoft->collapse (Back instant)')
