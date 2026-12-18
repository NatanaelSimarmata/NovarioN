# NovarioN 1.23 r20 worker A: Vinyl slow-drag jitter + Back minimise delay
# (Nova r19: Back T but delay, Vinyl Nt vibrates/jitters on slow hand drag;
# NOTES-171-back.md). exec'd from patch137.py after patch170_back.py
# (globals: smali, rd, wr, LOG, B, os, re). Idempotent, read-only guard:
# the fix is Java-side, this patch asserts the smali hooks it relies on and
# the Java wiring are present exactly once. COORDINATOR: register in
# patch137.py right after the patch170_back.py block (same pattern).
#
# Proven Vinyl mechanism: Face measured drag distance with LOCAL e.getY()
# while the overlay containing Face is translated down by the follow loop;
# local dy = finger dy - overlay translation, so driving the sheet by
# appliedDy(local dy) feeds back into itself and oscillates around the
# touch slop on a slow drag (all display sizes; fast drag outruns it).
# Release velocity had the same error. r20: RAW screen coordinates for
# drag distance + VelocityTracker, sheet dispatch coalesced to one
# dispatchRawDelta per frame (total dispatched unchanged), owed delta
# flushed synchronously on release so a late flush cannot cancel the
# release spring.
#
# Proven Back-delay mechanism: collapseSoft spring starts immediately, but
# the Vinyl overlay neither followed it nor re-derived alpha per frame —
# alpha is sampled by the 120 ms controller step and only fades in the
# progress band 0.90..1.00, so the overlay sat static/opaque up to 120 ms
# then vanished over a sheet already >65% travelled (stiffness 400).
# r20: player-sheet collapse (Nv169Back.collapseVerified, the single
# funnel for Back/⌄/drag release) starts the per-frame follow loop and
# kicks the controller immediately; queue/at-mini collapses filtered out.
# No Compose group change (qa162-safe), no permission/manifest change,
# no duplicate UI, data-safety paths untouched.

# ---- smali hooks from patch166/167/168 intact, exactly once, in BottomSheet
_p171 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s171 = rd(_p171)
_i171 = _s171.index('.method public static final BottomSheet(')
_body171 = _s171[_i171:_s171.index('.end method', _i171)]
assert _body171.count('PredictiveBackHandler') == 1, '171-back: predictive anchor count'
assert '# r17-168: predictive handler DISABLED' in _body171, \
    '171-back: patch168_back must run first (predictive disabled)'
assert _body171.count('Lcom/novarion/app/nv/Nv166Back;->armed(') == 1, \
    '171-back: armed hook count != 1'
assert _body171.count('Lcom/novarion/app/nv/Nv168Back;->touch(') == 1, \
    '171-back: touch hook count != 1'
assert _body171.index('shouldExecute') < _body171.index('Nv168Back;->touch('), \
    '171-back: touch before skip decision (qa162 pre-skip emit)'
assert _body171.count('0x16700001') == 1 and _body171.count('0x16700002') == 1, \
    '171-back: conditional handler group keys changed'
assert _body171.count('BackHandlerKt;->BackHandler') == 1, \
    '171-back: sheet BackHandler count != 1'

