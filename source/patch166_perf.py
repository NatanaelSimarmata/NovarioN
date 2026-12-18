


_p166 = smali('androidx/media3/exoplayer/audio/AudioTrackAudioOutputProvider')
_s166 = rd(_p166)

_old166 = (
    '    mul-int/lit8 v0, v6, 0x4\n'
)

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


_s166 = rd(_p166)
_i166 = _s166.index(_old166)
_block166 = _s166[_i166:_s166.index(_tail166) + len(_tail166)]
assert _block166.count(_floor_new) == 1 and _block166.count(_ceil_new) == 1, '166-perf: patched constants missing'
assert _floor_old not in _block166 and _ceil_old not in _block166, '166-perf: old constants remain in clamp block'
assert _s166.count('    const v11, 0x3d090\n') == 1, '166-perf: passthrough-branch constant was touched'
