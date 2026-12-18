# NovarioN 1.23 r15 worker B (Nova r14: could not switch piano -> guitar in Chord).
# exec'd from patch137.py after the patch165 entries (globals: B, LOG, os).
#
# No smali / no new Compose emission: the Chord view + diagram sheet are plain
# Android Views in Nv160Chord.java, so the switch button lives entirely there
# (qa162 execute-branch rule for button(Composer) is untouched). This patch is
# the idempotent build-time guard that the Java wiring is present exactly once
# per screen and the r14 invariants still hold:
#   - one switch button in the Chord view, one in the diagram sheet (different
#     screens, never two in one screen), label = instrument switched TO
#     ("🎸  Gitar" / "🎹  Piano", localized via ch160_guitar/ch160_piano);
#   - toggleInstrument() flips + remembers chord160_inst and refreshes the open
#     view (logo/pill/marker); the sheet rebuilds in place so diagrams flip
#     immediately without closing;
#   - hold >=2 s logo choice (LONG_PRESS_MS/pickInstrument) unchanged;
#   - original chords only: forceOriginal + ch165_origpill, no Mudah/Kunci C/
#     transpos/capo/sederhanakan UI strings return.
# Read-only: running it twice changes nothing (idempotent by construction).

_ch166 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv160Chord.java'),
              encoding='utf-8').read()
_pu166 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv160ChordPure.java'),
              encoding='utf-8').read()

for _n166 in ['public static int normalizeInstrument(int inst)',
              'public static int otherInstrument(int inst)']:
    assert _n166 in _pu166, '166-chord: Nv160ChordPure missing ' + _n166

# exactly one button factory + two call sites (Chord view, diagram sheet)
assert _ch166.count('static TextView makeSwitchButton(') == 1, '166-chord: switch factory count'
assert _ch166.count('makeSwitchButton(c,') == 2, '166-chord: switch button must exist in view + sheet only'
assert _ch166.count('switchBtn = makeSwitchButton(c,') == 1, '166-chord: Chord-view switch count'
assert _ch166.count('d.setContentView(sheetContent(d))') == 2, \
    '166-chord: sheet must open + rebuild in place on switch'

for _n166 in ['static int toggleInstrument()',
              'Nv160ChordPure.otherInstrument(instrument())',
              'saveInstrument(next)',
              'openView.onInstrumentChanged()',
              'refreshSwitchLabel(switchBtn)',
              '"chord160_inst"',
              'logo(other) + "  "',
              '? "ch160_piano" : "ch160_guitar"',
              'LONG_PRESS_MS = 2000L',
              'pickInstrument(getContext()',
              'forceOriginal()',
              'ch165_origpill',
              'public static void button(Composer']:
    assert _n166 in _ch166, '166-chord: Nv160Chord missing ' + _n166

for _b166 in ['ch160_easy', 'ch160_keyc', 'ch160_transpos', 'ch160_capo', 'ch160_simple',
              'applyPreset', 'paintTabs', 'stepper(']:
    assert _b166 not in _ch166, '166-chord: r14-removed version/transform UI back: ' + _b166

LOG.append('OK 166-chord switch button in Chord view + sheet (guard, no smali/Compose change)')
