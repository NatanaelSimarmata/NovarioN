# NovarioN 1.23 r18 worker A: Back minimise + Vinyl swipe-down at every Ukuran
# tampilan (Nova r17: only normal at 85%, broken at 100%; NOTES-169-back.md).
# exec'd from patch137.py after patch168_back.py (globals: smali, rd, wr, LOG, B,
# os, re). Idempotent, read-only guard: the fix itself is Java-side, this patch
# asserts the smali hooks it relies on and the Java wiring are present exactly once.
#
# Proven defects (NOTES-169): sheet bounds are dp and shrink when the display-size
# factor grows (85%->0.85 works; 100%->1.0625, 125%->1.275, 150%->1.4875 break):
#  1. armed gate capped progress<=1.0001 / value<=upper+2, so a settled full player
#     whose bounds shrank under it (value in old dp, progress>1) disarmed every
#     Back layer. Fix: no upper cap, near-mini floor 0.02 (Nv166BackPure /
#     Nv158SetPure / Nv166Back).
#  2. closed queue sheet sits a few dp above its new collapsed bound after a size
#     increase -> armed -> ate Back invisibly / player yielded to it. Fix:
#     queueOpen(progress>0.02) for yield + queue callback enabled (Nv168Back).
#  3. bounds-recreate animateTo(anchor) can cancel collapseSoft before the sheet
#     moves (Back and Vinyl release share it). Fix: Nv169Back.collapseVerified
#     re-issues collapseSoft only while the sheet never moved.
# No Compose group change (qa162-safe), no permission/manifest change.
# Dialog/menu/YouTube/editor are separate windows, untouched.

# ---- smali hooks from patch166/167/168 intact, exactly once, in BottomSheet
_p169 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s169 = rd(_p169)
_i169 = _s169.index('.method public static final BottomSheet(')
_body169 = _s169[_i169:_s169.index('.end method', _i169)]
assert _body169.count('PredictiveBackHandler') == 1, '169-back: predictive anchor count'
assert '# r17-168: predictive handler DISABLED' in _body169, \
    '169-back: patch168_back must run first (predictive disabled)'
assert _body169.count('Lcom/novarion/app/nv/Nv166Back;->armed(') == 1, \
    '169-back: armed hook count != 1'
assert _body169.count('Lcom/novarion/app/nv/Nv168Back;->touch(') == 1, \
    '169-back: touch hook count != 1'
assert _body169.index('shouldExecute') < _body169.index('Nv168Back;->touch('), \
    '169-back: touch before skip decision (qa162 pre-skip emit)'
assert _body169.count('0x16700001') == 1 and _body169.count('0x16700002') == 1, \
    '169-back: conditional handler group keys changed'
assert _body169.count('BackHandlerKt;->BackHandler') == 1, \
    '169-back: sheet BackHandler count != 1'

# ---- Java wiring, exactly once each; new members public (cross-package safe)
def _rd169(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_pure169 = _rd169('Nv169BackPure.java')
_back169 = _rd169('Nv169Back.java')
_gate169 = _rd169('Nv166BackPure.java')
_setpure169 = _rd169('Nv158SetPure.java')
_armed169 = _rd169('Nv166Back.java')
_cb169 = _rd169('Nv168Back.java')
_pl169 = _rd169('Nv145Pl.java')

assert 'public final class Nv169BackPure' in _pure169, '169-back: Nv169BackPure must be public'
for _n169 in ['public static boolean queueOpen(float progress)',
              'public static boolean shouldRetry(float progress, float minProgress, int retriesUsed)',
              'public static boolean verifyDone(float progress, float minProgress)']:
    assert _pure169.count(_n169) == 1, '169-back: Nv169BackPure missing ' + _n169
assert 'return progress > 0.02f;' in _pure169, '169-back: queueOpen threshold changed'

assert 'public final class Nv169Back' in _back169, '169-back: Nv169Back must be public'
assert _back169.count('public static void collapseVerified(final BottomSheetState state)') == 1, \
    '169-back: collapseVerified must be public, exactly once'
assert 'Nv169BackPure.shouldRetry(progress, minProgress[0], retries[0])' in _back169, \
    '169-back: retry decision not wired to pure logic'

# gate: no upper cap (overshoot arms), near-mini floor (spurious closed offset off)
assert 'if (progress > 0.02f) return true;' in _gate169, '169-back: gate floor/cap changed'
assert 'progress <= 1.0001f' not in _gate169 and 'upperDp + 2f' not in _gate169, \
    '169-back: old armed upper cap back in Nv166BackPure'
assert 'progress <= 1.0001f' not in _setpure169 and 'upperDp + 2f' not in _setpure169, \
    '169-back: old armed upper cap back in Nv158SetPure'
assert 'if (progress > 0.02f) return true;' in _armed169, \
    '169-back: Nv166Back short-circuit changed'
assert 'public static boolean armed(BottomSheetState s)' in _armed169, \
    '169-back: armed must stay public'
assert 'public static void touch(final BottomSheetState state, boolean armed)' in _cb169, \
    '169-back: touch must stay public'

# queue yield + queue callback enabled only while visibly open; verified collapse wired
# 201: yield gate tightened to visibly-open queue only (>0.5 direct);
# touch gate keeps Nv169BackPure.queueOpen. Closed queue must not eat Back.
assert _cb169.count('Nv169BackPure.queueOpen(') == 1 and 'queue.getProgress() > 0.5f' in _cb169, \
    '169-back: queueOpen touch gate + 201 visibly-open yield gate'
assert _cb169.count('Nv169Back.collapseVerified(state)') == 1, \
    '169-back: Back collapse must be verified, exactly once'
assert _pl169.count('Nv169Back.collapseVerified(s)') == 1, \
    '169-back: Vinyl collapse must be verified, exactly once'

LOG.append('OK 169-back armed gate no-upper-cap + queueOpen yield + verified collapse (guard, no smali change)')
