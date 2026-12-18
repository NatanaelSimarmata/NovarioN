# NovarioN 1.23 r20 worker A: remaining lag in the Vinyl/Back path
# (Nova r19: performance T, still some lag; NOTES-171-back.md).
# exec'd from patch137.py after patch170_perf.py (globals: B, LOG, os).
# Idempotent, read-only guard. COORDINATOR: register in patch137.py right
# after the patch170_perf.py block (same pattern).
#
# No smali / no Compose / no manifest / no permission change, no feature
# reduction: Face redraws every vsync while playing and still allocated
# per frame after the r19 pass — hit-target RectFs (~15/frame, cleared
# and rebuilt), pill/transport/mode-pill/volume/landscape RectFs, icon
# key/id String arrays, vinyl/arc geometry float arrays, the no-cover
# label RadialGradient + colour array, quick-lyric sub-line
# TextPaint+Typeface+StaticLayout, lyrics ys float[], pointOf float[2],
# and fit() ellipsized title/artist/labels from scratch every frame.
# r20: pooled hit rects (count reset, order preserved), reused tmp/land
# RectFs, preallocated icon arrays, vinylInto/arcInto geometry reuse,
# exact-match caches for label gradient / sub-line layout / fit(), and
# the follow loop no longer re-sets an unchanged translationY per vsync.
# touch() per-recomposition reflection is guarded in patch171_back.py.
# Data-safety / sync / DI / FAB invariants stay guarded by
# patch168/169/170_perf; this guard only asserts the r20 wiring.

def _rd171p(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_view171p = _rd171p('Nv145PlView.java')
_pure171p = _rd171p('Nv145PlPure.java')

# geometry reuse, float-exact (qa171), old allocating API delegates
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

# pooled hit rects: count reset per draw, no clear/rebuild, order preserved
assert 'hitCount = 0;' in _view171p, '171-perf: hit pool reset missing'
assert 'hitR.clear()' not in _view171p and 'hitK.clear()' not in _view171p, \
    '171-perf: hit list clear/rebuild must not return'
assert _view171p.count('hitR.add(new RectF') == 0, \
    '171-perf: per-frame hit RectF allocation must not return'
assert 'for (int i = 0; i < hitCount; i++)' in _view171p, \
    '235: hitKey pusat terdekat (hati tidak tertutup hit bulan)'

# exact-match caches: fit ellipsize, label gradient, sub-line layout
assert 'src.equals(fitSrc[i])' in _view171p, '171-perf: fit cache missing'
assert 'labGradAccent != accent' in _view171p, '171-perf: label gradient cache missing'
assert 'sub.equals(subText)' in _view171p, '171-perf: sub-line layout cache missing'
assert 'new TextPaint(Paint.ANTI_ALIAS_FLAG);\n                sp.setTypeface' not in _view171p, \
    '171-perf: per-frame sub-line TextPaint must not return'

# follow loop: no unchanged-translation churn
assert 'Math.abs(off - getTranslationY()) > 0.01f' in _view171p, \
    '171-perf: follow translation change-guard missing'

# Chord logo / marker untouched by this worker (only its hit rect is pooled)
assert 'hit("chord161", cx, cy, dp(Nv161ChordPure.LOGO_HIT))' in _view171p, \
    '171-perf: Chord logo hit target changed'

LOG.append('OK 171-perf vinyl face per-frame allocation removal + follow guard (guard, no smali change)')
