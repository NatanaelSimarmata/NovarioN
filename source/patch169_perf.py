# NovarioN 1.23 r18 worker C (Nova: lag + audio crackle still F in r17; "Dynamic
# Island v+" fluidity/battery pass, reference-inspired only). exec'd from patch137.py
# (coordinator registers; globals: B, LOG, os).
#
# No smali / no Compose change: the fixes are Java-side (evidence in
# NOTES-169-perf.md) — one Choreographer frame loop instead of up to 6 staggered
# DI invalidate loops, paused-expanded art 33->100 ms, spring easing on island
# expand/collapse/grow/snap, per-sample float[2] allocation removed from the DSP
# style path, Waves layout-check throttle, constant DI art arrays hoisted.
# This patch is the idempotent build-time guard that the wiring is present AND
# the invariants it must never weaken are still intact:
#   - r15 audio buffer clamp patch still registered (patch166_perf);
#   - r17 data safety: force re-merge cache/backoff + fresh upload check +
#     fetch-before-reset + snapshot (patch168_perf still registered);
#   - DI presets/features untouched (Nv145DiPure preset list), screen-off gates.
# Read-only: running it twice changes nothing (idempotent by construction).

def _rd169(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_pure169 = _rd169('Nv169PerfPure.java')
_perf169 = _rd169('Nv169Perf.java')
_view169 = _rd169('Nv137DiView.java')
_di169 = _rd169('Nv137Di.java')
_fx169 = _rd169('Nv119Fx.java')
_w169 = _rd169('Nv109W.java')
_art169 = _rd169('Nv145DiArt.java')
_sync169 = _rd169('Nv139Sync.java')
_dipure169 = _rd169('Nv145DiPure.java')

# ---- new classes public (cross-package rule)
assert 'public final class Nv169PerfPure' in _pure169, '169-perf: Nv169PerfPure must be public'
assert 'public final class Nv169Perf' in _perf169, '169-perf: Nv169Perf must be public'
for _n169 in ['public static long framePeriodMs(boolean playing, boolean expanded)',
              'public static float springEase(float t)',
              'public static float energyStep(float cur, float target, long dtMs)',
              'public static boolean layoutCheckDue(long lastCheckMs, long nowMs)']:
    assert _n169 in _pure169, '169-perf: Nv169PerfPure missing ' + _n169
assert 'public static final Interpolator SPRING' in _perf169, '169-perf: SPRING interpolator gone'

# ---- DI frame pacing: one Choreographer loop, no self-scheduling sub-view loops
assert _view169.count('postFrameCallbackDelayed(frameCb, delay())') == 1, \
    '169-perf: central frame loop scheduling'
assert _view169.count('removeFrameCallback(frameCb)') == 1, '169-perf: idle stop removal'
_code169 = [l for l in _view169.splitlines()
            if 'postInvalidateDelayed' in l and not l.strip().startswith('//')]
assert not _code169, '169-perf: staggered sub-view invalidate loop back: %r' % _code169
assert 'Nv169PerfPure.framePeriodMs(playing, expanded)' in _view169, '169-perf: paused period wiring'
assert 'Nv157Mode.frameDelay(Nv169PerfPure.framePeriodMs' in _view169, \
    '169-perf: Efisien half-rate must still wrap the DI period'
assert 'Nv169PerfPure.energyStep(energy,' in _view169, '169-perf: time-based energy'
assert 'tickEnergy' not in _view169, '169-perf: per-draw energy step back'
# spring fluidity, durations unchanged
assert _view169.count('Nv169Perf.SPRING') == 3, '169-perf: spring on expand/top-fade/top-grow'
assert 'setDuration(e ? 300 : 220)' in _view169, '169-perf: expand/collapse durations changed'
assert _di169.count('Nv169Perf.SPRING') == 2, '169-perf: spring snap-back (side + float)'
assert 'artistCache' in _di169 and _di169.count('Nv119Menu.artists(m)') == 1, \
    '169-perf: tick artist cache'
# screen-off gates intact (r15)
assert 'Nv166Perf.screenOn(getContext())' in _view169, '169-perf: DI view screen gate gone'
assert 'Nv166Perf.screenOn(ctx())' in _di169, '169-perf: DI tick screen gate gone'
# presets untouched
assert 'PRESETS = {RUNTUTAN, YINYANG, OMBAK, DINAMIS, NEON}' in _dipure169, \
    '169-perf: DI presets changed'

# ---- audio: no per-sample allocation in the DSP style path
assert 'float[] v = {l, r};' not in _fx169, '169-perf: per-sample float[2] back in Nv119Fx'
assert 'final float[] v2 = new float[2];' in _fx169, '169-perf: reused DSP scratch gone'
assert 'float[] v = v2; v[0] = l; v[1] = r;' in _fx169, '169-perf: DSP scratch wiring'

# ---- waves layout throttle + art constant arrays
assert 'Nv169PerfPure.layoutCheckDue(s.layoutAt, nowMs)' in _w169, '169-perf: waves layout gate'
for _n169 in ['POS_BODY', 'POS_SCRIM', 'POS_BAND', 'POS_GLOW', 'POS_RIM', 'EDGE_W_DIN']:
    assert _art169.count(_n169) >= 2, '169-perf: hoisted art array ' + _n169

# ---- earlier perf + data-safety invariants still registered/present
_p137169 = open(os.path.join(B, 'patch137.py'), encoding='utf-8').read()
assert 'patch166_perf.py' in _p137169, '169-perf: r15 buffer clamp patch unregistered'
assert 'patch168_perf.py' in _p137169, '169-perf: r17 data-safety/perf guard unregistered'
assert 'Nv167Data.libraryEmptyForForce()' in _sync169, '169-perf: force re-merge check gone'
assert '|| Nv167Data.libraryEmpty() || artistsMissing(me))' in _sync169, '169-perf: upload fresh empty check gone'
assert 'Nv168PerfPure.retryDelayMs(++failStreak)' in _sync169, '169-perf: merge retry backoff gone'

# ---- scope (Nova 2026-12-13 21:33 WIB): DI v+ in-app only, no new overlay/
# notification/accessibility surface, no new permission (manifest untouched)
for _f169 in [_view169, _di169, _perf169, _pure169]:
    assert 'NotificationListener' not in _f169, '169-perf: notification listener added (cancelled)'
    assert 'AccessibilityService' not in _f169, '169-perf: accessibility service added (cancelled)'

LOG.append('OK 169-perf DI frame pacing/spring + DSP alloc guards (data safety intact, no smali)')
