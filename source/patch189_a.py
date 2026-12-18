# NovarioN 1.23 r33 worker A (189-a): third-party FLAC lossless (GD Netease/JOOX),
# PiP not pausing on leave, Nyanyian dulu vocals-first. Own-code Java only, no smali hooks,
# no new permissions. Decisions/proof: NOTES-189-a.md, qa189a/.
import os as _os189a
def _rd189a(rel):
    return open(_os189a.path.join(B, rel), encoding='utf-8').read()
_J189A = 'java/com/novarion/app/nv/'
assert 'public final class Nv189APure' in _rd189a(_J189A + 'Nv189APure.java'), '189a public Nv189APure'
# 1 lossless: GD source in chain before IA, strict pick, fLaC+duration proof, gold only via lossless()
_pure = _rd189a(_J189A + 'Nv152AqPure.java')
for _k in ['SRC_GD = 4', 'GD_SOURCES = {"netease", "joox"}', 'gdPick', 'gdParseUrl', 'TTL_GD']:
    assert _k in _pure, '189a pure ' + _k
assert 'src == SRC_IA || src == SRC_LOCAL || src == SRC_GD' in _pure, '189a lossless includes GD'
_aq = _rd189a(_J189A + 'Nv152Aq.java')
for _k in ['r = gd(m, tier, gdErr, deadline)', 'Nv189APure.flacInfo', 'cacheClear(id, tier)', 'SRC_LOCAL) return null']:  # 320 deadline
    assert _k in _aq, '189a aq ' + _k
assert _aq.index('r = gd(m, tier, gdErr, deadline)') < _aq.index('r = ia(m, tier, deadline)'), '189a GD before IA'
# 2 PiP: lifecycle pause guard in engine + resume on entry
assert 'Nv158Pip.lifecyclePause(act)' in _rd189a(_J189A + 'Nv140PlEngine.java'), '189a engine guard'
_pip = _rd189a(_J189A + 'Nv158Pip.java')
for _k in ['public static boolean lifecyclePause', 'resumeOnPipEntry', 'entering = true; wasPlaying']:
    assert _k in _pip, '189a pip ' + _k
# 3 Nyanyian dulu: direct centre vocals, no silent original
_aud = _rd189a(_J189A + 'Nv158Aud.java')
for _k in ['Nv189APure.centreVocals', 'vocals-first stem not ready', 'SRC_UNAVAIL', '"|vf190"']:
    assert _k in _aud, '189a aud ' + _k
assert 'removeCentre(inst)' not in _aud, '189a old inverted-side blend gone'
assert 'if (!vfStemReady(c)) return false' in _aud, '189a ready gate honest'
LOG.append('OK 189-a r33: GD FLAC lossless (netease/joox, fLaC+duration strict), PiP lifecycle-pause guard + resume, Nyanyian dulu direct centre vocals + honest stem gate')
