# NovarioN 1.23 r15 worker D (Nova r14 Nt 11: audio stutter/crackle on screen-off /
# entering-leaving the app, then normal; app still laggy). exec'd from patch137.py
# after the patch165 blocks (globals: smali, rd, wr, LOG, B, os, re).
#
# Only smali change: Media3 AudioTrack buffer sizing, PCM branch of
# AudioTrackAudioOutputProvider.getFormatSupport / output config:
#   bufferBytes = constrain(4 * minBufferSize, floor, ceil)
#   floor 250 ms (0x3d090 us) -> 500 ms (0x7a120 us)
#   ceil  750 ms (0xb71b0 us) -> 1000 ms (0xf4240 us)
# A larger AudioTrack buffer absorbs transient CPU stalls (governor ramp when the
# screen goes off, enter/leave transition bursts) that otherwise underrun the
# 250 ms floor into audible crackle. Tradeoff: DSP/style/EQ/pitch changes are heard
# up to ~0.5 s later (already-buffered audio); pause/seek/volume stay immediate
# (AudioTrack pause/flush/mixer gain). No new permission, no feature change.
# The Java-side gates (DI/lock/badge screen-off heartbeats, resume deferral) live in
# Nv166Perf/Nv166PerfPure + r15-perf-marked edits; they need no smali hook.
#
# Anchored on the whole clamp block (mul-int/lit8 v0, v6, 0x4 ... constrainValue)
# because 0x3d090 also appears in the passthrough branch of the same file.
# Idempotent: the patched block is recognised and left alone; a half-patched or
# unknown block asserts instead of guessing.

_p166 = smali('androidx/media3/exoplayer/audio/AudioTrackAudioOutputProvider')
_s166 = rd(_p166)

_old166 = (
    '    mul-int/lit8 v0, v6, 0x4\n'
)
# floor: const-wide/32 v13, 0x3d090  (250000 us) in the PCM clamp block only
_floor_old = '    const-wide/32 v13, 0x3d090\n'
_floor_new = '    const-wide/32 v13, 0x7a120\n'
_ceil_old = '    const-wide/32 v13, 0xb71b0\n'
_ceil_new = '    const-wide/32 v13, 0xf4240\n'
_tail166 = '    invoke-static {v0, v2, v11}, Landroidx/media3/common/util/Util;->constrainValue(III)I\n'

assert _s166.count(_old166) == 1, f'166-perf: PCM clamp anchor count {_s166.count(_old166)} != 1'
assert _s166.count(_tail166) == 1, f'166-perf: constrainValue anchor count {_s166.count(_tail166)} != 1'
_i166 = _s166.index(_old166)
_j166 = _s166.index(_tail166) + len(_tail166)
assert _i166 < _j166, '166-perf: clamp block order'
_block166 = _s166[_i166:_j166]

if _floor_new in _block166 and _ceil_new in _block166:
    assert _floor_old not in _block166 and _ceil_old not in _block166, '166-perf: half-patched buffer clamp'
    LOG.append('OK 166-perf AudioTrack buffer already 500/1000 ms (idempotent)')
else:
    assert _block166.count(_floor_old) == 1, f'166-perf: floor anchor in clamp block {_block166.count(_floor_old)} != 1'
    assert _block166.count(_ceil_old) == 1, f'166-perf: ceil anchor in clamp block {_block166.count(_ceil_old)} != 1'
    _block166 = _block166.replace(_floor_old, _floor_new).replace(_ceil_old, _ceil_new)
    _s166 = _s166[:_i166] + _block166 + _s166[_j166:]
    wr(_p166, _s166)
    LOG.append('OK 166-perf AudioTrack buffer floor 250->500 ms, ceil 750->1000 ms (PCM clamp)')

# Structural proof: patched constants inside the clamp block, passthrough 0x3d090 untouched.
_s166 = rd(_p166)
_i166 = _s166.index(_old166)
_block166 = _s166[_i166:_s166.index(_tail166) + len(_tail166)]
assert _block166.count(_floor_new) == 1 and _block166.count(_ceil_new) == 1, '166-perf: patched constants missing'
assert _floor_old not in _block166 and _ceil_old not in _block166, '166-perf: old constants remain in clamp block'
assert _s166.count('    const v11, 0x3d090\n') == 1, '166-perf: passthrough-branch constant was touched'
