# NovarioN 1.23 r27 guards (4 tasks). Own-code Java only.
import os as _os183
def _rd183(rel):
    return open(_os183.path.join(B, rel), encoding='utf-8').read()
_J183 = 'java/com/novarion/app/nv/'
assert 'public final class Nv183Pure' in _rd183(_J183 + 'Nv183Pure.java'), '183 public Nv183Pure'
_chat = _rd183(_J183 + 'Nv113ChatAct.java')
assert 'Nv183Pure.previewSize' in _chat and 'previewDialog' in _chat, '183 preview dialog+size'
assert 'AlertDialog.Builder(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)' not in _chat, '183 no AlertDialog preview panel'
assert 'previewHeader' in _chat and 'downloadBtn' in _chat and 'zoomTouch' in _chat, '183 header/download/zoom kept'
_dl = _rd183(_J183 + 'Nv181Dl.java')
for _k in ['storeCookies', 'cookieHeader', 'applyNet', 'UA_DESKTOP', 'extractAudio',
           'dl183_title', 'dl183_kind', 'dl183_pref', 'dl183_link', 'dl183_cancel2',
           'Nv183Pure.pickForQuality', 'Nv183Pure.QUALITIES', 'actualLabel']:
    assert _k in _dl, '183 dl ' + _k
_imp = _rd183(_J183 + 'Nv181Imp.java')
assert 'tries' in _imp and 'Nv143AiUse.commit' in _imp, '183 import format tries + token-on-success kept'
_di = _rd183(_J183 + 'Nv137Di.java'); _div = _rd183(_J183 + 'Nv137DiView.java')
assert 'v.expScale = sc' in _di and 'Nv183Pure.clampWinY' in _di, '183 DI expScale+clamp'
assert 'expScale' in _div and 'scaleX(tgt)' in _div, '183 DI animation target (r28: tgt=expScale)'
_pl = _rd183(_J183 + 'Nv145PlView.java')
assert 'discCapBelowArc' in _pl and 'lyricsPanelTop' in _pl and 'quickLyricsTop' in _pl, '183 vinyl lyrics below arc'
assert 'lyrClip.addCircle' not in _pl, '183 no disc clip over lyrics'
LOG.append('OK 183 r27: preview fullscreen dialog, TikTok cookies+Seal sheet+quality, import tries, DI expand scale')