# ---- Java wiring, exactly once each; new members public (cross-package safe)
def _rd171(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_pure171 = _rd171('Nv171BackPure.java')
_cb171 = _rd171('Nv168Back.java')
_ver171 = _rd171('Nv169Back.java')
_pl171 = _rd171('Nv145Pl.java')
_view171 = _rd171('Nv145PlView.java')

assert 'public final class Nv171BackPure' in _pure171, '171-back: Nv171BackPure must be public'
for _n171 in ['public static float rawDy(float rawY, float downRawY)',
              'public static float rawDx(float rawX, float downRawX)',
              'public static float localDy(float fingerDy, float overlayTranslationY)',
              'public static float owedDelta(float appliedTotal, float dispatchedTotal)',
              'public static boolean followOnCollapse(boolean isPlayerSheet, float progress)',
              'public static float springRemaining(float stiffness, long tMs)',
              'public static boolean touchFastPath(boolean registered, boolean sameInstance,',
              'public static boolean enabledChangeDue(int enabledApplied, boolean armed)']:
    assert _pure171.count(_n171) == 1, '171-back: Nv171BackPure missing ' + _n171

# Vinyl drag: RAW coordinates, never local dy; coalesced dispatch + release flush
assert _view171.count('Nv171BackPure.rawDy(e.getRawY(), downRawY)') == 2, \
    '171-back: MOVE+UP drag distance must be raw'
assert _view171.count('Nv171BackPure.rawDx(e.getRawX(), downRawX)') == 2, \
    '171-back: MOVE+UP drag dx must be raw'
assert 'y - downY' not in _view171 and 'x - downX' not in _view171, \
    '171-back: local-coordinate drag distance is the jitter bug, must not return'
assert _view171.count('vtAdd(e)') == 3, \
    '171-back: VelocityTracker must be fed raw coords on DOWN/MOVE/UP'
assert 'c.setLocation(e.getRawX(), e.getRawY())' in _view171, \
    '171-back: vtAdd must relocate the copy to raw coordinates'
assert _view171.count('postOnAnimation(dragFlush)') == 1, \
    '171-back: sheet dispatch must be frame-coalesced exactly once'
assert _view171.count('removeCallbacks(dragFlush)') == 2, \
    '171-back: pending flush must be cancelled on DOWN and on release'
assert 'if (dragDown) flushDrag();' in _view171, \
    '171-back: owed delta must flush synchronously on release'
assert _view171.count('Nv145Pl.dragSheet(delta)') == 1, \
    '171-back: single sheet-dispatch site (flushDrag)'

# Back instant: collapse funnel starts follow + kick, player sheet only
assert 'public static void onSheetCollapseStarted(BottomSheetState state)' in _pl171, \
    '171-back: onSheetCollapseStarted must be public'
assert _ver171.count('Nv145Pl.onSheetCollapseStarted(state)') == 1, \
    '171-back: collapseVerified must notify collapse start exactly once'
assert _ver171.index('Nv145Pl.onSheetCollapseStarted(state)') < _ver171.index('.collapse();'), \
    '171-back: follow must start before the spring'
assert 'Nv171BackPure.followOnCollapse(isPlayer, progress)' in _pl171, \
    '171-back: follow gate must filter queue/at-mini collapses'
assert 'v.startFollow()' in _pl171 and 'kick();' in _pl171, \
    '171-back: collapse start must follow + kick controller'
# r19 determinism intact
assert _cb171.count('Nv169Back.collapseVerified(state)') == 1, \
    '171-back: Back collapse must stay verified, exactly once'
assert 'ACT_NONE' not in _cb171, '171-back: silent-consume ACT_NONE must not return'
assert _pl171.count('Nv169Back.collapseVerified(s)') == 1, \
    '171-back: Vinyl collapse must stay verified, exactly once'
assert _pl171.count('Nv169Back.expandVerified(s)') == 1, \
    '171-back: Vinyl partial-release expand must stay verified, exactly once'

# touch() fast path + cached reflection (per-recomposition cost)
assert 'Nv171BackPure.touchFastPath(slot.registered, slot.state == state,' in _cb171, \
    '171-back: touch fast path not wired'
assert 'Nv171BackPure.enabledChangeDue(slot.enabledApplied, enabled)' in _cb171, \
    '171-back: setEnabled must be change-gated'
assert 'getMethod(name, types)' not in _cb171, \
    '171-back: per-call reflective method search must not return'
assert _cb171.count('applyEnabled(') >= 5, \
    '171-back: all setEnabled sites must go through applyEnabled'

LOG.append('OK 171-back vinyl raw-drag + coalesced dispatch + back follow-on-collapse + touch fast path (guard, no smali change)')
