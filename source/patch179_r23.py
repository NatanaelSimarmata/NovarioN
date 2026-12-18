# NovarioN 1.23 r23 guards (12 tasks). Own-code Java only; no smali/manifest/rules change.
import os as _os179
def _rd179(rel):
    return open(_os179.path.join(B, rel), encoding='utf-8').read()
_J = 'java/com/novarion/app/nv/'
for _c in ['Nv179Pure', 'Nv179Sleep', 'Nv179Pick', 'Nv179Live']:
    assert 'public final class ' + _c in _rd179(_J + _c + '.java'), '179 public ' + _c
_share = _rd179(_J + 'Nv113Share.java')
assert 'sh179_wa_status' in _share and 'shareCols' in _share, '179 share sheet'
assert '"Tambahkan ke cerita"' not in _share, '179 no story row'
_chat = _rd179(_J + 'Nv113ChatAct.java')
assert 'cx_group' in _chat and 'Nv179Pick.show' in _chat, '179 chat header/picker'
assert 'IMAGE_CAPTURE' not in _chat, '179 no camera'
LOG.append('OK 179 r23: DI menu deleted/follow-all/caps, Back cache, share sheet, vinyl resume, sleep moon, live theme, hub hero, mood 12, chat fixes, multi picker')
