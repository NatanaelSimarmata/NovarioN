# NovarioN 1.23 r19 worker A: Back + Vinyl determinism (Nova r18: Back minimise
# + Vinyl swipe Nt "kadang-kadang"; NOTES-170-back.md). exec'd from patch137.py
# after patch169_back.py (globals: smali, rd, wr, LOG, B, os, re). Idempotent,
# read-only guard: the fix is Java-side, this patch asserts the smali hooks it
# relies on and the Java wiring are present exactly once. COORDINATOR: register
# in patch137.py right after the patch169_back.py block (same pattern).
#
# Proven r18 intermittency (NOTES-170): rememberBottomSheetState creates a NEW
# BottomSheetState instance on every bounds change (size factor / system-bar
# insets / rotation) sharing Animatable+scope+anchor. r17/r18 keyed the Back
# callback by state instance -> each bounds change while armed leaked an ENABLED
# callback capturing the stale state; touch() disabled only the newest. Stale
# callback resolving first ate Back silently (ACT_NONE), by churn history.
# r19: one callback per sheet keyed by shared Animatable, latest-instance
# resolution everywhere (Nv168Back.latest), yield/redispatch instead of silent
# consume, direct queue-first collapse, menu yield holds queue back, settle
# re-assert of deque head, stronger verified collapse (stall retry + snap
# fallback) and verified expand, Vinyl follow deadline.
# No Compose group change (qa162-safe), no permission/manifest change.
# Dialog/menu/YouTube/editor are separate windows, untouched.

# ---- smali hooks from patch166/167/168 intact, exactly once, in BottomSheet
_p170 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s170 = rd(_p170)
_i170 = _s170.index('.method public static final BottomSheet(')
_body170 = _s170[_i170:_s170.index('.end method', _i170)]
assert _body170.count('PredictiveBackHandler') == 1, '170-back: predictive anchor count'
assert '# r17-168: predictive handler DISABLED' in _body170, \
    '170-back: patch168_back must run first (predictive disabled)'
assert _body170.count('Lcom/novarion/app/nv/Nv166Back;->armed(') == 1, \
    '170-back: armed hook count != 1'
assert _body170.count('Lcom/novarion/app/nv/Nv168Back;->touch(') == 1, \
    '170-back: touch hook count != 1'
assert _body170.index('shouldExecute') < _body170.index('Nv168Back;->touch('), \
    '170-back: touch before skip decision (qa162 pre-skip emit)'
assert _body170.count('0x16700001') == 1 and _body170.count('0x16700002') == 1, \
    '170-back: conditional handler group keys changed'
assert _body170.count('BackHandlerKt;->BackHandler') == 1, \
    '170-back: sheet BackHandler count != 1'

# ---- Java wiring, exactly once each; new members public (cross-package safe)
def _rd170(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_pure170 = _rd170('Nv170BackPure.java')
_cb170 = _rd170('Nv168Back.java')
_ver170 = _rd170('Nv169Back.java')
_pl170 = _rd170('Nv145Pl.java')
_view170 = _rd170('Nv145PlView.java')

assert 'public final class Nv170BackPure' in _pure170, '170-back: Nv170BackPure must be public'
for _n170 in ['public static int decide(boolean armed, boolean isQueueSheet, boolean queueOpen,',
              'public static boolean shouldReassert(boolean registered, boolean wasArmed, boolean armed,',
              'public static boolean shouldRetryStalled(float progress, float minProgress, int retriesUsed,',
              'public static boolean shouldSnap(float progress, float minProgress, long elapsedMs,',
              'public static boolean abortRising(float progress, float minProgress)',
              'public static boolean shouldRetryExpand(float progress, float startProgress, int retriesUsed,',
              'public static boolean followExpired(long startMs, long nowMs, boolean dragging)']:
    assert _pure170.count(_n170) == 1, '170-back: Nv170BackPure missing ' + _n170

# one callback per sheet: slots keyed by shared Animatable, latest instance tracked
assert 'public final class Nv168Back' in _cb170, '170-back: Nv168Back must be public'
assert 'public static void touch(final BottomSheetState state, boolean armed)' in _cb170, \
    '170-back: touch must stay public'
assert 'public static BottomSheetState latest(BottomSheetState s)' in _cb170, \
    '170-back: latest must be public'
assert 's.animatable != null ? (Object) s.animatable' in _cb170, \
    '170-back: slot key must be the shared Animatable, not the state instance'
assert 'Map<BottomSheetState, Slot>' not in _cb170, \
    '170-back: instance-keyed slots leak stale enabled callbacks (r18 bug)'
assert _cb170.count('Nv170BackPure.decide(armed, isQueue, queueOpen, menu)') == 1, \
    '170-back: press decision must go through Nv170BackPure.decide once'
assert 'ACT_NONE' not in _cb170, '170-back: silent-consume ACT_NONE must not return'
assert _cb170.count('Nv169Back.collapseVerified(state)') == 1, \
    '170-back: Back collapse must be verified, exactly once'
# 201: yield gate tightened to visibly-open queue only (>0.5 direct);
# touch gate keeps Nv169BackPure.queueOpen. Closed queue must not eat Back.
assert _cb170.count('Nv169BackPure.queueOpen(') == 1 and 'queue.getProgress() > 0.5f' in _cb170, \
    '170-back: queueOpen touch gate + 201 visibly-open yield gate'
assert 'scheduleSettleReassert(slot)' in _cb170, '170-back: settle re-assert not wired'

# verified collapse/expand: latest instance, stall retry, snap fallback, animatable token
assert 'public static void collapseVerified(final BottomSheetState state)' in _ver170, \
    '170-back: collapseVerified must stay public'
assert 'public static void expandVerified(final BottomSheetState state)' in _ver170, \
    '170-back: expandVerified must be public'
assert 'Nv169BackPure.shouldRetry(progress, minProgress[0], retries[0])' in _ver170, \
    '170-back: never-moved retry decision not wired (patch169 guard)'
# 288: stall retry lewat Nv288BackPure (ambang drag lama dipertahankan di dalamnya)
assert 'Nv288BackPure.shouldRetryStalled(' in _ver170, '170-back: stall retry not wired'
assert 'Nv170BackPure.shouldSnap(' in _ver170, '170-back: snap fallback not wired'
assert 'Map<BottomSheetState, Integer>' not in _ver170, \
    '170-back: verify token must be keyed by Animatable, not state instance'
assert _ver170.count('Nv168Back.latest(') >= 3, \
    '170-back: verified collapse/expand must resolve latest instance'

# Vinyl: latest instance for drag/offset/progress/collapse, verified expand, follow deadline
assert _pl170.count('Nv169Back.collapseVerified(s)') == 1, \
    '170-back: Vinyl collapse must be verified, exactly once'
assert _pl170.count('Nv169Back.expandVerified(s)') == 1, \
    '170-back: Vinyl partial-release expand must be verified, exactly once'
assert _pl170.count('Nv168Back.latest(') >= 5, \
    '170-back: Nv145Pl must resolve latest instance (drag/offset/progress/collapse/expand)'
assert 'Nv170BackPure.followExpired(' in _view170, '170-back: follow deadline not wired'

LOG.append('OK 170-back one-callback-per-sheet + yield-not-consume + verified collapse/expand (guard, no smali change)')
