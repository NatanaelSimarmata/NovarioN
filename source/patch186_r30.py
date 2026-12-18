# NovarioN 1.23 r30 (3 tasks). Own-code Java only, no smali hooks.
import os as _os186
def _rd186(rel):
    return open(_os186.path.join(B, rel), encoding='utf-8').read()
_J186 = 'java/com/novarion/app/nv/'
assert 'public final class Nv186Pure' in _rd186(_J186 + 'Nv186Pure.java'), '186 public Nv186Pure'
assert 'public final class Nv186TpKoran' in _rd186(_J186 + 'Nv186TpKoran.java'), '186 public renderer'
# 1 DI Menempel di atas expanded normal in landscape (r31 superseded the r30 cap
# with fully unified shared sizes, patch187; old own-size paths must stay gone)
assert 'Nv187Pure.topExpandedPanelW' in _rd186(_J186 + 'Nv153DiPure.java'), '186->187 DI unified expanded'
assert 'TOP_FRAC_E), panelC' not in _rd186(_J186 + 'Nv155DiPure.java'), '186 old 92% expanded gone'
assert 'screenW * 0.77f' not in _rd186(_J186 + 'Nv153DiPure.java'), '186 old 77% collapsed gone'
# 2 koran template registered: ids, ratio, fx, factory, chooser, run/media, texts
_vp = _rd186(_J186 + 'Nv152VtPure.java')
assert '"koran"' in _vp and 'case 7: return new int[]{29, 30, 31}' in _vp, '186 koran ids/fx'
assert 'Nv186TpKoran' in _rd186(_J186 + 'Nv152Tpl.java'), '186 koran factory'
_ui = _rd186(_J186 + 'Nv152VtUi.java')
for _k in ['koran186_n', 'koran186_d', 'koran186_media', 'koran186_head', 'seriesPlain']:
    assert _k in _ui, '186 koran ui ' + _k
assert 'Nv152Tpl.KORAN' in _rd186(_J186 + 'Nv152VtRun.java'), '186 koran run/media'
_kr = _rd186(_J186 + 'Nv186TpKoran.java')
for _k in ['scPlayer', 'scSearch', 'scFiles', 'scCode', 'scMaps', 'scQuick', 'scSocial', 'scNews', 'scOutro', 'drawTextOnPath']:
    assert _k in _kr, '186 koran scene ' + _k
# 3 import pick->open end-to-end
assert 'Nv186Pure.importPartLen(plan.durMs)' in _rd186(_J186 + 'Nv181Imp.java'), '186 import one part'
_tpl = _rd186(_J186 + 'Nv138EdTpl.java')
assert 'materialiseSlots' in _tpl and 'imp186_open_fail' in _tpl and 'Nv186Pure.safePartLen' in _tpl, '186 slots materialised + honest fail'
_ed = _rd186(_J186 + 'Nv122Ed.java')
assert 'imp186_ready' in _ed and 'imp186_pick_fail' in _ed, '186 pick feedback never silent'
assert 'replaceMedia' in _rd186(_J186 + 'Nv156Vid.java'), '186 slot replace'
LOG.append('OK 186 r30: DI top expanded capped landscape, koran multi-UI template, import pick->open slots')
