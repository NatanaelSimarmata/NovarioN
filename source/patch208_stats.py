#!/usr/bin/env python3
"""208 (Nova 2026-12-15 15:09, foto Statistik bertanda): remove from
Statistik (1) "Recap per periode" (row inside Recap Tahunan card in
Nv137Recap + old recap_entry tile always skipped via Nv144FxPure) and
(2) the "34 Lagu" mostPlayedSongs section (header + Putar semua + cards)
by jumping straight to :cond_6 (Artis) in StatsScreen Lambda16.
Reason: Recap Tahunan + Top 70 already cover it (double). Everything
else stays. Smali part runs in patch137 chain; java part run once."""
import os
# ---- smali (patch137 context: smali/rd/wr/LOG available)
try:
    _p208 = smali('com/metrolist/music/ui/screens/StatsScreenKt$$ExternalSyntheticLambda16')
    _s208 = rd(_p208)
    assert 'nv208_skip_songs' not in _s208
    _a208 = '    if-nez v5, :cond_6\n'
    assert _s208.count(_a208) == 1, '208 songs anchor x%d' % _s208.count(_a208)
    _s208 = _s208.replace(_a208, '    goto :cond_6   # 208: Lagu section removed (Nova)\n')
    wr(_p208, _s208)
    LOG.append('OK 208 Statistik: mostPlayedSongs section skipped')
except NameError:
    pass  # standalone run: java edits below only

# ---- java edits (run once)
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK208', name)

edit('Nv144FxPure.java', [
("""        p.annualTile = annual;
        p.periodLink = annual;
        p.oldTile = !annual;""",
 """        p.annualTile = annual;
        p.periodLink = false;   // 208: Recap per periode removed (Nova)
        p.oldTile = false;      // 208: old period tile never shows"""),
])

# remove the period row block from the Statistik card (keep annual row)
p = os.path.join(NV, 'Nv137Recap.java'); s = open(p).read()
if 'fx144_period' not in s:
    print('OK208 Nv137Recap already removed'); raise SystemExit(0)
start = s.index('        if (!home) {\n            Nv144Fx.strings();')
end = s.index('        wrap.addView(row, new FrameLayout.LayoutParams(-1, -2));', start)
block = s[start:end]
assert 'fx144_period' in block and 'openOldRecap' in block
s = s[:start] + '        // 208: Recap per periode row removed (Nova 15:09)\n' + s[end:]
open(p, 'w').write(s); print('OK208 Nv137Recap period row removed')
print('patch208 done')
