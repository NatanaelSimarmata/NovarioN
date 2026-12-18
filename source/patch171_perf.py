


def _rd171p(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_view171p = _rd171p('Nv145PlView.java')
_pure171p = _rd171p('Nv145PlPure.java')


assert 'public static void vinylInto(float[] out, float w, float h, float maxR)' in _pure171p, \
    '171-perf: vinylInto must be public'
assert 'public static void arcInto(float[] out, float w, float h, float m, float maxR)' in _pure171p, \
    '171-perf: arcInto must be public'
assert 'Nv145PlPure.vinylInto(vin, w, h, maxR, floorFrac)' in _view171p, \
    '171-perf: drawVinyl must reuse geometry arrays'
assert 'Nv145PlPure.arcInto(arc, w, h, dp(26), maxR, floorFrac)' in _view171p, \
    '171-perf: drawVinyl must reuse arc array'
assert 'vin = Nv145PlPure.vinyl(' not in _view171p, \
    '171-perf: per-frame vinyl float[] allocation must not return'


assert 'hitCount = 0;' in _view171p, '171-perf: hit pool reset missing'
assert 'hitR.clear()' not in _view171p and 'hitK.clear()' not in _view171p, \
    '171-perf: hit list clear/rebuild must not return'
assert _view171p.count('hitR.add(new RectF') == 0, \
    '171-perf: per-frame hit RectF allocation must not return'
assert 'for (int i = 0; i < hitCount; i++)' in _view171p, \
    '235: hitKey pusat terdekat (hati tidak tertutup hit bulan)'


assert 'src.equals(fitSrc[i])' in _view171p, '171-perf: fit cache missing'
assert 'labGradAccent != accent' in _view171p, '171-perf: label gradient cache missing'
assert 'sub.equals(subText)' in _view171p, '171-perf: sub-line layout cache missing'
assert 'new TextPaint(Paint.ANTI_ALIAS_FLAG);\n                sp.setTypeface' not in _view171p, \
    '171-perf: per-frame sub-line TextPaint must not return'


assert 'Math.abs(off - getTranslationY()) > 0.01f' in _view171p, \
    '171-perf: follow translation change-guard missing'


assert 'hit("chord161", cx, cy, dp(Nv161ChordPure.LOGO_HIT))' in _view171p, \
    '171-perf: Chord logo hit target changed'

LOG.append('OK 171-perf vinyl face per-frame allocation removal + follow guard (guard, no smali change)')
