# NovarioN 1.23 r25 guards (5 tasks). Own-code Java only; no smali/manifest/rules change.
import os as _os181
def _rd181(rel):
    return open(_os181.path.join(B, rel), encoding='utf-8').read()
_J = 'java/com/novarion/app/nv/'
for _c in ['Nv181Pure', 'Nv181Dl', 'Nv181Imp', 'Nv181Pick']:
    assert 'public final class ' + _c in _rd181(_J + _c + '.java'), '181 public ' + _c
assert 'Nv181Pure.lockWindow' in _rd181(_J + 'Nv137Di.java'), '181 DI lock window'
assert 'setLock(pw, ph' in _rd181(_J + 'Nv137Di.java'), '181 DI setLock'
assert 'dispatchDraw' in _rd181(_J + 'Nv137DiView.java'), '181 DI canvas rotation'
assert 'Nv188Pure.expScale' in _rd181(_J + 'Nv137Di.java'), '181 expanded scale (r32 unified)'
assert 'landscape ? 300' in _rd181(_J + 'Nv175DiPure.java'), '181 card cap 300'
assert 'zoomTouch' in _rd181(_J + 'Nv113ChatAct.java'), '181 chat zoom'
assert 'saveFileToGallery' in _rd181(_J + 'Nv113ChatAct.java'), '181 chat save'
assert 'Nv181Dl.libCard' in _rd181(_J + 'Nv110Lib.java'), '181 downloader card below Buat Proyek'
assert 'Nv181Imp.askImport' in _rd181(_J + 'Nv180Gal.java'), '181 import v2 wired'
assert 'Nv143AiUse.commit(tk)' in _rd181(_J + 'Nv181Imp.java'), '181 AI token commit on success only'
assert 'parseAlight' in _rd181(_J + 'Nv181Pure.java'), '181 alight parser'
assert 'tiktokFormats' in _rd181(_J + 'Nv181Pure.java'), '181 tiktok parser'
LOG.append('OK 181 r25: DI lock canvas, expanded shrink, chat zoom+save, Import v2 Gemini/Alight, downloader below Buat Proyek')
