# NovarioN 1.23 r29 (4 tasks). Own-code Java only, no smali hooks.
import os as _os185
def _rd185(rel):
    return open(_os185.path.join(B, rel), encoding='utf-8').read()
_J185 = 'java/com/novarion/app/nv/'
assert 'public final class Nv185Pure' in _rd185(_J185 + 'Nv185Pure.java'), '185 public Nv185Pure'
_chat = _rd185(_J185 + 'Nv113ChatAct.java')
assert 'Nv181Pure.zoomClamp(zoom[0] * d.getScaleFactor())' in _chat, '185 zoom r27 restored'
assert 'zoomStep' not in _chat, '185 zoom +10% gone'
assert 'SEEK_CLOSEST' in _chat and 'seekTargetMs' in _chat and 'videoSeekBar(vv, mpRef)' in _chat, '185 exact seek'
_imp = _rd185(_J185 + 'Nv181Imp.java')
for _k in ['progBox', 'imp185_s0', 'ST_ANALYSE', 'ST_GEMINI', 'ST_PROJECT', 'creepTarget', 'shimmer']:
    assert _k in _imp, '185 import progress ' + _k
assert 'Nv143AiUse.commit' in _imp and 'basicData' not in _imp, '185 token-on-success + no existing-template offer'
_di = _rd185(_J185 + 'Nv137Di.java')
assert 'expScaleFor' in _di and 'restoreCardLayout' in _di and 'setClipChildren(false)' in _di, '185 DI card normal/clip fix'
assert 'C_LYR' in _rd185(_J185 + 'Nv175Di.java'), '185 merged lyrics only'
_mv = _rd185(_J185 + 'Nv175DiView.java')
assert 'Nv145Di.theme()' in _mv and 'Nv145DiArt.body' in _mv, '185 merged preset appearance'
assert '0xFFFF2E4D' not in _mv, '185 red dot removed'
LOG.append('OK 185 r29: zoom r27 restored, exact chat seek, animated import progress, DI card normal + merged slim/lyrics-only/preset/no red dot')
