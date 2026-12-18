


_ch166 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv160Chord.java'),
              encoding='utf-8').read()
_pu166 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv160ChordPure.java'),
              encoding='utf-8').read()

for _n166 in ['public static int normalizeInstrument(int inst)',
              'public static int otherInstrument(int inst)']:
    assert _n166 in _pu166, '166-chord: Nv160ChordPure missing ' + _n166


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
