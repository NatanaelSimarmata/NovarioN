# NovarioN 1.23 r31 (3 tasks). Own-code Java only, no smali hooks.
import os as _os187
def _rd187(rel):
    return open(_os187.path.join(B, rel), encoding='utf-8').read()
_J187 = 'java/com/novarion/app/nv/'
assert 'public final class Nv187Pure' in _rd187(_J187 + 'Nv187Pure.java'), '187 public Nv187Pure'
# 1 DI Menempel di atas = shared sizes (collapsed float pill, expanded shared card, same scale path)
assert 'Nv187Pure.expandedCardW(W, rs[1], dm.density)' in _rd187(_J187 + 'Nv137Di.java'), '187 shared cardW (r32 real size)'
assert 'v.expanded && v.topMode' in _rd187(_J187 + 'Nv137Di.java'), '187 top expanded scale path'
assert 'Nv187Pure.topCollapsedPanelW' in _rd187(_J187 + 'Nv153DiPure.java'), '187 top collapsed unified'
assert 'Nv187Pure.topExpandedPanelW' in _rd187(_J187 + 'Nv153DiPure.java'), '187 top expanded unified'
assert 'screenW * 0.77f' not in _rd187(_J187 + 'Nv153DiPure.java'), '187 old 77% gone'
# 2 koran scenes scale with song length
_kr = _rd187(_J187 + 'Nv186TpKoran.java')
assert 'Nv187Pure.koranPlan' in _kr, '187 koran plan'
for _s in ['scCal', 'scNotes', 'scWeather', 'scChat', 'scGallery', 'scMag', 'scTicket', 'scSticky', 'scBrowser']:
    assert _s in _kr, '187 koran scene ' + _s
# 3 import fidelity: cuts, enums, cells, motion/grade renderer
assert 'Nv187Pure.detectCuts(frames, stepMs, durMs)' in _rd187(_J187 + 'Nv181Imp.java'), '187 cut detection'
assert 'layoutOf' in _rd187(_J187 + 'Nv181Pure.java'), '187 layout parse'
assert 'Nv187Pure.cells' in _rd187(_J187 + 'Nv138EdTpl.java'), '187 slot cells'
assert 'gradeFilter' in _rd187(_J187 + 'Nv156VidR.java'), '187 grade renderer'
assert 'imp186_ready' in _rd187(_J187 + 'Nv138EdTpl.java'), '187 r30 pick->open kept'
LOG.append('OK 187 r31: DI top shared sizes, koran scenes scale, import layout/motion/grade fidelity')
# 4 templateviral-style flow + crop + evidence README (real capabilities only)
assert 'Buat template' in _rd187(_J187 + 'Nv181Imp.java'), '187 Buat template'
assert 'slotSchema187' in _rd187(_J187 + 'Nv181Imp.java'), '187 responseSchema'
assert 'vid187_crop' in _rd187(_J187 + 'Nv156Vid.java'), '187 crop UI'
assert 'crz' in _rd187(_J187 + 'Nv156VidLay.java'), '187 crop persist'
_rdme = _rd187('assets_add/nv173/README-NovarioN.txt')
assert '19 permissions' in _rdme, '187 README evidence (r32: import removed from README)'
assert 'bitchord' not in _rdme.lower(), '187 no competitor claim'
